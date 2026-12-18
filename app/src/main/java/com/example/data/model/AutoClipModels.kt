package com.example.data.model

import java.util.UUID

enum class AppTab(val label: String) {
    DASHBOARD("Beranda"),
    SETTINGS("Settings"),
    PROCESS("Proses"),
    RESULTS("Hasil"),
}

enum class VideoPlatform(val label: String, val badge: String) {
    AUTO("Auto Detect", "AUTO"),
    YOUTUBE("YouTube", "YT"),
    TIKTOK("TikTok", "TT"),
    INSTAGRAM("Instagram", "IG"),
    LOCAL("Video Lokal", "FILE"),
}

enum class DownloadQuality(val label: String) {
    P720("720p HD"),
    P1080("1080p Full HD"),
    BEST("Best Available"),
}

enum class MediaDownloadMode(val label: String) {
    VIDEO_AND_AUDIO("Video + Audio"),
    AUDIO_ONLY("Audio Saja"),
}

enum class ClipMode(val label: String, val desc: String) {
    AUTO_AI("Auto (AI Highlight)", "Deteksi otomatis puncak audio, scene change & kata kunci"),
    MANUAL("Manual Timestamp", "Masukkan rentang start–end sendiri"),
    FIXED("Fixed Duration", "Potong merata tiap durasi tetap"),
}

enum class Sensitivity(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

enum class SubtitleLanguage(val label: String, val code: String) {
    INDONESIA("Indonesia", "id"),
    ENGLISH("English", "en"),
    AUTO("Auto Detect", "auto"),
}

enum class SubtitleFont(val label: String) {
    SPACE_GROTESK("Space Grotesk"),
    INTER("Inter"),
    JETBRAINS_MONO("JetBrains Mono"),
    BOLD_SANS("Sans Heavy"),
}

enum class SubtitlePosition(val label: String) {
    TOP("Top"),
    CENTER("Center"),
    BOTTOM("Bottom"),
}

enum class SubtitleStyle(val label: String, val desc: String) {
    CLASSIC("Classic", "Teks bersih dengan kotak latar"),
    BOLD("Bold", "Huruf tebal beroutline kontras"),
    KTV_HIGHLIGHT("KTV Highlight", "Sorotan kata aktif bergaya karaoke"),
}

enum class SubtitleOutputFormat(val label: String) {
    BURN_IN("Burn-in (Hardcoded)"),
    SOFT_SUB("Soft-sub (.srt)"),
}

enum class AspectRatioOption(val label: String, val ratioText: String, val widthWeight: Float, val heightWeight: Float, val useCase: String) {
    LANDSCAPE_16_9("16:9", "16x9", 16f, 9f, "YouTube Landscape"),
    VERTICAL_9_16("9:16", "9x16", 9f, 16f, "TikTok / Reels / Shorts"),
    SQUARE_1_1("1:1", "1x1", 1f, 1f, "Instagram Feed"),
}

enum class OutputResolution(val label: String, val shortLabel: String) {
    HD_720("720p HD", "720p"),
    FHD_1080("1080p HD", "1080p"),
    UHD_4K("4K Ultra HD", "4K"),
}

enum class OutputFormat(val label: String, val ext: String) {
    MP4("MP4 (H.264)", "mp4"),
    MOV("MOV (QuickTime)", "mov"),
}

enum class BitrateMode(val label: String) {
    AUTO("Auto"),
    HIGH_8M("High (8 Mbps)"),
    CUSTOM("Custom"),
}

enum class FramerateOption(val label: String, val fps: Int) {
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60),
}

enum class VerticalFitMode(val label: String) {
    BLUR_BACKGROUND("Background Blur"),
    CROP_CENTER("Smart Crop"),
    BLACK_PADDING("Letterbox Padding"),
}

enum class WatermarkPosition(val label: String) {
    TOP_LEFT("Kiri Atas"),
    TOP_RIGHT("Kanan Atas"),
    CENTER("Tengah"),
    BOTTOM_LEFT("Kiri Bawah"),
    BOTTOM_RIGHT("Kanan Bawah"),
}

enum class HardwareAccel(val label: String) {
    CPU("CPU (x264)"),
    GPU_NVENC("GPU / HW Encoder"),
}

enum class PipelineStage(val stepIndex: Int, val label: String, val commandHint: String) {
    DOWNLOAD(0, "Download", "yt-dlp fetch source"),
    ANALYZE(1, "Analyze", "ffprobe & waveform"),
    TRANSCRIBE(2, "Transcribe", "auto-caption → .srt"),
    DETECT(3, "Detect", "highlight scoring"),
    CUT(4, "Cut", "media trim segments"),
    SUBTITLE(5, "Subtitle", "SRT / burn-in overlay"),
    EXPORT(6, "Export", "encode & save DB"),
}

enum class StageStatus {
    PENDING,
    RUNNING,
    PAUSED,
    DONE,
    FAILED,
    SKIPPED,
}

enum class LogLevel(val tag: String) {
    INFO("INFO"),
    FFMPEG("FFMPEG"),
    AI("AI"),
    SRT("SRT"),
    WARN("WARN"),
    ERROR("ERROR"),
    DONE("DONE"),
}

/**
 * Full user configuration mirroring Sections A–F of AutoClip Studio.
 * Persisted locally to filesDir/configs/autoclip_config.json.
 */
