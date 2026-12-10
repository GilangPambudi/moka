@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import dev.pambudi.moka.ui.theme.LocalStyle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.pambudi.moka.R
import dev.pambudi.moka.data.MainTab
import dev.pambudi.moka.data.NavStyle
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

data class TabSpec(@StringRes val label: Int, val selected: ImageVector, val icon: ImageVector)

fun MainTab.spec(): TabSpec = when (this) {
    MainTab.CLIP -> TabSpec(R.string.tab_clip, Icons.Filled.ContentCut, Icons.Outlined.ContentCut)
    MainTab.HISTORY -> TabSpec(R.string.tab_history, Icons.Filled.History, Icons.Outlined.History)
    MainTab.SETTINGS -> TabSpec(R.string.tab_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

private val PILL_HEIGHT = 72.dp
private val PILL_MARGIN = 16.dp

@Composable
fun MainNavBar(
    style: NavStyle,
    tabs: List<MainTab>,
    position: Float,
    onSelect: (Int) -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = position.roundToInt()
    when (style) {
        NavStyle.CLASSIC -> NavigationBar(modifier) {
            tabs.forEachIndexed { i, tab ->
                val spec = tab.spec()
                val on = i == selected
                NavigationBarItem(
                    selected = on,
                    onClick = { onSelect(i) },
                    icon = { Icon(if (on) spec.selected else spec.icon, null) },
                    label = { Text(stringResource(spec.label)) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = if (LocalStyle.current.classic) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = if (LocalStyle.current.classic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
        else -> PillBar(
            tabs = tabs,
            position = position,
            wide = style == NavStyle.PILL_LABEL,
            center = style == NavStyle.PILL_CENTER,
            onSelect = onSelect,
            onPaste = onPaste,
            modifier = modifier,
        )
    }
}

@Composable
private fun PillBar(
    tabs: List<MainTab>,
    position: Float,
    wide: Boolean,
    center: Boolean,
    onSelect: (Int) -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slots = remember(tabs, wide, center) { mutableStateMapOf<Int, LayoutCoordinates>() }
    var box by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val clamped = position.coerceIn(0f, (tabs.size - 1).coerceAtLeast(0).toFloat())
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val fabAt = if (center) tabs.size / 2 else -1
    val style = LocalStyle.current
    val barShape = if (style.classic) RoundedCornerShape(style.pill) else CircleShape
    val indicatorShape = if (style.classic) RoundedCornerShape(8.dp) else CircleShape
    val indicatorColor = if (style.classic) colors.primary else colors.primaryContainer

    Surface(
        shape = barShape,
        color = if (style.classic) colors.surfaceContainer else colors.surfaceContainerHigh,
        shadowElevation = if (style.classic) 0.dp else 8.dp,
        tonalElevation = if (style.classic) 0.dp else 3.dp,
        modifier = modifier
            .navigationBarsPadding()
            .padding(PILL_MARGIN)
            .fillMaxWidth()
            .height(PILL_HEIGHT)
            .then(if (style.classic) Modifier.border(style.border, colors.outline, barShape) else Modifier),
    ) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { box = it }) {
            val origin = box
            val from = slots[floor(clamped).toInt()]
            val to = slots[ceil(clamped).toInt()]
            if (origin != null && from != null && to != null && origin.isAttached && from.isAttached && to.isAttached) {
                val rect: Rect = lerp(
                    origin.localBoundingBoxOf(from),
                    origin.localBoundingBoxOf(to),
                    clamped - floor(clamped),
                )
                with(density) {
                    Box(
                        Modifier
                            .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                            .size(rect.width.toDp(), rect.height.toDp())
                            .clip(indicatorShape)
                            .background(indicatorColor),
                    )
                }
            }
            Row(
                Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { i, tab ->
                    if (i == fabAt) {
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            PasteButton(onClick = onPaste)
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        PillTab(
                            spec = tab.spec(),
                            selected = i == clamped.roundToInt(),
                            wide = wide,
                            onPlaced = { slots[i] = it },
                            onClick = { onSelect(i) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PasteButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(if (LocalStyle.current.classic) 8.dp else 18.dp)
    Surface(
        shape = shape,
        color = colors.primary,
        contentColor = colors.onPrimary,
        shadowElevation = if (LocalStyle.current.classic) 0.dp else 3.dp,
        modifier = Modifier
            .size(56.dp)
            .scale(if (pressed) 0.92f else 1f)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Filled.ContentPaste,
                stringResource(R.string.paste_link),
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun PillTab(
    spec: TabSpec,
    selected: Boolean,
    wide: Boolean,
    onPlaced: (LayoutCoordinates) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val classic = LocalStyle.current.classic
    // In Classic the indicator only sits behind the icon in the narrow bar; in the wide bar it covers the label too.
    val tint = when {
        !selected -> colors.onSurfaceVariant
        classic -> colors.onPrimary
        else -> colors.onPrimaryContainer
    }
    var outer = Modifier.clip(if (classic) RoundedCornerShape(8.dp) else CircleShape)
    if (wide) outer = outer.widthIn(min = 76.dp).onGloballyPositioned(onPlaced)
    Column(
        modifier = outer
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .padding(horizontal = if (wide) 12.dp else 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (wide) 2.dp else 4.dp),
    ) {
        var iconBox = Modifier.size(width = if (wide) 24.dp else 60.dp, height = if (wide) 24.dp else 32.dp)
        if (!wide) iconBox = iconBox.onGloballyPositioned(onPlaced)
        Box(iconBox.scale(if (pressed) 0.9f else 1f), contentAlignment = Alignment.Center) {
            Icon(if (selected) spec.selected else spec.icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(
            stringResource(spec.label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = when {
                !selected -> colors.onSurfaceVariant
                classic && wide -> colors.onPrimary
                else -> colors.onSurface
            },
            maxLines = 1,
        )
    }
}
