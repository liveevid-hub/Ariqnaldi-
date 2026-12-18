package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.SrtGenerator
import com.example.data.model.AspectRatioOption
import com.example.data.model.GeneratedClip
import com.example.ui.components.AiLocalModeNotice
import com.example.ui.components.CompactMetricPill
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.ThumbnailArtwork
import com.example.ui.state.AutoClipUiState
import com.example.ui.theme.CoralAmber
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StudioViolet

@Composable
fun ResultsScreen(
    uiState: AutoClipUiState,
    onPlayClip: (GeneratedClip) -> Unit,
    onShareClip: (GeneratedClip) -> Unit,
    onShareSrt: (GeneratedClip) -> Unit,
    onExportZip: () -> Unit,
    onEditAgain: () -> Unit,
    onGoDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clips = uiState.currentResults
    val totalMb = clips.sumOf { it.sizeBytes } / (1024.0 * 1024.0)

    if (clips.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudioSectionCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp),
                    )
                    Text(stringResource(R.string.results_empty_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.results_empty_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(onClick = onGoDashboard, modifier = Modifier.height(48.dp)) {
                        Text("Pilih Video di Beranda")
                    }
                }
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 166.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            StudioSectionCard(
                title = uiState.currentResultsTitle.ifBlank { "Hasil Clip" },
                subtitle = "${clips.size} klip • ~${"%.1f".format(totalMb)} MB • ${clips.first().aspectRatio.label} ${clips.first().resolution.shortLabel}",
                accentColor = StatusSuccess,
            ) {
                if (clips.any { it.isPlaceholderAi }) {
                    AiLocalModeNotice()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onExportZip,
                        enabled = !uiState.isExportingZip,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("export_zip_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        if (uiState.isExportingZip) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isExportingZip) "Packing..." else stringResource(R.string.action_download_zip),
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onEditAgain,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_again_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_edit_again), maxLines = 1)
                    }
                }
            }
        }

        items(clips, key = { it.id }) { clip ->
            GeneratedClipGridCard(
                clip = clip,
                onPlay = { onPlayClip(clip) },
                onShare = { onShareClip(clip) },
                onShareSrt = { onShareSrt(clip) },
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun GeneratedClipGridCard(
    clip: GeneratedClip,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onShareSrt: () -> Unit,
) {
    val cardRatio = when (clip.aspectRatio) {
        AspectRatioOption.VERTICAL_9_16 -> 0.72f
        AspectRatioOption.SQUARE_1_1 -> 1f
        AspectRatioOption.LANDSCAPE_16_9 -> 1.45f
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .testTag("result_clip_${clip.clipIndex}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(cardRatio)
                    .background(Color.Black),
            ) {
                ThumbnailArtwork(
                    thumbnailUrl = clip.thumbnailUrl,
                    localThumbPath = clip.localThumbPath,
                    contentDescription = clip.title,
                    verticalFallback = clip.aspectRatio == AspectRatioOption.VERTICAL_9_16,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x55080B10), Color.Transparent, Color(0xCC080B10))
                            )
                        ),
                )

                // Top badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactMetricPill(
                        text = "#${clip.clipIndex}",
                        color = Color.White,
                        containerColor = Color.Black.copy(alpha = 0.65f),
                    )
                    CompactMetricPill(
                        text = "${clip.score}%",
                        color = CoralAmber,
                        containerColor = Color.Black.copy(alpha = 0.72f),
                    )
                }

                // Center Play button
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Putar klip",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }

                // Bottom timestamp
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    CompactMetricPill(
                        text = "${SrtGenerator.formatDuration(clip.startSec)}–${SrtGenerator.formatDuration(clip.endSec)}",
                        color = Color.White,
                        containerColor = Color.Black.copy(alpha = 0.72f),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = clip.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactMetricPill(
                        text = clip.aspectRatio.label,
                        color = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                    CompactMetricPill(
                        text = clip.resolution.shortLabel,
                        color = StatusSuccess,
                        containerColor = StatusSuccess.copy(alpha = 0.14f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onShareSrt) {
                        Icon(
                            imageVector = Icons.Filled.ClosedCaption,
                            contentDescription = "Export SRT",
                            tint = StudioViolet,
                        )
                    }
                    Button(
                        onClick = onShare,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (clip.exportedVideoPath != null) "MP4" else "SRT",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}
