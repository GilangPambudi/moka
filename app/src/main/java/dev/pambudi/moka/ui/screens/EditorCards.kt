@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.data.OutputFormat
import dev.pambudi.moka.player.PreviewPlayer
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.formatBytes
import dev.pambudi.moka.ui.formatClock
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.util.Filenames
import dev.pambudi.moka.util.Quality
import dev.pambudi.moka.util.TimeText
import dev.pambudi.moka.util.zoomWindow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Range card (FR-15 to FR-22). Seconds everywhere; end 0 = to the end. */
@Composable
fun RangeCard(p: ClipPhase.Ready, editor: Editor, locked: Boolean) {
    val duration = p.info.durationSec
    val snack = LocalSnack.current
    val useAsStart = stringResource(R.string.use_as_start)
    val undo = stringResource(R.string.undo)
    val offerText = stringResource(R.string.link_start, formatClock(editor.offeredStart))
    val startSetText = stringResource(R.string.start_set, formatClock(editor.offeredStart))

    // FR-19: a ?t= link offers its start once.
    LaunchedEffect(p.link.key, editor.offeredStart) {
        val offered = editor.offeredStart
        if (offered <= 0) return@LaunchedEffect
        snack?.action(offerText, useAsStart, 12_000, onDismiss = { ClipSession.edit { it.copy(offeredStart = 0) } }) {
            val before = ClipSession.editor.value
            ClipSession.edit { e -> e.copy(start = offered, end = if (e.end in 1..offered) 0 else e.end, offeredStart = 0) }
            PreviewPlayer.seekTo(offered * 1000L)
            snack.action(startSetText, undo, 8_000) {
                ClipSession.edit { it.copy(start = before.start, end = before.end) }
            }
        }
    }

    val clipLen = editor.length(duration)
    // Zoom on a short clip in a long video (window 3× the clip, at least 60 s).
    val zoomUseful = duration > 90 && (editor.start > 0 || editor.end > 0) && clipLen * 3 < duration
    var zoom by remember(p.link.key) { mutableStateOf(true) }
    val showZoom = zoomUseful && zoom
    // The window stays put while a handle is dragged, so the handle does not run away from the finger.
    var frozen by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val live = if (showZoom) zoomWindow(editor.start, if (editor.end > 0) editor.end else duration, duration) else 0 to duration
    val (winStart, winEnd) = frozen ?: live

    Column(
        Modifier.fillMaxWidth().card(segmentShape(0, 1)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.range), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (zoomUseful) {
                TextButton(onClick = { zoom = !zoom }) {
                    Icon(if (zoom) Icons.Filled.ZoomOutMap else Icons.Filled.ZoomIn, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (zoom) R.string.whole_video else R.string.zoom))
                }
            }
        }
        if (duration > 0) {
            RangeSlider(
                start = editor.start,
                end = if (editor.end > 0) editor.end else duration,
                windowStart = winStart,
                windowEnd = winEnd,
                enabled = !locked,
                onDragging = { dragging -> frozen = if (dragging) (winStart to winEnd) else null },
                onChange = { s, e, movedStart ->
                    ClipSession.edit { it.copy(start = s, end = if (e >= duration) 0 else e) }
                    PreviewPlayer.seekTo((if (movedStart) s else e) * 1000L)
                },
            )
            Row {
                Text(formatClock(winStart), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(formatClock(winEnd), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        TimeRow(
            label = stringResource(R.string.start),
            seconds = editor.start,
            max = duration,
            error = false,
            enabled = !locked,
            live = { ClipSession.editor.value.start },
            onChange = { v -> ClipSession.edit { it.copy(start = v) }; PreviewPlayer.seekTo(v * 1000L) },
        )
        TimeRow(
            label = stringResource(R.string.end),
            seconds = editor.end,
            max = duration,
            error = !editor.valid,
            enabled = !locked,
            live = { ClipSession.editor.value.end.takeIf { it > 0 } ?: duration },
            onChange = { v ->
                val end = if (duration > 0 && v >= duration) 0 else v
                ClipSession.edit { it.copy(end = end) }
                if (v > 0) PreviewPlayer.seekTo(v * 1000L)
            },
        )
        AnimatedVisibility(!editor.valid) {
            Text(stringResource(R.string.end_after_start), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    editor.start == 0 && editor.end == 0 -> stringResource(R.string.full_video)
                    editor.end == 0 -> stringResource(R.string.clip_length, formatClock(clipLen)) + " · " + stringResource(R.string.to_end)
                    else -> stringResource(R.string.clip_length, formatClock(clipLen))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { PreviewPlayer.playRange(editor.start * 1000L, editor.end * 1000L) },
                enabled = editor.valid && p.info.preview.isNotBlank(),
            ) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.preview))
            }
        }
    }
}

