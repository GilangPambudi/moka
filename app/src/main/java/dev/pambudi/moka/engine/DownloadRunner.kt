package dev.pambudi.moka.engine

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.yausername.youtubedl_android.YoutubeDL
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.JobRecord
import dev.pambudi.moka.data.JobState
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.data.OutputFormat
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** One job: yt-dlp downloads and cuts, then the file goes to the gallery (FR-28 to FR-35). */
class DownloadRunner(private val context: Context, private val jobId: String) {
    private var lastNotify = 0L

    suspend fun run() = withContext(Dispatchers.IO) {
        val job = Library.job(jobId) ?: return@withContext
        val dir = File(context.cacheDir, "jobs/$jobId").apply { deleteRecursively(); mkdirs() }
        try {
            Engine.prepare(context)
            if (Engine.state.value.status != EngineStatus.READY) throw EngineException("E_ENGINE", Engine.state.value.error)
            // E_STORAGE: the work needs about three times the file (parts, merge, gallery copy).
            val need = (job.estimateBytes ?: 0) * 3
            if (need > 0 && Downloads.freeBytes(context.cacheDir) < need) throw EngineException("E_STORAGE", "need $need bytes")
            set { it.copy(state = JobState.PREPARING, progress = -1f) }
            val format = OutputFormat.of(job.format)
            val req = Downloads.request(context, job, dir)
            val response = try {
                YoutubeDL.getInstance().execute(req, jobId, false) { _, _, line -> onLine(line, format) }
            } catch (e: YoutubeDL.CanceledException) {
                throw e
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (Library.job(jobId)?.state == JobState.CANCELLED) throw YoutubeDL.CanceledException()
                throw Engine.classify(e.message ?: "")
            }
            if (Library.job(jobId)?.state == JobState.CANCELLED) throw YoutubeDL.CanceledException()
            val file = outputOf(response.out, dir) ?: throw EngineException("E_ENGINE", "yt-dlp finished but reported no output file")

            set { it.copy(state = JobState.SAVING, progress = -1f) }
            val facts = Saver.facts(file, format.isAudio)
            val saved = Saver.save(context, file, job.fileBase, format, AppStore.settings.value.videoDir)
            val clip = Library.addClip { id ->
                dev.pambudi.moka.data.ClipRecord(
                    id = id,
                    videoKey = job.videoKey,
                    sourceUrl = job.sourceUrl,
                    platform = job.platform,
                    title = job.title,
                    fileName = saved.displayName,
                    mediaUri = saved.uri.toString(),
                    relativePath = saved.relativePath,
                    format = format.ext,
                    height = facts.height,
                    startMs = job.startSec * 1000L,
                    endMs = job.endSec * 1000L,
                    durationMs = facts.durationMs,
                    sizeBytes = saved.size,
                    thumbnailPath = if (format.isAudio) null else Saver.thumbnail(context, file, id),
                    createdAt = System.currentTimeMillis(),
                )
            }
            set { it.copy(state = JobState.DONE, progress = 1f, clipId = clip.id) }
            Notifier.done(context, clip)
        } catch (e: YoutubeDL.CanceledException) {
            set { it.copy(state = JobState.CANCELLED) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            // WorkManager stopped us (Android's foreground limit, or the system): retry later.
            set { it.copy(state = JobState.INTERRUPTED, errorCode = "E_TIMEOUT") }
            throw e
        } catch (e: EngineException) {
            fail(e.code, e.message)
        } catch (e: Throwable) {
            fail("E_ENGINE", e.message)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun fail(code: String, detail: String?) {
        set { it.copy(state = JobState.FAILED, errorCode = code, errorDetail = detail?.takeLast(2000)) }
        Library.job(jobId)?.let { Notifier.failed(context, it) }
    }

    private fun set(block: (JobRecord) -> JobRecord) {
        Library.updateJob(jobId, block)
        notifyProgress(force = true)
    }

    /** Reads yt-dlp's output lines as they come (reader thread). */
    private fun onLine(line: String, format: OutputFormat) {
        val job = Library.job(jobId) ?: return
        if (job.state == JobState.CANCELLED) return
        val text = line.trim()
        when {
            text.startsWith("[moka]") -> {
                val p = text.removePrefix("[moka]").trim().split(Regex("\\s+"))
                val done = p.getOrNull(0)?.toDoubleOrNull()
                val total = p.getOrNull(1)?.toDoubleOrNull() ?: p.getOrNull(2)?.toDoubleOrNull()
                val speed = p.getOrNull(3)?.toDoubleOrNull()?.toLong() ?: 0
                val eta = p.getOrNull(4)?.toDoubleOrNull()?.toLong() ?: -1
                val progress = if (done != null && total != null && total > 0) (done / total).toFloat().coerceIn(0f, 1f) else -1f
                Library.updateJob(jobId) { it.copy(state = JobState.DOWNLOADING, progress = progress, speed = speed, etaSec = eta) }
            }
            text.startsWith("out_time_us=") -> {
                val sec = (text.substringAfter('=').toLongOrNull() ?: return) / 1_000_000.0
                val length = (if (job.endSec > 0) job.endSec else job.durationSec) - job.startSec
                val progress = if (length > 0) (sec / length).toFloat().coerceIn(0f, 1f) else -1f
                Library.updateJob(jobId) { it.copy(state = JobState.CUTTING, progress = progress, speed = 0, etaSec = -1) }
            }
            text.startsWith("[ExtractAudio]") -> Library.updateJob(jobId) { it.copy(state = JobState.CONVERTING, progress = -1f, speed = 0) }
            text.startsWith("[Merger]") || text.startsWith("[VideoRemuxer]") || text.startsWith("[VideoConvertor]") ||
                (text.startsWith("[download]") && text.contains("ffmpeg", ignoreCase = true)) ->
                if (!format.isAudio) Library.updateJob(jobId) { it.copy(state = JobState.CUTTING, progress = -1f, speed = 0) }
        }
        notifyProgress(force = false)
    }

    @SuppressLint("MissingPermission")
    private fun notifyProgress(force: Boolean) {
        val now = System.currentTimeMillis()
        if (!force && now - lastNotify < 500) return
        lastNotify = now
        val job = Library.job(jobId) ?: return
        if (!job.state.waiting) return
        runCatching { NotificationManagerCompat.from(context).notify(Notifier.FOREGROUND_ID, Notifier.progress(context, job)) }
    }

    /** The path from --print after_move:filepath, else the biggest file left in the job folder. */
    private fun outputOf(out: String, dir: File): File? {
        val printed = out.split('\n', '\r').map { it.trim() }.lastOrNull { it.startsWith(dir.absolutePath) }
        printed?.let { File(it) }?.takeIf { it.exists() }?.let { return it }
        return dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }?.maxByOrNull { it.length() }
    }
}
