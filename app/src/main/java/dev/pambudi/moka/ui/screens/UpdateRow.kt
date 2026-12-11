package dev.pambudi.moka.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.BuildConfig
import dev.pambudi.moka.R
import dev.pambudi.moka.ui.SettingRow
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.update.AppUpdate
import dev.pambudi.moka.update.UpdateState
import dev.pambudi.moka.update.Updater

/** Settings → About → "Update app": shows the current version; tapping checks GitHub Releases. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdateRow(shape: Shape) {
    val context = LocalContext.current
    val state by AppUpdate.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { AppUpdate.onResume(context) }

    val current = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
    val subtitle = when (val s = state) {
        UpdateState.Checking -> stringResource(R.string.app_update_checking)
        is UpdateState.UpToDate -> stringResource(R.string.app_update_latest, current)
        is UpdateState.Downloading -> stringResource(R.string.app_update_downloading, s.percent)
        UpdateState.Installing -> stringResource(R.string.app_update_installing)
        is UpdateState.Failed -> stringResource(s.message)
        else -> stringResource(R.string.app_update_current, current)
    }
    SettingRow(
        Icons.Filled.SystemUpdate,
        stringResource(R.string.app_update),
        shape,
        subtitle = subtitle,
        onClick = { AppUpdate.check() },
    ) {
        when (state) {
            is UpdateState.UpToDate -> StatusPill(stringResource(R.string.ready), Tone.GOOD)
            is UpdateState.Failed -> StatusPill(stringResource(R.string.failed), Tone.BAD)
            else -> Unit
        }
    }

    when (val s = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = { AppUpdate.dismiss() },
            title = { Text(stringResource(R.string.app_update_available, s.release.version)) },
            text = {
                Column(
                    Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val notes = Updater.trimNotes(s.release.notes)
                    if (notes.isNotEmpty()) Text(notes, style = MaterialTheme.typography.bodyMedium)
                    if (!AppUpdate.canInstall) {
                        Text(stringResource(R.string.app_update_debug), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                if (AppUpdate.canInstall) {
                    TextButton(onClick = { AppUpdate.update(context) }) { Text(stringResource(R.string.app_update_now)) }
                }
            },
            dismissButton = { TextButton(onClick = { AppUpdate.dismiss() }) { Text(stringResource(R.string.app_update_later)) } },
        )
        is UpdateState.NeedsPermission -> AlertDialog(
            onDismissRequest = { AppUpdate.dismiss() },
            title = { Text(stringResource(R.string.app_update_permission)) },
            text = { Text(stringResource(R.string.app_update_permission_body)) },
            confirmButton = { TextButton(onClick = { AppUpdate.openPermissionSettings(context) }) { Text(stringResource(R.string.allow)) } },
            dismissButton = { TextButton(onClick = { AppUpdate.dismiss() }) { Text(stringResource(R.string.app_update_later)) } },
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(stringResource(R.string.app_update_available, s.release.version)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.app_update_downloading, s.percent))
                    val progress = s.percent / 100f
                    if (LocalStyle.current.classic) {
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {},
        )
        else -> Unit
    }
}
