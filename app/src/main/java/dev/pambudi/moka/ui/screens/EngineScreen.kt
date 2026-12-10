@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.engine.Engine
import dev.pambudi.moka.engine.EngineStatus
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.SectionTitle
import dev.pambudi.moka.ui.SettingRow
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import kotlinx.coroutines.launch

@Composable
fun EngineScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val snack = LocalSnack.current
    val scope = rememberCoroutineScope()
    val engine by Engine.state.collectAsStateWithLifecycle()
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    val upToDate = stringResource(R.string.engine_up_to_date)
    val updated = stringResource(R.string.engine_updated)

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
            stringResource(R.string.engine),
            subtitle = stringResource(R.string.engine_body),
            leading = {
                FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            },
        )
        SectionTitle(stringResource(R.string.sec_status))
        SettingRow(
            Icons.Filled.Memory,
            "yt-dlp",
            segmentShape(0, 3),
            subtitle = listOf(engine.ytdlpVersion.ifBlank { "—" }, stringResource(if (engine.updated) R.string.source_updated else R.string.source_bundled)).joinToString(" · "),
        ) {
            when (engine.status) {
                EngineStatus.READY -> StatusPill(stringResource(R.string.ready), Tone.GOOD)
                EngineStatus.FAILED -> StatusPill(stringResource(R.string.failed), Tone.BAD)
                EngineStatus.PREPARING -> StatusPill(stringResource(R.string.preparing), Tone.WARN)
                EngineStatus.IDLE -> StatusPill(stringResource(R.string.not_started), Tone.NEUTRAL)
            }
        }
        SettingRow(Icons.Filled.Terminal, "Python 3.12 · QuickJS · FFmpeg", segmentShape(1, 3), subtitle = stringResource(R.string.engine_bundled))
        SettingRow(
            Icons.Filled.Speed,
            stringResource(R.string.engine_test),
            segmentShape(2, 3),
            subtitle = testResult ?: stringResource(R.string.engine_test_sub),
            enabled = !testing && engine.status != EngineStatus.PREPARING,
            onClick = {
                testing = true
                testResult = null
                scope.launch {
                    testResult = runCatching { Engine.selfTest(context) }
                        .fold({ context.getString(R.string.engine_test_ok, it) }, { context.getString(R.string.engine_test_failed, it.message ?: "") })
                    testing = false
                }
            },
        ) {
            if (testing) LoadingIndicator(Modifier.size(28.dp))
        }

        if (engine.error.isNotBlank()) {
            Spacer(Modifier.size(8.dp))
            Row(
                Modifier.fillMaxWidth().card(segmentShape(0, 1), MaterialTheme.colorScheme.errorContainer).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
                Text(engine.error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }

        Spacer(Modifier.size(16.dp))
        Button(
            shape = LocalStyle.current.button,
            onClick = {
                scope.launch {
                    val ok = runCatching { Engine.update(context) }
                    ok.onSuccess { snack?.show(if (it) updated else upToDate) }
                    ok.onFailure { snack?.show(context.getString(R.string.update_failed, Engine.state.value.ytdlpVersion)) }
                }
            },
            enabled = !engine.updating && engine.status != EngineStatus.PREPARING,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            if (engine.updating) {
                LoadingIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Icon(Icons.Filled.Download, null)
            }
            Spacer(Modifier.width(10.dp))
            Text(stringResource(if (engine.updating) R.string.engine_updating else R.string.engine_update))
        }
        var confirmReset by remember { mutableStateOf(false) }
        val resetDone = stringResource(R.string.reset_done)
        androidx.compose.material3.TextButton(
            onClick = { confirmReset = true },
            enabled = engine.updated && !engine.updating,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 4.dp),
        ) { Text(stringResource(R.string.reset_bundled), color = if (engine.updated) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant) }
        if (confirmReset) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text(stringResource(R.string.reset_bundled)) },
                text = { Text(stringResource(R.string.reset_body)) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        confirmReset = false
                        scope.launch {
                            runCatching { Engine.resetToBundled(context) }.onSuccess { snack?.show(resetDone) }
                        }
                    }) { Text(stringResource(R.string.reset), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
        if (engine.status == EngineStatus.FAILED) {
            FilledTonalButton(
                shape = LocalStyle.current.button,
                onClick = { scope.launch { Engine.prepare(context) } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 8.dp),
            ) { Text(stringResource(R.string.retry)) }
        }
        Text(
            stringResource(R.string.engine_update_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp).align(if (LocalStyle.current.classic) Alignment.Start else Alignment.CenterHorizontally),
        )
    }
}
