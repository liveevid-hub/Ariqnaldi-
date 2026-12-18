package com.example.data.ai

import com.example.data.model.AnalyzedVideo
import com.example.data.model.AutoClipConfig
import com.example.data.model.HighlightCandidate

/**
 * Abstraction for AI highlight detection & auto-caption transcription.
 * Currently backed by [LocalSampleAiRepository] because Firebase AI Logic
 * was not enabled during setup. Connect a Firebase AI Logic implementation here
 * once Firebase is enabled.
 */
interface AiRepository {
    val isCloudAiEnabled: Boolean
    val engineLabel: String

    suspend fun detectHighlightsAndCaptions(
        video: AnalyzedVideo,
        config: AutoClipConfig,
    ): List<HighlightCandidate>
}
