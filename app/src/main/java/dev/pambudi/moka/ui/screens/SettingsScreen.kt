@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.BuildConfig
import dev.pambudi.moka.R
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.data.AppStyle
import dev.pambudi.moka.data.MainTab
import dev.pambudi.moka.data.NavStyle
import dev.pambudi.moka.data.Palette
import dev.pambudi.moka.data.Settings
import dev.pambudi.moka.data.ThemeMode
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.engine.EngineStatus
import dev.pambudi.moka.ui.LocalNavBarSpace
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.SectionTitle
import dev.pambudi.moka.ui.SettingRow
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.SwitchRow
import dev.pambudi.moka.ui.TabInsets
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.spec
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.ui.theme.wallpaperColorsAvailable
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import dev.pambudi.moka.data.OutputFormat
import dev.pambudi.moka.engine.Instagram
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.formatBytes
import dev.pambudi.moka.util.Cache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Sheet { STYLE, NAV, ORDER, PALETTE, LANG, QUALITY, FORMAT, FOLDER }

@Composable
fun SettingsScreen(onOpenEngine: () -> Unit, onOpenInstagram: () -> Unit, onOpenLicenses: () -> Unit) {
    val context = LocalContext.current
    val snack = LocalSnack.current
    val scope = rememberCoroutineScope()
    val settings by AppStore.settings.collectAsStateWithLifecycle()
    val engine by Engine.state.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val classic = settings.style == AppStyle.CLASSIC

    fun change(block: (Settings) -> Settings) = AppStore.updateSettings(block)

    Scaffold(contentWindowInsets = TabInsets) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ScreenHeader(stringResource(R.string.settings_title))

            SectionTitle(stringResource(R.string.sec_clips))
            SettingRow(
                Icons.Filled.HighQuality,
                stringResource(R.string.default_quality),
                segmentShape(0, 3),
                subtitle = if (settings.defaultHeight <= 0) stringResource(R.string.best) else "${settings.defaultHeight}p",
                onClick = { sheet = Sheet.QUALITY },
            )
            SettingRow(
                Icons.Filled.Movie,
                stringResource(R.string.default_format),
                segmentShape(1, 3),
                subtitle = settings.defaultFormat.uppercase(),
                onClick = { sheet = Sheet.FORMAT },
            )
            SettingRow(
                Icons.Filled.Folder,
                stringResource(R.string.save_videos_to),
                segmentShape(2, 3),
                subtitle = if (settings.videoDir == "download") "Download/Moka" else "Movies/Moka",
                onClick = { sheet = Sheet.FOLDER },
            )

            SectionTitle(stringResource(R.string.sec_accounts))
            val signedIn by Instagram.signedIn.collectAsStateWithLifecycle()
            var signOut by remember { mutableStateOf(false) }
            SettingRow(
                Icons.Filled.PhotoCamera,
                "Instagram",
                segmentShape(0, 1),
                subtitle = stringResource(if (signedIn) R.string.ig_signed_in else R.string.ig_signed_out),
                onClick = { if (signedIn) signOut = true else onOpenInstagram() },
            ) {
                if (signedIn) StatusPill(stringResource(R.string.signed_in), Tone.GOOD)
            }
            if (signOut) {
                AlertDialog(
                    onDismissRequest = { signOut = false },
                    title = { Text(stringResource(R.string.ig_sign_out_title)) },
                    text = { Text(stringResource(R.string.ig_sign_out_body)) },
                    confirmButton = { TextButton(onClick = { signOut = false; Instagram.signOut(context) }) { Text(stringResource(R.string.sign_out), color = MaterialTheme.colorScheme.error) } },
                    dismissButton = { TextButton(onClick = { signOut = false }) { Text(stringResource(R.string.cancel)) } },
                )
            }

            SectionTitle(stringResource(R.string.sec_appearance))
            SettingRow(
                Icons.Filled.AutoAwesome,
                stringResource(R.string.style),
                segmentShape(0, 7),
                subtitle = stringResource(styleLabel(settings.style)),
                onClick = { sheet = Sheet.STYLE },
            )
            Column(
                Modifier.fillMaxWidth().card(segmentShape(1, 7)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Filled.DarkMode, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.theme), style = MaterialTheme.typography.bodyLarge)
                }
                val modes = listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { i, (mode, label) ->
                        SegmentedButton(
                            selected = settings.theme == mode,
                            onClick = { change { it.copy(theme = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(i, modes.size, LocalStyle.current.button),
                        ) { Text(stringResource(label), maxLines = 1) }
                    }
                }
            }
            SettingRow(
                Icons.Filled.Palette,
                stringResource(R.string.colors),
                segmentShape(2, 7),
                subtitle = stringResource(
                    when {
                        classic -> R.string.colors_classic
                        settings.palette == Palette.WALLPAPER && wallpaperColorsAvailable -> R.string.wallpaper
                        else -> R.string.violet
                    },
                ),
                enabled = !classic,
                onClick = { sheet = Sheet.PALETTE },
            )
            SettingRow(Icons.Filled.WebAsset, stringResource(R.string.nav_style), segmentShape(3, 7), subtitle = stringResource(navLabel(settings.navStyle)), onClick = { sheet = Sheet.NAV })
            SettingRow(
                Icons.Filled.SwapVert,
                stringResource(R.string.tab_order),
                segmentShape(4, 7),
                subtitle = settings.tabOrder.map { stringResource(it.spec().label) }.joinToString(" · "),
                onClick = { sheet = Sheet.ORDER },
            )
            SwitchRow(Icons.Filled.VisibilityOff, stringResource(R.string.auto_hide), stringResource(R.string.auto_hide_sub), settings.autoHide, segmentShape(5, 7)) { v ->
                change { it.copy(autoHide = v) }
            }
            SwitchRow(Icons.Filled.PushPin, stringResource(R.string.sticky_actions), stringResource(R.string.sticky_actions_sub), settings.stickyActions, segmentShape(6, 7)) { v ->
                change { it.copy(stickyActions = v) }
            }
            Spacer(Modifier.height(2.dp))
            SettingRow(
                Icons.Filled.Translate,
                stringResource(R.string.language),
                segmentShape(0, 1),
                subtitle = stringResource(if (settings.language == "id") R.string.lang_indonesian else R.string.lang_english),
                onClick = { sheet = Sheet.LANG },
            )

            SectionTitle(stringResource(R.string.sec_engine))
            SettingRow(
                Icons.Filled.Memory,
                stringResource(R.string.engine),
                segmentShape(0, 1),
                subtitle = if (engine.ytdlpVersion.isNotBlank()) "yt-dlp ${engine.ytdlpVersion}" else stringResource(R.string.engine_sub),
                onClick = onOpenEngine,
            ) {
                when (engine.status) {
                    EngineStatus.READY -> StatusPill(stringResource(R.string.ready), Tone.GOOD)
                    EngineStatus.FAILED -> StatusPill(stringResource(R.string.failed), Tone.BAD)
                    EngineStatus.PREPARING -> StatusPill(stringResource(R.string.preparing), Tone.WARN)
                    EngineStatus.IDLE -> Unit
                }
            }

            SectionTitle(stringResource(R.string.sec_storage))
            var cacheTick by remember { mutableIntStateOf(0) }
            val cacheSize by produceState(0L, cacheTick) { value = withContext(Dispatchers.IO) { Cache.size(context) } }
            val cleared = stringResource(R.string.cache_cleared)
            SettingRow(
                Icons.Filled.CleaningServices,
                stringResource(R.string.clear_cache),
                segmentShape(0, 1),
                subtitle = formatBytes(cacheSize),
                onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { Cache.clear(context) }
                        cacheTick++
                        snack?.show(cleared)
                    }
                },
            )

            SectionTitle(stringResource(R.string.sec_about))
            SettingRow(Icons.Filled.Info, stringResource(R.string.version), segmentShape(0, 3), subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            SettingRow(Icons.Filled.Gavel, stringResource(R.string.licenses), segmentShape(1, 3), onClick = onOpenLicenses)
            SettingRow(
                Icons.AutoMirrored.Filled.OpenInNew,
                stringResource(R.string.source_code),
                segmentShape(2, 3),
                subtitle = "github.com/GilangPambudi/moka",
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/GilangPambudi/moka"))) }
                },
            )
            Spacer(Modifier.size(16.dp + LocalNavBarSpace.current))
        }
    }

    when (sheet) {
        Sheet.QUALITY -> ChoiceSheet(
            title = stringResource(R.string.default_quality),
            options = listOf(0, 1080, 720, 480, 360).map { Triple(it, if (it == 0) R.string.best else qualityLabel(it), null) },
            selected = settings.defaultHeight,
            onPick = { v -> change { it.copy(defaultHeight = v) } },
            onClose = { sheet = null },
        )
        Sheet.FORMAT -> ChoiceSheet(
            title = stringResource(R.string.default_format),
            options = OutputFormat.entries.map { Triple(it.ext, formatLabel(it), formatDesc(it)) },
            selected = settings.defaultFormat,
            onPick = { v -> change { it.copy(defaultFormat = v) } },
            onClose = { sheet = null },
        )
        Sheet.FOLDER -> ChoiceSheet(
            title = stringResource(R.string.save_videos_to),
            options = listOf(Triple("movies", R.string.folder_movies, R.string.folder_movies_desc), Triple("download", R.string.folder_download, R.string.folder_download_desc)),
            selected = settings.videoDir,
            onPick = { v -> change { it.copy(videoDir = v) } },
            onClose = { sheet = null },
        )
        Sheet.STYLE -> ChoiceSheet(
            title = stringResource(R.string.style),
            options = AppStyle.entries.map { Triple(it, styleLabel(it), styleDesc(it)) },
            selected = settings.style,
            onPick = { v -> change { it.copy(style = v) } },
            onClose = { sheet = null },
        )
        Sheet.NAV -> ChoiceSheet(
            title = stringResource(R.string.nav_style),
            options = NavStyle.entries.map { Triple(it, navLabel(it), navDesc(it)) },
            selected = settings.navStyle,
            onPick = { v -> change { it.copy(navStyle = v) } },
            onClose = { sheet = null },
        )
        Sheet.PALETTE -> ChoiceSheet(
            title = stringResource(R.string.colors),
            options = buildList {
                add(Triple(Palette.VIOLET, R.string.violet, R.string.violet_desc))
                if (wallpaperColorsAvailable) add(Triple(Palette.WALLPAPER, R.string.wallpaper, R.string.wallpaper_desc))
            },
            selected = settings.palette,
            onPick = { v -> change { it.copy(palette = v) } },
            onClose = { sheet = null },
        )
        Sheet.LANG -> ChoiceSheet(
            title = stringResource(R.string.language),
            options = listOf(Triple("en", R.string.lang_english, null), Triple("id", R.string.lang_indonesian, null)),
            selected = settings.language,
            onPick = { v -> change { it.copy(language = v) } },
            onClose = { sheet = null },
        )
        Sheet.ORDER -> OrderSheet(settings.tabOrder, onClose = { sheet = null }) { order -> change { it.copy(tabOrder = order) } }
        null -> Unit
    }
}

