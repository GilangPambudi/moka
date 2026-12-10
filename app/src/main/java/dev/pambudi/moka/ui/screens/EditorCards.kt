@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import dev.pambudi.moka.ui.formatClock
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.util.Filenames
import dev.pambudi.moka.util.TimeText
import dev.pambudi.moka.util.zoomWindow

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
        Text(stringResource(R.string.range), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
            Row(Modifier.padding(horizontal = HandleWidth)) {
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
            onChange = { v -> ClipSession.edit { it.copy(start = v) }; PreviewPlayer.seekTo(v * 1000L) },
        )
        TimeRow(
            label = stringResource(R.string.end),
            seconds = editor.end,
            max = duration,
            error = !editor.valid,
            enabled = !locked,
            onChange = { v ->
                val end = if (duration > 0 && v >= duration) 0 else v
                ClipSession.edit { it.copy(end = end) }
                if (v > 0) PreviewPlayer.seekTo(v * 1000L)
            },
        )
        AnimatedVisibility(!editor.valid) {
            Text(stringResource(R.string.end_after_start), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(Modifier.heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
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
            if (zoomUseful) {
                val style = LocalStyle.current
                androidx.compose.material3.OutlinedButton(
                    onClick = { zoom = !zoom },
                    shape = style.button,
                    border = androidx.compose.foundation.BorderStroke(if (style.classic) style.border else 1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                ) {
                    Icon(if (zoom) Icons.Filled.ZoomOutMap else Icons.Filled.ZoomIn, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (zoom) R.string.whole_video else R.string.zoom), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private val HandleWidth = 14.dp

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
    val grip = colors.onPrimary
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
                    val pad = HandleWidth.toPx()
                    val inner = (size.width - 2 * pad).coerceAtLeast(1f)
                    fun toSec(x: Float) = ws + (((x - pad) / inner).coerceIn(0f, 1f) * sp).toInt()
                    val sx = pad + (s0 - ws).toFloat() / sp * inner
                    val ex = pad + (e0 - ws).toFloat() / sp * inner
                    val ds = kotlin.math.abs(down.position.x - (sx - pad / 2))
                    val de = kotlin.math.abs(down.position.x - (ex + pad / 2))
                    val moveStart = if (ds == de) down.position.x < sx else ds < de
                    active = if (moveStart) 0 else 1
                    dragging(true)
                    var s = s0
                    var e = e0
                    fun apply(x: Float) {
                        val v = toSec(if (moveStart) x + pad / 2 else x - pad / 2)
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
            val pad = HandleWidth.toPx()
            val inner = size.width - 2 * pad
            val h = 4.dp.toPx()
            val frameH = 40.dp.toPx()
            val top = y - frameH / 2
            val edge = 3.dp.toPx()
            val sx = pad + ((start - windowStart).toFloat() / span).coerceIn(0f, 1f) * inner
            val ex = pad + ((end - windowStart).toFloat() / span).coerceIn(0f, 1f) * inner
            val width = (ex - sx).coerceAtLeast(1f)
            drawRoundRect(track, Offset(pad, y - h / 2), Size(inner, h), CornerRadius(h / 2))
            drawRect(band.copy(alpha = 0.12f), Offset(sx, top), Size(width, frameH))
            drawRect(band, Offset(sx, top), Size(width, edge))
            drawRect(band, Offset(sx, top + frameH - edge), Size(width, edge))
            val corner = CornerRadius(if (classic) 4.dp.toPx() else 8.dp.toPx())
            listOf(sx - pad to (active == 0), ex to (active == 1)).forEach { (x, on) ->
                drawRoundRect(handle, Offset(x, top), Size(pad, frameH), corner)
                val gh = if (on) 18.dp.toPx() else 12.dp.toPx()
                drawRoundRect(grip, Offset(x + pad / 2 - 1.dp.toPx(), y - gh / 2), Size(2.dp.toPx(), gh), CornerRadius(1.dp.toPx()))
            }
        }
    }
}

/** "Start" + HH : MM : SS boxes + use the player position (FR-16, 17). */
@Composable
private fun TimeRow(label: String, seconds: Int, max: Int, error: Boolean, enabled: Boolean, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(56.dp))
        TimeBoxes(seconds, max, error, enabled, Modifier.weight(1f), onChange)
        IconButton(onClick = { onChange(((PreviewPlayer.positionMs() / 1000).toInt()).coerceIn(0, max)) }, enabled = enabled) {
            Icon(Icons.Filled.MyLocation, stringResource(R.string.use_current))
        }
    }
}

@Composable
private fun TimeBoxes(seconds: Int, max: Int, error: Boolean, enabled: Boolean, modifier: Modifier, onChange: (Int) -> Unit) {
    val parts = TimeText.split(seconds)
    val focus = remember { List(3) { FocusRequester() } }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..2) {
            if (i > 0) Text(":", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 2.dp))
            TwoDigits(
                value = parts[i],
                limit = if (i == 0) 99 else 59,
                error = error,
                enabled = enabled,
                focus = focus[i],
                modifier = Modifier.weight(1f),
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
private fun TwoDigits(value: Int, limit: Int, error: Boolean, enabled: Boolean, focus: FocusRequester, modifier: Modifier, onDone: () -> Unit, onCommit: (Int) -> Unit) {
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
        modifier = modifier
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
            supportingText = Filenames.sanitize(editor.fileName).takeIf { it != editor.fileName && editor.fileName.isNotEmpty() }?.let { clean ->
                { Text(stringResource(R.string.saved_as, "$clean.${editor.format.ext}")) }
            },
            singleLine = true,
            enabled = !locked,
            shape = RoundedCornerShape(LocalStyle.current.medium),
            modifier = Modifier.fillMaxWidth(),
        )
        val best = stringResource(R.string.best)
        val quality = if (editor.format.isAudio) 0 else editor.height
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MenuField(
                label = stringResource(R.string.format),
                value = editor.format.ext.uppercase(),
                enabled = !locked,
                options = OutputFormat.entries.map { f -> f.ext.uppercase() to (editor.format == f) },
                dividerBefore = OutputFormat.entries.indexOf(OutputFormat.MP3),
                onPick = { i -> ClipSession.edit { it.copy(format = OutputFormat.entries[i]) } },
                modifier = Modifier.weight(1f),
            )
            val choices = listOf(0) + heights
            MenuField(
                label = stringResource(R.string.quality),
                value = if (quality <= 0) best else "${quality}p",
                enabled = !locked && !editor.format.isAudio && heights.isNotEmpty(),
                options = choices.map { h -> (if (h <= 0) best else "${h}p") to (h == quality) },
                onPick = { i -> ClipSession.edit { it.copy(height = choices[i]) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MenuField(
    label: String,
    value: String,
    enabled: Boolean,
    options: List<Pair<String, Boolean>>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dividerBefore: Int = -1,
) {
    var open by remember { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val close = { open = false; focus.clearFocus() }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { if (enabled) open = it; if (!open) focus.clearFocus() }, modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            shape = RoundedCornerShape(LocalStyle.current.medium),
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = close) {
            options.forEachIndexed { i, (text, selected) ->
                if (i == dividerBefore) HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(text) },
                    trailingIcon = { if (selected) Icon(Icons.Filled.Check, null) },
                    onClick = { close(); onPick(i) },
                )
            }
        }
    }
}

@Composable
fun PreviewButton(p: ClipPhase.Ready, editor: Editor, modifier: Modifier = Modifier) {
    val style = LocalStyle.current
    val onClick = { PreviewPlayer.playRange(editor.start * 1000L, editor.end * 1000L) }
    val enabled = editor.valid && p.info.preview.isNotBlank()
    val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.preview))
    }
    if (style.classic) {
        androidx.compose.material3.OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = style.button,
            border = androidx.compose.foundation.BorderStroke(style.border, MaterialTheme.colorScheme.outline),
            modifier = modifier.heightIn(min = 56.dp),
            content = content,
        )
    } else {
        FilledTonalButton(onClick = onClick, enabled = enabled, shape = style.button, modifier = modifier.heightIn(min = 56.dp), content = content)
    }
}
