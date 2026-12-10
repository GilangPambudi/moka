package dev.pambudi.moka.data

import kotlinx.serialization.Serializable

/** The two looks Moka ships: Classic follows Klip-Klop's mono identity, Modern the GDDS violet. */
@Serializable
enum class AppStyle { CLASSIC, MODERN }

@Serializable
enum class NavStyle { CLASSIC, PILL, PILL_LABEL }

@Serializable
enum class MainTab { CLIP, HISTORY, SETTINGS }

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Serializable
enum class Palette { VIOLET, WALLPAPER }

@Serializable
data class Settings(
    val onboarded: Boolean = false,
    val style: AppStyle = AppStyle.CLASSIC,
    val navStyle: NavStyle = NavStyle.PILL_LABEL,
    val tabOrder: List<MainTab> = MainTab.entries.toList(),
    val autoHide: Boolean = true,
    val stickyActions: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val palette: Palette = Palette.VIOLET,
    val language: String = "en",
    /** 0 = best available. */
    val defaultHeight: Int = 1080,
    val defaultFormat: String = "mp4",
    /** Where videos go: "movies" → Movies/Moka, "download" → Download/Moka. Audio always goes to Music/Moka. */
    val videoDir: String = "movies",
)