private fun qualityLabel(height: Int): Int = when (height) {
    1080 -> R.string.q1080
    720 -> R.string.q720
    480 -> R.string.q480
    else -> R.string.q360
}

private fun formatLabel(f: OutputFormat): Int = when (f) {
    OutputFormat.MP4 -> R.string.fmt_mp4
    OutputFormat.MP3 -> R.string.fmt_mp3
    OutputFormat.M4A -> R.string.fmt_m4a
    OutputFormat.OGG -> R.string.fmt_ogg
    OutputFormat.OPUS -> R.string.fmt_opus
}

private fun formatDesc(f: OutputFormat): Int = when (f) {
    OutputFormat.MP4 -> R.string.fmt_mp4_desc
    OutputFormat.MP3 -> R.string.fmt_mp3_desc
    OutputFormat.M4A -> R.string.fmt_m4a_desc
    OutputFormat.OGG -> R.string.fmt_ogg_desc
    OutputFormat.OPUS -> R.string.fmt_opus_desc
}

private fun styleLabel(style: AppStyle): Int = when (style) {
    AppStyle.CLASSIC -> R.string.style_classic
    AppStyle.MODERN -> R.string.style_modern
}

private fun styleDesc(style: AppStyle): Int = when (style) {
    AppStyle.CLASSIC -> R.string.style_classic_desc
    AppStyle.MODERN -> R.string.style_modern_desc
}

