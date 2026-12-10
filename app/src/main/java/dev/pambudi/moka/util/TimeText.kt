package dev.pambudi.moka.util

/** HH : MM : SS boxes ↔ seconds. */
object TimeText {
    fun split(seconds: Int): List<Int> {
        val s = seconds.coerceAtLeast(0)
        return listOf(s / 3600, (s % 3600) / 60, s % 60)
    }

    fun join(h: Int, m: Int, s: Int): Int = h * 3600 + m.coerceIn(0, 59) * 60 + s.coerceIn(0, 59)

    fun two(n: Int): String = n.coerceAtLeast(0).toString().padStart(2, '0')

    /** "00:12:34" for yt-dlp's --download-sections. */
    fun hms(seconds: Int): String = split(seconds).joinToString(":") { two(it) }
}
