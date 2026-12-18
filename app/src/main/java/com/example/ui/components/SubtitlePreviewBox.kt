package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AspectRatioOption
import com.example.data.model.AutoClipConfig
import com.example.data.model.SubtitleFont
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyle
import com.example.data.model.WatermarkPosition
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Live WYSIWYG preview of Subtitle style (Classic / Bold / KTV Highlight),
 * aspect ratio, position, font, color, and Watermark overlay.
 */
@Composable
fun SubtitlePreviewBox(
    config: AutoClipConfig,
    captionText: String,
    thumbnailUrl: String? = null,
    localThumbPath: String? = null,
    highlightWordIndex: Int = 1,
    modifier: Modifier = Modifier,
) {
    val ratio = when (config.aspectRatio) {
        AspectRatioOption.LANDSCAPE_16_9 -> 16f / 9f
        AspectRatioOption.SQUARE_1_1 -> 1f
        AspectRatioOption.VERTICAL_9_16 -> 16f / 11f // Compact preview frame for Settings scroll comfort
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black),
    ) {
        ThumbnailArtwork(
            thumbnailUrl = thumbnailUrl,
            localThumbPath = localThumbPath,
            contentDescription = "Preview subtitle dan aspect ratio",
            verticalFallback = config.aspectRatio == AspectRatioOption.VERTICAL_9_16,
        )

        // Subtle dark scrim for legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f)),
        )

        // Aspect ratio indicator pill
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        ) {
            Text(
                text = "${config.aspectRatio.label} • ${config.outputResolution.shortLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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

        if (config.subtitleEnabled && captionText.isNotBlank()) {
            val align = when (config.subtitlePosition) {
                SubtitlePosition.TOP -> Alignment.TopCenter
                SubtitlePosition.CENTER -> Alignment.Center
                SubtitlePosition.BOTTOM -> Alignment.BottomCenter
            }
            Box(
                modifier = Modifier
                    .align(align)
                    .padding(horizontal = 16.dp, vertical = if (config.subtitlePosition == SubtitlePosition.TOP) 34.dp else 18.dp),
            ) {
                StyledSubtitleText(
                    text = captionText,
                    config = config,
                    activeWordIndex = highlightWordIndex,
                )
            }
        }
    }
}

@Composable
fun StyledSubtitleText(
    text: String,
    config: AutoClipConfig,
    activeWordIndex: Int = 1,
    modifier: Modifier = Modifier,
) {
    val fontFamily = when (config.subtitleFont) {
        SubtitleFont.SPACE_GROTESK -> SpaceGroteskFontFamily
        SubtitleFont.INTER -> InterFontFamily
        SubtitleFont.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        SubtitleFont.BOLD_SANS -> SpaceGroteskFontFamily
    }
    val textColor = Color(config.subtitleTextColorHex)
    val bgColor = if (config.subtitleStyle == SubtitleStyle.BOLD) {
        Color.Black.copy(alpha = 0.35f)
    } else {
        Color(config.subtitleBgColorHex)
    }
    val fontSize = (config.subtitleFontSizeSp * 0.78f).coerceIn(12f, 24f).sp
    val fontWeight = when (config.subtitleStyle) {
        SubtitleStyle.CLASSIC -> FontWeight.Medium
        SubtitleStyle.BOLD -> FontWeight.ExtraBold
        SubtitleStyle.KTV_HIGHLIGHT -> FontWeight.Bold
    }

    val displayText = if (config.subtitleStyle == SubtitleStyle.KTV_HIGHLIGHT) {
        val words = text.split(" ").filter { it.isNotBlank() }
        buildAnnotatedString {
            words.forEachIndexed { idx, word ->
                if (idx == activeWordIndex.coerceIn(0, maxOf(0, words.lastIndex))) {
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF080B10),
                            background = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    ) {
                        append(" $word ")
                    }
                } else {
                    withStyle(SpanStyle(color = textColor)) {
                        append("$word ")
                    }
                }
            }
        }
    } else {
        buildAnnotatedString { append(text) }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = displayText,
            color = textColor,
            fontFamily = fontFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            textAlign = TextAlign.Center,
            lineHeight = fontSize * 1.25f,
        )
    }
}

@Composable
fun WatermarkOverlayBadge(
    watermarkUri: String?,
    position: WatermarkPosition,
    opacity: Float,
    modifier: Modifier = Modifier,
) {
    val alignment = when (position) {
        WatermarkPosition.TOP_LEFT -> Alignment.TopStart
        WatermarkPosition.TOP_RIGHT -> Alignment.TopEnd
        WatermarkPosition.CENTER -> Alignment.Center
        WatermarkPosition.BOTTOM_LEFT -> Alignment.BottomStart
        WatermarkPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
    }
    Box(modifier = modifier.padding(12.dp)) {
        Box(
            modifier = Modifier
                .align(alignment)
                .alpha(opacity.coerceIn(0.15f, 1f)),
        ) {
            if (!watermarkUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(watermarkUri),
                    contentDescription = "Watermark logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "AUTOCLIP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