/**
 * Two handles that never cross (1 s apart at least). The view covers [windowStart]–[windowEnd];
 * values outside it pin to the edge. [onChange] gets the new start, end and which handle moved.
 */
@Composable
fun RangeSlider(
    start: Int,
    end: Int,
    windowStart: Int,
    windowEnd: Int,
    enabled: Boolean,
    onDragging: (Boolean) -> Unit,
    onChange: (Int, Int, Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val classic = LocalStyle.current.classic
    val band = colors.primary
    val track = colors.surfaceContainerHighest
    val handle = colors.primary
    var active by remember { mutableIntStateOf(-1) }
    val span = (windowEnd - windowStart).coerceAtLeast(1)
    // The gesture outlives recompositions, so it reads the latest values through these.
    val cur by androidx.compose.runtime.rememberUpdatedState(Triple(start, end, windowStart to windowEnd))
    val change by androidx.compose.runtime.rememberUpdatedState(onChange)
    val dragging by androidx.compose.runtime.rememberUpdatedState(onDragging)
    val startDesc = stringResource(R.string.start)
    val endDesc = stringResource(R.string.end)
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics { contentDescription = "$startDesc ${formatClock(start)}, $endDesc ${formatClock(end)}" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val (s0, e0, win) = cur
                    val (ws, we) = win
                    val sp = (we - ws).coerceAtLeast(1)
                    val w = size.width.toFloat()
                    fun toSec(x: Float) = ws + ((x / w).coerceIn(0f, 1f) * sp).toInt()
                    val sx = (s0 - ws).toFloat() / sp * w
                    val ex = (e0 - ws).toFloat() / sp * w
                    val ds = kotlin.math.abs(down.position.x - sx)
                    val de = kotlin.math.abs(down.position.x - ex)
                    val moveStart = if (ds == de) down.position.x < sx else ds < de
                    active = if (moveStart) 0 else 1
                    dragging(true)
                    var s = s0
                    var e = e0
                    fun apply(x: Float) {
                        val v = toSec(x)
                        if (moveStart) s = v.coerceIn(0, (e - 1).coerceAtLeast(0)) else e = v.coerceAtLeast(s + 1)
                        change(s, e, moveStart)
                    }
                    apply(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val c = event.changes.firstOrNull() ?: break
                        if (!c.pressed) break
                        c.consume()
                        apply(c.position.x)
                    }
                    active = -1
                    dragging(false)
                }
            },
    ) {
        Canvas(Modifier.fillMaxWidth().height(48.dp)) {
            val y = size.height / 2
            val h = 6.dp.toPx()
            val r = CornerRadius(h / 2)
            val sx = ((start - windowStart).toFloat() / span).coerceIn(0f, 1f) * size.width
            val ex = ((end - windowStart).toFloat() / span).coerceIn(0f, 1f) * size.width
            drawRoundRect(track, Offset(0f, y - h / 2), Size(size.width, h), r)
            drawRoundRect(band, Offset(sx, y - h / 2), Size((ex - sx).coerceAtLeast(2f), h), r)
            listOf(sx to (active == 0), ex to (active == 1)).forEach { (x, on) ->
                val hw = if (on) 6.dp.toPx() else 4.dp.toPx()
                val hh = 28.dp.toPx()
                drawRoundRect(handle, Offset(x - hw / 2, y - hh / 2), Size(hw, hh), CornerRadius(if (classic) 1.dp.toPx() else hw / 2))
            }
        }
    }
}

