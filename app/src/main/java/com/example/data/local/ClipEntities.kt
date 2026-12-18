package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "clip_projects")
data class ClipProjectEntity(
    @PrimaryKey val projectId: String,
    val title: String,
    val sourceUrl: String,
    val localVideoUri: String?,
    val platform: String,
    val author: String,
    val durationSec: Int,
    val width: Int,
    val height: Int,
    val aspectRatio: String,
    val thumbnailUrl: String?,
    val localThumbPath: String?,
    val isPlaceholderAi: Boolean,
    val createdAt: Long,
)

@Entity(
    tableName = "generated_clips",
    foreignKeys = [
        ForeignKey(
            entity = ClipProjectEntity::class,
            parentColumns = ["projectId"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class GeneratedClipEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val clipIndex: Int,
    val title: String,
    val filename: String,
    val startSec: Int,
    val endSec: Int,
    val score: Int,
    val reason: String,
    val keywordsCsv: String,
    val aspectRatio: String,
    val resolution: String,
    val format: String,
    val srtContent: String,
    val srtFilePath: String?,
    val exportedVideoPath: String?,
    val sourceLocalVideoUri: String?,
    val thumbnailUrl: String?,
    val localThumbPath: String?,
    val isPlaceholderAi: Boolean,
    val sizeBytes: Long,
    val createdAt: Long,
)
