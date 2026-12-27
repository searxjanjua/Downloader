package com.example.data.repository

import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPrefsData
import com.example.data.network.DownloadChunkUpdate
import com.example.data.network.DownloadCompletionResult
import com.example.data.network.DownloadEngine
import com.example.data.network.VideoExtractor
import com.example.model.DownloadDestination
import com.example.model.DownloadStatus
import com.example.model.MediaFormatOption
import com.example.model.VideoMetadata
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow

class MediaRepository(
    private val extractor: VideoExtractor,
    private val downloadEngine: DownloadEngine,
    private val downloadDao: DownloadDao,
    private val userPreferences: UserPreferences
) {
    val downloadsFlow: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val prefsFlow: Flow<UserPrefsData> = userPreferences.prefsFlow

    suspend fun extractVideo(
        url: String,
        onPartialUpdate: (VideoMetadata) -> Unit
    ): VideoMetadata = extractor.extractMetadata(url, onPartialUpdate)

    suspend fun createDownloadRecord(
        metadata: VideoMetadata,
        format: MediaFormatOption,
        destination: DownloadDestination
    ): Long {
        val entity = DownloadEntity(
            title = metadata.title,
            sourceUrl = metadata.sourceUrl,
            platform = metadata.platform.name,
            thumbnailUrl = metadata.thumbnailUrl ?: metadata.fallbackThumbnailUrl,
            resolutionLabel = format.resolutionTag,
            mediaKind = format.kind.name,
            fileExtension = format.fileExtension,
            mimeType = format.mimeType,
            destinationLabel = destination.shortPath,
            savedUri = null,
            totalBytes = format.sizeBytes ?: -1L,
            bytesDownloaded = 0L,
            status = DownloadStatus.PREPARING.name
        )
        return downloadDao.insert(entity)
    }

    suspend fun executeDownload(
        recordId: Long,
        metadata: VideoMetadata,
        format: MediaFormatOption,
        destination: DownloadDestination,
        onProgress: (DownloadChunkUpdate) -> Unit
    ): DownloadCompletionResult {
        val baseName = Formatters.sanitizeFileName(metadata.title)
        val tag = format.resolutionTag.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
        val fileName = "${baseName}_${tag}.${format.fileExtension}"

        var lastDbSync = 0L
        return downloadEngine.downloadFile(
            url = format.url,
            fileNameWithExt = fileName,
            mimeType = format.mimeType,
            kind = format.kind,
            destination = destination,
            knownTotalBytes = format.sizeBytes ?: -1L,
            onProgress = { chunk ->
                onProgress(chunk)
                val now = System.currentTimeMillis()
                if (now - lastDbSync >= 700L) {
                    lastDbSync = now
                }
            }
        )
    }

    suspend fun markDownloadProgress(recordId: Long, downloaded: Long, total: Long, status: DownloadStatus) {
        downloadDao.updateProgress(recordId, downloaded, total, status.name)
    }

    suspend fun finishDownload(
        recordId: Long,
        status: DownloadStatus,
        savedUri: String?,
        totalBytes: Long,
        bytesDownloaded: Long,
        errorMessage: String? = null
    ) {
        downloadDao.finishDownload(
            id = recordId,
            status = status.name,
            savedUri = savedUri,
            totalBytes = totalBytes,
            bytesDownloaded = bytesDownloaded,
            errorMessage = errorMessage
        )
    }

    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)

    suspend fun clearHistory() = downloadDao.clearAll()

    suspend fun saveSafFolder(uri: String, name: String) = userPreferences.saveSafFolder(uri, name)
    suspend fun saveLastPreset(presetId: String) = userPreferences.saveLastPreset(presetId)
    suspend fun setAutoDetectClipboard(enabled: Boolean) = userPreferences.setAutoDetectClipboard(enabled)
    suspend fun setNeonGlowEnabled(enabled: Boolean) = userPreferences.setNeonGlowEnabled(enabled)
    suspend fun setDefaultQuality(quality: String) = userPreferences.setDefaultQuality(quality)
}
