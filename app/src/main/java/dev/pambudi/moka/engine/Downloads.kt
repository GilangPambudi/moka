package dev.pambudi.moka.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.StatFs
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yausername.youtubedl_android.YoutubeDL
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.JobRecord
import dev.pambudi.moka.data.JobState
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.data.OutputFormat
import dev.pambudi.moka.util.Platform
import dev.pambudi.moka.util.TimeText
import java.io.File
import java.util.UUID

object Downloads {
    private const val WORK = "moka-downloads"

    // Klip-Klop's src/lib/downloader.ts: --download-sections ignores the start on webm/opus audio,
    // so audio is always cut from the m4a stream.
    private const val AUDIO_SOURCE = "bestaudio[ext=m4a]/bestaudio/best"

    fun newJob(
        url: String,
        videoKey: String,
        platform: Platform?,
        title: String,
        start: Int,
        end: Int,
        duration: Int,
        format: OutputFormat,
        height: Int,
        fileBase: String,
        estimate: Long?,
    ): JobRecord {
        val now = System.currentTimeMillis()
        return JobRecord(
            id = UUID.randomUUID().toString(),
            videoKey = videoKey,
            sourceUrl = url,
            platform = platform?.name?.lowercase() ?: "other",
            title = title,
            startSec = start,
            endSec = end,
            durationSec = duration,
            format = format.ext,
            height = if (format.isAudio) 0 else height,
            fileBase = fileBase,
            estimateBytes = estimate,
            createdAt = now,
            updatedAt = now,
        )
    }

    fun enqueue(context: Context, job: JobRecord) {
        Library.addJob(job)
        kick(context)
    }

    /** Start a worker that drains the queue; extra workers find nothing and stop. */
    fun kick(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<DownloadWorker>().build(),
        )
    }

    fun cancel(context: Context, id: String) {
        val job = Library.job(id) ?: return
        if (job.state == JobState.QUEUED) {
            Library.updateJob(id) { it.copy(state = JobState.CANCELLED) }
        } else if (job.state.active) {
            Library.updateJob(id) { it.copy(state = JobState.CANCELLED) }
            YoutubeDL.getInstance().destroyProcessById(id)
        }
        File(context.cacheDir, "jobs/$id").deleteRecursively()
    }

    fun retry(context: Context, id: String) {
        val job = Library.job(id) ?: return
        if (job.state.waiting) return
        Library.updateJob(id) { it.copy(state = JobState.QUEUED, errorCode = null, errorDetail = null, progress = -1f, speed = 0, etaSec = -1) }
        Notifier.clear(context, id.hashCode())
        kick(context)
    }

    /** Removes temp folders that no queued or running job owns. */
    fun sweep(context: Context) {
        val keep = Library.data.value.jobs.filter { it.state.waiting }.map { it.id }.toSet()
        File(context.cacheDir, "jobs").listFiles()?.forEach { if (it.name !in keep) it.deleteRecursively() }
    }

    internal fun request(context: Context, job: JobRecord, dir: File): com.yausername.youtubedl_android.YoutubeDLRequest {
        val format = OutputFormat.of(job.format)
        val req = com.yausername.youtubedl_android.YoutubeDLRequest(job.sourceUrl)
        req.addOption("--no-playlist")
        req.addOption("--no-warnings")
        val platform = Platform.entries.firstOrNull { it.name.lowercase() == job.platform }
        Engine.addCookies(context, req, platform)
        if (format.isAudio) {
            req.addOption("-f", AUDIO_SOURCE)
            req.addOption("-x")
            req.addOption("--audio-format", format.audioCodec!!)
            req.addOption("--audio-quality", "0")
        } else {
            val h = job.height
            req.addOption("-f", "bestvideo+bestaudio/best")
            req.addOption("--merge-output-format", "mp4")
            req.addOption("--remux-video", "mp4")
            req.addOption("--force-keyframes-at-cuts")
            if (h > 0) req.addOption("-S", "res:$h")
        }
        val startZero = job.startSec <= 0
        val endZero = job.endSec <= 0
        val sections = when {
            startZero && endZero -> null
            endZero -> "*${TimeText.hms(job.startSec)}-inf"
            startZero -> "*00:00:00-${TimeText.hms(job.endSec)}"
            else -> "*${TimeText.hms(job.startSec)}-${TimeText.hms(job.endSec)}"
        }
        if (sections != null) {
            req.addOption("--download-sections", sections)
            req.addOption("--downloader-args", "ffmpeg:-progress pipe:1 -nostats")
        }
        req.addOption("-o", File(dir, "${job.fileBase.ifBlank { "clip" }}.%(ext)s").absolutePath)
        req.addOption("--print", "after_move:filepath")
        // --print makes yt-dlp quiet; these bring progress lines back in a form Moka reads.
        req.addOption("--progress")
        req.addOption("--newline")
        req.addOption(
            "--progress-template",
            "download:[moka] %(progress.downloaded_bytes)s %(progress.total_bytes)s %(progress.total_bytes_estimate)s %(progress.speed)s %(progress.eta)s",
        )
        return req
    }

    fun freeBytes(dir: File): Long = runCatching { StatFs(dir.absolutePath).availableBytes }.getOrDefault(Long.MAX_VALUE)
}

/** Runs queued jobs one at a time in the foreground (FR-28, FR-34). */
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun getForegroundInfo(): ForegroundInfo {
        val job = Library.nextQueued() ?: Library.data.value.jobs.firstOrNull { it.state.active }
        val placeholder = job ?: Downloads.newJob("", "", null, "", 0, 0, 0, OutputFormat.MP4, 0, "Moka", null)
        return foreground(placeholder)
    }

    private fun foreground(job: JobRecord): ForegroundInfo {
        val n = Notifier.progress(applicationContext, job)
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(Notifier.FOREGROUND_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(Notifier.FOREGROUND_ID, n)
        }
    }

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        AppStore.init(ctx)
        Library.init(ctx)
        Notifier.ensureChannels(ctx)
        while (true) {
            val job = Library.nextQueued() ?: break
            runCatching { setForeground(foreground(job)) }
            DownloadRunner(ctx, job.id).run()
        }
        return Result.success()
    }
}

class CancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_JOB) ?: return
        Downloads.cancel(context, id)
    }

    companion object {
        const val EXTRA_JOB = "job"
    }
}
