@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalTextApi::class)

package dev.pambudi.moka.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.pambudi.moka.R
import dev.pambudi.moka.data.AppStyle
import dev.pambudi.moka.data.Palette
import dev.pambudi.moka.data.ThemeMode

// Modern: the GDDS violet shared with Protol and StreakTok.
private val VioletLight = lightColorScheme(
    primary = Color(0xFF6B3FD4), onPrimary = Color.White,
    primaryContainer = Color(0xFFE9DDFF), onPrimaryContainer = Color(0xFF23005C),
    secondary = Color(0xFF625B71), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1E192B),
    tertiary = Color(0xFF7E5260), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E3), onTertiaryContainer = Color(0xFF31101D),
    background = Color(0xFFFDF7FF), onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFDF7FF), onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE7E0EB), onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7), surfaceContainerHigh = Color(0xFFECE6F0),
    surfaceContainerHighest = Color(0xFFE6E0E9),
    outline = Color(0xFF7A757F), outlineVariant = Color(0xFFCAC4D0),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF322F35), inverseOnSurface = Color(0xFFF5EFF7), inversePrimary = Color(0xFFD0BCFF),
)

private val VioletDark = darkColorScheme(
    primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF5227B8), onPrimaryContainer = Color(0xFFE9DDFF),
    secondary = Color(0xFFCCC2DC), onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458), onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFFEFB8C8), onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48), onTertiaryContainer = Color(0xFFFFD8E4),
    background = Color(0xFF141218), onBackground = Color(0xFFE6E0E9),
    surface = Color(0xFF141218), onSurface = Color(0xFFE6E0E9),
    surfaceVariant = Color(0xFF49454F), onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color(0xFF0F0D13), surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26), surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
    outline = Color(0xFF938F99), outlineVariant = Color(0xFF49454F),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    inverseSurface = Color(0xFFE6E0E9), inverseOnSurface = Color(0xFF322F35), inversePrimary = Color(0xFF6B3FD4),
)

// Classic: Klip-Klop's mono-light / mono-dark tokens (src/app/globals.css).
private val MonoLight = lightColorScheme(
    primary = Color(0xFF000000), onPrimary = Color.White,
    primaryContainer = Color(0xFF1A1C1C), onPrimaryContainer = Color.White,
    secondary = Color(0xFF1A1C1C), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFFFFF), onSecondaryContainer = Color(0xFF1A1C1C),
    tertiary = Color(0xFF1A1C1C), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF2F0F0), onTertiaryContainer = Color(0xFF1A1C1C),
    background = Color(0xFFFAF9F9), onBackground = Color(0xFF1A1C1C),
    surface = Color(0xFFFAF9F9), onSurface = Color(0xFF1A1C1C),
    surfaceVariant = Color(0xFFF2F0F0), onSurfaceVariant = Color(0xFF6B6766),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFF2F0F0),
    surfaceContainerHighest = Color(0xFFE9E7E7),
    outline = Color(0xFFCFC4C5), outlineVariant = Color(0xFFCFC4C5),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF1A1C1C), inverseOnSurface = Color(0xFFFAF9F9), inversePrimary = Color.White,
)

private val MonoDark = darkColorScheme(
    primary = Color(0xFFFFFFFF), onPrimary = Color.Black,
    primaryContainer = Color(0xFFE8E6E3), onPrimaryContainer = Color(0xFF171717),
    secondary = Color(0xFFE8E6E3), onSecondary = Color(0xFF171717),
    secondaryContainer = Color(0xFF1F1F1F), onSecondaryContainer = Color(0xFFE8E6E3),
    tertiary = Color(0xFFE8E6E3), onTertiary = Color(0xFF171717),
    tertiaryContainer = Color(0xFF262626), onTertiaryContainer = Color(0xFFE8E6E3),
    background = Color(0xFF171717), onBackground = Color(0xFFE8E6E3),
    surface = Color(0xFF171717), onSurface = Color(0xFFE8E6E3),
    surfaceVariant = Color(0xFF262626), onSurfaceVariant = Color(0xFF9B9893),
    surfaceContainerLowest = Color(0xFF121212), surfaceContainerLow = Color(0xFF1F1F1F),
    surfaceContainer = Color(0xFF1F1F1F), surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF2F2F2F),
    outline = Color(0xFF2F2F2F), outlineVariant = Color(0xFF2F2F2F),
    error = Color(0xFFF2B8B5), onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18), onErrorContainer = Color(0xFFF9DEDC),
    inverseSurface = Color(0xFFE8E6E3), inverseOnSurface = Color(0xFF171717), inversePrimary = Color.Black,
)