/** "Start" + HH : MM : SS boxes + −1 / +1 + use the player position (FR-16, 17, 21). */
@Composable
private fun TimeRow(label: String, seconds: Int, max: Int, error: Boolean, enabled: Boolean, live: () -> Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TimeBoxes(seconds, max, error, enabled, onChange)
            Spacer(Modifier.weight(1f))
            RepeatButton("−1", stringResource(R.string.minus_one), enabled) { onChange((live() - 1).coerceIn(0, max)) }
            RepeatButton("+1", stringResource(R.string.plus_one), enabled) { onChange((live() + 1).coerceIn(0, max)) }
            IconButton(onClick = { onChange(((PreviewPlayer.positionMs() / 1000).toInt()).coerceIn(0, max)) }, enabled = enabled) {
                Icon(Icons.Filled.MyLocation, stringResource(R.string.use_current))
            }
        }
    }
}

@Composable
private fun TimeBoxes(seconds: Int, max: Int, error: Boolean, enabled: Boolean, onChange: (Int) -> Unit) {
    val parts = TimeText.split(seconds)
    val focus = remember { List(3) { FocusRequester() } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..2) {
            if (i > 0) Text(":", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 2.dp))
            TwoDigits(
                value = parts[i],
                limit = if (i == 0) 99 else 59,
                error = error,
                enabled = enabled,
                focus = focus[i],
                onDone = { if (i < 2) focus[i + 1].requestFocus() },
                onCommit = { v ->
                    val next = parts.toMutableList().also { it[i] = v }
                    onChange(TimeText.join(next[0], next[1], next[2]).coerceIn(0, max.coerceAtLeast(0)))
                },
            )
        }
    }
}

@Composable
private fun TwoDigits(value: Int, limit: Int, error: Boolean, enabled: Boolean, focus: FocusRequester, onDone: () -> Unit, onCommit: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val style = LocalStyle.current
    var focused by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf(TextFieldValue(TimeText.two(value))) }
    LaunchedEffect(value, focused) {
        if (!focused) field = TextFieldValue(TimeText.two(value))
    }
    val border = when {
        error -> colors.error
        focused -> colors.primary
        else -> colors.outline
    }
    BasicTextField(
        value = field,
        onValueChange = { v ->
            val digits = v.text.filter { it.isDigit() }.takeLast(2)
            field = TextFieldValue(digits, TextRange(digits.length))
            if (digits.length == 2) {
                onCommit(digits.toInt().coerceAtMost(limit))
                onDone()
            }
        },
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = colors.onSurface, textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier
            .width(44.dp)
            .focusRequester(focus)
            .onFocusChanged { state ->
                if (state.isFocused && !focused) {
                    // FR-16: focus selects everything.
                    field = field.copy(selection = TextRange(0, field.text.length))
                } else if (!state.isFocused && focused) {
                    onCommit((field.text.toIntOrNull() ?: 0).coerceAtMost(limit))
                }
                focused = state.isFocused
            },
        decorationBox = { inner ->
            Surface(
                shape = RoundedCornerShape(style.small),
                color = colors.surfaceContainerLowest,
                border = androidx.compose.foundation.BorderStroke(if (focused || error) 2.dp else 1.dp, border),
            ) {
                Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) { inner() }
            }
        },
    )
}

