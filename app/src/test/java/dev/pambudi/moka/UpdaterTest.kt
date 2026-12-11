package dev.pambudi.moka

import dev.pambudi.moka.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test fun comparesVersions() {
        assertTrue(Updater.isNewer("0.2.0", "0.1.3"))
        assertTrue(Updater.isNewer("0.1.10", "0.1.9"))
        assertTrue(Updater.isNewer("1.0", "0.9.9"))
        assertTrue(Updater.isNewer("v0.2.0", "0.1.0-debug"))
        assertFalse(Updater.isNewer("0.1.3", "0.1.3"))
        assertFalse(Updater.isNewer("0.1.3", "0.1.3-debug"))
        assertFalse(Updater.isNewer("0.1.2", "0.2.0"))
        assertFalse(Updater.isNewer("0.2", "0.2.0"))
    }

    @Test fun trimsNotes() {
        assertEquals("a\nb", Updater.trimNotes("  a\r\nb  "))
        assertEquals("abc…", Updater.trimNotes("abcdef", 3))
    }
}
