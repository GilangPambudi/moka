@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import android.graphics.BitmapFactory
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pambudi.moka.R
import dev.pambudi.moka.data.ClipRecord
import dev.pambudi.moka.data.JobRecord
import dev.pambudi.moka.data.JobState
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.engine.Downloads
import dev.pambudi.moka.engine.Notifier
import dev.pambudi.moka.engine.Saver
import dev.pambudi.moka.ui.EmptyState
import dev.pambudi.moka.ui.LocalNavBarSpace
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.ScreenHeader
import dev.pambudi.moka.ui.SectionTitle
import dev.pambudi.moka.ui.StatusPill
import dev.pambudi.moka.ui.TabInsets
import dev.pambudi.moka.ui.Tone
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.formatBytes
import dev.pambudi.moka.ui.formatClock
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStyle
import dev.pambudi.moka.util.ClipIntents
import dev.pambudi.moka.util.Platform
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Filter { ALL, VIDEO, AUDIO }

/** What History rows can do; Cut again and details live in AppRoot. */
data class HistoryActions(val open: (Long) -> Unit, val cutAgain: (ClipRecord) -> Unit, val start: () -> Unit)

@Composable
fun HistoryScreen(actions: HistoryActions) {
    val context = LocalContext.current
    val snack = LocalSnack.current
    val data by Library.data.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf(Filter.ALL) }
    var deleting by remember { mutableStateOf<ClipRecord?>(null) }

    // FR-40: mark clips whose file was removed from the gallery.
    LaunchedEffect(data.clips.size) {
        withContext(Dispatchers.IO) {
            data.clips.forEach { c ->
                val gone = !Saver.exists(context, c.mediaUri)
                if (gone != c.missing) Library.updateClip(c.id) { it.copy(missing = gone) }
            }
        }
    }

    val clips = data.clips
    val shown = when (filter) {
        Filter.ALL -> clips
        Filter.VIDEO -> clips.filter { !it.isAudio }
        Filter.AUDIO -> clips.filter { it.isAudio }
    }
    val jobs = data.jobs.filter { it.state.waiting || it.state == JobState.FAILED || it.state == JobState.INTERRUPTED }.sortedBy { it.createdAt }

    Scaffold(contentWindowInsets = TabInsets) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ScreenHeader(
                stringResource(R.string.history_title),
                subtitle = if (clips.isEmpty()) null else stringResource(R.string.history_sub, clips.size, formatBytes(clips.filterNot { it.missing }.sumOf { it.sizeBytes })),
            )
            if (clips.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Filter.ALL to stringResource(R.string.filter_all, clips.size),
                        Filter.VIDEO to stringResource(R.string.filter_video, clips.count { !it.isAudio }),
                        Filter.AUDIO to stringResource(R.string.filter_audio, clips.count { it.isAudio }),
                    ).forEach { (f, label) ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(label) },
                            leadingIcon = if (filter == f) {
                                { Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            if (jobs.isNotEmpty()) {
                SectionTitle(stringResource(R.string.in_progress))
                jobs.forEachIndexed { i, job -> JobRow(job, segmentShape(i, jobs.size)) }
            }

            if (clips.isEmpty() && jobs.isEmpty()) {
                EmptyState(Icons.Filled.History, stringResource(R.string.empty_history_title), stringResource(R.string.empty_history_body))
                Button(onClick = actions.start, shape = LocalStyle.current.button, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.ContentCut, null)
                    Text(stringResource(R.string.make_clip), modifier = Modifier.padding(start = 8.dp))
                }
            } else if (shown.isEmpty() && clips.isNotEmpty()) {
                EmptyState(
                    if (filter == Filter.AUDIO) Icons.Filled.Audiotrack else Icons.Filled.History,
                    stringResource(if (filter == Filter.AUDIO) R.string.no_audio else R.string.no_video),
                    stringResource(R.string.empty_filter_body),
                )
            }

            var index = 0
            groups(shown).forEach { (label, items) ->
                SectionTitle(stringResource(label))
                items.forEachIndexed { i, clip ->
                    key(clip.id) {
                        Appear(index++) {
                            ClipRow(clip, segmentShape(i, items.size), actions, onDelete = { deleting = clip })
                        }
                    }
                }
            }
            Spacer(Modifier.size(16.dp + LocalNavBarSpace.current))
        }
    }

    deleting?.let { clip ->
        DeleteDialog(onDismiss = { deleting = null }) {
            deleting = null
            deleteWithUndo(context, clip, snack)
        }
    }
}

/** Removes the row now and the file once the Undo snackbar is gone (FR-38). */
fun deleteWithUndo(context: android.content.Context, clip: ClipRecord, snack: dev.pambudi.moka.ui.Snack?) {
    Library.removeClip(clip.id)
    val finish = {
        if (Library.clip(clip.id) == null) {
            Saver.delete(context, clip.mediaUri)
            clip.thumbnailPath?.let { File(it).delete() }
        }
    }
    if (snack == null) {
        finish()
    } else {
        snack.action(context.getString(R.string.clip_deleted), context.getString(R.string.undo), 5000, onDismiss = finish) {
            Library.restoreClip(clip)
        }
    }
}

