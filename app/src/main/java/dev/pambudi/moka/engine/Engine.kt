package dev.pambudi.moka.engine

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import dev.pambudi.moka.util.Platform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

enum class EngineStatus { IDLE, PREPARING, READY, FAILED }

data class EngineState(
    val status: EngineStatus = EngineStatus.IDLE,
    /** 0..1 while unpacking and updating, -1 when unknown. */
    val progress: Float = -1f,
    val ytdlpVersion: String = "",
    val updating: Boolean = false,
    val error: String = "",
    /** True when yt-dlp came from an in-app update rather than the APK. */
    val updated: Boolean = false,
)

/** One stream yt-dlp can fetch; enough to list qualities and estimate a file size. */
@kotlinx.serialization.Serializable
data class FormatInfo(
    val height: Int? = null,
    /** Total bitrate in kbit/s. */
    val tbr: Double? = null,
    val vcodec: String? = null,
    val acodec: String? = null,
    val ext: String? = null,
    val width: Int? = null,
    @kotlinx.serialization.SerialName("format_note") val note: String? = null,
) {
    val quality: Int?
        get() = note?.let { Regex("^(\\d+)p").find(it)?.groupValues?.get(1)?.toIntOrNull() }
            ?: listOfNotNull(width, height).filter { it > 0 }.minOrNull()
    val hasVideo: Boolean get() = !vcodec.isNullOrBlank() && vcodec != "none"
    val hasAudio: Boolean get() = !acodec.isNullOrBlank() && acodec != "none"
}

data class ProbeResult(
    val title: String,
    val durationSec: Int,
    /** Highest first, no duplicates. */
    val heights: List<Int>,
    val formats: List<FormatInfo>,
    val thumbnail: String,
    /** What the preview player opens: a direct https stream (YouTube) or a local file path. */
    val preview: String,
)

class EngineException(val code: String, message: String) : Exception(message)

/**
 * Moka's only door to yt-dlp. youtubedl-android ships Python 3.12, yt-dlp, QuickJS (for YouTube's
 * JavaScript challenges) and ffmpeg as native libraries; this object unpacks them once and runs
 * yt-dlp the way Klip-Klop's server does.
 */
object Engine {
    private val _state = MutableStateFlow(EngineState())
    val state: StateFlow<EngineState> = _state.asStateFlow()
    private val prepareLock = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Klip-Klop's YTDLP_COMMON_ARGS equivalent. The library adds `--js-runtimes quickjs:<path>` itself. */
    private fun base(url: String) = YoutubeDLRequest(url).apply {
        addOption("--no-playlist")
        addOption("--no-warnings")
    }

