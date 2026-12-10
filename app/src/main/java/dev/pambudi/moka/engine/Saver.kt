package dev.pambudi.moka.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import dev.pambudi.moka.data.OutputFormat
import dev.pambudi.moka.util.Filenames
import java.io.File
import java.io.FileOutputStream

data class SavedFile(val uri: Uri, val displayName: String, val relativePath: String, val size: Long)

data class MediaFacts(val durationMs: Long, val height: Int?)

/** Puts finished files where the gallery and music apps see them (FR-32). */
object Saver {
    fun mimeOf(format: String): String = when (OutputFormat.of(format)) {
        OutputFormat.MP4 -> "video/mp4"
        OutputFormat.MP3 -> "audio/mpeg"
        OutputFormat.M4A -> "audio/mp4"
        OutputFormat.OGG -> "audio/ogg"
        OutputFormat.OPUS -> "audio/ogg"
    }

    private fun target(format: OutputFormat, videoDir: String): Pair<Uri, String> = when {
        format.isAudio -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MUSIC}/Moka/"
        videoDir == "download" -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_DOWNLOADS}/Moka/"
        else -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to "${Environment.DIRECTORY_MOVIES}/Moka/"
    }

    /** Names already in [relativePath], without extension, so a new file gets " (2)", " (3)". */
    private fun takenNames(context: Context, collection: Uri, relativePath: String, ext: String): Set<String> {
        val names = mutableSetOf<String>()
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
            "${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
            arrayOf(relativePath),
            null,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(0) ?: continue
                if (name.endsWith(".$ext")) names += name.removeSuffix(".$ext")
            }
        }
        return names
    }

    fun save(context: Context, file: File, base: String, format: OutputFormat, videoDir: String): SavedFile {
        val (collection, relativePath) = target(format, videoDir)
        val clean = Filenames.sanitize(base)
        val name = Filenames.unique(clean, takenNames(context, collection, relativePath, format.ext))
        val displayName = "$name.${format.ext}"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(format.ext))
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: throw EngineException("E_STORAGE", "MediaStore refused the file")
        try {
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                ?: throw EngineException("E_STORAGE", "Could not open the gallery file")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Throwable) {
            resolver.delete(uri, null, null)
            throw e
        }
        return SavedFile(uri, displayName, relativePath, file.length())
    }

    fun facts(file: File, audio: Boolean): MediaFacts {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(file.absolutePath)
            val duration = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            val height = if (audio) null else r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
            val width = if (audio) null else r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
            // A portrait video reports its short side as height after rotation.
            val shortSide = if (height != null && width != null) minOf(height, width) else height
            MediaFacts(duration, shortSide)
        } catch (_: Throwable) {
            MediaFacts(0, null)
        } finally {
            runCatching { r.release() }
        }
    }

    /** 320 × 180 JPEG of the frame at 1 s (or the first frame). Null for audio or on failure. */
    fun thumbnail(context: Context, file: File, clipId: Long): String? {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(file.absolutePath)
            val frame = r.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: r.frameAtTime ?: return null
            val scaled = Bitmap.createScaledBitmap(frame, 320, (320f * frame.height / frame.width).toInt().coerceAtLeast(1), true)
            val dir = File(context.filesDir, "thumbs").apply { mkdirs() }
            val out = File(dir, "$clipId.jpg")
            FileOutputStream(out).use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            out.absolutePath
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { r.release() }
        }
    }

    /** True when the gallery file is still there (FR-40). */
    fun exists(context: Context, uri: String): Boolean = runCatching {
        context.contentResolver.query(Uri.parse(uri), arrayOf(MediaStore.MediaColumns._ID), null, null, null)?.use { it.count > 0 } ?: false
    }.getOrDefault(true)

    fun delete(context: Context, uri: String) {
        runCatching { context.contentResolver.delete(Uri.parse(uri), null, null) }
    }
}
