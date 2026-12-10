package dev.pambudi.moka.util

import android.content.Context
import dev.pambudi.moka.data.Library
import java.io.File

/** Previews, leftovers and yt-dlp temp files in cacheDir (FR-46). Running jobs are kept. */
object Cache {
    private fun keep(context: Context): Set<File> {
        val running = Library.data.value.jobs.filter { it.state.waiting }.map { File(context.cacheDir, "jobs/${it.id}") }
        return running.toSet()
    }

    fun size(context: Context): Long = context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clear(context: Context) {
        val keep = keep(context)
        context.cacheDir.listFiles()?.forEach { f ->
            if (f.name == "jobs") {
                f.listFiles()?.forEach { if (it !in keep) it.deleteRecursively() }
            } else {
                f.deleteRecursively()
            }
        }
    }
}
