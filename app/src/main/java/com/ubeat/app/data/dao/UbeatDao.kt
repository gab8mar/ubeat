package com.ubeat.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ubeat.app.data.entity.DownloadedPackEntity
import com.ubeat.app.data.entity.ProjectEntity
import com.ubeat.app.data.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UbeatDao {

    @Query("SELECT * FROM projects ORDER BY updatedAtMillis DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY updatedAtMillis DESC LIMIT 1")
    suspend fun getLatestProject(): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    @Query("SELECT * FROM tracks WHERE projectId = :projectId ORDER BY trackNumber ASC")
    suspend fun getTracksForProject(projectId: Long): List<TrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE projectId = :projectId")
    suspend fun deleteTracksForProject(projectId: Long)

    @Transaction
    suspend fun replaceTracksForProject(projectId: Long, tracks: List<TrackEntity>) {
        deleteTracksForProject(projectId)
        insertTracks(tracks)
    }

    @Query("SELECT * FROM downloaded_packs ORDER BY downloadedAtMillis DESC")
    fun observeDownloadedPacks(): Flow<List<DownloadedPackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadedPack(pack: DownloadedPackEntity)

    @Query("DELETE FROM downloaded_packs WHERE id = :packId")
    suspend fun deleteDownloadedPack(packId: String)
}
