@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.util.LinkParser
import dev.pambudi.moka.util.Platform
import dev.pambudi.moka.util.readClipboard
import dev.pambudi.moka.ui.EmptyState
import dev.pambudi.moka.ui.LocalNavBarSpace
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.TabInsets
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.formatClock
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle

fun Platform.icon(): ImageVector = when (this) {
    Platform.YOUTUBE -> Icons.Filled.PlayCircle
    Platform.TIKTOK -> Icons.Filled.MusicNote
    Platform.INSTAGRAM -> Icons.Filled.PhotoCamera
}

@Composable
fun ClipScreen() {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val text by ClipSession.text.collectAsStateWithLifecycle()
    val phase by ClipSession.phase.collectAsStateWithLifecycle()
    val incoming by AppStore.incoming.collectAsStateWithLifecycle()
    val style = LocalStyle.current

    // Links from Share or the centre paste button.
    LaunchedEffect(incoming) {
        val link = AppStore.consumeIncoming() ?: return@LaunchedEffect
        ClipSession.setText(context, LinkParser.firstUrl(link) ?: link)
        focus.clearFocus()
    }

    // Android only lets a focused window read the clipboard, so look when focus comes back.
    val focused = LocalWindowInfo.current.isWindowFocused
    var suggestion by remember { mutableStateOf<String?>(null) }
    var dismissed by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(focused, text) {
        if (!focused) return@LaunchedEffect
        val clip = readClipboard(context)?.let { LinkParser.firstUrl(it) ?: it }
        val parsed = clip?.let { LinkParser.parse(it) }
        val current = LinkParser.parse(text.trim())?.key
        suggestion = clip.takeIf { parsed?.platform != null && parsed.key != null && parsed.key != current && clip != dismissed }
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

            UrlField(
                value = text,
                platform = (phase as? ClipPhase.Reading)?.link?.platform
                    ?: (phase as? ClipPhase.Ready)?.link?.platform
                    ?: (phase as? ClipPhase.Failed)?.link?.platform,
                onChange = { ClipSession.setText(context, it) },
                onPaste = { readClipboard(context)?.let { ClipSession.setText(context, LinkParser.firstUrl(it) ?: it); focus.clearFocus() } },
                onClear = { ClipSession.clear() },
                onDone = { focus.clearFocus() },
            )

            AnimatedVisibility(suggestion != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val link = suggestion.orEmpty()
                ClipboardCard(
                    link = link,
                    onUse = { ClipSession.setText(context, link); suggestion = null; focus.clearFocus() },
                    onDismiss = { dismissed = link; suggestion = null },
                )
            }

            AnimatedContent(
                targetState = phase,
                contentKey = { it::class },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "phase",
            ) { p ->
                when (p) {
                    ClipPhase.Empty -> EmptyHero()
                    is ClipPhase.Invalid -> MessageCard(
                        Icons.Filled.ErrorOutline,
                        stringResource(if (p.supportedSite) R.string.err_no_video_title else R.string.err_unsupported_title),
                        stringResource(if (p.supportedSite) R.string.err_no_video else R.string.err_unsupported),
                        Tone.WARN,
                    )
                    is ClipPhase.Reading -> Row(
                        Modifier.fillMaxWidth().card(segmentShape(0, 1)).padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ContainedLoadingIndicator(Modifier.size(48.dp))
                        Column {
                            Text(stringResource(R.string.reading_video), style = MaterialTheme.typography.titleMedium)
                            Text(p.link.url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    is ClipPhase.Ready -> ResultCard(p)
                    is ClipPhase.Failed -> MessageCard(
                        Icons.Filled.ErrorOutline,
                        stringResource(errorTitle(p.code)),
                        stringResource(errorBody(p.code)),
                        Tone.BAD,
                        detail = p.detail,
                        action = stringResource(R.string.retry) to { ClipSession.retry(context) },
                    )
                }
            }
            Spacer(Modifier.size(16.dp + LocalNavBarSpace.current))
        }
    }
}

@Composable
private fun UrlField(value: String, platform: Platform?, onChange: (String) -> Unit, onPaste: () -> Unit, onClear: () -> Unit, onDone: () -> Unit) {
    val style = LocalStyle.current
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.url_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(platform?.icon() ?: Icons.Filled.Link, null) },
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
private fun ClipboardCard(link: String, onUse: () -> Unit, onDismiss: () -> Unit) {
    val platform = LinkParser.parse(link)?.platform
    Row(
        Modifier
            .fillMaxWidth()
            .card(segmentShape(0, 1), MaterialTheme.colorScheme.secondaryContainer)
            .clickable(onClick = onUse)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(platform?.icon() ?: Icons.Filled.ContentPaste, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.clipboard_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold)
            Text(link, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TextButton(onClick = onUse) { Text(stringResource(R.string.use)) }
        IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, stringResource(R.string.dismiss), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
    }
}

@Composable
private fun EmptyHero() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EmptyState(Icons.Filled.Movie, stringResource(R.string.empty_clip_title), stringResource(R.string.empty_clip_body))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Platform.entries.forEachIndexed { i, p ->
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

@Composable
private fun ResultCard(p: ClipPhase.Ready) {
    Column(
        Modifier.fillMaxWidth().card(segmentShape(0, 1)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(p.link.platform?.label.orEmpty(), Tone.NEUTRAL, p.link.platform?.icon())
            if (p.info.durationSec > 0) StatusPill(formatClock(p.info.durationSec), Tone.NEUTRAL, Icons.Filled.Schedule)
        }
        Text(p.info.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (p.info.heights.isNotEmpty()) {
            Text(
                stringResource(R.string.qualities, p.info.heights.joinToString(" · ") { "${it}p" }),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(stringResource(R.string.editor_next), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MessageCard(icon: ImageVector, title: String, body: String, tone: Tone, detail: String? = null, action: Pair<String, () -> Unit>? = null) {
    val c = MaterialTheme.colorScheme
    val (bg, fg) = dev.pambudi.moka.ui.toneColors(tone)
    Column(
        Modifier.fillMaxWidth().card(segmentShape(0, 1), bg).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = fg)
            Text(title, style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.SemiBold)
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = fg)
        if (!detail.isNullOrBlank()) {
            Text(detail, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.7f), maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        if (action != null) {
            FilledTonalButton(onClick = action.second, modifier = Modifier.heightIn(min = 48.dp)) { Text(action.first) }
        }
    }
}

private fun errorTitle(code: String): Int = when (code) {
    "E_OFFLINE" -> R.string.err_offline_title
    "E_LOGIN_REQUIRED" -> R.string.err_login_title
    "E_PRIVATE" -> R.string.err_private_title
    "E_AGE" -> R.string.err_age_title
    "E_LIVE" -> R.string.err_live_title
    "E_FORBIDDEN" -> R.string.err_forbidden_title
    "E_RATE" -> R.string.err_rate_title
    "E_NOT_FOUND" -> R.string.err_not_found_title
    else -> R.string.err_engine_title
}

private fun errorBody(code: String): Int = when (code) {
    "E_OFFLINE" -> R.string.err_offline
    "E_LOGIN_REQUIRED" -> R.string.err_login
    "E_PRIVATE" -> R.string.err_private
    "E_AGE" -> R.string.err_age
    "E_LIVE" -> R.string.err_live
    "E_FORBIDDEN" -> R.string.err_forbidden
    "E_RATE" -> R.string.err_rate
    "E_NOT_FOUND" -> R.string.err_not_found
    else -> R.string.err_engine
}
