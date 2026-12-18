package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianContainerHighest

/**
 * Custom Canvas loudness & highlight energy waveform visualizer.
 * High-energy peaks light up in Coral Amber while standard audio stays Electric Cyan / Slate.
 */
@Composable
fun WaveformTimeline(
    samples: List<Float>,
    progressFraction: Float = 0f,
    highlightThreshold: Float = 0.68f,
    modifier: Modifier = Modifier,
) {
    val activeSamples = if (samples.isEmpty()) {
        List(40) { idx -> (0.2f + ((idx * 17) % 10) * 0.07f).coerceAtMost(0.95f) }
    } else {
        samples
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
    ) {
        val count = activeSamples.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val centerY = size.height / 2f

        activeSamples.forEachIndexed { i, rawAmp ->
            val amp = rawAmp.coerceIn(0.12f, 1f)
            val x = i * (barWidth + gap)
            val frac = i.toFloat() / maxOf(1, count - 1)
            val barH = size.height * amp * 0.88f
            val isPeak = amp >= highlightThreshold
            val isPassed = frac <= progressFraction

            val barColor = when {
                isPeak && isPassed -> CoralAmber
                isPassed -> ElectricCyan
                isPeak -> CoralAmber.copy(alpha = 0.45f)
                else -> ObsidianContainerHighest
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }

        if (progressFraction in 0.01f..0.99f) {
            val headX = size.width * progressFraction
            drawLine(
                color = Color.White,
                start = Offset(headX, 0f),
                end = Offset(headX, size.height),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
}
