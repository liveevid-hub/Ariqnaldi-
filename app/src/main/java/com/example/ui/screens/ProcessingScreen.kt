package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.SrtGenerator
import com.example.data.model.LogLevel
import com.example.data.model.PipelineLogEntry
import com.example.data.model.PipelineStage
import com.example.data.model.StageStatus
import com.example.ui.components.AiLocalModeNotice
import com.example.ui.components.CompactMetricPill
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.SubtitlePreviewBox
import com.example.ui.components.WaveformTimeline
import com.example.ui.state.AutoClipUiState
import com.example.ui.theme.CoralAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StudioViolet

@Composable
fun ProcessingScreen(
    uiState: AutoClipUiState,
    onTogglePause: () -> Unit,
    onCancel: () -> Unit,
    onResumeFromStage: (PipelineStage) -> Unit,
    onClearLogs: () -> Unit,
    onGoDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = uiState.pipelineState
    val clipboard = LocalClipboardManager.current
    val logListState = rememberLazyListState()

    LaunchedEffect(state.logs.size) {
        if (state.logs.isNotEmpty()) {
            logListState.animateScrollToItem(state.logs.lastIndex)
        }
    }

    val animatedOverall by animateFloatAsState(
        targetValue = state.overallProgress,
        label = "overall_progress",
    )

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Processing Queue", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = when {
                                state.isPaused -> "Pipeline dijeda • siap dilanjutkan"
                                state.isRunning -> "Tahap aktif: ${state.activeStage?.label ?: "Init"}"
                                state.isCompleted -> "Selesai • ${state.detectedClipsCount} klip siap"
                                state.isCancelled -> "Dibatalkan • dapat dilanjutkan kembali"
                                state.hasFailed -> "Gagal di tahap ${state.failedStage?.label ?: "-"}"
                                else -> "Menunggu video untuk diproses"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CompactMetricPill(
                        text = "${(animatedOverall * 100).toInt()}%",
                        color = if (state.isCompleted) StatusSuccess else MaterialTheme.colorScheme.primary,
                        containerColor = if (state.isCompleted) {
                            StatusSuccess.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                    )
                }
            }

            if (!uiState.isCloudAiEnabled) {
                item { AiLocalModeNotice() }
            }

            if (!state.isRunning && !state.isCompleted && !state.isCancelled && !state.hasFailed && state.logs.isEmpty()) {
                item {
                    StudioSectionCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HourglassTop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = stringResource(R.string.processing_idle_title),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(R.string.processing_idle_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = onGoDashboard, modifier = Modifier.height(48.dp)) {
                                Text("Kembali ke Beranda")
                            }
                        }
                    }
                }
            } else {
                // Real-time preview card
                item {
                    StudioSectionCard(
                        title = "Preview Real-Time",
                        subtitle = uiState.analyzedVideo?.title ?: "AutoClip Studio Pipeline",
                        icon = Icons.Filled.PlayArrow,
                        accentColor = CoralAmber,
                    ) {
                        SubtitlePreviewBox(
                            config = uiState.config,
                            captionText = state.currentPreviewCaption.ifBlank {
                                if (state.activeStage != null) "Memproses tahap ${state.activeStage.label}..." else "Pipeline siap"
                            },
                            thumbnailUrl = uiState.analyzedVideo?.thumbnailUrl,
                            localThumbPath = uiState.analyzedVideo?.localThumbPath,
                            highlightWordIndex = ((state.overallProgress * 10).toInt()) % 4,
                        )
                        WaveformTimeline(
                            samples = uiState.analyzedVideo?.loudnessCurve.orEmpty(),
                            progressFraction = animatedOverall,
                        )
                        LinearProgressIndicator(
                            progress = { animatedOverall },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (state.isCompleted) StatusSuccess else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )

                        // Controls: Pause/Resume, Cancel, Retry
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (state.isRunning) {
                                OutlinedButton(
                                    onClick = onTogglePause,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pipeline_pause_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (state.isPaused) stringResource(R.string.action_resume) else stringResource(R.string.action_pause))
                                }
                                Button(
                                    onClick = onCancel,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pipeline_cancel_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusError.copy(alpha = 0.2f),
                                        contentColor = StatusError,
                                    ),
                                ) {
                                    Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_cancel))
                                }
                            } else if (state.isCancelled || state.hasFailed) {
                                val resumeStage = state.failedStage ?: PipelineStage.DOWNLOAD
                                Button(
                                    onClick = { onResumeFromStage(resumeStage) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("pipeline_resume_stage_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralAmber, contentColor = Color.Black),
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lanjutkan dari Tahap ${resumeStage.label}")
                                }
                            }
                        }
                    }
                }

                // 7-Stage Pipeline Progress
                item {
                    StudioSectionCard(
                        title = "Progress 7 Tahap Pipeline",
                        subtitle = "Resumable jika gagal atau dibatalkan di tengah jalan",
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PipelineStage.entries.forEach { stage ->
                                PipelineStageRow(
                                    stage = stage,
                                    status = state.stageStatus[stage] ?: StageStatus.PENDING,
                                    progress = state.stageProgress[stage] ?: 0f,
                                )
                            }
                        }
                    }
                }

                // Verbose Log Console
                item {
                    StudioSectionCard(
                        title = "Log Console (Verbose)",
                        subtitle = "${state.logs.size} baris log",
                        icon = Icons.Filled.Terminal,
                        trailing = {
                            Row {
                                IconButton(
                                    onClick = {
                                        val full = state.logs.joinToString("\n") {
                                            "[${it.timestamp}] [${it.level.tag}] ${it.message}"
                                        }
                                        clipboard.setText(AnnotatedString(full))
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Salin log",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = onClearLogs) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteSweep,
                                        contentDescription = "Bersihkan log",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF05070B))
                                .padding(10.dp),
                        ) {
                            LazyColumn(
                                state = logListState,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                items(state.logs, key = { it.id }) { entry ->
                                    LogConsoleLine(entry = entry)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PipelineStageRow(
    stage: PipelineStage,
    status: StageStatus,
    progress: Float,
) {
    val accent = when (status) {
        StageStatus.DONE -> StatusSuccess
        StageStatus.RUNNING -> MaterialTheme.colorScheme.primary
        StageStatus.PAUSED -> StatusWarning
        StageStatus.FAILED -> StatusError
        StageStatus.SKIPPED -> MaterialTheme.colorScheme.outline
        StageStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, if (status == StageStatus.RUNNING) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (status) {
                            StageStatus.DONE -> Icon(Icons.Filled.CheckCircle, null, tint = accent, modifier = Modifier.size(16.dp))
                            StageStatus.FAILED -> Icon(Icons.Filled.ErrorOutline, null, tint = accent, modifier = Modifier.size(16.dp))
                            StageStatus.RUNNING -> CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = accent,
                            )
                            else -> Text(
                                text = "${stage.stepIndex + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                        }
                    }
                    Column {
                        Text(stage.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stage.commandHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = when (status) {
                        StageStatus.DONE -> "100%"
                        StageStatus.SKIPPED -> "SKIP"
                        StageStatus.PAUSED -> "PAUSE"
                        StageStatus.FAILED -> "STOP"
                        else -> "${(progress * 100).toInt()}%"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            LinearProgressIndicator(
                progress = { if (status == StageStatus.DONE || status == StageStatus.SKIPPED) 1f else progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.background,
            )
        }
    }
}

@Composable
private fun LogConsoleLine(entry: PipelineLogEntry) {
    val color = when (entry.level) {
        LogLevel.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
        LogLevel.FFMPEG -> MaterialTheme.colorScheme.primary
        LogLevel.AI -> CoralAmber
        LogLevel.SRT -> StudioViolet
        LogLevel.WARN -> StatusWarning
        LogLevel.ERROR -> StatusError
        LogLevel.DONE -> StatusSuccess
    }
    Text(
        text = "${entry.timestamp} [${entry.level.tag}] ${entry.message}",
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
        color = color,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
