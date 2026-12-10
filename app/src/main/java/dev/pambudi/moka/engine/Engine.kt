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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

enum class EngineStatus { IDLE, PREPARING, READY, FAILED }

data class EngineState(
    val status: EngineStatus = EngineStatus.IDLE,
    /** 0..1 while unpacking and updating, -1 when unknown. */
    val progress: Float = -1f,
    val ytdlpVersion: String = "",
    val updating: Boolean = false,
    val error: String = "",
)

data class ProbeResult(
    val title: String,
    val durationSec: Int,
    /** Highest first, no duplicates. */
    val heights: List<Int>,
    /** A direct progressive stream for the preview player, when the site offers one. */
    val previewUrl: String,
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
                    it.copy(status = EngineStatus.READY, progress = 1f, ytdlpVersion = YoutubeDL.getInstance().version(app).orEmpty())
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
            _state.update { it.copy(ytdlpVersion = YoutubeDL.getInstance().version(context.applicationContext).orEmpty()) }
            status == YoutubeDL.UpdateStatus.DONE
        } catch (e: Throwable) {
            _state.update { it.copy(error = e.message ?: "update failed") }
            throw e
        } finally {
            _state.update { it.copy(updating = false) }
        }
    }

    /**
     * Same call as Klip-Klop's /api/info: title, duration, the list of heights, and for YouTube a
     * direct MP4 stream with audio for the preview.
     */
    suspend fun probe(context: Context, url: String, platform: Platform?): ProbeResult = withContext(Dispatchers.IO) {
        prepare(context)
        if (_state.value.status != EngineStatus.READY) throw EngineException("E_ENGINE", _state.value.error)
        val req = base(url).apply {
            if (platform == Platform.YOUTUBE) {
                addOption("--extractor-args", "youtube:player_client=default,web_embedded")
                addOption("-g")
                addOption("-f", "best[ext=mp4][vcodec!=none][acodec!=none][protocol=https]/best")
            } else {
                addOption("--simulate")
            }
            addOption("--print", "%(title)s")
            addOption("--print", "%(duration)s")
            addOption("--print", "%(formats.:.height)j")
        }
        val out = try {
            YoutubeDL.getInstance().execute(req, null, null).out
        } catch (e: Throwable) {
            throw classify(e.message ?: "")
        }
        val lines = out.split('\n', '\r').map { it.trim() }.filter { it.isNotEmpty() }
        val title = lines.getOrNull(0).orEmpty()
        val duration = lines.getOrNull(1)?.toDoubleOrNull()?.toInt() ?: 0
        val heights = runCatching {
            (json.parseToJsonElement(lines.getOrNull(2) ?: "[]") as JsonArray)
                .mapNotNull { it.jsonPrimitive.intOrNull }
                .filter { it > 0 }
                .distinct()
                .sortedDescending()
        }.getOrDefault(emptyList())
        val preview = lines.drop(3).firstOrNull {
            it.startsWith("http") && !it.contains("manifest.googlevideo")
        }.orEmpty()
        if (title.isBlank()) throw EngineException("E_NOT_FOUND", out.take(300))
        ProbeResult(title, duration, heights, preview)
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
