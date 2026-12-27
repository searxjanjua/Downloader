package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DownloadEntity): Long

    @Query(
        "UPDATE downloads SET bytesDownloaded = :bytesDownloaded, totalBytes = :totalBytes, status = :status WHERE id = :id"
    )
    suspend fun updateProgress(
        id: Long,
        bytesDownloaded: Long,
        totalBytes: Long,
        status: String
    )

    @Query(
        "UPDATE downloads SET status = :status, savedUri = :savedUri, totalBytes = :totalBytes, bytesDownloaded = :bytesDownloaded, errorMessage = :errorMessage WHERE id = :id"
    )
    suspend fun finishDownload(
        id: Long,
        status: String,
        savedUri: String?,
        totalBytes: Long,
        bytesDownloaded: Long,
        errorMessage: String?
    )

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}
