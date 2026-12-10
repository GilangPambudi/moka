@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui

import android.view.LayoutInflater
import androidx.annotation.OptIn as AndroidOptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.pambudi.moka.R
import dev.pambudi.moka.player.MokaPlayer
import kotlinx.coroutines.delay

private val Scrim = Color(0x59000000)

/**
 * The video with phone-style controls: tap shows or hides them, back 5 / play / forward 5 in the
 * middle, double-tap a side to jump 5 s, and a seek bar with the range band (FR-10 to FR-14).
 * [rangeStartMs]/[rangeEndMs] draw the band; end 0 = to the end; both 0 = no band.
 */
@AndroidOptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    player: MokaPlayer,
    modifier: Modifier = Modifier,
    rangeStartMs: Long = 0,
    rangeEndMs: Long = 0,
    fullscreen: Boolean = false,
    onFullscreen: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val exo = remember(player) { player.ensure(context) }
    val ui by player.ui.collectAsStateWithLifecycle()
    var controls by remember { mutableStateOf(true) }
    var touch by remember { mutableIntStateOf(0) }
    var jump by remember { mutableStateOf<Int?>(null) }
    var jumpTick by remember { mutableIntStateOf(0) }

    // Hide the controls 3 s after the last touch while playing.
    LaunchedEffect(touch, ui.playing) {
        if (ui.playing) {
            delay(3000)
            controls = false
        } else {
            controls = true
        }
    }
    LaunchedEffect(jumpTick) {
        if (jump != null) {
            delay(600)
            jump = null
        }
    }

    Box(modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.player_surface, null) as PlayerView).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            update = { it.player = exo },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .pointerInput(player) {
                    detectTapGestures(
                        onTap = {
                            touch++
                            controls = !controls
                        },
                        onDoubleTap = { at ->
                            touch++
                            val forward = at.x > size.width / 2
                            player.seekBy(if (forward) 5000 else -5000)
                            jump = if (forward) 5 else -5
                            jumpTick++
                        },
                    )
                },
        ) {
            val w = maxWidth
            jump?.let { j ->
                Box(
                    Modifier
                        .align(if (j > 0) Alignment.CenterEnd else Alignment.CenterStart)
                        .fillMaxHeight()
                        .size(width = w / 3, height = maxHeight)
                        .background(
                            Brush.horizontalGradient(
                                if (j > 0) listOf(Color.Transparent, Color(0x55FFFFFF)) else listOf(Color(0x55FFFFFF), Color.Transparent),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (j > 0) "+ 5 s" else "− 5 s", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Scrim)) {
                Row(
                    Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundButton(Icons.Filled.Replay5, stringResource(R.string.back_5), 44.dp) { touch++; player.seekBy(-5000) }
                    if (ui.buffering) {
                        androidx.compose.material3.LoadingIndicator(Modifier.size(60.dp), color = Color.White)
                    } else {
                        RoundButton(
                            if (ui.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            stringResource(if (ui.playing) R.string.pause else R.string.play),
                            60.dp,
                        ) { touch++; player.toggle() }
                    }
                    RoundButton(Icons.Filled.Forward5, stringResource(R.string.forward_5), 44.dp) { touch++; player.seekBy(5000) }
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${formatClock((ui.positionMs / 1000).toInt())} / ${formatClock((ui.durationMs / 1000).toInt())}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        CtrlButton(if (ui.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, stringResource(if (ui.muted) R.string.unmute else R.string.mute)) { touch++; player.toggleMute() }
                        if (onFullscreen != null) {
                            CtrlButton(
                                if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                stringResource(if (fullscreen) R.string.exit_fullscreen else R.string.fullscreen),
                            ) { touch++; onFullscreen() }
                        }
                    }
                    SeekBar(ui.positionMs, ui.durationMs, rangeStartMs, rangeEndMs, onSeek = { touch++; player.seekTo(it) })
                }
            }
        }
        if (!controls && ui.buffering) {
            androidx.compose.material3.LoadingIndicator(Modifier.align(Alignment.Center).size(60.dp), color = Color.White)
        }
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = Color(0x66000000), contentColor = Color.White, modifier = Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(size * 0.55f)) }
    }
}

@Composable
private fun CtrlButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(40.dp)) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(22.dp)) }
}

/** Progress bar with the Start–End band (FR-11). Drag or tap to seek. */
@Composable
fun SeekBar(positionMs: Long, durationMs: Long, startMs: Long, endMs: Long, onSeek: (Long) -> Unit) {
    val band = MaterialTheme.colorScheme.primary
    val bandColor = if (band.luminance() < 0.15f) Color.White else band
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragFraction else if (durationMs > 0) positionMs.toFloat() / durationMs else 0f
    val fraction by animateFloatAsState(shown.coerceIn(0f, 1f), label = "seek", animationSpec = androidx.compose.animation.core.snap())
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(durationMs) {
                detectTapGestures { at ->
                    if (durationMs > 0) onSeek((at.x / size.width * durationMs).toLong())
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { at -> dragging = true; dragFraction = at.x / size.width },
                    onDragEnd = { dragging = false; if (durationMs > 0) onSeek((dragFraction * durationMs).toLong()) },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ -> change.consume(); dragFraction = (change.position.x / size.width).coerceIn(0f, 1f) },
                )
            },
    ) {
        val y = size.height / 2
        val h = 4.dp.toPx()
        val r = CornerRadius(h / 2)
        drawRoundRect(Color(0x66FFFFFF), Offset(0f, y - h / 2), Size(size.width, h), r)
        if (durationMs > 0 && (startMs > 0 || endMs > 0)) {
            val s = (startMs.toFloat() / durationMs).coerceIn(0f, 1f) * size.width
            val e = (if (endMs > 0) endMs.toFloat() / durationMs else 1f).coerceIn(0f, 1f) * size.width
            drawRect(bandColor.copy(alpha = 0.55f), Offset(s, y - h / 2), Size((e - s).coerceAtLeast(2f), h))
        }
        drawRoundRect(Color.White, Offset(0f, y - h / 2), Size(size.width * fraction, h), r)
        drawCircle(Color.White, 6.dp.toPx(), Offset(size.width * fraction, y))
    }
}

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** Landscape, black, edge to edge (FR-13). Back leaves full screen. */
@Composable
fun FullscreenPlayer(player: MokaPlayer, rangeStartMs: Long, rangeEndMs: Long, onExit: () -> Unit) {
    val context = LocalContext.current
    androidx.activity.compose.BackHandler(onBack = onExit)
    androidx.compose.runtime.DisposableEffect(Unit) {
        val activity = context.findActivity()
        val before = activity?.requestedOrientation
        activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val window = activity?.window
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            if (activity != null) {
                activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                val restore = before ?: android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                object : android.view.OrientationEventListener(activity) {
                    override fun onOrientationChanged(degrees: Int) {
                        if (degrees != ORIENTATION_UNKNOWN && (degrees < 20 || degrees > 340)) {
                            activity.requestedOrientation = restore
                            disable()
                        }
                    }
                }.enable()
            }
        }
    }
    VideoPlayer(player, Modifier.fillMaxSize(), rangeStartMs, rangeEndMs, fullscreen = true, onFullscreen = onExit)
}

tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
