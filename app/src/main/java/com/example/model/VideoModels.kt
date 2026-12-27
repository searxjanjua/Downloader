package com.example.model

import androidx.compose.runtime.Immutable

enum class VideoPlatform(val displayName: String, val badgeText: String) {
    YOUTUBE("YouTube", "YT"),
    TIKTOK("TikTok", "TT"),
    FACEBOOK("Facebook", "FB"),
    DIRECT("Direct Link", "URL"),
    UNKNOWN("Unsupported", "?")
}

enum class MediaKind {
    VIDEO,
    AUDIO
}

enum class DownloadStatus {
    PREPARING,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class MainTab {
    FETCH,
    DOWNLOADS,
    SETTINGS
}

@Immutable
data class MediaFormatOption(
    val id: String,
    val label: String,
    val resolutionTag: String,
    val container: String,
    val kind: MediaKind,
    val url: String,
    val mimeType: String,
    val sizeBytes: Long? = null,
    val isEstimatedSize: Boolean = false,
    val fps: Int? = null,
    val bitrateKbps: Int? = null,
    val isNoWatermark: Boolean = false,
    val hasAudio: Boolean = true,
    val note: String? = null
) {
    val fileExtension: String
        get() = container.lowercase().trimStart('.')
}

@Immutable
data class VideoMetadata(
    val sourceUrl: String,
    val platform: VideoPlatform,
    val videoId: String?,
    val title: String,
    val author: String,
    val thumbnailUrl: String?,
    val fallbackThumbnailUrl: String? = null,
    val durationSeconds: Long? = null,
    val formats: List<MediaFormatOption> = emptyList(),
    val isLoadingFormats: Boolean = false,
    val statusMessage: String? = null,
    val extractionError: String? = null
) {
    val videoFormats: List<MediaFormatOption>
        get() = formats.filter { it.kind == MediaKind.VIDEO }

    val audioFormats: List<MediaFormatOption>
        get() = formats.filter { it.kind == MediaKind.AUDIO }
}

sealed interface DownloadDestination {
    val displayName: String
    val shortPath: String

    data class SafFolder(
        val treeUriString: String,
        override val displayName: String
    ) : DownloadDestination {
        override val shortPath: String get() = "Selected • $displayName"
    }

    data class MediaStorePreset(
        val id: String,
        override val displayName: String,
        override val shortPath: String,
        val subFolder: String
    ) : DownloadDestination {
        companion object {
            val DOWNLOADS = MediaStorePreset(
                id = "downloads",
                displayName = "Downloads",
                shortPath = "Downloads/ClipPulse",
                subFolder = "ClipPulse"
            )
            val MOVIES = MediaStorePreset(
                id = "movies",
                displayName = "Movies",
                shortPath = "Movies/ClipPulse",
                subFolder = "ClipPulse"
            )
            val MUSIC = MediaStorePreset(
                id = "music",
                displayName = "Music",
                shortPath = "Music/ClipPulse",
                subFolder = "ClipPulse"
            )
            val ALL = listOf(DOWNLOADS, MOVIES, MUSIC)
        }
    }
}

@Immutable
data class ActiveDownloadState(
    val recordId: Long,
    val title: String,
    val platform: VideoPlatform,
    val thumbnailUrl: String?,
    val resolutionLabel: String,
    val fileExtension: String,
    val destinationLabel: String,
    val kind: MediaKind,
    val status: DownloadStatus,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Double = 0.0,
    val etaSeconds: Long? = null,
    val errorMessage: String? = null,
    val savedUri: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
