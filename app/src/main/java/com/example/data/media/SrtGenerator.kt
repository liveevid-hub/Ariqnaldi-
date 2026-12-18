package com.example.data.media

import com.example.data.model.AutoClipConfig
import com.example.data.model.TranscriptCue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates real `.srt` subtitle files and resolves export filename templates.
 */
object SrtGenerator {

    fun buildSrt(cues: List<TranscriptCue>): String {
        val sb = StringBuilder()
        cues.forEachIndexed { idx, cue ->
            sb.append(idx + 1).append('\n')
            sb.append(formatSrtTimestamp(cue.startMs))
                .append(" --> ")
                .append(formatSrtTimestamp(cue.endMs))
                .append('\n')
            sb.append(cue.text.trim()).append("\n\n")
        }
        return sb.toString().trimEnd() + "\n"
    }

    fun formatSrtTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val millis = clamped % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, minutes, seconds, millis)
    }

    fun formatDuration(sec: Int): String {
        val safe = sec.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun resolveFilename(
        videoTitle: String,
        clipIndex: Int,
        startSec: Int,
        config: AutoClipConfig,
    ): String {
        val safeTitle = videoTitle
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "autoclip" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val ratio = config.aspectRatio.ratioText
        val rawTemplate = config.filenameTemplate.ifBlank { "{judul}_{timestamp}_{ratio}.mp4" }
        val base = rawTemplate
            .replace("{judul}", "${safeTitle}_c$clipIndex")
            .replace("{timestamp}", "${stamp}_${startSec}s")
            .replace("{ratio}", ratio)
        val withoutExt = base.substringBeforeLast('.').ifBlank { "${safeTitle}_c$clipIndex" }
        return "$withoutExt.${config.outputFormat.ext}"
    }

    fun previewTemplate(config: AutoClipConfig): String =
        resolveFilename("podcast_ai_tips", 1, 15, config)
}