@Composable
fun DeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_body)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Rows rise 12 dp and fade in, 40 ms apart. */
@Composable
private fun Appear(index: Int, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = state,
        enter = fadeIn(tween(300, delayMillis = (index * 40).coerceAtMost(400))) +
            slideInVertically(tween(300, delayMillis = (index * 40).coerceAtMost(400))) { 36 },
    ) { content() }
}

private fun groups(clips: List<ClipRecord>): List<Pair<Int, List<ClipRecord>>> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val today = cal.timeInMillis
    val yesterday = today - 24L * 3600 * 1000
    val sorted = clips.sortedByDescending { it.createdAt }
    return listOf(
        R.string.today to sorted.filter { it.createdAt >= today },
        R.string.yesterday to sorted.filter { it.createdAt in yesterday until today },
        R.string.earlier to sorted.filter { it.createdAt < yesterday },
    ).filter { it.second.isNotEmpty() }
}

@Composable
fun Thumb(clip: ClipRecord, width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp) {
    val bitmap by produceState<ImageBitmap?>(null, clip.thumbnailPath) {
        value = withContext(Dispatchers.IO) {
            clip.thumbnailPath?.let { runCatching { BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull() }
        }
    }
    val shape = RoundedCornerShape(if (LocalStyle.current.classic) 6.dp else 12.dp)
    Box(Modifier.size(width, height).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) {
            Image(b, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(if (clip.isAudio) Icons.Filled.Audiotrack else Icons.Filled.ContentCut, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (clip.durationMs > 0) {
            Text(
                formatClock((clip.durationMs / 1000).toInt()),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xB3000000)).padding(horizontal = 4.dp),
            )
        }
    }
}

fun platformLabel(platform: String): String = Platform.entries.firstOrNull { it.name.lowercase() == platform }?.label ?: platform

fun clipMeta(clip: ClipRecord): String = buildList {
    add(platformLabel(clip.platform))
    add(clip.format.uppercase() + (clip.height?.let { " ${it}p" } ?: ""))
    add(formatBytes(clip.sizeBytes))
}.joinToString(" · ")

@Composable
private fun ClipRow(clip: ClipRecord, shape: androidx.compose.ui.graphics.Shape, actions: HistoryActions, onDelete: () -> Unit) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val shareTitle = stringResource(R.string.share)
    val openTitle = stringResource(R.string.open_with)
    Row(
        Modifier
            .fillMaxWidth()
            .card(shape)
            .clickable(enabled = !clip.missing) { actions.open(clip.id) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Thumb(clip, 96.dp, 54.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(clip.fileName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(DateFormat.getTimeFormat(context).format(clip.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (clip.missing) {
                StatusPill(stringResource(R.string.file_missing), Tone.WARN, Icons.Filled.Warning)
            } else {
                Text(clipMeta(clip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (!clip.missing) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.share)) }, leadingIcon = { Icon(Icons.Filled.Share, null) }, onClick = { menu = false; ClipIntents.share(context, clip, shareTitle) })
                    DropdownMenuItem(text = { Text(stringResource(R.string.open_with)) }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, null) }, onClick = { menu = false; ClipIntents.openWith(context, clip, openTitle) })
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.cut_again)) }, leadingIcon = { Icon(Icons.Filled.ContentCut, null) }, onClick = { menu = false; actions.cutAgain(clip) })
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun JobRow(job: JobRecord, shape: androidx.compose.ui.graphics.Shape) {
    val context = LocalContext.current
    val failed = job.state == JobState.FAILED || job.state == JobState.INTERRUPTED
    Row(
        Modifier.fillMaxWidth().card(shape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            when {
                failed -> Icon(stageIcon(job.state), null, tint = MaterialTheme.colorScheme.error)
                job.progress >= 0 -> CircularProgressIndicator(progress = { job.progress }, modifier = Modifier.size(32.dp))
                job.state == JobState.QUEUED -> Icon(stageIcon(job.state), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> CircularProgressIndicator(Modifier.size(32.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text("${job.fileBase}.${job.format}", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (failed) stringResource(errorTitle(job.errorCode ?: "E_ENGINE")) else listOf(stringResource(Notifier.stageLabel(job.state)), jobDetail(job)).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (failed) {
            TextButton(onClick = { Downloads.retry(context, job.id) }) { Text(stringResource(R.string.retry)) }
            IconButton(onClick = { Library.removeJob(job.id) }) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
        } else {
            TextButton(onClick = { Downloads.cancel(context, job.id) }) { Text(stringResource(R.string.cancel)) }
        }
    }
}