/** Press = once; hold = again every 100 ms after 400 ms (FR-21). */
@Composable
private fun RepeatButton(text: String, description: String, enabled: Boolean, action: () -> Unit) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val act by androidx.compose.runtime.rememberUpdatedState(action)
    Surface(
        shape = RoundedCornerShape(LocalStyle.current.small),
        color = colors.surfaceContainerHigh,
        contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
        modifier = Modifier
            .size(width = 44.dp, height = 40.dp)
            .semantics { contentDescription = description }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onPress = {
                    act()
                    val job = scope.launch {
                        delay(400)
                        while (true) {
                            act()
                            delay(100)
                        }
                    }
                    tryAwaitRelease()
                    job.cancel()
                })
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Monospace)
        }
    }
}

/** Output card: file name, format, quality and size (FR-23 to FR-27). */
@Composable
fun OutputCard(p: ClipPhase.Ready, editor: Editor, locked: Boolean) {
    val heights = p.info.heights
    Column(
        Modifier.fillMaxWidth().card(segmentShape(0, 1)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.output), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = editor.fileName,
            onValueChange = { v -> ClipSession.edit { it.copy(fileName = v, nameEdited = true) } },
            label = { Text(stringResource(R.string.filename)) },
            suffix = { Text(".${editor.format.ext}") },
            trailingIcon = if (editor.nameEdited) {
                { IconButton(onClick = { ClipSession.edit { it.copy(nameEdited = false) } }) { Icon(Icons.Filled.Restore, stringResource(R.string.reset_name)) } }
            } else {
                null
            },
            supportingText = {
                val clean = Filenames.sanitize(editor.fileName)
                if (clean != editor.fileName && editor.fileName.isNotEmpty()) Text(stringResource(R.string.saved_as, "$clean.${editor.format.ext}"))
            },
            singleLine = true,
            enabled = !locked,
            shape = RoundedCornerShape(LocalStyle.current.medium),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.format), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutputFormat.entries.forEach { f ->
                if (f == OutputFormat.MP3) {
                    Box(Modifier.height(32.dp).padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
                        Text("|", color = MaterialTheme.colorScheme.outline)
                    }
                }
                FilterChip(
                    selected = editor.format == f,
                    onClick = { ClipSession.edit { it.copy(format = f) } },
                    label = { Text(f.ext.uppercase()) },
                    leadingIcon = if (editor.format == f) {
                        { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    enabled = !locked,
                )
            }
        }
        Text(stringResource(R.string.quality), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        QualityMenu(heights, if (editor.format.isAudio) 0 else editor.height, enabled = !locked && !editor.format.isAudio && heights.isNotEmpty())
        val bytes = Quality.estimateBytes(p.info.formats, editor.height, editor.format.isAudio, editor.length(p.info.durationSec))
        Text(
            if (bytes != null) stringResource(R.string.size_estimate, formatBytes(bytes)) else stringResource(R.string.size_unknown),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QualityMenu(heights: List<Int>, selected: Int, enabled: Boolean) {
    var open by remember { mutableStateOf(false) }
    val best = stringResource(R.string.best)
    Box {
        OutlinedButton(onClick = { open = true }, enabled = enabled, shape = RoundedCornerShape(LocalStyle.current.small)) {
            Text(if (selected <= 0) best else "${selected}p")
            Icon(Icons.Filled.ArrowDropDown, null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf(0) + heights).forEach { h ->
                DropdownMenuItem(
                    text = { Text(if (h <= 0) best else "${h}p") },
                    trailingIcon = { if (h == selected) Icon(Icons.Filled.Check, null) },
                    onClick = { open = false; ClipSession.edit { it.copy(height = h) } },
                )
            }
        }
    }
}

/** Size estimate for the action bar. */
fun estimateText(p: ClipPhase.Ready, editor: Editor): Long? =
    Quality.estimateBytes(p.info.formats, editor.height, editor.format.isAudio, editor.length(p.info.durationSec))

@Composable
fun PreviewButton(p: ClipPhase.Ready, editor: Editor) {
    FilledTonalButton(
        onClick = { PreviewPlayer.playRange(editor.start * 1000L, editor.end * 1000L) },
        enabled = editor.valid && p.info.preview.isNotBlank(),
    ) {
        Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.preview))
    }
}
