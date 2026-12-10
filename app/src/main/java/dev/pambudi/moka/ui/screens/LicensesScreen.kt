package dev.pambudi.moka.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.pambudi.moka.R
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.SettingRow
import dev.pambudi.moka.ui.segmentShape

private data class Component(val name: String, val license: String, val url: String)

private val COMPONENTS = listOf(
    Component("youtubedl-android", "GPL-3.0", "https://github.com/JunkFood02/youtubedl-android"),
    Component("yt-dlp", "Unlicense", "https://github.com/yt-dlp/yt-dlp"),
    Component("Python", "PSF License 2.0", "https://www.python.org/"),
    Component("FFmpeg (Termux build)", "GPL-2.0+ / LGPL-2.1+", "https://ffmpeg.org/legal.html"),
    Component("QuickJS", "MIT", "https://bellard.org/quickjs/"),
    Component("AndroidX Media3", "Apache-2.0", "https://github.com/androidx/media"),
    Component("Jetpack Compose, AndroidX, WorkManager", "Apache-2.0", "https://developer.android.com/jetpack/androidx"),
    Component("Kotlin, kotlinx.serialization, kotlinx.coroutines", "Apache-2.0", "https://kotlinlang.org/"),
    Component("Figtree", "SIL OFL 1.1", "https://github.com/erikdkennedy/figtree"),
    Component("IBM Plex Mono", "SIL OFL 1.1", "https://github.com/IBM/plex"),
)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ScreenHeader(
            stringResource(R.string.licenses),
            subtitle = stringResource(R.string.licenses_body),
            leading = { FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
        )
        Spacer(Modifier.size(12.dp))
        COMPONENTS.forEachIndexed { i, c ->
            SettingRow(Icons.Outlined.Description, c.name, segmentShape(i, COMPONENTS.size), subtitle = c.license, onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.url))) }
            })
        }
        Spacer(Modifier.size(24.dp))
    }
}
