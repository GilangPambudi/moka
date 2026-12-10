package dev.pambudi.moka

import dev.pambudi.moka.util.Filenames
import org.junit.Assert.assertEquals
import org.junit.Test

class FilenamesTest {
    @Test fun buildsLikeKlipKlop() {
        assertEquals("Rapat-Akhir-Tahun-2025-75s-1080p", Filenames.build("Rapat Akhir Tahun 2025!", 754, 829, 1122, false, 1080))
        assertEquals("Rapat-Akhir-Tahun-2025-75s-audio", Filenames.build("Rapat Akhir Tahun 2025!", 754, 829, 1122, true, 1080))
        assertEquals("Rapat-full-best", Filenames.build("Rapat", 0, 0, 1122, false, 0))
        assertEquals("Rapat-368s-720p", Filenames.build("Rapat", 754, 0, 1122, false, 720))
        assertEquals("", Filenames.build("", 0, 0, 10, false, 720))
    }

    @Test fun sanitizes() {
        assertEquals("etc-passwd", Filenames.sanitize("../../etc/passwd"))
        assertEquals("clip", Filenames.sanitize(""))
        assertEquals("My-Clip", Filenames.sanitize("My Clip"))
        assertEquals("my_clip", Filenames.sanitize("my_clip"))
    }

    @Test fun numbersTakenNames() {
        assertEquals("a", Filenames.unique("a", emptySet()))
        assertEquals("a (2)", Filenames.unique("a", setOf("a")))
        assertEquals("a (3)", Filenames.unique("a", setOf("a", "a (2)")))
    }
}
