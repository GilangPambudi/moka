package dev.pambudi.moka.util

import java.net.URI

enum class Platform(val label: String) { YOUTUBE("YouTube"), TIKTOK("TikTok"), INSTAGRAM("Instagram") }

/**
 * Port of Klip-Klop's src/lib/platforms.ts and the start-time reader in youtube.ts.
 * [key] is "<platform>:<id>" so the same video is recognised whatever form its link takes.
 */
data class ParsedLink(
    val platform: Platform?,
    val key: String?,
    val url: String,
    val hasPath: Boolean,
    val startSeconds: Int,
)

object LinkParser {
    private val ytShort = Regex("^/([A-Za-z0-9_-]{11})(?:/|$)")
    private val ytQuery = Regex("[?&]v=([A-Za-z0-9_-]{11})(?:&|$)")
    private val ytPath = Regex("^/(?:v|embed|shorts|live)/([A-Za-z0-9_-]{11})(?:/|$)")
    private val ttShort = Regex("^/([A-Za-z0-9]{8,})/?$")
    private val ttVideo = Regex("/(?:video|photo)/(\\d{15,})(?:/|$)")
    private val ttT = Regex("^/t/([A-Za-z0-9]{8,})/?$")
    private val ig = Regex("/(?:p|reel|reels|tv)/([A-Za-z0-9_-]{5,})(?:/|$)")
    private val urlInText = Regex("https?://\\S+")

    /** The first link in a shared text such as "Watch this! https://youtu.be/…". */
    fun firstUrl(text: String): String? = urlInText.find(text)?.value?.trimEnd('.', ',', ')', '"', '\'')

    fun parse(input: String): ParsedLink? {
        val text = input.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return null
        val uri = runCatching { URI(if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(text)) text else "https://$text") }.getOrNull() ?: return null
        val rawHost = uri.host ?: return null
        if (!rawHost.contains('.')) return null
        val host = rawHost.lowercase().removePrefix("www.")
        val path = uri.rawPath ?: ""
        val query = uri.rawQuery?.let { "?$it" } ?: ""
        val hasPath = path.length > 1 || query.length > 1
        fun on(h: String) = host == h || host.endsWith(".$h")
        val platform = when {
            on("youtube.com") || on("youtu.be") || on("youtube-nocookie.com") -> Platform.YOUTUBE
            on("tiktok.com") -> Platform.TIKTOK
            on("instagram.com") -> Platform.INSTAGRAM
            else -> null
        }
        val id = when (platform) {
            Platform.YOUTUBE -> if (host == "youtu.be") ytShort.find(path)?.groupValues?.get(1)
            else ytQuery.find(query)?.groupValues?.get(1) ?: ytPath.find(path)?.groupValues?.get(1)
            Platform.TIKTOK -> if (host == "vm.tiktok.com" || host == "vt.tiktok.com") ttShort.find(path)?.groupValues?.get(1)
            else ttVideo.find(path)?.groupValues?.get(1) ?: ttT.find(path)?.groupValues?.get(1)
            Platform.INSTAGRAM -> ig.find(path)?.groupValues?.get(1)
            null -> null
        }
        val fragment = uri.rawFragment?.let { "&$it" } ?: ""
        val start = if (platform == Platform.YOUTUBE) startOf(query + fragment) else 0
        return ParsedLink(platform, id?.let { "${platform!!.name.lowercase()}:$it" }, uri.toString(), hasPath, start)
    }

    /** t=754, t=12m34s, t=1h2m3s, or start=754. */
    private fun startOf(query: String): Int {
        val m = Regex("[?&](?:t|start)=([0-9hms]+)").find(query) ?: return 0
        val v = m.groupValues[1]
        v.toIntOrNull()?.let { return it }
        val parts = Regex("(\\d+)([hms])").findAll(v).toList()
        if (parts.isEmpty()) return 0
        return parts.sumOf { p ->
            val n = p.groupValues[1].toInt()
            when (p.groupValues[2]) { "h" -> n * 3600; "m" -> n * 60; else -> n }
        }
    }
}