data class AutoClipConfig(
    // A. Sumber Video
    val preferredPlatform: VideoPlatform = VideoPlatform.AUTO,
    val downloadQuality: DownloadQuality = DownloadQuality.P1080,
    val mediaDownloadMode: MediaDownloadMode = MediaDownloadMode.VIDEO_AND_AUDIO,

    // B. Clipping Otomatis
    val clipMode: ClipMode = ClipMode.AUTO_AI,
    val manualStartSec: Int = 10,
    val manualEndSec: Int = 40,
    val targetClipCount: Int = 5,
    val targetDurationSec: Int = 30,
    val customDurationEnabled: Boolean = false,
    val sensitivity: Sensitivity = Sensitivity.MEDIUM,
    val overlapSec: Int = 2,

    // C. Subtitle
    val subtitleEnabled: Boolean = true,
    val subtitleLanguage: SubtitleLanguage = SubtitleLanguage.INDONESIA,
    val subtitleFont: SubtitleFont = SubtitleFont.SPACE_GROTESK,
    val subtitleFontSizeSp: Int = 20,
    val subtitleTextColorHex: Long = 0xFFFFFFFFL,
    val subtitleBgColorHex: Long = 0xCC080B10L,
    val subtitlePosition: SubtitlePosition = SubtitlePosition.BOTTOM,
    val subtitleStyle: SubtitleStyle = SubtitleStyle.KTV_HIGHLIGHT,
    val subtitleOutputFormat: SubtitleOutputFormat = SubtitleOutputFormat.BURN_IN,

    // D. Output & Resolusi
    val aspectRatio: AspectRatioOption = AspectRatioOption.VERTICAL_9_16,
    val outputResolution: OutputResolution = OutputResolution.FHD_1080,
    val outputFormat: OutputFormat = OutputFormat.MP4,
    val bitrateMode: BitrateMode = BitrateMode.HIGH_8M,
    val customBitrateMbps: Int = 10,
    val framerate: FramerateOption = FramerateOption.FPS_30,
    val verticalFitMode: VerticalFitMode = VerticalFitMode.BLUR_BACKGROUND,

    // E. Penyimpanan
    val outputFolder: String = "AutoClipStudio/Exports",
    val filenameTemplate: String = "{judul}_{timestamp}_{ratio}.mp4",
    val autoDeleteSource: Boolean = false,

    // F. Pengaturan Lanjutan
    val watermarkEnabled: Boolean = false,
    val watermarkUri: String? = null,
    val watermarkPosition: WatermarkPosition = WatermarkPosition.TOP_RIGHT,
    val watermarkOpacity: Float = 0.75f,
    val introUri: String? = null,
    val outroUri: String? = null,
    val hardwareAccel: HardwareAccel = HardwareAccel.GPU_NVENC,
    val processingThreads: Int = 4,
    val useCookiesNote: Boolean = false,
)

data class AnalyzedVideo(
    val id: String = UUID.randomUUID().toString(),
    val sourceUrl: String,
    val localVideoUri: String? = null,
    val platform: VideoPlatform,
    val title: String,
    val author: String = "Creator",
    val durationSec: Int,
    val width: Int,
    val height: Int,
    val fps: Int = 30,
    val thumbnailUrl: String? = null,
    val localThumbPath: String? = null,
    val isRealMetadata: Boolean = false,
    val analysisSourceNote: String = "",
    val loudnessCurve: List<Float> = emptyList(),
)

data class TranscriptCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
)

data class HighlightCandidate(
    val index: Int,
    val title: String,
    val startSec: Int,
    val endSec: Int,
    val score: Int,
    val reason: String,
    val keywords: List<String>,
    val cues: List<TranscriptCue>,
    val isPlaceholderAi: Boolean = true,
)

data class GeneratedClip(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val clipIndex: Int,
    val title: String,
    val filename: String,
    val startSec: Int,
    val endSec: Int,
    val score: Int,
    val reason: String,
    val keywords: List<String>,
    val aspectRatio: AspectRatioOption,
    val resolution: OutputResolution,
    val format: OutputFormat,
    val srtContent: String,
    val srtFilePath: String? = null,
    val exportedVideoPath: String? = null,
    val sourceLocalVideoUri: String? = null,
    val thumbnailUrl: String? = null,
    val localThumbPath: String? = null,
    val isPlaceholderAi: Boolean = true,
    val sizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
)

data class PipelineLogEntry(
    val id: Long,
    val timestamp: String,
    val level: LogLevel,
    val message: String,
)

data class PipelineState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCancelled: Boolean = false,
    val hasFailed: Boolean = false,
    val isCompleted: Boolean = false,
    val activeStage: PipelineStage? = null,
    val failedStage: PipelineStage? = null,
    val errorMessage: String? = null,
    val overallProgress: Float = 0f,
    val stageProgress: Map<PipelineStage, Float> = PipelineStage.entries.associateWith { 0f },
    val stageStatus: Map<PipelineStage, StageStatus> = PipelineStage.entries.associateWith { StageStatus.PENDING },
    val logs: List<PipelineLogEntry> = emptyList(),
    val currentPreviewCaption: String = "",
    val detectedClipsCount: Int = 0,
    val activeHighlightSec: Int = 0,
)

data class ClipProjectSummary(
    val projectId: String,
    val title: String,
    val sourceUrl: String,
    val localVideoUri: String?,
    val platform: VideoPlatform,
    val durationSec: Int,
    val resolutionText: String,
    val aspectRatio: AspectRatioOption,
    val clipCount: Int,
    val thumbnailUrl: String?,
    val localThumbPath: String?,
    val isPlaceholderAi: Boolean,
    val createdAt: Long,
)
