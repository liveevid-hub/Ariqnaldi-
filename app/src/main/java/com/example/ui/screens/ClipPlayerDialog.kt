package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.media.SrtGenerator
import com.example.data.model.AspectRatioOption
import com.example.data.model.AutoClipConfig
import com.example.data.model.GeneratedClip
import com.example.ui.components.CompactMetricPill
import com.example.ui.components.StyledSubtitleText
import com.example.ui.components.ThumbnailArtwork
import com.example.ui.components.WatermarkOverlayBadge
import com.example.ui.theme.CoralAmber
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StudioViolet
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun ClipPlayerDialog(
    clip: GeneratedClip,
    config: AutoClipConfig,
    onDismiss: () -> Unit,
    onShareClip: () -> Unit,
    onShareSrt: () -> Unit,
) {
    val durationSec = (clip.endSec - clip.startSec).coerceAtLeast(5)
    var isPlaying by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var showRawSrt by remember { mutableStateOf(false) }

    val localPlayableFile = remember(clip.exportedVideoPath) {
        clip.exportedVideoPath?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
    }
    val hasRealVideo = localPlayableFile != null || !clip.sourceLocalVideoUri.isNullOrBlank()

    // Extract subtitle lines cleanly from SRT
    val captionLines = remember(clip.srtContent) {
        clip.srtContent
            .split("\n\n")
            .mapNotNull { block ->
                val lines = block.lines().filter { it.isNotBlank() }
                if (lines.size >= 3) lines.drop(2).joinToString(" ") else null
            }
            .ifEmpty { listOf("[Sampel AI] Aktifkan Firebase untuk transkrip otomatis penuh.") }
    }

    LaunchedEffect(isPlaying, durationSec) {
        while (isPlaying) {
            delay(1000L)
            elapsedSec = (elapsedSec + 1) % durationSec
        }
    }

    val activeCaption = captionLines[(elapsedSec / 4) % captionLines.size]
    val previewRatio = when (clip.aspectRatio) {
        AspectRatioOption.VERTICAL_9_16 -> 0.85f
        AspectRatioOption.SQUARE_1_1 -> 1f
        AspectRatioOption.LANDSCAPE_16_9 -> 16f / 9f
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = clip.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = clip.filename,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Tutup player")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(previewRatio)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black),
                ) {
                    if (hasRealVideo) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val targetUri = localPlayableFile?.let { Uri.fromFile(it) }
                                        ?: Uri.parse(clip.sourceLocalVideoUri)
                                    setVideoURI(targetUri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        if (localPlayableFile == null) {
                                            seekTo(clip.startSec * 1000)
                                        }
                                        if (isPlaying) start()
                                    }
                                }
                            },
                            update = { vv ->
                                if (isPlaying && !vv.isPlaying) vv.start()
                                if (!isPlaying && vv.isPlaying) vv.pause()
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        ThumbnailArtwork(
                            thumbnailUrl = clip.thumbnailUrl,
                            localThumbPath = clip.localThumbPath,
                            contentDescription = clip.title,
                            verticalFallback = clip.aspectRatio == AspectRatioOption.VERTICAL_9_16,
                        )
                    }

                    if (config.watermarkEnabled) {
                        WatermarkOverlayBadge(
                            watermarkUri = config.watermarkUri,
                            position = config.watermarkPosition,
                            opacity = config.watermarkOpacity,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (config.subtitleEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(14.dp),
                        ) {
                            StyledSubtitleText(
                                text = activeCaption,
                                config = config,
                                activeWordIndex = elapsedSec % 4,
                            )
                        }
                    }

                    CompactMetricPill(
                        text = if (hasRealVideo) "REAL VIDEO" else "PREVIEW STUDIO",
                        color = if (hasRealVideo) MaterialTheme.colorScheme.primary else CoralAmber,
                        containerColor = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                    )
                }

                LinearProgressIndicator(
                    progress = { (elapsedSec.toFloat() / durationSec).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${SrtGenerator.formatDuration(clip.startSec + elapsedSec)} / ${SrtGenerator.formatDuration(clip.endSec)}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CompactMetricPill(text = "Skor ${clip.score}%", color = CoralAmber)
                        CompactMetricPill(text = "${clip.aspectRatio.label} • ${clip.resolution.shortLabel}")
                    }
                }

                Text(
                    text = clip.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (showRawSrt) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    ) {
                        Text(
                            text = clip.srtContent,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = StudioViolet,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause" else "Play")
                    }
                    OutlinedButton(
                        onClick = { showRawSrt = !showRawSrt },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.ClosedCaption, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showRawSrt) "Tutup SRT" else "Lihat SRT")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onShareSrt,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Export .SRT")
                    }
                    Button(
                        onClick = onShareClip,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (clip.exportedVideoPath != null) "Bagikan MP4" else "Unduh / Share")
                    }
                }
            }
        }
    }
}