private fun navLabel(style: NavStyle): Int = when (style) {
    NavStyle.CLASSIC -> R.string.nav_classic
    NavStyle.PILL -> R.string.nav_pill
    NavStyle.PILL_LABEL -> R.string.nav_pill_label
}

private fun navDesc(style: NavStyle): Int = when (style) {
    NavStyle.CLASSIC -> R.string.nav_classic_desc
    NavStyle.PILL -> R.string.nav_pill_desc
    NavStyle.PILL_LABEL -> R.string.nav_pill_label_desc
}

/** A list of choices; the picked one is filled (violet container in Modern, ink in Classic). */
@Composable
fun <T> ChoiceSheet(title: String, options: List<Triple<T, Int, Int?>>, selected: T, onPick: (T) -> Unit, onClose: () -> Unit) {
    val style = LocalStyle.current
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, bottom = 12.dp))
            options.forEach { (value, label, desc) ->
                val on = value == selected
                val shape = RoundedCornerShape(style.medium)
                val bg = when {
                    on && style.classic -> colors.primary
                    on -> colors.primaryContainer
                    else -> colors.surfaceContainer
                }
                val fg = when {
                    on && style.classic -> colors.onPrimary
                    on -> colors.onPrimaryContainer
                    else -> colors.onSurface
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(bg)
                        .then(if (style.classic && !on) Modifier.border(style.border, colors.outline, shape) else Modifier)
                        .clickable { onPick(value) }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = fg)
                        if (desc != null) Text(stringResource(desc), style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.75f))
                    }
                    if (on) Icon(Icons.Filled.Check, null, tint = fg)
                }
            }
            Button(onClick = onClose, shape = LocalStyle.current.button, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp)) { Text(stringResource(R.string.done)) }
        }
    }
}

