package com.example.data.local

import android.content.Context
import com.example.data.model.AspectRatioOption
import com.example.data.model.AutoClipConfig
import com.example.data.model.BitrateMode
import com.example.data.model.ClipMode
import com.example.data.model.DownloadQuality
import com.example.data.model.FramerateOption
import com.example.data.model.HardwareAccel
import com.example.data.model.MediaDownloadMode
import com.example.data.model.OutputFormat
import com.example.data.model.OutputResolution
import com.example.data.model.Sensitivity
import com.example.data.model.SubtitleFont
import com.example.data.model.SubtitleLanguage
import com.example.data.model.SubtitleOutputFormat
import com.example.data.model.SubtitlePosition
import com.example.data.model.SubtitleStyle
import com.example.data.model.VerticalFitMode
import com.example.data.model.VideoPlatform
import com.example.data.model.WatermarkPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Persists user AutoClip Studio settings in JSON format inside app-private storage
 * (`files/configs/autoclip_config.json`).
 */
class ConfigRepository(private val context: Context) {

    private val configFile: File
        get() {
            val dir = File(context.filesDir, "configs")
            if (!dir.exists()) dir.mkdirs()
            return File(dir, "autoclip_config.json")
        }

    suspend fun loadConfig(): AutoClipConfig = withContext(Dispatchers.IO) {
        try {
            if (!configFile.exists()) return@withContext AutoClipConfig()
            val json = JSONObject(configFile.readText())
            AutoClipConfig(
                preferredPlatform = json.optEnum("preferredPlatform", VideoPlatform.AUTO),
                downloadQuality = json.optEnum("downloadQuality", DownloadQuality.P1080),
                mediaDownloadMode = json.optEnum("mediaDownloadMode", MediaDownloadMode.VIDEO_AND_AUDIO),
                clipMode = json.optEnum("clipMode", ClipMode.AUTO_AI),
                manualStartSec = json.optInt("manualStartSec", 10),
                manualEndSec = json.optInt("manualEndSec", 40),
                targetClipCount = json.optInt("targetClipCount", 5).coerceIn(3, 10),
                targetDurationSec = json.optInt("targetDurationSec", 30).coerceIn(10, 180),
                customDurationEnabled = json.optBoolean("customDurationEnabled", false),
                sensitivity = json.optEnum("sensitivity", Sensitivity.MEDIUM),
                overlapSec = json.optInt("overlapSec", 2).coerceIn(0, 5),
                subtitleEnabled = json.optBoolean("subtitleEnabled", true),
                subtitleLanguage = json.optEnum("subtitleLanguage", SubtitleLanguage.INDONESIA),
                subtitleFont = json.optEnum("subtitleFont", SubtitleFont.SPACE_GROTESK),
                subtitleFontSizeSp = json.optInt("subtitleFontSizeSp", 20).coerceIn(12, 36),
                subtitleTextColorHex = json.optLong("subtitleTextColorHex", 0xFFFFFFFFL),
                subtitleBgColorHex = json.optLong("subtitleBgColorHex", 0xCC080B10L),
                subtitlePosition = json.optEnum("subtitlePosition", SubtitlePosition.BOTTOM),
                subtitleStyle = json.optEnum("subtitleStyle", SubtitleStyle.KTV_HIGHLIGHT),
                subtitleOutputFormat = json.optEnum("subtitleOutputFormat", SubtitleOutputFormat.BURN_IN),
                aspectRatio = json.optEnum("aspectRatio", AspectRatioOption.VERTICAL_9_16),
                outputResolution = json.optEnum("outputResolution", OutputResolution.FHD_1080),
                outputFormat = json.optEnum("outputFormat", OutputFormat.MP4),
                bitrateMode = json.optEnum("bitrateMode", BitrateMode.HIGH_8M),
                customBitrateMbps = json.optInt("customBitrateMbps", 10).coerceIn(2, 50),
                framerate = json.optEnum("framerate", FramerateOption.FPS_30),
                verticalFitMode = json.optEnum("verticalFitMode", VerticalFitMode.BLUR_BACKGROUND),
                outputFolder = json.optString("outputFolder", "AutoClipStudio/Exports"),
                filenameTemplate = json.optString("filenameTemplate", "{judul}_{timestamp}_{ratio}.mp4"),
                autoDeleteSource = json.optBoolean("autoDeleteSource", false),
                watermarkEnabled = json.optBoolean("watermarkEnabled", false),
                watermarkUri = json.optString("watermarkUri", "").ifBlank { null },
                watermarkPosition = json.optEnum("watermarkPosition", WatermarkPosition.TOP_RIGHT),
                watermarkOpacity = json.optDouble("watermarkOpacity", 0.75).toFloat().coerceIn(0.1f, 1f),
                introUri = json.optString("introUri", "").ifBlank { null },
                outroUri = json.optString("outroUri", "").ifBlank { null },
                hardwareAccel = json.optEnum("hardwareAccel", HardwareAccel.GPU_NVENC),
                processingThreads = json.optInt("processingThreads", 4).coerceIn(1, 8),
                useCookiesNote = json.optBoolean("useCookiesNote", false),
            )
        } catch (_: Exception) {
            AutoClipConfig()
        }
    }

