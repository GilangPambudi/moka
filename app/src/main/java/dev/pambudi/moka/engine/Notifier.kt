package dev.pambudi.moka.engine

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.pambudi.moka.MainActivity
import dev.pambudi.moka.R
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.ClipRecord
import dev.pambudi.moka.data.JobRecord
import dev.pambudi.moka.data.JobState
import dev.pambudi.moka.ui.formatBytes
import dev.pambudi.moka.util.Locales

object Notifier {
    const val CHANNEL_PROGRESS = "downloads"
    const val CHANNEL_RESULT = "results"
    const val FOREGROUND_ID = 1
    const val EXTRA_RETRY = "dev.pambudi.moka.RETRY"
    const val EXTRA_TAB = "dev.pambudi.moka.TAB"

    private fun text(context: Context): Context = Locales.forNotifications(context, AppStore.settings.value.language)

    fun ensureChannels(context: Context) {
        val c = text(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, c.getString(R.string.channel_progress), NotificationManager.IMPORTANCE_LOW),
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RESULT, c.getString(R.string.channel_result), NotificationManager.IMPORTANCE_DEFAULT),
        )
    }

    private fun openApp(context: Context, extras: Intent.() -> Unit = {}): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            extras()
        }
        return PendingIntent.getActivity(context, intent.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun progress(context: Context, job: JobRecord): android.app.Notification {
        val c = text(context)
        val stage = c.getString(stageLabel(job.state))
        val pct = if (job.progress >= 0) (job.progress * 100).toInt() else -1
        val detail = buildList {
            if (pct >= 0) add("$pct%")
            if (job.speed > 0) add("${formatBytes(job.speed)}/s")
        }.joinToString(" · ")
        val cancel = PendingIntent.getBroadcast(
            context,
            job.id.hashCode(),
            Intent(context, CancelReceiver::class.java).putExtra(CancelReceiver.EXTRA_JOB, job.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (pct >= 0) "$stage… $pct%" else "$stage…")
            .setContentText(listOf(job.fileBase, detail).filter { it.isNotBlank() }.joinToString(" · "))
            .setProgress(100, pct.coerceAtLeast(0), pct < 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openApp(context))
            .addAction(0, c.getString(R.string.cancel), cancel)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun done(context: Context, clip: ClipRecord) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val c = text(context)
        val uri = Uri.parse(clip.mediaUri)
        val mime = Saver.mimeOf(clip.format)
        val play = PendingIntent.getActivity(
            context, clip.id.toInt() * 2,
            Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val share = PendingIntent.getActivity(
            context, clip.id.toInt() * 2 + 1,
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                null,
            ),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(c.getString(R.string.saved, clip.fileName))
            .setContentText("${clip.relativePath.trimEnd('/')} · ${formatBytes(clip.sizeBytes)}")
            .setAutoCancel(true)
            .setContentIntent(openApp(context) { putExtra(EXTRA_TAB, "history") })
            .addAction(0, c.getString(R.string.play), play)
            .addAction(0, c.getString(R.string.share), share)
            .build()
        NotificationManagerCompat.from(context).notify(clip.id.toInt() + 1000, n)
    }

    @SuppressLint("MissingPermission")
    fun failed(context: Context, job: JobRecord) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val c = text(context)
        val title = c.getString(dev.pambudi.moka.ui.screens.errorTitle(job.errorCode ?: "E_ENGINE"))
        val n = NotificationCompat.Builder(context, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(job.fileBase)
            .setAutoCancel(true)
            .setContentIntent(openApp(context) { putExtra(EXTRA_TAB, "history") })
            .addAction(0, c.getString(R.string.retry), openApp(context) { putExtra(EXTRA_RETRY, job.id) })
            .build()
        NotificationManagerCompat.from(context).notify(job.id.hashCode(), n)
    }

    fun clear(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    fun stageLabel(state: JobState): Int = when (state) {
        JobState.QUEUED -> R.string.stage_queued
        JobState.PREPARING -> R.string.stage_prepare
        JobState.CUTTING -> R.string.stage_cut
        JobState.CONVERTING -> R.string.stage_convert
        JobState.SAVING -> R.string.stage_save
        else -> R.string.stage_download
    }
}
