@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.pambudi.moka.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.pambudi.moka.R
import dev.pambudi.moka.data.JobRecord
import dev.pambudi.moka.data.JobState
import dev.pambudi.moka.data.Library
import dev.pambudi.moka.engine.Downloads
import dev.pambudi.moka.engine.Notifier
import dev.pambudi.moka.engine.Saver
import dev.pambudi.moka.ui.LocalSnack
import dev.pambudi.moka.ui.card
import dev.pambudi.moka.ui.formatBytes
import dev.pambudi.moka.ui.segmentShape
import dev.pambudi.moka.ui.theme.LocalStatusColors
import dev.pambudi.moka.ui.theme.LocalStyle
import kotlinx.coroutines.delay

fun stageIcon(state: JobState): ImageVector = when (state) {
    JobState.QUEUED -> Icons.Filled.HourglassTop
    JobState.CUTTING -> Icons.Filled.ContentCut
    JobState.CONVERTING -> Icons.Filled.GraphicEq
    JobState.SAVING -> Icons.Filled.SaveAlt
    JobState.DONE -> Icons.Filled.CheckCircle
    JobState.FAILED, JobState.INTERRUPTED -> Icons.Filled.ErrorOutline
    else -> Icons.Filled.Download
}

/** "34% · 6.2 MB/s · 8 s left" */
@Composable
fun jobDetail(job: JobRecord): String = buildList {
    if (job.progress >= 0) add("${(job.progress * 100).toInt()}%")
    if (job.speed > 0) add("${formatBytes(job.speed)}/s")
    if (job.etaSec > 0) add(stringResource(R.string.seconds_left, job.etaSec.toInt()))
}.joinToString(" · ")

@Composable
fun JobProgress(job: JobRecord) {
    val classic = LocalStyle.current.classic
    if (job.progress >= 0) {
        if (classic) {
            LinearProgressIndicator(progress = { job.progress }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearWavyProgressIndicator(progress = { job.progress }, modifier = Modifier.fillMaxWidth())
        }
    } else if (classic) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
    } else {
        LinearWavyProgressIndicator(Modifier.fillMaxWidth())
    }
}

/**
 * The job started from the editor (K3): stage, progress and Cancel; "Saved" for 1.5 s when done
 * with a snackbar to play the file; the error with Retry when it fails.
 */
@Composable
fun JobCard(job: JobRecord?, actions: ClipActions?) {
    val context = LocalContext.current
    val snack = LocalSnack.current
    val status = LocalStatusColors.current
    var showDone by remember(job?.id) { mutableStateOf(false) }
    val savedText = job?.clipId?.let { Library.clip(it) }?.fileName.orEmpty()
    val saved = stringResource(R.string.saved, savedText)
    val play = stringResource(R.string.play)
    val cancelled = stringResource(R.string.download_cancelled)
    LaunchedEffect(job?.id, job?.state) {
        when (job?.state) {
            JobState.DONE -> {
                showDone = true
                val clip = job.clipId?.let { Library.clip(it) }
                if (clip != null) {
                    snack?.action(saved, play, 8000) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(clip.mediaUri), Saver.mimeOf(clip.format))
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                            )
                        }
                    }
                }
                delay(1500)
                showDone = false
                ClipSession.forgetJob()
            }
            JobState.CANCELLED -> {
                snack?.show(cancelled)
                ClipSession.forgetJob()
            }
            else -> Unit
        }
    }
    val visible = job != null && (job.state.waiting || job.state == JobState.FAILED || job.state == JobState.INTERRUPTED || showDone)
    AnimatedVisibility(visible, enter = slideInVertically { -it / 4 } + expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        if (job == null) return@AnimatedVisibility
        val failed = job.state == JobState.FAILED || job.state == JobState.INTERRUPTED
        val bg = when {
            job.state == JobState.DONE -> status.goodContainer
            failed -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        }
        val fg = when {
            job.state == JobState.DONE -> status.onGoodContainer
            failed -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurface
        }
        Column(
            Modifier.fillMaxWidth().card(segmentShape(0, 1), bg).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(stageIcon(job.state), null, tint = fg)
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            job.state == JobState.DONE -> stringResource(R.string.saved_short)
                            failed -> stringResource(errorTitle(job.errorCode ?: "E_ENGINE"))
                            else -> stringResource(Notifier.stageLabel(job.state))
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                    )
                    val detail = if (failed) stringResource(errorBody(job.errorCode ?: "E_ENGINE")) else jobDetail(job)
                    if (detail.isNotBlank()) {
                        Text(detail, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                when {
                    job.state.waiting -> TextButton(onClick = { Downloads.cancel(context, job.id) }) { Text(stringResource(R.string.cancel)) }
                    failed -> FilledTonalButton(onClick = { Downloads.retry(context, job.id) }, shape = LocalStyle.current.button) { Text(stringResource(R.string.retry)) }
                    else -> Unit
                }
            }
            if (job.state.waiting) JobProgress(job)
            if (failed && job.errorCode == "E_LOGIN_REQUIRED" && actions != null) {
                TextButton(onClick = actions.openInstagram) { Text(stringResource(R.string.sign_in)) }
            }
        }
    }
}
