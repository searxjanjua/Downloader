package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceUrl: String,
    val platform: String,
    val thumbnailUrl: String?,
    val resolutionLabel: String,
    val mediaKind: String,
    val fileExtension: String,
    val mimeType: String,
    val destinationLabel: String,
    val savedUri: String?,
    val totalBytes: Long,
    val bytesDownloaded: Long,
    val status: String,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
