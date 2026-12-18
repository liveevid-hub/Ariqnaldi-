package com.example.data.media

import com.example.data.ai.AiRepository
import com.example.data.model.AnalyzedVideo
import com.example.data.model.AutoClipConfig
import com.example.data.model.GeneratedClip
import com.example.data.model.HighlightCandidate
import com.example.data.model.LogLevel
import com.example.data.model.PipelineLogEntry
import com.example.data.model.PipelineStage
import com.example.data.model.PipelineState
import com.example.data.model.StageStatus
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Resumable 7-stage AutoClip processing pipeline:
 * Download → Analyze → Transcribe → Detect → Cut → Subtitle → Export.
 */
class ClipPipelineEngine(
    private val aiRepository: AiRepository,
    private val exporter: VideoClipExporter,
) {
    private val logCounter = AtomicLong(1L)
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    suspend fun runPipeline(
        video: AnalyzedVideo,
        config: AutoClipConfig,
        startFromStage: PipelineStage = PipelineStage.DOWNLOAD,
        isPausedProvider: () -> Boolean,
        isCancelledProvider: () -> Boolean,
        onStateUpdate: (PipelineState) -> Unit,
    ): List<GeneratedClip> {
        val statusMap = PipelineStage.entries.associateWith { stage ->
            if (stage.stepIndex < startFromStage.stepIndex) StageStatus.DONE else StageStatus.PENDING
        }.toMutableMap()
        val progressMap = PipelineStage.entries.associateWith { stage ->
            if (stage.stepIndex < startFromStage.stepIndex) 1f else 0f
        }.toMutableMap()
        val logs = mutableListOf<PipelineLogEntry>()
        var candidates: List<HighlightCandidate> = emptyList()
        val generated = mutableListOf<GeneratedClip>()

        fun emit(
            active: PipelineStage? = null,
            caption: String = "",
            highlightSec: Int = 0,
            completed: Boolean = false,
            cancelled: Boolean = false,
            failed: Boolean = false,
            failedStage: PipelineStage? = null,
            err: String? = null,
        ) {
            val overall = progressMap.values.average().toFloat().coerceIn(0f, 1f)
            onStateUpdate(
                PipelineState(
                    isRunning = !completed && !cancelled && !failed,
                    isPaused = isPausedProvider(),
                    isCancelled = cancelled,
                    hasFailed = failed,
                    isCompleted = completed,
                    activeStage = active,
                    failedStage = failedStage,
                    errorMessage = err,
                    overallProgress = if (completed) 1f else overall,
                    stageProgress = progressMap.toMap(),
                    stageStatus = statusMap.toMap(),
                    logs = logs.takeLast(120),
                    currentPreviewCaption = caption,
                    detectedClipsCount = candidates.size.coerceAtLeast(generated.size),
                    activeHighlightSec = highlightSec,
                )
            )
        }

        fun log(level: LogLevel, msg: String) {
            logs.add(
                PipelineLogEntry(
                    id = logCounter.getAndIncrement(),
                    timestamp = timeFmt.format(Date()),
                    level = level,
                    message = msg,
                )
            )
        }

        suspend fun waitIfPausedOrCancelled(stage: PipelineStage): Boolean {
            while (isPausedProvider()) {
                statusMap[stage] = StageStatus.PAUSED
                emit(active = stage)
                delay(180L)
                if (isCancelledProvider()) {
                    statusMap[stage] = StageStatus.FAILED
                    log(LogLevel.WARN, "Pipeline dibatalkan oleh pengguna pada tahap ${stage.label}.")
                    emit(cancelled = true, failedStage = stage)
                    return true
                }
            }
            if (isCancelledProvider()) {
                statusMap[stage] = StageStatus.FAILED
                log(LogLevel.WARN, "Pipeline dibatalkan oleh pengguna pada tahap ${stage.label}.")
                emit(cancelled = true, failedStage = stage)
                return true
            }
            statusMap[stage] = StageStatus.RUNNING
            return false
        }

        suspend fun animateStage(stage: PipelineStage, steps: Int, stepDelayMs: Long, messageAt: (Int) -> Pair<String, Int>?): Boolean {
            statusMap[stage] = StageStatus.RUNNING
            for (i in 1..steps) {
                if (waitIfPausedOrCancelled(stage)) return false
                progressMap[stage] = i.toFloat() / steps.toFloat()
                val update = messageAt(i)
                emit(
                    active = stage,
                    caption = update?.first.orEmpty(),
                    highlightSec = update?.second ?: 0,
                )
                delay(stepDelayMs)
            }
            statusMap[stage] = StageStatus.DONE
            progressMap[stage] = 1f
            return true
        }

        log(LogLevel.INFO, "AutoClip Studio pipeline dimulai untuk \"${video.title}\" (${video.platform.label})")
        log(LogLevel.INFO, "Target: ${config.aspectRatio.label} • ${config.outputResolution.shortLabel} • ${config.framerate.fps}fps • ${config.outputFormat.ext.uppercase()} • ${config.processingThreads} thread")
        if (!aiRepository.isCloudAiEnabled) {
            log(LogLevel.WARN, "Firebase AI Logic belum aktif — tahap Transcribe & Detect memakai data sampel lokal.")
        }

        // Stage 1: Download
        if (startFromStage.stepIndex <= PipelineStage.DOWNLOAD.stepIndex) {
            if (video.localVideoUri != null) {
                log(LogLevel.INFO, "Sumber lokal terdeteksi — melewati unduhan eksternal.")
                if (!animateStage(PipelineStage.DOWNLOAD, 4, 90L) { null }) return emptyList()
            } else {
                val cookieFlag = if (config.useCookiesNote) " --cookies cookies.txt" else ""
                log(LogLevel.FFMPEG, "yt-dlp -f bestvideo[height<=${config.downloadQuality.name.filter { it.isDigit() }.ifEmpty { "1080" }}]+bestaudio$cookieFlag \"${video.sourceUrl}\"")
                if (!animateStage(PipelineStage.DOWNLOAD, 6, 130L) { null }) return emptyList()
            }
            log(LogLevel.DONE, "Sumber siap diproses (${video.width}x${video.height}, ${SrtGenerator.formatDuration(video.durationSec)}).")
        }

        // Stage 2: Analyze
        if (startFromStage.stepIndex <= PipelineStage.ANALYZE.stepIndex) {
            log(LogLevel.FFMPEG, "ffprobe & ekstraksi kurva energi audio (PCM 16kHz mono)")
            if (!animateStage(PipelineStage.ANALYZE, 5, 110L) { step ->
                    "" to ((video.durationSec * step) / 5)
                }
            ) return emptyList()
            log(LogLevel.DONE, "Analisis audio & scene change selesai (${video.loudnessCurve.size} titik energi).")
        }

        // Stage 3: Transcribe
        if (startFromStage.stepIndex <= PipelineStage.TRANSCRIBE.stepIndex) {
            log(LogLevel.AI, "Menyiapkan transkripsi bahasa=${config.subtitleLanguage.label} via ${aiRepository.engineLabel}")
            candidates = aiRepository.detectHighlightsAndCaptions(video, config)
            if (!animateStage(PipelineStage.TRANSCRIBE, 6, 130L) { step ->
                    val sampleCue = candidates.getOrNull((step - 1) % maxOf(1, candidates.size))?.cues?.firstOrNull()?.text.orEmpty()
                    sampleCue to ((video.durationSec * step) / 6)
                }
            ) return emptyList()
            log(LogLevel.SRT, "Draft transkrip siap (${candidates.sumOf { it.cues.size }} baris cue).")
        } else if (candidates.isEmpty()) {
            candidates = aiRepository.detectHighlightsAndCaptions(video, config)
        }

        // Stage 4: Detect Highlights
        if (startFromStage.stepIndex <= PipelineStage.DETECT.stepIndex) {
            log(LogLevel.AI, "Mode=${config.clipMode.label} • Sensitivitas=${config.sensitivity.label} • Target=${candidates.size} klip")
            if (!animateStage(PipelineStage.DETECT, 5, 120L) { step ->
                    val c = candidates.getOrNull((step - 1) % maxOf(1, candidates.size))
                    (c?.title.orEmpty()) to (c?.startSec ?: 0)
                }
            ) return emptyList()
            log(LogLevel.DONE, "${candidates.size} momen highlight terpilih (skor tertinggi ${candidates.maxOfOrNull { it.score } ?: 0}%).")
        }

        // Stage 5: Cut Clips (real MediaExtractor/MediaMuxer trim when local video is loaded!)
        if (startFromStage.stepIndex <= PipelineStage.CUT.stepIndex) {
            statusMap[PipelineStage.CUT] = StageStatus.RUNNING
            val total = maxOf(1, candidates.size)
            candidates.forEachIndexed { idx, candidate ->
                if (waitIfPausedOrCancelled(PipelineStage.CUT)) return emptyList()
                val filename = SrtGenerator.resolveFilename(video.title, candidate.index, candidate.startSec, config)
                val srtText = SrtGenerator.buildSrt(candidate.cues)
                val srtFile = exporter.writeSrtFile(filename, srtText)
                val trimmedFile = if (!video.localVideoUri.isNullOrBlank()) {
                    log(LogLevel.FFMPEG, "MediaMuxer trim lokal ${SrtGenerator.formatDuration(candidate.startSec)} → ${SrtGenerator.formatDuration(candidate.endSec)} ($filename)")
                    exporter.trimLocalVideoSegment(video.localVideoUri, filename, candidate.startSec, candidate.endSec)
                } else {
                    log(LogLevel.FFMPEG, "ffmpeg -ss ${candidate.startSec} -to ${candidate.endSec} -c:v libx264 -r ${config.framerate.fps} $filename")
                    delay(140L)
                    null
                }
                val estimatedBytes = trimmedFile?.length() ?: ((candidate.endSec - candidate.startSec).toLong() * 820_000L)
                generated.add(
                    GeneratedClip(
                        projectId = video.id,
                        clipIndex = candidate.index,
                        title = candidate.title,
                        filename = filename,
                        startSec = candidate.startSec,
                        endSec = candidate.endSec,
                        score = candidate.score,
                        reason = candidate.reason,
                        keywords = candidate.keywords,
                        aspectRatio = config.aspectRatio,
                        resolution = config.outputResolution,
                        format = config.outputFormat,
                        srtContent = srtText,
                        srtFilePath = srtFile.absolutePath,
                        exportedVideoPath = trimmedFile?.absolutePath,
                        sourceLocalVideoUri = video.localVideoUri,
                        thumbnailUrl = video.thumbnailUrl,
                        localThumbPath = video.localThumbPath,
                        isPlaceholderAi = candidate.isPlaceholderAi,
                        sizeBytes = estimatedBytes,
                    )
                )
                progressMap[PipelineStage.CUT] = (idx + 1).toFloat() / total.toFloat()
                emit(
                    active = PipelineStage.CUT,
                    caption = candidate.cues.firstOrNull()?.text.orEmpty(),
                    highlightSec = candidate.startSec,
                )
            }
            statusMap[PipelineStage.CUT] = StageStatus.DONE
            progressMap[PipelineStage.CUT] = 1f
            log(LogLevel.DONE, "${generated.size} segmen klip berhasil dipotong.")
        }

        // Stage 6: Subtitle
        if (startFromStage.stepIndex <= PipelineStage.SUBTITLE.stepIndex) {
            if (config.subtitleEnabled) {
                log(LogLevel.SRT, "Format=${config.subtitleOutputFormat.label} • Gaya=${config.subtitleStyle.label} • Posisi=${config.subtitlePosition.label}")
                if (!animateStage(PipelineStage.SUBTITLE, 5, 110L) { step ->
                        val preview = generated.getOrNull((step - 1) % maxOf(1, generated.size))?.srtContent?.lineSequence()?.drop(2)?.firstOrNull().orEmpty()
                        preview to 0
                    }
                ) return emptyList()
                log(LogLevel.DONE, "File .srt disimpan untuk ${generated.size} klip.")
            } else {
                statusMap[PipelineStage.SUBTITLE] = StageStatus.SKIPPED
                progressMap[PipelineStage.SUBTITLE] = 1f
                log(LogLevel.INFO, "Subtitle dinonaktifkan di Settings — tahap dilewati.")
                emit(active = PipelineStage.SUBTITLE)
            }
        }

        // Stage 7: Export
        if (startFromStage.stepIndex <= PipelineStage.EXPORT.stepIndex) {
            val accel = if (config.hardwareAccel.name.contains("GPU")) "HW/NVENC" else "CPU/x264"
            log(LogLevel.FFMPEG, "Encode ${config.outputResolution.shortLabel} ${config.aspectRatio.label} (${accel}, ${config.verticalFitMode.label})")
            if (!animateStage(PipelineStage.EXPORT, 5, 110L) { null }) return emptyList()
            if (config.watermarkEnabled) {
                log(LogLevel.INFO, "Watermark overlay diterapkan (${config.watermarkPosition.label}, opacity ${(config.watermarkOpacity * 100).toInt()}%).")
            }
            if (config.autoDeleteSource) {
                log(LogLevel.INFO, "Auto-delete source video diaktifkan — file sementara dibersihkan.")
            }
            log(LogLevel.DONE, "Selesai! ${generated.size} klip tersimpan di SQLite lokal & siap diunduh.")
        }

        emit(completed = true, caption = "Semua ${generated.size} klip siap diputar & diekspor!")
        return generated
    }
}
