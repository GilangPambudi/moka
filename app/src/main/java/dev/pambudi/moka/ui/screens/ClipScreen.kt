@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.engine.EngineStatus
import dev.pambudi.moka.player.PreviewPlayer
import dev.pambudi.moka.ui.LocalNavBarSpace
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.TabInsets
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.VideoPlayer
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.formatClock
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.util.LinkParser
import dev.pambudi.moka.util.Platform
import dev.pambudi.moka.util.readClipboard

fun Platform.icon(): ImageVector = when (this) {
    Platform.YOUTUBE -> Icons.Filled.PlayCircle
    Platform.TIKTOK -> Icons.Filled.MusicNote
    Platform.INSTAGRAM -> Icons.Filled.PhotoCamera
}

/** Shared by the Clip tab and History → Cut again: opens Settings → Engine or Instagram sign-in. */
data class ClipActions(
    val openEngine: () -> Unit = {},
    val openInstagram: () -> Unit = {},
    val openHistory: () -> Unit = {},
    val openClip: (Long) -> Unit = {},
)

@Composable
fun ClipScreen(actions: ClipActions = ClipActions()) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val snack = LocalSnack.current
    val text by ClipSession.text.collectAsStateWithLifecycle()
    val phase by ClipSession.phase.collectAsStateWithLifecycle()
    val forced by ClipSession.forced.collectAsStateWithLifecycle()
    val incoming by AppStore.incoming.collectAsStateWithLifecycle()
    val fullscreen by PreviewPlayer.fullscreen.collectAsStateWithLifecycle()

    // Links from Share, Select text → Moka, or the centre paste button (FR-02).
    LaunchedEffect(incoming) {
        val link = AppStore.consumeIncoming() ?: return@LaunchedEffect
        ClipSession.setText(context, LinkParser.firstUrl(link) ?: link)
        focus.clearFocus()
    }

    // FR-03: Android only lets a focused window read the clipboard, so look when focus returns.
    val focused = LocalWindowInfo.current.isWindowFocused
    var suggestion by remember { mutableStateOf<String?>(null) }
    var offered by remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(focused, text) {
        if (!focused) return@LaunchedEffect
        val clip = readClipboard(context)?.let { LinkParser.firstUrl(it) ?: it }
        val parsed = clip?.let { LinkParser.parse(it) }
        val current = LinkParser.parse(text.trim())?.key
        suggestion = clip.takeIf { parsed?.platform != null && parsed.key != null && parsed.key != current && clip !in offered }
    }

    val loaded = stringResource(R.string.loaded)
    LaunchedEffect(phase) {
        val p = phase
        if (p is ClipPhase.Ready && ClipSession.announce(p.link.key + p.info.title)) snack?.show(loaded)
    }

    Scaffold(contentWindowInsets = TabInsets) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScreenHeader(stringResource(R.string.app_name), subtitle = stringResource(R.string.clip_subtitle))

            val linkPlatform = when (val p = phase) {
                is ClipPhase.Reading -> p.link.platform
                is ClipPhase.Ready -> p.link.platform
                is ClipPhase.Failed -> p.link.platform
                else -> null
            }
            UrlField(
                value = text,
                platform = linkPlatform ?: forced,
                forced = forced,
                error = (phase as? ClipPhase.Invalid)?.let { stringResource(if (it.supportedSite) R.string.err_no_video else R.string.not_supported) },
                onChange = { ClipSession.setText(context, it) },
                onPlatform = { ClipSession.setPlatform(context, it) },
                onPaste = { readClipboard(context)?.let { ClipSession.setText(context, LinkParser.firstUrl(it) ?: it); focus.clearFocus() } },
                onClear = { ClipSession.clear() },
                onDone = { focus.clearFocus() },
            )

            AnimatedVisibility(suggestion != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val link = suggestion.orEmpty()
                ClipboardChip(
                    link = link,
                    onUse = {
                        offered = offered + link
                        ClipSession.setText(context, link)
                        suggestion = null
                        focus.clearFocus()
                    },
                    onDismiss = { offered = offered + link; suggestion = null },
                )
            }

            PlayerArea(phase, fullscreen, actions)

            when (val p = phase) {
                is ClipPhase.Ready -> {
                    InfoCard(p)
                    EditorSection(p)
                }
                ClipPhase.Empty, is ClipPhase.Invalid -> {
                    WorksWith()
                    Recent(actions)
                }
                else -> Unit
            }
            Spacer(Modifier.size(16.dp + LocalNavBarSpace.current))
        }
    }
}

