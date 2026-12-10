package dev.pambudi.moka.util

/**
 * The part of the video the range slider shows when zoomed: 3× the clip, at least 60 s,
 * centred on the clip and kept inside the video.
 */
fun zoomWindow(start: Int, end: Int, duration: Int): Pair<Int, Int> {
    val len = (end - start).coerceAtLeast(1)
    val width = maxOf(len * 3, 60).coerceAtMost(duration)
    var from = start - (width - len) / 2
    from = from.coerceIn(0, (duration - width).coerceAtLeast(0))
    return from to (from + width)
}