    suspend fun saveConfig(config: AutoClipConfig): File = withContext(Dispatchers.IO) {
        configFile.writeText(toPrettyJson(config))
        configFile
    }

    fun toPrettyJson(config: AutoClipConfig): String {
        return JSONObject().apply {
            put("preferredPlatform", config.preferredPlatform.name)
            put("downloadQuality", config.downloadQuality.name)
            put("mediaDownloadMode", config.mediaDownloadMode.name)
            put("clipMode", config.clipMode.name)
            put("manualStartSec", config.manualStartSec)
            put("manualEndSec", config.manualEndSec)
            put("targetClipCount", config.targetClipCount)
            put("targetDurationSec", config.targetDurationSec)
            put("customDurationEnabled", config.customDurationEnabled)
            put("sensitivity", config.sensitivity.name)
            put("overlapSec", config.overlapSec)
            put("subtitleEnabled", config.subtitleEnabled)
            put("subtitleLanguage", config.subtitleLanguage.name)
            put("subtitleFont", config.subtitleFont.name)
            put("subtitleFontSizeSp", config.subtitleFontSizeSp)
            put("subtitleTextColorHex", config.subtitleTextColorHex)
            put("subtitleBgColorHex", config.subtitleBgColorHex)
            put("subtitlePosition", config.subtitlePosition.name)
            put("subtitleStyle", config.subtitleStyle.name)
            put("subtitleOutputFormat", config.subtitleOutputFormat.name)
            put("aspectRatio", config.aspectRatio.name)
            put("outputResolution", config.outputResolution.name)
            put("outputFormat", config.outputFormat.name)
            put("bitrateMode", config.bitrateMode.name)
            put("customBitrateMbps", config.customBitrateMbps)
            put("framerate", config.framerate.name)
            put("verticalFitMode", config.verticalFitMode.name)
            put("outputFolder", config.outputFolder)
            put("filenameTemplate", config.filenameTemplate)
            put("autoDeleteSource", config.autoDeleteSource)
            put("watermarkEnabled", config.watermarkEnabled)
            put("watermarkUri", config.watermarkUri ?: "")
            put("watermarkPosition", config.watermarkPosition.name)
            put("watermarkOpacity", config.watermarkOpacity.toDouble())
            put("introUri", config.introUri ?: "")
            put("outroUri", config.outroUri ?: "")
            put("hardwareAccel", config.hardwareAccel.name)
            put("processingThreads", config.processingThreads)
            put("useCookiesNote", config.useCookiesNote)
        }.toString(2)
    }

    private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, default: T): T {
        val value = optString(key, default.name)
        return enumValues<T>().firstOrNull { it.name == value } ?: default
    }
}
