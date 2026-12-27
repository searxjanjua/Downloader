package com.example.data.network

import com.example.model.VideoMetadata
import com.example.model.VideoPlatform
import java.net.URI
import java.util.regex.Pattern

object PlatformUrlParser {

    private val URL_EXTRACT_REGEX = Pattern.compile(
        "(https?://[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)",
        Pattern.CASE_INSENSITIVE
    )

    private val YOUTUBE_ID_PATTERNS = listOf(
        Pattern.compile("(?:youtube\\.com/watch\\?.*v=)([A-Za-z0-9_-]{11})"),
        Pattern.compile("(?:youtu\\.be/)([A-Za-z0-9_-]{11})"),
        Pattern.compile("(?:youtube\\.com/shorts/)([A-Za-z0-9_-]{11})"),
        Pattern.compile("(?:youtube\\.com/live/)([A-Za-z0-9_-]{11})"),
        Pattern.compile("(?:youtube\\.com/embed/)([A-Za-z0-9_-]{11})")
    )

    private val DIRECT_MEDIA_EXTENSIONS = listOf(
        ".mp4", ".webm", ".mkv", ".mov", ".m4v", ".mp3", ".m4a", ".aac", ".ogg", ".wav"
    )

    fun extractFirstUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val matcher = URL_EXTRACT_REGEX.matcher(trimmed)
        if (matcher.find()) {
            return matcher.group(1)?.trimEnd('.', ',', ')', ']', '"', '\'')
        }
        return null
    }

    fun detectPlatform(url: String): VideoPlatform {
        val host = runCatching { URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
        val path = runCatching { URI(url).path?.lowercase().orEmpty() }.getOrDefault("")
        return when {
            host.contains("youtube.com") || host.contains("youtu.be") || host.contains("youtube-nocookie.com") -> {
                VideoPlatform.YOUTUBE
            }
            host.contains("tiktok.com") || host.contains("douyin.com") -> {
                VideoPlatform.TIKTOK
            }
            host.contains("facebook.com") || host.contains("fb.watch") || host.contains("fb.com") -> {
                VideoPlatform.FACEBOOK
            }
            DIRECT_MEDIA_EXTENSIONS.any { path.endsWith(it) } -> {
                VideoPlatform.DIRECT
            }
            url.startsWith("https://") || url.startsWith("http://") -> {
                VideoPlatform.DIRECT
            }
            else -> VideoPlatform.UNKNOWN
        }
    }

    fun extractYouTubeVideoId(url: String): String? {
        for (pattern in YOUTUBE_ID_PATTERNS) {
            val matcher = pattern.matcher(url)
            if (matcher.find()) {
                return matcher.group(1)
            }
        }
        return null
    }

    fun buildInstantPreview(url: String): VideoMetadata? {
        val platform = detectPlatform(url)
        if (platform == VideoPlatform.UNKNOWN) return null

        return when (platform) {
            VideoPlatform.YOUTUBE -> {
                val id = extractYouTubeVideoId(url)
                val maxRes = id?.let { "https://i.ytimg.com/vi/$it/maxresdefault.jpg" }
                val fallback = id?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
                VideoMetadata(
                    sourceUrl = url,
                    platform = platform,
                    videoId = id,
                    title = "Loading YouTube details…",
                    author = "YouTube",
                    thumbnailUrl = maxRes,
                    fallbackThumbnailUrl = fallback,
                    isLoadingFormats = true,
                    statusMessage = "Instant thumbnail loaded • fetching resolutions…"
                )
            }
            VideoPlatform.TIKTOK -> {
                VideoMetadata(
                    sourceUrl = url,
                    platform = platform,
                    videoId = null,
                    title = "Loading TikTok video…",
                    author = "TikTok • No Watermark",
                    thumbnailUrl = null,
                    isLoadingFormats = true,
                    statusMessage = "Extracting watermark-free HD streams…"
                )
            }
            VideoPlatform.FACEBOOK -> {
                VideoMetadata(
                    sourceUrl = url,
                    platform = platform,
                    videoId = null,
                    title = "Loading Facebook video…",
                    author = "Facebook",
                    thumbnailUrl = null,
                    isLoadingFormats = true,
                    statusMessage = "Resolving HD/SD video qualities…"
                )
            }
            VideoPlatform.DIRECT -> {
                val fileName = runCatching {
                    URI(url).path?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                }.getOrNull() ?: "Direct Media File"
                VideoMetadata(
                    sourceUrl = url,
                    platform = platform,
                    videoId = null,
                    title = fileName,
                    author = runCatching { URI(url).host ?: "Direct Server" }.getOrDefault("Direct Server"),
                    thumbnailUrl = null,
                    isLoadingFormats = true,
                    statusMessage = "Checking file size & stream headers…"
                )
            }
            VideoPlatform.UNKNOWN -> null
        }
    }
}
