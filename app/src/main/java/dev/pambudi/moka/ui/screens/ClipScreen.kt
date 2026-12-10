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
import dev.pambudi.moka.ui.LocalNavBarVisible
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

private fun logo(name: String, path: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString(path).toNodes(), fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black))
        .build()

private val YouTubeLogo = logo("YouTube", "M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 .502 6.186C0 8.070 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.930 24 12 24 12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z")

private val TikTokLogo = logo("TikTok", "M12.525.02c1.31-.02 2.61-.01 3.91-.02.08 1.53.63 3.09 1.75 4.17 1.12 1.11 2.7 1.62 4.24 1.79v4.03c-1.44-.05-2.89-.35-4.2-.97-.57-.26-1.1-.59-1.62-.93-.01 2.92.01 5.84-.02 8.75-.08 1.4-.54 2.79-1.350 3.94-1.31 1.92-3.58 3.17-5.91 3.21-1.43.08-2.86-.31-4.080-1.03-2.02-1.19-3.44-3.37-3.65-5.71-.02-.5-.03-1-.01-1.49.18-1.9 1.12-3.72 2.58-4.96 1.66-1.44 3.98-2.13 6.15-1.72.02 1.48-.04 2.96-.04 4.44-.99-.32-2.15-.23-3.02.37-.63.41-1.11 1.04-1.36 1.75-.21.51-.15 1.07-.14 1.61.24 1.64 1.82 3.02 3.5 2.87 1.12-.01 2.19-.66 2.77-1.61.19-.33.4-.67.41-1.06.1-1.79.06-3.57.07-5.36.01-4.03-.01-8.05.02-12.07z")

private val InstagramLogo = logo("Instagram", "M7.0301.084c-1.2768.0602-2.1487.264-2.911.5634-.7888.3075-1.4575.72-2.1228 1.3877-.6652.6677-1.075 1.3368-1.3802 2.127-.2954.7638-.4956 1.6365-.552 2.914-.0564 1.2775-.0689 1.6882-.0626 4.947.0062 3.2586.0206 3.6671.0825 4.9473.061 1.2765.264 2.1482.5635 2.9107.308.7889.72 1.4573 1.388 2.1228.6679.6655 1.3365 1.0743 2.1285 1.38.7632.295 1.6361.4961 2.9134.552 1.2773.056 1.6884.069 4.9462.0627 3.2578-.0062 3.668-.0207 4.9478-.0814 1.28-.0607 2.147-.2652 2.9098-.5633.7889-.3086 1.4578-.72 2.1228-1.3881.665-.6682 1.0745-1.3378 1.3795-2.1284.2957-.7632.4966-1.636.552-2.9124.056-1.2809.0692-1.6898.063-4.948-.0063-3.2583-.021-3.6668-.0817-4.9465-.0607-1.2797-.264-2.1487-.5633-2.9117-.3084-.7889-.72-1.4568-1.3876-2.1228C21.2982 1.33 20.628.9208 19.8378.6165 19.074.321 18.2017.1197 16.9244.0645 15.6471.0093 15.236-.005 11.977.0014 8.718.0076 8.31.0215 7.0301.0839m.1402 21.6932c-1.17-.0509-1.8053-.2453-2.2287-.408-.5606-.216-.96-.4771-1.3819-.895-.422-.4178-.6811-.8186-.9-1.378-.1644-.4234-.3624-1.058-.4171-2.228-.0595-1.2645-.072-1.6442-.079-4.848-.007-3.2037.0053-3.583.0607-4.848.05-1.169.2456-1.805.408-2.2282.216-.5613.4762-.96.895-1.3816.4188-.4217.8184-.6814 1.3783-.9003.423-.1651 1.0575-.3614 2.227-.4171 1.2655-.06 1.6447-.072 4.848-.079 3.2033-.007 3.5835.005 4.8495.0608 1.169.0508 1.8053.2445 2.228.408.5608.216.96.4754 1.3816.895.4217.4194.6816.8176.9005 1.3787.1653.4217.3617 1.056.4169 2.2263.0602 1.2655.0739 1.645.0796 4.848.0058 3.203-.0055 3.5834-.061 4.848-.051 1.17-.245 1.8055-.408 2.2294-.216.5604-.4763.96-.8954 1.3814-.419.4215-.8181.6811-1.3783.9-.4224.1649-1.0577.3617-2.2262.4174-1.2656.0595-1.6448.072-4.8493.079-3.2045.007-3.5825-.006-4.848-.0608M16.953 5.5864A1.44 1.44 0 1 0 18.39 4.144a1.44 1.44 0 0 0-1.437 1.4424M5.8385 12.012c.0067 3.4032 2.7706 6.1557 6.173 6.1493 3.4026-.0065 6.157-2.7701 6.1506-6.1733-.0065-3.4032-2.771-6.1565-6.174-6.1498-3.403.0067-6.156 2.771-6.1496 6.1738M8 12.0077a4 4 0 1 1 4.008 3.9921A3.9996 3.9996 0 0 1 8 12.0077")

