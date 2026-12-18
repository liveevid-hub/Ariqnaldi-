package com.example.ui.state

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.LocalSampleAiRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ClipHistoryRepository
import com.example.data.local.ConfigRepository
import com.example.data.media.AnalyzeResult
import com.example.data.media.ClipPipelineEngine
import com.example.data.media.VideoAnalyzer
import com.example.data.media.VideoClipExporter
import com.example.data.model.AnalyzedVideo
import com.example.data.model.AppTab
import com.example.data.model.AutoClipConfig
import com.example.data.model.ClipProjectSummary
import com.example.data.model.GeneratedClip
import com.example.data.model.PipelineStage
import com.example.data.model.PipelineState
import com.example.data.model.VideoPlatform
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

data class AutoClipUiState(
    val activeTab: AppTab = AppTab.DASHBOARD,
    val urlInput: String = "",
    val detectedPlatform: VideoPlatform? = null,
    val isAnalyzing: Boolean = false,
    val analyzeError: String? = null,
    val analyzedVideo: AnalyzedVideo? = null,
    val config: AutoClipConfig = AutoClipConfig(),
    val configSavedJsonPreview: String? = null,
    val pipelineState: PipelineState = PipelineState(),
    val currentResults: List<GeneratedClip> = emptyList(),
    val currentResultsTitle: String = "",
    val isExportingZip: Boolean = false,
    val statusBannerMessage: String? = null,
    val selectedPlayerClip: GeneratedClip? = null,
    val isCloudAiEnabled: Boolean = false,
)

class AutoClipViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val historyRepo = ClipHistoryRepository(database.clipDao())
    private val configRepo = ConfigRepository(application)
    private val videoAnalyzer = VideoAnalyzer(application)
    private val exporter = VideoClipExporter(application)
    private val aiRepository: AiRepository = LocalSampleAiRepository()
    private val pipelineEngine = ClipPipelineEngine(aiRepository, exporter)

    private val _uiState = MutableStateFlow(
        AutoClipUiState(isCloudAiEnabled = aiRepository.isCloudAiEnabled)
    )
    val uiState: StateFlow<AutoClipUiState> = _uiState.asStateFlow()

    val historySummaries: StateFlow<List<ClipProjectSummary>> =
        historyRepo.projectSummaries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private var pipelineJob: Job? = null
    private val pauseFlag = AtomicBoolean(false)
    private val cancelFlag = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            val saved = configRepo.loadConfig()
            _uiState.update { it.copy(config = saved) }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onUrlChange(newUrl: String) {
        val detected = videoAnalyzer.detectPlatform(newUrl)
        _uiState.update {
            it.copy(
                urlInput = newUrl,
                detectedPlatform = detected,
                analyzeError = null,
            )
        }
    }

    fun analyzeUrl(overrideUrl: String? = null) {
        val target = (overrideUrl ?: _uiState.value.urlInput).trim()
        if (overrideUrl != null) {
            onUrlChange(overrideUrl)
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, analyzeError = null) }
            when (val result = videoAnalyzer.analyzeUrl(target)) {
                is AnalyzeResult.Success -> {
                    _uiState.update { state ->
                        val updatedConfig = state.config.copy(
                            preferredPlatform = result.video.platform
                        )
                        state.copy(
                            isAnalyzing = false,
                            analyzedVideo = result.video,
                            detectedPlatform = result.video.platform,
                            config = updatedConfig,
                            analyzeError = null,
                        )
                    }
                    persistConfig()
                }
                is AnalyzeResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analyzeError = result.message,
                        )
                    }
                }
            }
        }
    }

    fun analyzeLocalVideo(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, analyzeError = null) }
            when (val result = videoAnalyzer.analyzeLocalVideo(uri)) {
                is AnalyzeResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analyzedVideo = result.video,
                            detectedPlatform = VideoPlatform.LOCAL,
                            urlInput = result.video.title,
                            analyzeError = null,
                            statusBannerMessage = "Video lokal siap dipotong & diekspor (${result.video.width}x${result.video.height}).",
                        )
                    }
                }
                is AnalyzeResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analyzeError = result.message,
                        )
                    }
                }
            }
        }
    }

    fun updateConfig(transform: (AutoClipConfig) -> AutoClipConfig) {
        _uiState.update { it.copy(config = transform(it.config)) }
        persistConfig()
    }

    fun resetConfigToDefault() {
        val default = AutoClipConfig()
        _uiState.update {
            it.copy(
                config = default,
                statusBannerMessage = "Pengaturan dikembalikan ke default.",
            )
        }
        persistConfig()
    }

    fun showJsonConfigPreview() {
        val json = configRepo.toPrettyJson(_uiState.value.config)
        _uiState.update { it.copy(configSavedJsonPreview = json) }
    }

    fun dismissJsonConfigPreview() {
        _uiState.update { it.copy(configSavedJsonPreview = null) }
    }

    fun shareJsonConfig() {
        val json = configRepo.toPrettyJson(_uiState.value.config)
        exporter.shareText(json, "Bagikan autoclip_config.json")
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    private fun persistConfig() {
        val snapshot = _uiState.value.config
        viewModelScope.launch {
            configRepo.saveConfig(snapshot)
        }
    }

    fun startClipping(startFrom: PipelineStage = PipelineStage.DOWNLOAD) {
        val video = _uiState.value.analyzedVideo ?: return
        val config = _uiState.value.config

        pipelineJob?.cancel()
        pauseFlag.set(false)
        cancelFlag.set(false)

        _uiState.update {
            it.copy(
                activeTab = AppTab.PROCESS,
                pipelineState = PipelineState(isRunning = true, activeStage = startFrom),
            )
        }

        pipelineJob = viewModelScope.launch {
            val clips = pipelineEngine.runPipeline(
                video = video,
                config = config,
                startFromStage = startFrom,
                isPausedProvider = { pauseFlag.get() },
                isCancelledProvider = { cancelFlag.get() },
                onStateUpdate = { newState ->
                    _uiState.update { it.copy(pipelineState = newState) }
                },
            )
            if (clips.isNotEmpty() && !cancelFlag.get()) {
                historyRepo.saveProjectAndClips(video, config.aspectRatio, clips)
                _uiState.update {
                    it.copy(
                        currentResults = clips,
                        currentResultsTitle = video.title,
                        activeTab = AppTab.RESULTS,
                        statusBannerMessage = "${clips.size} klip selesai & tersimpan ke riwayat SQLite.",
                    )
                }
            }
        }
    }

    fun togglePausePipeline() {
        val next = !pauseFlag.get()
        pauseFlag.set(next)
        _uiState.update {
            it.copy(pipelineState = it.pipelineState.copy(isPaused = next))
        }
    }

    fun cancelPipeline() {
        cancelFlag.set(true)
        pauseFlag.set(false)
    }

    fun openHistoryProject(summary: ClipProjectSummary) {
        viewModelScope.launch {
            val clips = historyRepo.getClipsForProject(summary.projectId)
            val video = historyRepo.getAnalyzedVideoForProject(summary.projectId)
            _uiState.update {
                it.copy(
                    analyzedVideo = video ?: it.analyzedVideo,
                    currentResults = clips,
                    currentResultsTitle = summary.title,
                    activeTab = AppTab.RESULTS,
                )
            }
        }
    }

    fun editProjectAgain(summary: ClipProjectSummary? = null) {
        viewModelScope.launch {
            if (summary != null) {
                val video = historyRepo.getAnalyzedVideoForProject(summary.projectId)
                _uiState.update {
                    it.copy(
                        analyzedVideo = video ?: it.analyzedVideo,
                        activeTab = AppTab.SETTINGS,
                        statusBannerMessage = "Video dimuat tanpa download ulang. Atur Settings lalu klik Start Clipping.",
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.SETTINGS,
                        statusBannerMessage = "Mode Edit Ulang aktif — ubah Settings tanpa mengunduh ulang sumber.",
                    )
                }
            }
        }
    }

    fun deleteHistoryProject(projectId: String) {
        viewModelScope.launch {
            historyRepo.deleteProject(projectId)
            if (_uiState.value.currentResults.firstOrNull()?.projectId == projectId) {
                _uiState.update { it.copy(currentResults = emptyList(), currentResultsTitle = "") }
            }
            _uiState.update { it.copy(statusBannerMessage = "Proyek dihapus dari riwayat SQLite.") }
        }
    }

    fun openClipPlayer(clip: GeneratedClip) {
        _uiState.update { it.copy(selectedPlayerClip = clip) }
    }

    fun closeClipPlayer() {
        _uiState.update { it.copy(selectedPlayerClip = null) }
    }

    fun shareSingleClip(clip: GeneratedClip) {
        viewModelScope.launch {
            val videoFile = clip.exportedVideoPath?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
            if (videoFile != null) {
                exporter.shareFile(videoFile, "video/mp4", "Bagikan ${clip.filename}")
                return@launch
            }
            val srtFile = clip.srtFilePath?.let(::File)?.takeIf { it.exists() }
                ?: exporter.writeSrtFile(clip.filename, clip.srtContent)
            exporter.shareFile(srtFile, "application/x-subrip", "Export SRT ${clip.filename}")
        }
    }

    fun shareClipSrt(clip: GeneratedClip) {
        viewModelScope.launch {
            val srtFile = clip.srtFilePath?.let(::File)?.takeIf { it.exists() }
                ?: exporter.writeSrtFile(clip.filename, clip.srtContent)
            exporter.shareFile(srtFile, "application/x-subrip", "Bagikan Subtitle .srt")
        }
    }

    fun exportAllAsZip() {
        val clips = _uiState.value.currentResults
        if (clips.isEmpty()) return
        val title = _uiState.value.currentResultsTitle.ifBlank { "autoclip_project" }
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingZip = true) }
            try {
                val zipFile = exporter.createZipBundle(title, clips)
                _uiState.update {
                    it.copy(
                        isExportingZip = false,
                        statusBannerMessage = "ZIP siap dibagikan (${zipFile.name}).",
                    )
                }
                exporter.shareFile(zipFile, "application/zip", "Export Semua Clip (ZIP)")
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isExportingZip = false,
                        statusBannerMessage = "Gagal membuat ZIP: ${e.localizedMessage}",
                    )
                }
            }
        }
    }

    fun clearLogs() {
        _uiState.update {
            it.copy(pipelineState = it.pipelineState.copy(logs = emptyList()))
        }
    }
}
