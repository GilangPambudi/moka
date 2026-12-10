package dev.pambudi.moka

import dev.pambudi.moka.util.LinkParser
import dev.pambudi.moka.util.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Same cases as Klip-Klop's scripts/platforms.test.mjs and youtube.test.mjs. */
class LinkParserTest {
    private fun key(url: String) = LinkParser.parse(url)?.key
    private fun platform(url: String) = LinkParser.parse(url)?.platform
    private fun start(url: String) = LinkParser.parse(url)?.startSeconds ?: 0

    @Test fun youtubeEveryForm() {
        assertEquals("youtube:S9sHNH8RiM4", key("https://www.youtube.com/watch?v=S9sHNH8RiM4"))
        assertEquals("youtube:S9sHNH8RiM4", key("https://www.youtube.com/watch?t=90&v=S9sHNH8RiM4"))
        assertEquals("youtube:S9sHNH8RiM4", key("https://youtu.be/S9sHNH8RiM4?t=3m1s"))
        assertEquals("youtube:S9sHNH8RiM4", key("https://www.youtube.com/shorts/S9sHNH8RiM4"))
        assertEquals("youtube:S9sHNH8RiM4", key("https://www.youtube.com/embed/S9sHNH8RiM4?start=42"))
        assertEquals("youtube:S9sHNH8RiM4", key("https://music.youtube.com/watch?v=S9sHNH8RiM4&list=abc"))
        assertEquals("youtube:S9sHNH8RiM4", key("m.youtube.com/watch?v=S9sHNH8RiM4"))
    }

    @Test fun tiktok() {
        assertEquals("tiktok:6718335390845095173", key("https://www.tiktok.com/@scout2015/video/6718335390845095173?is_from_webapp=1"))
        assertEquals("tiktok:ZMabcdefg", key("https://vm.tiktok.com/ZMabcdefg/"))
        assertEquals("tiktok:ZSabcdefg", key("https://vt.tiktok.com/ZSabcdefg"))
        assertEquals("tiktok:ZTabcdefg", key("https://www.tiktok.com/t/ZTabcdefg/"))
        assertEquals("tiktok:7312345678901234567", key("https://www.tiktok.com/@scout2015/photo/7312345678901234567?is_from_webapp=1"))
    }

    @Test fun instagram() {
        assertEquals("instagram:aye83DjauH", key("https://www.instagram.com/p/aye83DjauH/"))
        assertEquals("instagram:C8abcDEfgHi", key("https://www.instagram.com/reel/C8abcDEfgHi/?igsh=xyz"))
        assertEquals("instagram:C8abcDEfgHi", key("https://instagram.com/someone/reel/C8abcDEfgHi"))
    }

    @Test fun supportedSiteWithoutVideo() {
        assertEquals(Platform.YOUTUBE, platform("https://www.youtube.com/@channel"))
        assertNull(key("https://www.youtube.com/@channel"))
        assertNull(key("https://www.youtube.com/watch?v=short"))
        assertNull(key("https://www.tiktok.com/@scout2015"))
        assertNull(key("https://www.instagram.com/someone/"))
    }

    @Test fun otherSites() {
        assertNull(platform("https://example.com/watch?v=S9sHNH8RiM4"))
        assertNull(platform("https://notyoutube.com/watch?v=S9sHNH8RiM4"))
        assertNull(platform("https://youtube.com.evil.io/watch?v=S9sHNH8RiM4"))
    }

    @Test fun notALink() {
        assertNull(LinkParser.parse(""))
        assertNull(LinkParser.parse("S9sHNH8RiM4"))
        assertNull(LinkParser.parse("hello world"))
        assertNull(LinkParser.parse("--exec=calc"))
    }

    @Test fun alwaysHasScheme() {
        assertEquals("https://youtu.be/S9sHNH8RiM4", LinkParser.parse("youtu.be/S9sHNH8RiM4")?.url)
        val odd = LinkParser.parse("-x.youtube.com/watch?v=S9sHNH8RiM4")
        assertTrue(odd == null || odd.url.startsWith("https://"))
    }

    @Test fun startPosition() {
        assertEquals(181, start("https://www.youtube.com/watch?v=S9sHNH8RiM4&t=181"))
        assertEquals(181, start("https://www.youtube.com/watch?v=S9sHNH8RiM4&t=181s"))
        assertEquals(181, start("https://youtu.be/S9sHNH8RiM4?t=3m1s"))
        assertEquals(3723, start("https://youtu.be/S9sHNH8RiM4?t=1h2m3s"))
        assertEquals(90, start("https://www.youtube.com/watch?t=90&v=S9sHNH8RiM4"))
        assertEquals(42, start("https://www.youtube.com/embed/S9sHNH8RiM4?start=42"))
        assertEquals(75, start("https://www.youtube.com/watch?v=S9sHNH8RiM4#t=75"))
        assertEquals(0, start("https://www.youtube.com/watch?v=S9sHNH8RiM4"))
        assertEquals(0, start("https://www.youtube.com/watch?v=S9sHNH8RiM4&list=abc"))
        assertEquals(0, start("https://www.youtube.com/watch?v=S9sHNH8RiM4&start_radio=1"))
        assertEquals(0, start("https://www.youtube.com/watch?v=S9sHNH8RiM4&list=t=5"))
        assertEquals(0, start("https://www.youtube.com/watch?v=S9sHNH8RiM4&t=soon"))
    }

    @Test fun firstUrlInSharedText() {
        assertEquals("https://youtu.be/S9sHNH8RiM4", LinkParser.firstUrl("Watch this! https://youtu.be/S9sHNH8RiM4"))
    }
}
