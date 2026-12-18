package com.example.data.local

import com.example.data.model.AnalyzedVideo
import com.example.data.model.AspectRatioOption
import com.example.data.model.ClipProjectSummary
import com.example.data.model.GeneratedClip
import com.example.data.model.OutputFormat
import com.example.data.model.OutputResolution
import com.example.data.model.VideoPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class ClipHistoryRepository(private val clipDao: ClipDao) {

    val projectSummaries: Flow<List<ClipProjectSummary>> = combine(
        clipDao.observeProjects(),
        clipDao.observeAllClips(),
    ) { projects, clips ->
        val grouped = clips.groupBy { it.projectId }
        projects.map { project ->
            val count = grouped[project.projectId]?.size ?: 0
            ClipProjectSummary(
                projectId = project.projectId,
                title = project.title,
                sourceUrl = project.sourceUrl,
                localVideoUri = project.localVideoUri,
                platform = enumOrDefault(project.platform, VideoPlatform.YOUTUBE),
                durationSec = project.durationSec,
                resolutionText = "${project.width}x${project.height}",
                aspectRatio = enumOrDefault(project.aspectRatio, AspectRatioOption.VERTICAL_9_16),
                clipCount = count,
                thumbnailUrl = project.thumbnailUrl,
                localThumbPath = project.localThumbPath,
                isPlaceholderAi = project.isPlaceholderAi,
                createdAt = project.createdAt,
            )
        }
    }

    fun observeClipsForProject(projectId: String): Flow<List<GeneratedClip>> =
        clipDao.observeClipsForProject(projectId).map { entities ->
            entities.map { it.toDomain() }
        }

    suspend fun getClipsForProject(projectId: String): List<GeneratedClip> =
        clipDao.getClipsForProject(projectId).map { it.toDomain() }

    suspend fun getAnalyzedVideoForProject(projectId: String): AnalyzedVideo? {
        val entity = clipDao.getProjectById(projectId) ?: return null
        return AnalyzedVideo(
            id = entity.projectId,
            sourceUrl = entity.sourceUrl,
            localVideoUri = entity.localVideoUri,
            platform = enumOrDefault(entity.platform, VideoPlatform.YOUTUBE),
            title = entity.title,
            author = entity.author,
            durationSec = entity.durationSec,
            width = entity.width,
            height = entity.height,
            thumbnailUrl = entity.thumbnailUrl,
            localThumbPath = entity.localThumbPath,
            isRealMetadata = true,
            analysisSourceNote = "Dimuat dari riwayat SQLite",
        )
    }

    suspend fun saveProjectAndClips(
        video: AnalyzedVideo,
        aspectRatio: AspectRatioOption,
        clips: List<GeneratedClip>,
    ) {
        val now = System.currentTimeMillis()
        val projectEntity = ClipProjectEntity(
            projectId = video.id,
            title = video.title,
            sourceUrl = video.sourceUrl,
            localVideoUri = video.localVideoUri,
            platform = video.platform.name,
            author = video.author,
            durationSec = video.durationSec,
            width = video.width,
            height = video.height,
            aspectRatio = aspectRatio.name,
            thumbnailUrl = video.thumbnailUrl,
            localThumbPath = video.localThumbPath,
            isPlaceholderAi = clips.any { it.isPlaceholderAi },
            createdAt = now,
        )
        clipDao.insertProject(projectEntity)
        clipDao.insertClips(clips.map { it.toEntity() })
    }

    suspend fun deleteProject(projectId: String) = clipDao.deleteProjectById(projectId)

    suspend fun deleteClip(clipId: String) = clipDao.deleteClipById(clipId)

    private fun GeneratedClip.toEntity() = GeneratedClipEntity(
        id = id,
        projectId = projectId,
        clipIndex = clipIndex,
        title = title,
        filename = filename,
        startSec = startSec,
        endSec = endSec,
        score = score,
        reason = reason,
        keywordsCsv = keywords.joinToString(","),
        aspectRatio = aspectRatio.name,
        resolution = resolution.name,
        format = format.name,
        srtContent = srtContent,
        srtFilePath = srtFilePath,
        exportedVideoPath = exportedVideoPath,
        sourceLocalVideoUri = sourceLocalVideoUri,
        thumbnailUrl = thumbnailUrl,
        localThumbPath = localThumbPath,
        isPlaceholderAi = isPlaceholderAi,
        sizeBytes = sizeBytes,
        createdAt = createdAt,
    )

    private fun GeneratedClipEntity.toDomain() = GeneratedClip(
        id = id,
        projectId = projectId,
        clipIndex = clipIndex,
        title = title,
        filename = filename,
        startSec = startSec,
        endSec = endSec,
        score = score,
        reason = reason,
        keywords = keywordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        aspectRatio = enumOrDefault(aspectRatio, AspectRatioOption.VERTICAL_9_16),
        resolution = enumOrDefault(resolution, OutputResolution.FHD_1080),
        format = enumOrDefault(format, OutputFormat.MP4),
        srtContent = srtContent,
        srtFilePath = srtFilePath,
        exportedVideoPath = exportedVideoPath,
        sourceLocalVideoUri = sourceLocalVideoUri,
        thumbnailUrl = thumbnailUrl,
        localThumbPath = localThumbPath,
        isPlaceholderAi = isPlaceholderAi,
        sizeBytes = sizeBytes,
        createdAt = createdAt,
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
