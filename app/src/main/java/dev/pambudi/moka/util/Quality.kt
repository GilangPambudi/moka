package dev.pambudi.moka.util

import dev.pambudi.moka.engine.FormatInfo
import kotlin.math.roundToLong

object Quality {
    /** The default height if the video has it, else the nearest below, else the lowest. 0 = Best. */
    fun pick(heights: List<Int>, wanted: Int): Int {
        if (wanted <= 0 || heights.isEmpty()) return 0
        if (wanted in heights) return wanted
        return heights.filter { it < wanted }.maxOrNull() ?: heights.min()
    }

    /**
     * Rough file size in bytes for [seconds] of output: the best video stream at or below [height]
     * plus the best audio stream, or the best audio alone. Null when the site gives no bitrates.
     */
    fun estimateBytes(formats: List<FormatInfo>, height: Int, audioOnly: Boolean, seconds: Int): Long? {
        if (seconds <= 0) return null
        val audio = formats.filter { it.hasAudio && !it.hasVideo }.mapNotNull { it.tbr }.maxOrNull()
        val kbps: Double = if (audioOnly) {
            audio ?: formats.filter { it.hasAudio }.mapNotNull { it.tbr }.minOrNull() ?: return null
        } else {
            val videos = formats.filter { it.hasVideo && (height <= 0 || (it.quality ?: 0) <= height) }
            val best = videos.filter { it.tbr != null }.maxByOrNull { (it.quality ?: 0) * 100_000.0 + (it.tbr ?: 0.0) } ?: return null
            (best.tbr ?: return null) + if (best.hasAudio) 0.0 else (audio ?: 0.0)
        }
        return (kbps * 1000 / 8 * seconds).roundToLong()
    }
}