@Composable
private fun OrderSheet(order: List<MainTab>, onClose: () -> Unit, onChange: (List<MainTab>) -> Unit) {
    val density = LocalDensity.current
    val stepPx = with(density) { 64.dp.toPx() }
    val style = LocalStyle.current
    var current by remember { mutableStateOf(order) }
    val currentOrder by rememberUpdatedState(current)
    var dragging by remember { mutableStateOf<MainTab?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.tab_order), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, bottom = 4.dp))
            Text(stringResource(R.string.tab_order_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 12.dp))
            current.forEachIndexed { index, tab ->
                key(tab) {
                    val spec = tab.spec()
                    val active = dragging == tab
                    val shape = RoundedCornerShape(style.medium)
                    Row(
                        Modifier
                            .zIndex(if (active) 1f else 0f)
                            .graphicsLayer { translationY = if (active) dragOffset else 0f }
                            .shadow(if (active) 8.dp else 0.dp, shape)
                            .fillMaxWidth()
                            .height(60.dp)
                            .card(shape, if (active) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer)
                            .pointerInput(tab) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { dragging = tab; dragOffset = 0f },
                                    onDragEnd = { dragging = null; dragOffset = 0f; onChange(currentOrder) },
                                    onDragCancel = { dragging = null; dragOffset = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val list = currentOrder.toMutableList()
                                        val i = list.indexOf(tab)
                                        if (dragOffset > stepPx / 2 && i < list.lastIndex) {
                                            list.add(i + 1, list.removeAt(i))
                                            current = list
                                            dragOffset -= stepPx
                                        } else if (dragOffset < -stepPx / 2 && i > 0) {
                                            list.add(i - 1, list.removeAt(i))
                                            current = list
                                            dragOffset += stepPx
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(spec.icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(spec.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (index == 0) StatusPill(stringResource(R.string.opens_first), Tone.NEUTRAL)
                        Icon(Icons.Filled.DragHandle, stringResource(R.string.drag), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Button(onClick = onClose, shape = LocalStyle.current.button, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp)) { Text(stringResource(R.string.done)) }
        }
    }
}
