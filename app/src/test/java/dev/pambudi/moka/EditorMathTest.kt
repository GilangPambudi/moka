package dev.pambudi.moka

import dev.pambudi.moka.engine.FormatInfo
import dev.pambudi.moka.util.Quality
import dev.pambudi.moka.util.TimeText
import dev.pambudi.moka.util.zoomWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditorMathTest {
    @Test fun timeBoxes() {
        assertEquals(listOf(0, 12, 34), TimeText.split(754))
        assertEquals(754, TimeText.join(0, 12, 34))
        assertEquals(3723, TimeText.join(1, 2, 3))
        assertEquals("00:12:34", TimeText.hms(754))
        assertEquals("05", TimeText.two(5))
    }

    @Test fun zoomKeepsClipInView() {
        assertEquals(0 to 60, zoomWindow(10, 20, 1000))
        assertEquals(475 to 535, zoomWindow(500, 510, 1000))
        assertEquals(400 to 700, zoomWindow(500, 600, 1000))
        assertEquals(940 to 1000, zoomWindow(990, 1000, 1000))
        assertEquals(0 to 40, zoomWindow(5, 10, 40))
    }

    @Test fun defaultQuality() {
        val h = listOf(2160, 1080, 720, 360)
        assertEquals(1080, Quality.pick(h, 1080))
        assertEquals(720, Quality.pick(h, 900))
        assertEquals(360, Quality.pick(listOf(480, 360), 240))
        assertEquals(0, Quality.pick(h, 0))
        assertEquals(0, Quality.pick(emptyList(), 1080))
    }

    @Test fun sizeEstimate() {
        val f = listOf(
            FormatInfo(height = 1080, tbr = 4000.0, vcodec = "avc1", acodec = "none"),
            FormatInfo(height = 720, tbr = 2000.0, vcodec = "avc1", acodec = "none"),
            FormatInfo(tbr = 128.0, vcodec = "none", acodec = "mp4a"),
        )
        // 720p: (2000 + 128) kbit/s × 10 s = 2,660,000 bytes
        assertEquals(2_660_000L, Quality.estimateBytes(f, 720, false, 10))
        assertEquals(160_000L, Quality.estimateBytes(f, 720, true, 10))
        assertEquals(5_160_000L, Quality.estimateBytes(f, 0, false, 10))
        assertNull(Quality.estimateBytes(listOf(FormatInfo(height = 720, vcodec = "avc1")), 720, false, 10))
    }

    @Test fun qualityLabel() {
        assertEquals(2160, FormatInfo(height = 1920, width = 3840, note = "2160p").quality)
        assertEquals(1080, FormatInfo(height = 960, width = 1920, note = "1080p60").quality)
        assertEquals(1080, FormatInfo(height = 1920, width = 1080).quality)
        assertEquals(720, FormatInfo(height = 720, note = "DASH video").quality)
    }
}
