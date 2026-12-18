package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.AnalyzedVideo
import com.example.data.model.VideoPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sin

sealed interface AnalyzeResult {
    data class Success(val video: AnalyzedVideo) : AnalyzeResult
    data class Error(val message: String) : AnalyzeResult
}

/**
 * Handles URL validation, auto-platform detection (YouTube/TikTok/Instagram),
 * real oEmbed metadata fetching via OkHttp, and real local video inspection via
 * [MediaMetadataRetriever].
 */
class VideoAnalyzer(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun detectPlatform(url: String): VideoPlatform? {
        val normalized = url.trim().lowercase()
        return when {
            normalized.contains("youtube.com") || normalized.contains("youtu.be") -> VideoPlatform.YOUTUBE
            normalized.contains("tiktok.com") -> VideoPlatform.TIKTOK
            normalized.contains("instagram.com") -> VideoPlatform.INSTAGRAM
            else -> null
        }
    }

    suspend fun analyzeUrl(rawUrl: String): AnalyzeResult = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (url.isBlank()) {
            return@withContext AnalyzeResult.Error("Tempel link video YouTube, TikTok, atau Instagram terlebih dahulu.")
        }
        val withScheme = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val platform = detectPlatform(withScheme)
            ?: return@withContext AnalyzeResult.Error("Platform tidak dikenali. Gunakan link YouTube, TikTok, atau Instagram.")

        val encoded = URLEncoder.encode(withScheme, "UTF-8")
        val oEmbedUrl = when (platform) {
            VideoPlatform.YOUTUBE -> "https://www.youtube.com/oembed?url=$encoded&format=json"
            VideoPlatform.TIKTOK -> "https://www.tiktok.com/oembed?url=$encoded"
            VideoPlatform.INSTAGRAM -> null
            else -> null
        }

        if (oEmbedUrl != null) {
            try {
                val request = Request.Builder()
                    .url(oEmbedUrl)
                    .header("User-Agent", "AutoClipStudio/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        in 200..299 -> {
                            val body = response.body?.string().orEmpty()
                            val json = JSONObject(body)
                            val title = json.optString("title", "Video ${platform.label}").ifBlank { "Video ${platform.label}" }
                            val author = json.optString("author_name", platform.label).ifBlank { platform.label }
                            val thumb = json.optString("thumbnail_url", "").ifBlank { null }
                            val width = json.optInt("width", if (platform == VideoPlatform.TIKTOK) 1080 else 1920)
                            val height = json.optInt("height", if (platform == VideoPlatform.TIKTOK) 1920 else 1080)
                            val inferredDuration = if (platform == VideoPlatform.TIKTOK || withScheme.contains("/shorts/")) 90 else 420
                            return@withContext AnalyzeResult.Success(
                                AnalyzedVideo(
                                    sourceUrl = withScheme,
                                    platform = platform,
                                    title = title,
                                    author = author,
                                    durationSec = inferredDuration,
                                    width = width,
                                    height = height,
                                    fps = 30,
                                    thumbnailUrl = thumb,
                                    isRealMetadata = true,
                                    analysisSourceNote = "Metadata live via ${platform.label} oEmbed • Durasi & waveform perkiraan (aktifkan backend yt-dlp untuk unduh penuh)",
                                    loudnessCurve = buildEnergyEnvelope(title.hashCode(), 48),
                                )
                            )
                        }
                        401, 403 -> {
                            return@withContext AnalyzeResult.Error(
                                "Video bersifat privat atau dibatasi wilayah (HTTP ${response.code}). Gunakan opsi Cookies atau pilih video lokal."
                            )
                        }
                        404 -> {
                            return@withContext AnalyzeResult.Error(
                                "Video tidak ditemukan (HTTP 404). Pastikan URL ${platform.label} valid dan publik."
                            )
                        }
                        429 -> {
                            return@withContext AnalyzeResult.Error(
                                "Terkena batas permintaan / rate limit (HTTP 429). Coba lagi beberapa saat."
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall through to structured URL fallback so offline preview remains testable with clear note
            }
        }

        // Graceful fallback when Instagram blocks anonymous oEmbed or network is offline
        val idHint = withScheme.substringAfterLast('/').substringBefore('?').take(18).ifBlank { "media" }
        val isVertical = platform == VideoPlatform.TIKTOK ||
            withScheme.contains("/reel", ignoreCase = true) ||
            withScheme.contains("/shorts/", ignoreCase = true)
        AnalyzeResult.Success(
            AnalyzedVideo(
                sourceUrl = withScheme,
                platform = platform,
                title = "${platform.label} Clip Project • $idHint",
                author = "${platform.label} Creator",
                durationSec = if (isVertical) 95 else 360,
                width = if (isVertical) 1080 else 1920,
                height = if (isVertical) 1920 else 1080,
                fps = 30,
                thumbnailUrl = null,
                isRealMetadata = false,
                analysisSourceNote = if (platform == VideoPlatform.INSTAGRAM) {
                    "Instagram membatasi akses metadata langsung — preview URL siap diproses (atau pilih video lokal untuk trim nyata)"
                } else {
                    "Tidak dapat menjangkau oEmbed saat ini — menggunakan metadata preview URL (pilih video lokal untuk ekstraksi nyata)"
                },
                loudnessCurve = buildEnergyEnvelope(withScheme.hashCode(), 48),
            )
        )
    }

    suspend fun analyzeLocalVideo(uri: Uri): AnalyzeResult = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val actualW = if (rotation == 90 || rotation == 270) height else width
            val actualH = if (rotation == 90 || rotation == 270) width else height
            val title = queryDisplayName(uri).substringBeforeLast('.').ifBlank { "Video Lokal" }

            // Save first real frame thumbnail to cacheDir
            val thumbDir = File(context.cacheDir, "thumbs").apply { if (!exists()) mkdirs() }
            val thumbFile = File(thumbDir, "thumb_${System.currentTimeMillis()}.jpg")
            val frame = retriever.getFrameAtTime(minOf(durationMs * 1000L / 4L, 2_000_000L), MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            val savedThumbPath = if (frame != null) {
                FileOutputStream(thumbFile).use { out ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                frame.recycle()
                thumbFile.absolutePath
            } else {
                null
            }

            // Sample lightweight visual-energy/scene-change curve from up to 16 frames
            val energyCurve = sampleSceneEnergyCurve(retriever, durationMs)
            val durationSec = (durationMs / 1000L).toInt().coerceAtLeast(5)

            AnalyzeResult.Success(
                AnalyzedVideo(
                    sourceUrl = uri.toString(),
                    localVideoUri = uri.toString(),
                    platform = VideoPlatform.LOCAL,
                    title = title,
                    author = "Perangkat Ini",
                    durationSec = durationSec,
                    width = actualW,
                    height = actualH,
                    fps = 30,
                    localThumbPath = savedThumbPath,
                    isRealMetadata = true,
                    analysisSourceNote = "Diekstrak langsung via Android MediaMetadataRetriever • Trim MP4 & SRT nyata aktif",
                    loudnessCurve = energyCurve,
                )
            )
        } catch (e: Exception) {
            AnalyzeResult.Error("Gagal membaca file video lokal: ${e.localizedMessage ?: "format tidak didukung"}")
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun sampleSceneEnergyCurve(retriever: MediaMetadataRetriever, durationMs: Long): List<Float> {
        if (durationMs <= 1000L) return buildEnergyEnvelope(42, 32)
        val samples = 16
        val brightness = mutableListOf<Float>()
        for (i in 0 until samples) {
            val timeUs = (durationMs * 1000L * i) / samples
            val bmp = try {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            }
            if (bmp != null) {
                val scaled = Bitmap.createScaledBitmap(bmp, 8, 8, false)
                var sum = 0f
                for (x in 0 until 8) {
                    for (y in 0 until 8) {
                        val px = scaled.getPixel(x, y)
                        val r = (px shr 16) and 0xFF
                        val g = (px shr 8) and 0xFF
                        val b = px and 0xFF
                        sum += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    }
                }
                brightness.add(sum / 64f)
                scaled.recycle()
                if (scaled !== bmp) bmp.recycle()
            } else {
                brightness.add(0.4f)
            }
        }
        // Compute frame-to-frame scene delta + expand to 48 bars
        val deltas = brightness.mapIndexed { idx, v ->
            val prev = if (idx == 0) v else brightness[idx - 1]
            (0.32f + abs(v - prev) * 2.8f + v * 0.25f).coerceIn(0.15f, 1f)
        }
        return List(48) { idx ->
            val mapped = (idx.toFloat() / 47f) * (deltas.size - 1)
            val lo = mapped.toInt().coerceIn(0, deltas.lastIndex)
            val hi = (lo + 1).coerceIn(0, deltas.lastIndex)
            val frac = mapped - lo
            (deltas[lo] * (1f - frac) + deltas[hi] * frac).coerceIn(0.15f, 1f)
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "video_lokal.mp4"
        } catch (_: Exception) {
            "video_lokal.mp4"
        }
    }

    fun buildEnergyEnvelope(seed: Int, count: Int): List<Float> {
        return List(count) { i ->
            val t = i.toDouble() / count.toDouble()
            val wave = abs(sin(t * 9.0 + (seed % 7))) * 0.52 + abs(sin(t * 21.0 + (seed % 5))) * 0.34
            (0.18 + wave).toFloat().coerceIn(0.15f, 0.98f)
        }
    }
}
