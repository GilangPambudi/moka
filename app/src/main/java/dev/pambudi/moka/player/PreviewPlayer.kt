package dev.pambudi.moka.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUi(
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val muted: Boolean = false,
    val ended: Boolean = false,
    val error: String? = null,
)

/**
 * A single ExoPlayer for the whole app. [PreviewPlayer] plays the video being edited; the History
 * details screen makes its own [LocalPlayer]. Both share this class.
 */
open class MokaPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var exo: ExoPlayer? = null
    private var ticker: Job? = null
    private val _ui = MutableStateFlow(PlayerUi())
    val ui: StateFlow<PlayerUi> = _ui.asStateFlow()

    /** Pause when playback reaches this point (ms); 0 = no limit. Klip-Klop's auto-pause at End. */
    @Volatile var stopAtMs: Long = 0

    val player: Player? get() = exo

    fun ensure(context: Context): ExoPlayer {
        exo?.let { return it }
        val app = context.applicationContext
        val p = ExoPlayer.Builder(app)
            .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(ChunkedDataSource.Factory(app)))
            .build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _ui.update { it.copy(playing = isPlaying) }
                if (isPlaying) startTicker() else tick()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _ui.update {
                    it.copy(
                        buffering = playbackState == Player.STATE_BUFFERING,
                        ended = playbackState == Player.STATE_ENDED,
                    )
                }
                tick()
            }

            override fun onPlayerError(error: PlaybackException) {
                _ui.update { it.copy(error = error.errorCodeName, playing = false) }
            }

            override fun onVolumeChanged(volume: Float) {
                _ui.update { it.copy(muted = volume == 0f) }
            }
        })
        exo = p
        return p
    }

    fun load(context: Context, source: String) {
        val p = ensure(context)
        val uri = if (source.startsWith("http") || source.startsWith("content:")) Uri.parse(source) else Uri.fromFile(File(source))
        stopAtMs = 0
        _ui.value = PlayerUi(muted = p.volume == 0f)
        p.setMediaItem(MediaItem.fromUri(uri))
        p.playWhenReady = false
        p.prepare()
    }

    fun toggle() {
        val p = exo ?: return
        if (p.isPlaying) {
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_ENDED) p.seekTo(0)
            // Playing past the stop point clears it, so the user can watch on.
            if (stopAtMs > 0 && p.currentPosition >= stopAtMs - 100) stopAtMs = 0
            p.play()
        }
    }

    fun play() { exo?.play() }
    fun pause() { exo?.pause() }

    fun stop() {
        val p = exo ?: return
        p.pause()
        p.seekTo(0)
        tick()
    }

    fun seekTo(ms: Long) {
        val p = exo ?: return
        p.seekTo(ms.coerceIn(0, durationMs().takeIf { it > 0 } ?: Long.MAX_VALUE))
        tick()
    }

    fun seekBy(deltaMs: Long) = seekTo((exo?.currentPosition ?: 0) + deltaMs)

    fun toggleMute() {
        val p = exo ?: return
        p.volume = if (p.volume == 0f) 1f else 0f
    }

    /** Play from [fromMs] and stop at [toMs] (0 = to the end). */
    fun playRange(fromMs: Long, toMs: Long) {
        val p = exo ?: return
        stopAtMs = toMs
        p.seekTo(fromMs)
        p.play()
    }

    fun positionMs(): Long = exo?.currentPosition ?: 0
    fun durationMs(): Long = exo?.duration?.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0

    fun clear() {
        exo?.stop()
        exo?.clearMediaItems()
        stopAtMs = 0
        _ui.value = PlayerUi()
    }

    fun release() {
        ticker?.cancel()
        exo?.release()
        exo = null
        _ui.value = PlayerUi()
    }

    private fun tick() {
        val p = exo ?: return
        _ui.update { it.copy(positionMs = p.currentPosition.coerceAtLeast(0), durationMs = durationMs()) }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                val p = exo ?: break
                val stop = stopAtMs
                if (stop > 0 && p.isPlaying && p.currentPosition >= stop) {
                    p.pause()
                    p.seekTo(stop)
                }
                tick()
                if (!p.isPlaying) break
                delay(100)
            }
        }
    }
}

/** The player of the Clip tab. */
object PreviewPlayer : MokaPlayer() {
    private val _fullscreen = MutableStateFlow(false)
    val fullscreen: StateFlow<Boolean> = _fullscreen.asStateFlow()
    fun setFullscreen(on: Boolean) { _fullscreen.value = on }
}
