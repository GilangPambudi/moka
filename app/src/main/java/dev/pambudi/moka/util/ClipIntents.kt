package dev.pambudi.moka.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.pambudi.moka.data.ClipRecord
import dev.pambudi.moka.engine.Saver

/** Share, Open with and Play for a saved clip (FR-38). */
object ClipIntents {
    fun share(context: Context, clip: ClipRecord, title: String) {
        val send = Intent(Intent.ACTION_SEND)
            .setType(Saver.mimeOf(clip.format))
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(clip.mediaUri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun openWith(context: Context, clip: ClipRecord, title: String) {
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(clip.mediaUri), Saver.mimeOf(clip.format))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { context.startActivity(Intent.createChooser(view, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
