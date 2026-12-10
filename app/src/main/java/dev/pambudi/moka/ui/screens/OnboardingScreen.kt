@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.data.AppStore
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.engine.EngineStatus
import dev.pambudi.moka.ui.SettingRow
import dev.pambudi.moka.ui.ShapeBadge
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.hasNotificationPermission
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine by Engine.state.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { resumeTick++ }

    // Unpacking takes a few seconds, so it starts on the first page while the user reads.
    LaunchedEffect(Unit) { Engine.prepare(context) }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { i ->
                val width by animateDpAsState(if (i == step) 24.dp else 8.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "dot")
                Box(
                    Modifier
                        .size(width = width, height = 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it / 4 * dir } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 * dir } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "step",
        ) { s ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 40.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (s) {
                    0 -> Welcome()
                    1 -> Prepare(resumeTick) {
                        if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    else -> ShareHow()
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) {
                FilledTonalButton(onClick = { step -= 1 }, shape = LocalStyle.current.button, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.back))
                }
            }
            val failed = engine.status == EngineStatus.FAILED
            Button(
                shape = LocalStyle.current.button,
                onClick = {
                    when {
                        step == 0 -> step = 1
                        step == 1 && failed -> scope.launch { Engine.prepare(context) }
                        step == 1 -> step = 2
                        else -> AppStore.updateSettings { it.copy(onboarded = true) }
                    }
                },
                enabled = step != 1 || engine.status == EngineStatus.READY || failed,
                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            ) {
                Text(
                    stringResource(
                        when {
                            step == 0 -> R.string.next
                            step == 2 -> R.string.get_started
                            failed -> R.string.retry
                            engine.status == EngineStatus.READY -> R.string.next
                            else -> R.string.preparing
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun Title(text: String, body: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
    Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Welcome() {
    ShapeBadge(120.dp, MaterialTheme.colorScheme.primaryContainer) {
        Icon(Icons.Filled.ContentCut, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(52.dp))
    }
    Title(stringResource(R.string.ob_welcome_title), stringResource(R.string.ob_welcome_body))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SettingRow(Icons.Filled.Share, stringResource(R.string.ob_f1), segmentShape(0, 3), tint = MaterialTheme.colorScheme.primary)
        SettingRow(Icons.Filled.ContentCut, stringResource(R.string.ob_f2), segmentShape(1, 3), tint = MaterialTheme.colorScheme.primary)
        SettingRow(Icons.Filled.PhoneAndroid, stringResource(R.string.ob_f3), segmentShape(2, 3), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Prepare(tick: Int, onNotif: () -> Unit) {
    val context = LocalContext.current
    val engine by Engine.state.collectAsStateWithLifecycle()
    val notif = remember(tick) { hasNotificationPermission(context) }
    Title(stringResource(R.string.ob_prepare_title), stringResource(R.string.ob_prepare_body))
    Column(
        Modifier.fillMaxWidth().card(segmentShape(0, 2)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Filled.Memory, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.engine), style = MaterialTheme.typography.bodyLarge)
                Text(
                    when (engine.status) {
                        EngineStatus.READY -> "yt-dlp ${engine.ytdlpVersion}"
                        EngineStatus.FAILED -> engine.error
                        else -> stringResource(R.string.ob_unpacking)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when (engine.status) {
                EngineStatus.READY -> StatusPill(stringResource(R.string.ready), Tone.GOOD, Icons.Filled.CheckCircle)
                EngineStatus.FAILED -> StatusPill(stringResource(R.string.failed), Tone.BAD, Icons.Filled.Warning)
                else -> Unit
            }
        }
        if (engine.status == EngineStatus.PREPARING || engine.status == EngineStatus.IDLE) {
            val p by animateFloatAsState(engine.progress.coerceAtLeast(0.05f), label = "prep")
            if (LocalStyle.current.classic) {
                LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearWavyProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    SettingRow(Icons.Filled.Notifications, stringResource(R.string.notif_title), segmentShape(1, 2), subtitle = stringResource(R.string.notif_body)) {
        if (notif) {
            StatusPill(stringResource(R.string.allowed), Tone.GOOD, Icons.Filled.CheckCircle)
        } else {
            Button(onClick = onNotif, shape = LocalStyle.current.button) { Text(stringResource(R.string.allow)) }
        }
    }
}

@Composable
private fun ShareHow() {
    val colors = MaterialTheme.colorScheme
    // A small sketch of Android's share sheet with Moka in the row of apps.
    Column(
        Modifier.fillMaxWidth().card(segmentShape(0, 1)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.share_sheet), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(Icons.Filled.Share to null, Icons.Filled.ContentCut to "Moka", Icons.Filled.PhoneAndroid to null).forEach { (icon, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ShapeBadge(48.dp, if (label != null) colors.primary else colors.surfaceContainerHighest) {
                        Icon(icon, null, tint = if (label != null) colors.onPrimary else colors.onSurfaceVariant)
                    }
                    Text(label ?: "", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
    Title(stringResource(R.string.ob_share_title), stringResource(R.string.ob_share_body))
}