@Composable
private fun UrlField(
    value: String,
    platform: Platform?,
    forced: Platform?,
    error: String?,
    onChange: (String) -> Unit,
    onPlatform: (Platform?) -> Unit,
    onPaste: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
) {
    val style = LocalStyle.current
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.url_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(platform?.icon() ?: Icons.Filled.Link, stringResource(R.string.choose_platform))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val items = listOf<Pair<Platform?, String>>(null to stringResource(R.string.platform_auto)) + Platform.entries.map { it to it.label }
                    items.forEach { (p, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { Icon(p?.icon() ?: Icons.Filled.AutoMode, null) },
                            trailingIcon = { if (forced == p) Icon(Icons.Filled.Check, null) },
                            onClick = { menu = false; onPlatform(p) },
                        )
                    }
                }
            }
        },
        trailingIcon = {
            if (value.isEmpty()) {
                TextButton(onClick = onPaste, modifier = Modifier.padding(end = 4.dp)) {
                    Icon(Icons.Filled.ContentPaste, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.paste))
                }
            } else {
                IconButton(onClick = onClear) { Icon(Icons.Filled.Close, stringResource(R.string.clear)) }
            }
        },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(style.medium),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = colors.surfaceContainer,
            focusedContainerColor = colors.surfaceContainer,
            unfocusedBorderColor = if (style.classic) colors.outline else colors.surfaceContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ClipboardChip(link: String, onUse: () -> Unit, onDismiss: () -> Unit) {
    val platform = LinkParser.parse(link)?.platform
    val short = link.removePrefix("https://").removePrefix("http://").removePrefix("www.").let { if (it.length > 28) it.take(27) + "…" else it }
    Row(
        Modifier
            .fillMaxWidth()
            .card(segmentShape(0, 1), MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onUse)
            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(platform?.icon() ?: Icons.Filled.ContentPaste, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(
            stringResource(R.string.clip_chip, short),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.dismiss), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
    }
}

/** The 16:9 area: empty card, loading, error (K4) or the player (K2). */
@Composable
private fun PlayerArea(phase: ClipPhase, fullscreen: Boolean, actions: ClipActions) {
    val context = LocalContext.current
    val style = LocalStyle.current
    val editor by ClipSession.editor.collectAsStateWithLifecycle()
    val engine by Engine.state.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(style.large)
    val box = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
    when (phase) {
        is ClipPhase.Ready -> {
            if (phase.info.preview.isBlank()) {
                Centered(box.card(shape), Icons.Filled.Movie, stringResource(R.string.no_preview_title), stringResource(R.string.no_preview_body))
            } else if (fullscreen) {
                Box(box.clip(shape).background(Color.Black))
            } else {
                VideoPlayer(
                    PreviewPlayer,
                    box.clip(shape),
                    rangeStartMs = editor.start * 1000L,
                    rangeEndMs = editor.end * 1000L,
                    onFullscreen = { PreviewPlayer.setFullscreen(true) },
                )
            }
        }
        is ClipPhase.Reading -> Column(
            box.card(shape),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            LoadingIndicator(Modifier.size(64.dp))
            Text(
                stringResource(if (engine.status == EngineStatus.READY) R.string.loading else R.string.preparing_engine),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        is ClipPhase.Failed -> ErrorArea(box.card(shape, MaterialTheme.colorScheme.errorContainer), phase, actions)
        else -> Centered(box.card(shape), Icons.Filled.Movie, stringResource(R.string.empty_clip_title), stringResource(R.string.empty_clip_body))
    }
}

@Composable
private fun Centered(modifier: Modifier, icon: ImageVector, title: String, body: String) {
    Column(
        modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ErrorArea(modifier: Modifier, p: ClipPhase.Failed, actions: ClipActions) {
    val context = LocalContext.current
    val snack = LocalSnack.current
    val fg = MaterialTheme.colorScheme.onErrorContainer
    val copied = stringResource(R.string.copied)
    val ytdlp = Engine.state.collectAsStateWithLifecycle().value.ytdlpVersion
    Column(
        modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Filled.ErrorOutline, null, tint = fg)
        Text(stringResource(errorTitle(p.code)), style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(stringResource(errorBody(p.code)), style = MaterialTheme.typography.bodySmall, color = fg, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (p.code) {
                "E_LOGIN_REQUIRED" -> Button(onClick = actions.openInstagram) { Text(stringResource(R.string.sign_in)) }
                "E_FORBIDDEN", "E_ENGINE" -> Button(onClick = actions.openEngine) { Text(stringResource(R.string.open_engine)) }
                else -> Button(onClick = { ClipSession.retry(context) }) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.retry))
                }
            }
            FilledTonalButton(onClick = {
                val text = "${p.code}\nyt-dlp $ytdlp\n${p.link.url}\n${p.detail}"
                context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Moka error", text))
                snack?.show(copied)
            }) {
                Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.copy_details))
            }
        }
    }
}