@Immutable
data class StatusColors(val goodContainer: Color, val onGoodContainer: Color, val warnContainer: Color, val onWarnContainer: Color)

private val LightStatus = StatusColors(Color(0xFFC4EFCB), Color(0xFF002109), Color(0xFFFFDF9C), Color(0xFF261A00))
private val DarkStatus = StatusColors(Color(0xFF0B5222), Color(0xFFC4EFCB), Color(0xFF5C4300), Color(0xFFFFDF9C))

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

/** Shape and line rules that differ between the two styles. Layout and motion are the same. */
@Immutable
data class StyleSpec(
    val classic: Boolean,
    val large: Dp,
    val medium: Dp,
    val small: Dp,
    val groupOuter: Dp,
    val groupInner: Dp,
    val border: Dp,
    val pill: Dp,
) {
    val button: RoundedCornerShape
        get() = if (classic) RoundedCornerShape(medium) else androidx.compose.foundation.shape.CircleShape
}

val ClassicSpec = StyleSpec(classic = true, large = 8.dp, medium = 8.dp, small = 6.dp, groupOuter = 8.dp, groupInner = 8.dp, border = 2.dp, pill = 12.dp)
val ModernSpec = StyleSpec(classic = false, large = 28.dp, medium = 16.dp, small = 12.dp, groupOuter = 24.dp, groupInner = 6.dp, border = 0.dp, pill = 36.dp)

val LocalStyle = staticCompositionLocalOf { ClassicSpec }

private fun figtree(weight: Int) = Font(
    R.font.figtree,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Figtree = FontFamily(figtree(400), figtree(500), figtree(600), figtree(700), figtree(800))

val PlexMono = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_regular, FontWeight.Medium),
    Font(R.font.plex_mono_bold, FontWeight.SemiBold),
    Font(R.font.plex_mono_bold, FontWeight.Bold),
    Font(R.font.plex_mono_bold, FontWeight.ExtraBold),
)

private fun typographyOf(family: FontFamily, scale: Float): Typography = Typography().run {
    fun TextStyle.f() = copy(fontFamily = family, fontSize = fontSize * scale)
    Typography(
        displayLarge = displayLarge.f(), displayMedium = displayMedium.f(), displaySmall = displaySmall.f(),
        headlineLarge = headlineLarge.f(), headlineMedium = headlineMedium.f(), headlineSmall = headlineSmall.f(),
        titleLarge = titleLarge.f(), titleMedium = titleMedium.f(), titleSmall = titleSmall.f(),
        bodyLarge = bodyLarge.f(), bodyMedium = bodyMedium.f(), bodySmall = bodySmall.f(),
        labelLarge = labelLarge.f(), labelMedium = labelMedium.f(), labelSmall = labelSmall.f(),
    )
}

// Plex Mono is wider than Figtree, so Classic text is set a touch smaller to keep the same line breaks.
private val ModernType = typographyOf(Figtree, 1f)
private val ClassicType = typographyOf(PlexMono, 0.92f)

private val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(6.dp), medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp), extraLarge = RoundedCornerShape(12.dp),
)

val wallpaperColorsAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun MokaTheme(style: AppStyle, mode: ThemeMode, palette: Palette, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val context = LocalContext.current
    val classic = style == AppStyle.CLASSIC
    val scheme: ColorScheme = when {
        classic -> if (dark) MonoDark else MonoLight
        palette == Palette.WALLPAPER && wallpaperColorsAvailable -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> VioletDark
        else -> VioletLight
    }
    CompositionLocalProvider(
        LocalStatusColors provides if (dark) DarkStatus else LightStatus,
        LocalStyle provides if (classic) ClassicSpec else ModernSpec,
    ) {
        if (classic) {
            MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), typography = ClassicType, shapes = ClassicShapes, content = content)
        } else {
            MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), typography = ModernType, content = content)
        }
    }
}
