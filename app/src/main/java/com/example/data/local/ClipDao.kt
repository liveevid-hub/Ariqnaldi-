package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipDao {
    @Query("SELECT * FROM clip_projects ORDER BY createdAt DESC")
    fun observeProjects(): Flow<List<ClipProjectEntity>>

    @Query("SELECT * FROM generated_clips ORDER BY createdAt DESC, clipIndex ASC")
    fun observeAllClips(): Flow<List<GeneratedClipEntity>>

    @Query("SELECT * FROM generated_clips WHERE projectId = :projectId ORDER BY clipIndex ASC")
    fun observeClipsForProject(projectId: String): Flow<List<GeneratedClipEntity>>

    @Query("SELECT * FROM generated_clips WHERE projectId = :projectId ORDER BY clipIndex ASC")
    suspend fun getClipsForProject(projectId: String): List<GeneratedClipEntity>

    @Query("SELECT * FROM clip_projects WHERE projectId = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): ClipProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ClipProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClips(clips: List<GeneratedClipEntity>)

    @Query("DELETE FROM clip_projects WHERE projectId = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query("DELETE FROM generated_clips WHERE id = :clipId")
    suspend fun deleteClipById(clipId: String)
}