@Composable
private fun InfoCard(p: ClipPhase.Ready) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(p.info.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            p.link.platform?.let { StatusPill(it.label, Tone.NEUTRAL, it.icon()) }
            if (p.info.durationSec > 0) StatusPill(formatClock(p.info.durationSec), Tone.NEUTRAL, Icons.Filled.Schedule)
            p.info.heights.firstOrNull()?.let { StatusPill(stringResource(R.string.max_quality, it), Tone.NEUTRAL) }
        }
        if (p.info.durationSec > 3 * 3600) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Warning, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.long_video), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The last three clips (K1). */
@Composable
private fun Recent(actions: ClipActions) {
    val data by dev.pambudi.moka.data.Library.data.collectAsStateWithLifecycle()
    val recent = data.clips.filterNot { it.missing }.take(3)
    if (recent.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.recent), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f).padding(start = 4.dp))
            TextButton(onClick = actions.openHistory) { Text(stringResource(R.string.see_all)) }
        }
        recent.forEachIndexed { i, clip ->
            Row(
                Modifier.fillMaxWidth().card(segmentShape(i, recent.size)).clickable { actions.openClip(clip.id) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Thumb(clip, 64.dp, 36.dp)
                Column(Modifier.weight(1f)) {
                    Text(clip.fileName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(clipMeta(clip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** "Works with" chips under the empty card. */
@Composable
private fun WorksWith() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.works_with), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Platform.entries.forEach { p ->
                Column(
                    Modifier.weight(1f).card(segmentShape(0, 1)).padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(p.icon(), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(p.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}

/** Range and Output cards, then the actions (K2) and the running job (K3). */
@Composable
internal fun EditorSection(p: ClipPhase.Ready) {
    val context = LocalContext.current
    val editor by ClipSession.editor.collectAsStateWithLifecycle()
    val jobId by ClipSession.jobId.collectAsStateWithLifecycle()
    val library by dev.pambudi.moka.data.Library.data.collectAsStateWithLifecycle()
    val job = jobId?.let { id -> library.jobs.firstOrNull { it.id == id } }
    val running = job?.state?.waiting == true
    JobCard(job, actions = null)
    RangeCard(p, editor, running)
    OutputCard(p, editor, running)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        PreviewButton(p, editor)
        Button(
            onClick = { ClipSession.startDownload(context) },
            enabled = editor.valid && !running,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(if (running) R.string.downloading else R.string.download))
                if (!running) {
                    estimateText(p, editor)?.let {
                        Text(stringResource(R.string.size_estimate, dev.pambudi.moka.ui.formatBytes(it)), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

fun errorTitle(code: String): Int = when (code) {
    "E_OFFLINE" -> R.string.err_offline_title
    "E_LOGIN_REQUIRED" -> R.string.err_login_title
    "E_PRIVATE" -> R.string.err_private_title
    "E_AGE" -> R.string.err_age_title
    "E_LIVE" -> R.string.err_live_title
    "E_FORBIDDEN" -> R.string.err_forbidden_title
    "E_RATE" -> R.string.err_rate_title
    "E_NOT_FOUND" -> R.string.err_not_found_title
    "E_PHOTO" -> R.string.err_photo_title
    "E_STORAGE" -> R.string.err_storage_title
    "E_TIMEOUT" -> R.string.err_timeout_title
    "E_INTERRUPTED" -> R.string.err_interrupted_title
    else -> R.string.err_engine_title
}

fun errorBody(code: String): Int = when (code) {
    "E_OFFLINE" -> R.string.err_offline
    "E_LOGIN_REQUIRED" -> R.string.err_login
    "E_PRIVATE" -> R.string.err_private
    "E_AGE" -> R.string.err_age
    "E_LIVE" -> R.string.err_live
    "E_FORBIDDEN" -> R.string.err_forbidden
    "E_RATE" -> R.string.err_rate
    "E_NOT_FOUND" -> R.string.err_not_found
    "E_PHOTO" -> R.string.err_photo
    "E_STORAGE" -> R.string.err_storage
    "E_TIMEOUT" -> R.string.err_timeout
    "E_INTERRUPTED" -> R.string.err_interrupted
    else -> R.string.err_engine
}
