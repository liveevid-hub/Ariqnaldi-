package com.example.data.ai

import com.example.data.model.AnalyzedVideo
import com.example.data.model.AutoClipConfig
import com.example.data.model.ClipMode
import com.example.data.model.HighlightCandidate
import com.example.data.model.Sensitivity
import com.example.data.model.SubtitleLanguage
import com.example.data.model.TranscriptCue
import kotlin.math.max
import kotlin.math.min

/**
 * Local placeholder/sample implementation used when Firebase AI Logic is disabled.
 * All outputs are clearly labeled with `isPlaceholderAi = true` and sample tags.
 */
class LocalSampleAiRepository : AiRepository {
    override val isCloudAiEnabled: Boolean = false
    override val engineLabel: String = "Mode Sampel Lokal (Memerlukan Firebase untuk Gemini AI)"

    override suspend fun detectHighlightsAndCaptions(
        video: AnalyzedVideo,
        config: AutoClipConfig,
    ): List<HighlightCandidate> {
        val totalDur = max(video.durationSec, 30)
        val count = when (config.clipMode) {
            ClipMode.MANUAL -> 1
            ClipMode.FIXED -> {
                val dur = max(config.targetDurationSec, 10)
                (totalDur / dur).coerceIn(1, config.targetClipCount)
            }
            ClipMode.AUTO_AI -> config.targetClipCount.coerceIn(3, 10)
        }

        val targetLen = max(config.targetDurationSec, 10).coerceAtMost(totalDur)
        val overlap = config.overlapSec.coerceIn(0, 5)
        val langIsEn = config.subtitleLanguage == SubtitleLanguage.ENGLISH

        val sampleTitlesId = listOf(
            "[Sampel] Hook Pembuka & Energi Tinggi",
            "[Sampel] Poin Utama Paling Berdampak",
            "[Sampel] Insight Cepat & Reaksi Spontan",
            "[Sampel] Studi Kasus & Bukti Nyata",
            "[Sampel] Tips Praktis Siap Pakai",
            "[Sampel] Momen Lucu / Transisi Cepat",
            "[Sampel] Q&A Favorit Penonton",
            "[Sampel] Kesalahan Umum Yang Sering Terjadi",
            "[Sampel] Rahasia Workflow Kreator",
            "[Sampel] Penutup & Call To Action",
        )

        val sampleTitlesEn = listOf(
            "[Sample] High-Energy Opening Hook",
            "[Sample] Most Impactful Core Takeaway",
            "[Sample] Quick Insight & Spontaneous Reaction",
            "[Sample] Case Study & Proof Point",
            "[Sample] Actionable Creator Tip",
            "[Sample] Fast Transition Moment",
            "[Sample] Top Audience Question",
            "[Sample] Common Mistake To Avoid",
            "[Sample] Behind-The-Scenes Workflow",
            "[Sample] Strong Closing & CTA",
        )

        val sampleLinesId = listOf(
            "[Sampel AI] Ini bagian paling penting yang sering dilewatkan kreator.",
            "[Sampel AI] Perhatikan perubahan ritme dan energi suara di momen ini.",
            "[Sampel AI] Aktifkan Firebase AI Logic untuk transkripsi otomatis penuh.",
            "[Sampel AI] Strategi ini bikin retensi penonton naik drastis di 3 detik pertama.",
            "[Sampel AI] Simpan klip ini dan ubah aspect ratio ke 9:16 untuk Reels & Shorts.",
            "[Sampel AI] Hasil paling konsisten muncul saat hook dan caption tampil selaras.",
        )

        val sampleLinesEn = listOf(
            "[Sample AI] Here is the key moment most creators completely miss.",
            "[Sample AI] Notice the vocal energy spike and pacing shift right here.",
            "[Sample AI] Enable Firebase AI Logic for full automatic Gemini transcription.",
            "[Sample AI] This framing boosts 3-second viewer retention on short-form feeds.",
            "[Sample AI] Export in 9:16 vertical format for TikTok, Reels, and YouTube Shorts.",
            "[Sample AI] Strongest results happen when captions stay synced with the hook.",
        )

        val keywordPool = if (langIsEn) {
            listOf(
                listOf("hook", "viral", "energy"),
                listOf("insight", "growth", "strategy"),
                listOf("workflow", "creator", "tips"),
                listOf("retention", "pacing", "edit"),
                listOf("shorts", "reels", "audio"),
            )
        } else {
            listOf(
                listOf("hook", "viral", "highlight"),
                listOf("strategi", "retensi", "insight"),
                listOf("kreator", "editing", "workflow"),
                listOf("shorts", "reels", "tiktok"),
                listOf("caption", "audio", "momen"),
            )
        }

        val sensitivityBonus = when (config.sensitivity) {
            Sensitivity.LOW -> -4
            Sensitivity.MEDIUM -> 0
            Sensitivity.HIGH -> 5
        }

        if (config.clipMode == ClipMode.MANUAL) {
            val start = config.manualStartSec.coerceIn(0, max(totalDur - 5, 0))
            val end = config.manualEndSec.coerceIn(start + 5, totalDur)
            val cues = buildSampleCues(end - start, if (langIsEn) sampleLinesEn else sampleLinesId)
            return listOf(
                HighlightCandidate(
                    index = 1,
                    title = if (langIsEn) "[Sample] Manual Range Clip" else "[Sampel] Klip Rentang Manual",
                    startSec = start,
                    endSec = end,
                    score = (88 + sensitivityBonus).coerceIn(70, 99),
                    reason = "Dipilih secara manual (${formatShortSec(start)}–${formatShortSec(end)}) • Transkrip sampel lokal",
                    keywords = keywordPool.first(),
                    cues = cues,
                    isPlaceholderAi = true,
                )
            )
        }

        val step = if (count <= 1) targetLen else max(1, (totalDur - targetLen) / (count - 1))
        val titles = if (langIsEn) sampleTitlesEn else sampleTitlesId
        val lines = if (langIsEn) sampleLinesEn else sampleLinesId

        return (0 until count).map { i ->
            val rawStart = when (config.clipMode) {
                ClipMode.FIXED -> max(0, i * targetLen - if (i > 0) overlap else 0)
                else -> min(max(0, totalDur - targetLen), i * step - if (i > 0) overlap / 2 else 0)
            }
            val start = rawStart.coerceIn(0, max(totalDur - 5, 0))
            val end = (start + targetLen).coerceAtMost(totalDur)
            val curveScore = computeCurveScore(video.loudnessCurve, start, end, totalDur)
            val finalScore = (curveScore + sensitivityBonus - (i % 3) * 2).coerceIn(72, 98)

            HighlightCandidate(
                index = i + 1,
                title = titles[i % titles.size],
                startSec = start,
                endSec = max(start + 5, end),
                score = finalScore,
                reason = if (config.clipMode == ClipMode.FIXED) {
                    "Potong tetap ${targetLen}d (sampel transkrip lokal)"
                } else {
                    "Puncak energi audio + sampel keyword (${config.sensitivity.label})"
                },
                keywords = keywordPool[i % keywordPool.size],
                cues = buildSampleCues(max(start + 5, end) - start, lines.drop(i % 2) + lines.take(i % 2)),
                isPlaceholderAi = true,
            )
        }
    }