fun Platform.icon(): ImageVector = when (this) {
    Platform.YOUTUBE -> YouTubeLogo
    Platform.TIKTOK -> TikTokLogo
    Platform.INSTAGRAM -> InstagramLogo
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

    val settings by AppStore.settings.collectAsStateWithLifecycle()
    val sticky = (phase as? ClipPhase.Ready)?.takeIf { settings.stickyActions }

    Scaffold(contentWindowInsets = TabInsets) { padding ->
      Box(Modifier.fillMaxSize().padding(padding)) {
        Column(
            Modifier
                .fillMaxSize()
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
                    EditorSection(p, inlineActions = sticky == null)
                }
                ClipPhase.Empty, is ClipPhase.Invalid -> {
                    WorksWith()
                    Recent(actions)
                }
                else -> Unit
            }
            Spacer(Modifier.size(16.dp + LocalNavBarSpace.current + if (sticky != null) 72.dp else 0.dp))
        }
        if (sticky != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = LocalNavBarVisible.current)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                ActionBar(sticky)
            }
        }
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
                "E_LOGIN_REQUIRED" -> Button(onClick = actions.openInstagram, shape = LocalStyle.current.button) { Text(stringResource(R.string.sign_in)) }
                "E_FORBIDDEN", "E_ENGINE" -> Button(onClick = actions.openEngine, shape = LocalStyle.current.button) { Text(stringResource(R.string.open_engine)) }
                else -> Button(onClick = { ClipSession.retry(context) }, shape = LocalStyle.current.button) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.retry))
                }
            }
            FilledTonalButton(shape = LocalStyle.current.button, onClick = {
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val cell = Modifier.weight(1f)
            p.link.platform?.let { StatusPill(it.label, Tone.NEUTRAL, it.icon(), cell) }
            if (p.info.durationSec > 0) StatusPill(formatClock(p.info.durationSec), Tone.NEUTRAL, Icons.Filled.Schedule, cell)
            p.info.heights.firstOrNull()?.let { StatusPill(stringResource(R.string.max_quality, it), Tone.NEUTRAL, modifier = cell) }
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
internal fun EditorSection(p: ClipPhase.Ready, inlineActions: Boolean) {
    val editor by ClipSession.editor.collectAsStateWithLifecycle()
    val jobId by ClipSession.jobId.collectAsStateWithLifecycle()
    val library by dev.pambudi.moka.data.Library.data.collectAsStateWithLifecycle()
    val job = jobId?.let { id -> library.jobs.firstOrNull { it.id == id } }
    val running = job?.state?.waiting == true
    JobCard(job, actions = null)
    RangeCard(p, editor, running)
    OutputCard(p, editor, running)
    if (inlineActions) ActionBar(p)
}

@Composable
internal fun ActionBar(p: ClipPhase.Ready) {
    val context = LocalContext.current
    val editor by ClipSession.editor.collectAsStateWithLifecycle()
    val jobId by ClipSession.jobId.collectAsStateWithLifecycle()
    val library by dev.pambudi.moka.data.Library.data.collectAsStateWithLifecycle()
    val running = jobId?.let { id -> library.jobs.firstOrNull { it.id == id } }?.state?.waiting == true
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        PreviewButton(p, editor, Modifier.weight(1f))
        Button(
            onClick = { ClipSession.startDownload(context) },
            enabled = editor.valid && !running,
            shape = LocalStyle.current.button,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) {
            Text(stringResource(if (running) R.string.downloading else R.string.download))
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
