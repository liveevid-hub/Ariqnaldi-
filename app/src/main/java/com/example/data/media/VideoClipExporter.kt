package com.example.data.media

import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.GeneratedClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Handles real on-device MP4 trimming via [MediaExtractor] + [MediaMuxer],
 * SRT persistence, ZIP archive creation, and Android FileProvider sharing.
 */
class VideoClipExporter(private val context: Context) {

    private val exportsDir: File
        get() {
            val dir = File(context.filesDir, "exports")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

    suspend fun writeSrtFile(filenameBase: String, srtContent: String): File = withContext(Dispatchers.IO) {
        val safeName = filenameBase.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(exportsDir, "$safeName.srt")
        file.writeText(srtContent)
        file
    }

    /**
     * Real lossless MP4 segment trimming for picked local videos using Android MediaExtractor/MediaMuxer.
     * Returns null gracefully if source codec/container cannot be remuxed directly.
     */
    suspend fun trimLocalVideoSegment(
        sourceUriString: String,
        outputFilename: String,
        startSec: Int,
        endSec: Int,
    ): File? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceUriString)
        val safeName = outputFilename.substringBeforeLast('.').replace(Regex("[^a-zA-Z0-9_-]"), "_") + ".mp4"
        val outFile = File(exportsDir, safeName)
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            extractor = MediaExtractor().apply { setDataSource(context, uri, null) }
            val trackCount = extractor.trackCount
            if (trackCount == 0) return@withContext null

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 1024 * 1024

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstTrack = muxer.addTrack(format)
                    trackIndexMap[i] = dstTrack
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }
            if (trackIndexMap.isEmpty()) return@withContext null

            muxer.start()
            val startUs = startSec * 1_000_000L
            val endUs = endSec * 1_000_000L
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            while (true) {
                val sampleTrack = extractor.sampleTrackIndex
                if (sampleTrack < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > endUs) break
                val dstTrack = trackIndexMap[sampleTrack]
                if (dstTrack != null) {
                    bufferInfo.size = extractor.readSampleData(buffer, 0)
                    if (bufferInfo.size < 0) break
                    bufferInfo.presentationTimeUs = (sampleTime - startUs).coerceAtLeast(0L)
                    bufferInfo.offset = 0
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                }
                extractor.advance()
            }
            muxer.stop()
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Exception) {
            if (outFile.exists()) outFile.delete()
            null
        } finally {
            try {
                extractor?.release()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun createZipBundle(projectTitle: String, clips: List<GeneratedClip>): File = withContext(Dispatchers.IO) {
        val safeProject = projectTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(24).ifBlank { "autoclip" }
        val zipFile = File(exportsDir, "${safeProject}_bundle_${System.currentTimeMillis()}.zip")
        val manifest = JSONArray()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
            clips.forEach { clip ->
                val srtEntryName = "${clip.filename.substringBeforeLast('.')}.srt"
                zos.putNextEntry(ZipEntry(srtEntryName))
                zos.write(clip.srtContent.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                val videoPath = clip.exportedVideoPath
                if (!videoPath.isNullOrBlank()) {
                    val vFile = File(videoPath)
                    if (vFile.exists() && vFile.length() > 0L) {
                        zos.putNextEntry(ZipEntry(clip.filename))
                        FileInputStream(vFile).use { fis -> fis.copyTo(zos) }
                        zos.closeEntry()
                    }
                }

                manifest.put(
                    JSONObject().apply {
                        put("clipIndex", clip.clipIndex)
                        put("title", clip.title)
                        put("filename", clip.filename)
                        put("startSec", clip.startSec)
                        put("endSec", clip.endSec)
                        put("score", clip.score)
                        put("aspectRatio", clip.aspectRatio.label)
                        put("resolution", clip.resolution.shortLabel)
                        put("keywords", JSONArray(clip.keywords))
                        put("isPlaceholderAi", clip.isPlaceholderAi)
                    }
                )
            }

            zos.putNextEntry(ZipEntry("autoclip_manifest.json"))
            zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        zipFile
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareText(content: String, chooserTitle: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
