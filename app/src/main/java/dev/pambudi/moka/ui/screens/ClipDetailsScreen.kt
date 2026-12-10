package dev.pambudi.moka.ui.screens

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.data.ClipRecord
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.player.MokaPlayer
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.VideoPlayer
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.formatBytes
import dev.pambudi.moka.ui.formatClock
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.util.ClipIntents

/** R2: plays the saved file and shows where it came from (FR-37, FR-38, FR-41). */
@Composable
fun ClipDetailsScreen(clipId: Long, onBack: () -> Unit, onCutAgain: (ClipRecord) -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val snack = LocalSnack.current
    val data by Library.data.collectAsStateWithLifecycle()
    val clip = data.clips.firstOrNull { it.id == clipId }
    val player = remember { MokaPlayer() }
    var deleting by remember { mutableStateOf(false) }
    DisposableEffect(clip?.mediaUri) {
        clip?.let { player.load(context, it.mediaUri) }
        onDispose { player.release() }
    }
    val shareTitle = stringResource(R.string.share)
    val openTitle = stringResource(R.string.open_with)

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            Text(stringResource(R.string.clip_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (clip != null) {
                IconButton(onClick = { deleting = true }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
            }
        }
        if (clip == null) return@Column
        val shape = RoundedCornerShape(LocalStyle.current.large)
        if (clip.isAudio) {
            Column(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).card(shape),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Audiotrack, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AudioControls(player)
        } else {
            VideoPlayer(player, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(shape))
        }
        Text(clip.fileName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        val rows = listOf(
            stringResource(R.string.info_source) to "${clip.title} · ${platformLabel(clip.platform)}",
            stringResource(R.string.range) to rangeText(clip),
            stringResource(R.string.format) to clip.format.uppercase() + (clip.height?.let { " · ${it}p" } ?: ""),
            stringResource(R.string.info_size) to formatBytes(clip.sizeBytes),
            stringResource(R.string.info_saved_to) to clip.relativePath.trimEnd('/'),
            stringResource(R.string.info_saved) to "${DateFormat.getMediumDateFormat(context).format(clip.createdAt)} ${DateFormat.getTimeFormat(context).format(clip.createdAt)}",
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            rows.forEachIndexed { i, (k, v) ->
                Row(Modifier.fillMaxWidth().card(segmentShape(i, rows.size)).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.35f))
                    Text(v, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.65f))
                }
            }
        }
        Button(onClick = { ClipIntents.share(context, clip, shareTitle) }, enabled = !clip.missing, shape = LocalStyle.current.button, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Icon(Icons.Filled.Share, null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.share))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { ClipIntents.openWith(context, clip, openTitle) }, enabled = !clip.missing, shape = LocalStyle.current.button, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.open_with))
            }
            FilledTonalButton(onClick = { onCutAgain(clip) }, shape = LocalStyle.current.button, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Filled.ContentCut, null, Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.cut_again))
            }
        }
        Spacer(Modifier.size(24.dp))
    }

    if (deleting && clip != null) {
        DeleteDialog(onDismiss = { deleting = false }) {
            deleting = false
            onBack()
            deleteWithUndo(context, clip, snack)
        }
    }
}

@Composable
private fun rangeText(clip: ClipRecord): String {
    val s = (clip.startMs / 1000).toInt()
    val e = (clip.endMs / 1000).toInt()
    return when {
        s == 0 && e == 0 -> stringResource(R.string.full_video)
        e == 0 -> "${formatClock(s)} – " + stringResource(R.string.to_end)
        else -> "${formatClock(s)} – ${formatClock(e)}"
    }
}

/** Play/pause and a seek bar for audio clips, which have no picture to tap. */
@Composable
private fun AudioControls(player: MokaPlayer) {
    val ui by player.ui.collectAsStateWithLifecycle()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalIconButton(onClick = { player.toggle() }) {
            Icon(
                if (ui.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                stringResource(if (ui.playing) R.string.pause else R.string.play),
            )
        }
        androidx.compose.material3.Slider(
            value = if (ui.durationMs > 0) ui.positionMs.toFloat() / ui.durationMs else 0f,
            onValueChange = { player.seekTo((it * ui.durationMs).toLong()) },
            modifier = Modifier.weight(1f),
        )
        Text(formatClock((ui.positionMs / 1000).toInt()), style = MaterialTheme.typography.labelMedium)
    }
}
