package dev.pambudi.moka.util

/** Port of Klip-Klop's src/lib/filenames.ts and buildFilename in useVideoEditor.ts. */
object Filenames {
    fun sanitize(raw: String): String {
        val cleaned = raw.trim()
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .replace(Regex("_{2,}"), "_")
            .replace(Regex("^[_-]+|[_-]+$"), "")
        return cleaned.take(200).ifEmpty { "clip" }
    }

    private fun underscore(text: String) = text.trim()
        .replace(Regex("[^A-Za-z0-9]+"), "_")
        .replace(Regex("_{2,}"), "_")
        .replace(Regex("^_+|_+$"), "")

    /** "Title-75s-1080p", "Title-full-best", "Title-75s-audio". End 0 means "to the end". */
    fun build(title: String, startSec: Int, endSec: Int, durationSec: Int, audio: Boolean, height: Int): String {
        if (title.isBlank()) return ""
        val length = when {
            startSec == 0 && endSec == 0 -> 0
            endSec == 0 -> (durationSec - startSec).coerceAtLeast(0)
            endSec > startSec -> endSec - startSec
            else -> 0
        }
        val dur = if (length > 0) "${length}s" else "full"
        val res = if (audio) "audio" else if (height > 0) "${height}p" else "best"
        val base = underscore(title).ifEmpty { "clip" }
        return "$base-$dur-$res"
    }

    /** "name", then "name (2)", "name (3)" while [taken] already has it. */
    fun unique(name: String, taken: Set<String>): String {
        if (name !in taken) return name
        var n = 2
        while ("$name ($n)" in taken) n++
        return "$name ($n)"
    }
}