    private fun computeCurveScore(
        curve: List<Float>,
        startSec: Int,
        endSec: Int,
        totalSec: Int,
    ): Int {
        if (curve.isEmpty() || totalSec <= 0) return 89
        val sIdx = ((startSec.toFloat() / totalSec) * curve.size).toInt().coerceIn(0, curve.lastIndex)
        val eIdx = ((endSec.toFloat() / totalSec) * curve.size).toInt().coerceIn(sIdx, curve.lastIndex)
        val slice = curve.subList(sIdx, eIdx + 1)
        val avg = slice.average().toFloat()
        val peak = slice.maxOrNull() ?: avg
        return (74 + ((avg * 0.5f + peak * 0.5f) * 22f)).toInt().coerceIn(76, 97)
    }

    private fun buildSampleCues(durationSec: Int, pool: List<String>): List<TranscriptCue> {
        val cueCount = (durationSec / 5).coerceIn(2, 6)
        val cueDurMs = (durationSec * 1000L) / cueCount
        return (0 until cueCount).map { idx ->
            val startMs = idx * cueDurMs
            val endMs = if (idx == cueCount - 1) durationSec * 1000L else (idx + 1) * cueDurMs - 150L
            TranscriptCue(
                index = idx + 1,
                startMs = startMs,
                endMs = max(startMs + 800L, endMs),
                text = pool[idx % pool.size],
            )
        }
    }

    private fun formatShortSec(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)
}