    suspend fun prepare(context: Context) = withContext(Dispatchers.IO) {
        prepareLock.withLock {
            if (_state.value.status == EngineStatus.READY) return@withLock
            _state.update { it.copy(status = EngineStatus.PREPARING, progress = 0.1f, error = "") }
            try {
                val app = context.applicationContext
                YoutubeDL.getInstance().init(app)
                _state.update { it.copy(progress = 0.6f) }
                FFmpeg.getInstance().init(app)
                _state.update { it.copy(progress = 0.8f) }
                // The yt-dlp inside the library is from its release date; YouTube needs a recent one.
                if (YoutubeDL.getInstance().version(app).isNullOrBlank()) {
                    runCatching { YoutubeDL.getInstance().updateYoutubeDL(app, YoutubeDL.UpdateChannel.STABLE) }
                }
                _state.update {
                    it.copy(status = EngineStatus.READY, progress = 1f, ytdlpVersion = currentVersion(app), updated = YoutubeDL.getInstance().version(app) != null)
                }
            } catch (e: Throwable) {
                _state.update { it.copy(status = EngineStatus.FAILED, progress = -1f, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    /** Returns true when a newer yt-dlp was installed. */
    suspend fun update(context: Context): Boolean = withContext(Dispatchers.IO) {
        prepare(context)
        _state.update { it.copy(updating = true, error = "") }
        try {
            val status = YoutubeDL.getInstance().updateYoutubeDL(context.applicationContext, YoutubeDL.UpdateChannel.STABLE)
            _state.update { it.copy(ytdlpVersion = currentVersion(context.applicationContext), updated = YoutubeDL.getInstance().version(context.applicationContext) != null) }
            status == YoutubeDL.UpdateStatus.DONE
        } catch (e: Throwable) {
            _state.update { it.copy(error = e.message ?: "update failed") }
            throw e
        } finally {
            _state.update { it.copy(updating = false) }
        }
    }

    /** The version the updater recorded, else what the bundled yt-dlp says about itself. */
    private fun currentVersion(app: Context): String =
        YoutubeDL.getInstance().version(app)?.takeIf { it.isNotBlank() }
            ?: runCatching {
                YoutubeDL.getInstance().execute(YoutubeDLRequest(emptyList<String>()).addOption("--version"), null, null).out.trim().lines().lastOrNull()
            }.getOrNull().orEmpty()

    /**
     * Back to the yt-dlp inside the APK (NFR-16): delete the updated copy and the updater's record,
     * then let the library copy its bundled file again. Needs no internet.
     */
    suspend fun resetToBundled(context: Context) = withContext(Dispatchers.IO) {
        prepare(context)
        val app = context.applicationContext
        val dir = java.io.File(java.io.File(app.noBackupFilesDir, YoutubeDL.baseName), YoutubeDL.ytdlpDirName)
        dir.deleteRecursively()
        app.getSharedPreferences("youtubedl-android", Context.MODE_PRIVATE).edit().remove("dlpVersion").remove("dlpVersionName").apply()
        YoutubeDL.getInstance().init_ytdlp(app, dir)
        _state.update { it.copy(ytdlpVersion = currentVersion(app), updated = false, error = "") }
    }

    /** Instagram cookies saved by the sign-in screen, in Netscape format. */
    fun cookieFile(context: Context) = java.io.File(context.noBackupFilesDir, "ig_cookies.txt")

    internal fun addCookies(context: Context, req: YoutubeDLRequest, platform: Platform?) {
        val file = cookieFile(context)
        if (platform == Platform.INSTAGRAM && file.exists()) req.addOption("--cookies", file.absolutePath)
    }

    private val FORMATS_TEMPLATE = "%(formats.:.{height,width,format_note,tbr,vcodec,acodec,ext})j"

    /**
     * Klip-Klop's /api/info for YouTube (a direct MP4 stream for the preview), and its
     * probeWithPreview for the other sites (a small MP4 downloaded to the cache).
     */
    suspend fun probe(context: Context, url: String, platform: Platform?): ProbeResult = withContext(Dispatchers.IO) {
        prepare(context)
        if (_state.value.status != EngineStatus.READY) throw EngineException("E_ENGINE", _state.value.error)
        val previewDir = java.io.File(context.cacheDir, "preview").apply { mkdirs() }
        sweep(previewDir, 30 * 60 * 1000L)
        val token = java.util.UUID.randomUUID().toString().replace("-", "")
        val youtube = platform == Platform.YOUTUBE
        val req = base(url).apply {
            addCookies(context, this, platform)
            if (youtube) {
                addOption("--extractor-args", "youtube:player_client=default,android_vr;player_skip=js")
                addOption("-g")
                addOption("-f", "best[ext=mp4][vcodec!=none][acodec!=none][protocol=https]/best")
            } else {
                addOption("--no-simulate")
                addOption("-f", "best[ext=mp4][vcodec!=none][acodec!=none]/best[ext=mp4]/best")
                addOption("-S", "vcodec:h264")
                addOption("--max-filesize", "200M")
                addOption("--remux-video", "mp4")
                addOption("-o", java.io.File(previewDir, "$token.%(ext)s").absolutePath)
            }
            addOption("--print", "%(title)s")
            addOption("--print", "%(duration)s")
            addOption("--print", FORMATS_TEMPLATE)
            addOption("--print", "%(thumbnail)s")
        }
        val out = try {
            YoutubeDL.getInstance().execute(req, null, null).out
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            previewDir.listFiles()?.filter { it.name.startsWith(token) }?.forEach { it.delete() }
            val err = classify(e.message ?: "")
            if (url.contains("/photo/")) throw EngineException("E_PHOTO", err.message.orEmpty())
            throw err
        }
        val lines = out.split('\n', '\r').map { it.trim() }.filter { it.isNotEmpty() }
        val title = lines.getOrNull(0).orEmpty()
        val duration = lines.getOrNull(1)?.toDoubleOrNull()?.toInt() ?: 0
        val formats = parseFormats(lines.getOrNull(2))
        val thumbnail = lines.getOrNull(3)?.takeIf { it.startsWith("http") }.orEmpty()
        val preview = if (youtube) {
            lines.drop(4).firstOrNull { it.startsWith("http") && !it.contains("manifest.googlevideo") }.orEmpty()
        } else {
            previewDir.listFiles()?.firstOrNull { it.name.startsWith(token) && it.extension == "mp4" }?.absolutePath.orEmpty()
        }
        if (title.isBlank()) throw EngineException("E_NOT_FOUND", out.take(300))
        val heights = formats.filter { it.hasVideo }.mapNotNull { it.quality }.filter { it > 0 }.distinct().sortedDescending()
        ProbeResult(title, duration, heights, formats, thumbnail, preview)
    }

    fun parseFormats(text: String?): List<FormatInfo> = runCatching {
        json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(FormatInfo.serializer()), text ?: "[]")
    }.getOrDefault(emptyList())

    /** Delete files older than [maxAgeMs] in [dir]. */
    fun sweep(dir: java.io.File, maxAgeMs: Long) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.deleteRecursively() }
    }

    /** A quick end-to-end check used by Settings → Engine. Returns elapsed milliseconds. */
    suspend fun selfTest(context: Context): Long {
        val t0 = System.currentTimeMillis()
        probe(context, "https://www.youtube.com/watch?v=jNQXAC9IVRw", Platform.YOUTUBE)
        return System.currentTimeMillis() - t0
    }

    fun classify(message: String): EngineException {
        val m = message.lowercase()
        val code = when {
            "unable to download" in m && ("resolve" in m || "network" in m || "connection" in m) -> "E_OFFLINE"
            "login required" in m || "rate-limit reached or login required" in m || "use --cookies" in m -> "E_LOGIN_REQUIRED"
            "private video" in m -> "E_PRIVATE"
            "sign in to confirm your age" in m || "age-restricted" in m -> "E_AGE"
            "is live" in m || "live event" in m -> "E_LIVE"
            "http error 403" in m || "javascript runtime" in m || "challenge" in m -> "E_FORBIDDEN"
            "http error 429" in m || "too many requests" in m -> "E_RATE"
            "video unavailable" in m || "not available" in m || "does not exist" in m || "404" in m -> "E_NOT_FOUND"
            else -> "E_ENGINE"
        }
        return EngineException(code, message.lines().lastOrNull { it.isNotBlank() }?.take(400) ?: message)
    }
}
