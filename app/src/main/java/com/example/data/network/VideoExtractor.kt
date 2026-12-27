package com.example.data.network

import com.example.model.MediaFormatOption
import com.example.model.MediaKind
import com.example.model.VideoMetadata
import com.example.model.VideoPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class VideoExtractor {

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val desktopUa =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private val mobileUa =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    suspend fun extractMetadata(
        url: String,
        onPartialUpdate: (VideoMetadata) -> Unit
    ): VideoMetadata = withContext(Dispatchers.IO) {
        val platform = PlatformUrlParser.detectPlatform(url)
        val instant = PlatformUrlParser.buildInstantPreview(url)
            ?: return@withContext VideoMetadata(
                sourceUrl = url,
                platform = VideoPlatform.UNKNOWN,
                videoId = null,
                title = "Unsupported link",
                author = "",
                thumbnailUrl = null,
                isLoadingFormats = false,
                extractionError = "Paste a valid YouTube, TikTok, Facebook, or direct MP4/MP3 link."
            )

        onPartialUpdate(instant)

        runCatching {
            when (platform) {
                VideoPlatform.TIKTOK -> extractTikTok(url, instant, onPartialUpdate)
                VideoPlatform.YOUTUBE -> extractYouTube(url, instant, onPartialUpdate)
                VideoPlatform.FACEBOOK -> extractFacebook(url, instant, onPartialUpdate)
                VideoPlatform.DIRECT -> extractDirect(url, instant)
                VideoPlatform.UNKNOWN -> instant.copy(
                    isLoadingFormats = false,
                    extractionError = "Unsupported URL format."
                )
            }
        }.getOrElse { ex ->
            instant.copy(
                isLoadingFormats = false,
                extractionError = ex.message ?: "Unable to fetch media info. Check the link and try again."
            )
        }
    }

    private suspend fun extractTikTok(
        url: String,
        instant: VideoMetadata,
        onPartialUpdate: (VideoMetadata) -> Unit
    ): VideoMetadata = coroutineScope {
        val encoded = URLEncoder.encode(url, StandardCharsets.UTF_8.name())
        val apiUrl = "https://www.tikwm.com/api/?url=$encoded&hd=1"
        val request = Request.Builder()
            .url(apiUrl)
            .header("User-Agent", desktopUa)
            .header("Accept", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                return@coroutineScope instant.copy(
                    isLoadingFormats = false,
                    extractionError = "TikTok extractor returned HTTP ${response.code}. Try again shortly."
                )
            }
            val body = response.body?.string().orEmpty()
            val root = JSONObject(body)
            if (root.optInt("code", -1) != 0) {
                val msg = root.optString("msg", "Could not parse this TikTok link.")
                return@coroutineScope instant.copy(
                    isLoadingFormats = false,
                    extractionError = msg.ifBlank { "This TikTok video may be private or unavailable." }
                )
            }

            val data = root.optJSONObject("data") ?: return@coroutineScope instant.copy(
                isLoadingFormats = false,
                extractionError = "Empty TikTok response."
            )

            val title = data.optString("title").ifBlank { "TikTok Video" }
            val authorObj = data.optJSONObject("author")
            val authorName = authorObj?.optString("nickname")?.ifBlank {
                authorObj.optString("unique_id", "TikTok Creator")
            } ?: "TikTok Creator"
            val cover = data.optString("origin_cover")
                .ifBlank { data.optString("cover") }
                .takeIf { it.isNotBlank() }
            val durationSec = data.optLong("duration", 0L).takeIf { it > 0L }

            val hdUrl = data.optString("hdplay").takeIf { it.startsWith("http") }
            val playUrl = data.optString("play").takeIf { it.startsWith("http") }
            val musicUrl = data.optString("music").takeIf { it.startsWith("http") }

            val hdSizeRaw = data.optLong("hd_size", 0L).takeIf { it > 0L }
            val sdSizeRaw = data.optLong("size", 0L).takeIf { it > 0L }

            // Push instant thumbnail + title immediately before HEAD checks
            val partial = instant.copy(
                title = title,
                author = authorName,
                thumbnailUrl = cover,
                durationSeconds = durationSec,
                isLoadingFormats = true,
                statusMessage = "Thumbnail ready • measuring exact MB sizes…"
            )
            onPartialUpdate(partial)

            val hdSizeDef = async {
                hdSizeRaw ?: hdUrl?.let { fetchContentLength(it) }
            }
            val sdSizeDef = async {
                sdSizeRaw ?: playUrl?.let { fetchContentLength(it) }
            }
            val musicSizeDef = async {
                musicUrl?.let { fetchContentLength(it) }
            }

            val formats = mutableListOf<MediaFormatOption>()
            if (hdUrl != null) {
                formats.add(
                    MediaFormatOption(
                        id = "tt_hd_nowm",
                        label = "Full HD • 1080p",
                        resolutionTag = "1080p HD",
                        container = "mp4",
                        kind = MediaKind.VIDEO,
                        url = hdUrl,
                        mimeType = "video/mp4",
                        sizeBytes = hdSizeDef.await(),
                        isNoWatermark = true,
                        hasAudio = true,
                        note = "No Watermark • Original Quality"
                    )
                )
            }
            if (playUrl != null) {
                formats.add(
                    MediaFormatOption(
                        id = "tt_sd_nowm",
                        label = "Standard • 720p",
                        resolutionTag = "720p",
                        container = "mp4",
                        kind = MediaKind.VIDEO,
                        url = playUrl,
                        mimeType = "video/mp4",
                        sizeBytes = sdSizeDef.await(),
                        isNoWatermark = true,
                        hasAudio = true,
                        note = "No Watermark • Fast Save"
                    )
                )
            }
            if (musicUrl != null) {
                val musicSize = musicSizeDef.await()
                formats.add(
                    MediaFormatOption(
                        id = "tt_audio_mp3",
                        label = "Original Sound • MP3",
                        resolutionTag = "Audio MP3",
                        container = "mp3",
                        kind = MediaKind.AUDIO,
                        url = musicUrl,
                        mimeType = "audio/mpeg",
                        sizeBytes = musicSize,
                        bitrateKbps = 128,
                        isNoWatermark = true,
                        hasAudio = true,
                        note = "Extracted Audio Track"
                    )
                )
            }

            return@coroutineScope partial.copy(
                formats = formats,
                isLoadingFormats = false,
                statusMessage = if (formats.isNotEmpty()) "No-watermark streams ready" else null,
                extractionError = if (formats.isEmpty()) "No downloadable streams found for this TikTok." else null
            )
        }
    }

    private suspend fun extractYouTube(
        url: String,
        instant: VideoMetadata,
        onPartialUpdate: (VideoMetadata) -> Unit
    ): VideoMetadata = coroutineScope {
        val videoId = instant.videoId ?: return@coroutineScope instant.copy(
            isLoadingFormats = false,
            extractionError = "Could not detect YouTube video ID from this link."
        )

        val oEmbedDeferred = async { fetchYouTubeOEmbed(url) }
        val playerDeferred = async { fetchYouTubeInnertube(videoId) }

        val oEmbed = oEmbedDeferred.await()
        val withOEmbed = instant.copy(
            title = oEmbed?.first ?: instant.title,
            author = oEmbed?.second ?: instant.author,
            thumbnailUrl = instant.thumbnailUrl,
            fallbackThumbnailUrl = instant.fallbackThumbnailUrl,
            statusMessage = "Fetching available YouTube resolutions…"
        )
        onPartialUpdate(withOEmbed)

        val playerResult = playerDeferred.await()
        val finalTitle = playerResult.title?.takeIf { it.isNotBlank() } ?: withOEmbed.title.let {
            if (it.startsWith("Loading")) "YouTube Video ($videoId)" else it
        }
        val finalAuthor = playerResult.author?.takeIf { it.isNotBlank() } ?: withOEmbed.author
        val finalThumb = playerResult.thumbnailUrl ?: withOEmbed.thumbnailUrl
        val formats = playerResult.formats

        withOEmbed.copy(
            title = finalTitle,
            author = finalAuthor,
            thumbnailUrl = finalThumb,
            durationSeconds = playerResult.durationSeconds,
            formats = formats,
            isLoadingFormats = false,
            statusMessage = if (formats.isNotEmpty()) {
                "${formats.size} stream qualities ready"
            } else {
                null
            },
            extractionError = if (formats.isEmpty()) {
                playerResult.errorMessage
                    ?: "YouTube restricted direct stream URLs for this video. You can preview the thumbnail or open the source video."
            } else {
                null
            }
        )
    }

    private fun fetchYouTubeOEmbed(url: String): Pair<String, String>? {
        return runCatching {
            val encoded = URLEncoder.encode(url, StandardCharsets.UTF_8.name())
            val req = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", desktopUa)
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val json = JSONObject(res.body?.string().orEmpty())
                val title = json.optString("title").takeIf { it.isNotBlank() } ?: return null
                val author = json.optString("author_name").ifBlank { "YouTube" }
                title to author
            }
        }.getOrNull()
    }

    private data class InnertubeResult(
        val title: String? = null,
        val author: String? = null,
        val thumbnailUrl: String? = null,
        val durationSeconds: Long? = null,
        val formats: List<MediaFormatOption> = emptyList(),
        val errorMessage: String? = null
    )

    private fun fetchYouTubeInnertube(videoId: String): InnertubeResult {
        val clients = listOf(
            Triple("ANDROID_VR", "1.60.19", "Mozilla/5.0 (Linux; Android 12; Quest 3) AppleWebKit/537.36"),
            Triple("ANDROID", "19.29.37", "com.google.android.youtube/19.29.37 (Linux; U; Android 14) gzip"),
            Triple("IOS", "19.29.1", "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X)")
        )

        var lastError: String? = null
        for ((clientName, clientVersion, ua) in clients) {
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put(
                    "context",
                    JSONObject().apply {
                        put(
                            "client",
                            JSONObject().apply {
                                put("clientName", clientName)
                                put("clientVersion", clientVersion)
                                put("hl", "en")
                                put("gl", "US")
                                if (clientName == "ANDROID") put("androidSdkVersion", 34)
                                if (clientName == "IOS") put("deviceModel", "iPhone16,2")
                            }
                        )
                    }
                )
            }

            val req = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                .header("User-Agent", ua)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val parsed = runCatching {
                httpClient.newCall(req).execute().use { response ->
                    if (!response.isSuccessful) {
                        lastError = "YouTube returned HTTP ${response.code}"
                        return@use null
                    }
                    val root = JSONObject(response.body?.string().orEmpty())
                    val playability = root.optJSONObject("playabilityStatus")
                    val status = playability?.optString("status")
                    if (status != null && status != "OK") {
                        lastError = playability.optString("reason")
                            .takeIf { it.isNotBlank() }
                            ?: "Video unavailable ($status)"
                    }

                    val details = root.optJSONObject("videoDetails")
                    val title = details?.optString("title")?.takeIf { it.isNotBlank() }
                    val author = details?.optString("author")?.takeIf { it.isNotBlank() }
                    val durationSec = details?.optString("lengthSeconds")?.toLongOrNull()
                    val thumbs = details?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    val bestThumb = thumbs?.let { arr ->
                        if (arr.length() > 0) arr.optJSONObject(arr.length() - 1)?.optString("url") else null
                    }

                    val streaming = root.optJSONObject("streamingData") ?: return@use InnertubeResult(
                        title = title,
                        author = author,
                        thumbnailUrl = bestThumb,
                        durationSeconds = durationSec,
                        errorMessage = lastError
                    )

                    val formats = parseYouTubeFormats(
                        progressive = streaming.optJSONArray("formats"),
                        adaptive = streaming.optJSONArray("adaptiveFormats"),
                        durationSeconds = durationSec
                    )
                    InnertubeResult(
                        title = title,
                        author = author,
                        thumbnailUrl = bestThumb,
                        durationSeconds = durationSec,
                        formats = formats,
                        errorMessage = if (formats.isEmpty()) lastError else null
                    )
                }
            }.getOrNull()

            if (parsed != null && parsed.formats.isNotEmpty()) {
                return parsed
            }
        }

        return InnertubeResult(errorMessage = lastError)
    }

    private fun parseYouTubeFormats(
        progressive: JSONArray?,
        adaptive: JSONArray?,
        durationSeconds: Long?
    ): List<MediaFormatOption> {
        val videoMap = LinkedHashMap<String, MediaFormatOption>()
        val audioList = mutableListOf<MediaFormatOption>()

        fun processItem(item: JSONObject, isProgressive: Boolean) {
            val directUrl = item.optString("url").takeIf { it.startsWith("http") } ?: return
            val mimeRaw = item.optString("mimeType")
            val mimeBase = mimeRaw.substringBefore(';').trim().lowercase()
            val itag = item.optInt("itag", 0)
            val contentLength = item.optString("contentLength").toLongOrNull()?.takeIf { it > 0L }
            val bitrate = item.optInt("bitrate", 0).takeIf { it > 0 }
            val approxMs = item.optString("approxDurationMs").toLongOrNull()
            val durSec = durationSeconds ?: approxMs?.let { it / 1000L }
            val estimatedSize = if (contentLength == null && bitrate != null && durSec != null && durSec > 0L) {
                (bitrate.toLong() * durSec) / 8L
            } else {
                null
            }
            val sizeBytes = contentLength ?: estimatedSize
            val isEstimated = contentLength == null && estimatedSize != null

            if (mimeBase.startsWith("video/")) {
                val height = item.optInt("height", 0)
                val qualityLabel = item.optString("qualityLabel").ifBlank {
                    if (height > 0) "${height}p" else "Video"
                }
                val fps = item.optInt("fps", 0).takeIf { it > 0 }
                val container = if (mimeBase.contains("webm")) "webm" else "mp4"
                val key = "${height}p_${if (isProgressive) "mux" else "vid"}_$container"

                val existing = videoMap[key]
                val candidate = MediaFormatOption(
                    id = "yt_${itag}_${height}",
                    label = buildString {
                        append(qualityLabel)
                        if (container == "mp4") append(" • MP4") else append(" • WEBM")
                        if (isProgressive) append(" (HD Audio)")
                    },
                    resolutionTag = if (height > 0) "${height}p" else qualityLabel,
                    container = container,
                    kind = MediaKind.VIDEO,
                    url = directUrl,
                    mimeType = mimeBase,
                    sizeBytes = sizeBytes,
                    isEstimatedSize = isEstimated,
                    fps = fps,
                    bitrateKbps = bitrate?.let { it / 1000 },
                    hasAudio = isProgressive,
                    note = if (isProgressive) "Video + Audio" else "Video Stream Only"
                )
                if (existing == null || (candidate.sizeBytes ?: 0L) > (existing.sizeBytes ?: 0L)) {
                    videoMap[key] = candidate
                }
            } else if (mimeBase.startsWith("audio/")) {
                val avgKbps = (item.optInt("averageBitrate", 0).takeIf { it > 0 } ?: bitrate ?: 0) / 1000
                val container = if (mimeBase.contains("mp4") || mimeBase.contains("m4a")) "m4a" else "webm"
                val bitrateLabel = if (avgKbps > 0) "${avgKbps} kbps" else "Standard"
                audioList.add(
                    MediaFormatOption(
                        id = "yt_audio_$itag",
                        label = "Audio • $bitrateLabel (${container.uppercase()})",
                        resolutionTag = bitrateLabel,
                        container = container,
                        kind = MediaKind.AUDIO,
                        url = directUrl,
                        mimeType = if (container == "m4a") "audio/mp4" else mimeBase,
                        sizeBytes = sizeBytes,
                        isEstimatedSize = isEstimated,
                        bitrateKbps = avgKbps.takeIf { it > 0 },
                        hasAudio = true,
                        note = if (container == "m4a") "AAC M4A Audio" else "Opus WEBM Audio"
                    )
                )
            }
        }

        if (progressive != null) {
            for (i in 0 until progressive.length()) {
                progressive.optJSONObject(i)?.let { processItem(it, true) }
            }
        }
        if (adaptive != null) {
            for (i in 0 until adaptive.length()) {
                adaptive.optJSONObject(i)?.let { processItem(it, false) }
            }
        }

        val sortedVideos = videoMap.values.sortedWith(
            compareByDescending<MediaFormatOption> { it.hasAudio }
                .thenByDescending { extractResolutionNumber(it.resolutionTag) }
                .thenBy { it.container != "mp4" }
        )
        val sortedAudio = audioList
            .distinctBy { "${it.container}_${(it.bitrateKbps ?: 0) / 32}" }
            .sortedByDescending { it.bitrateKbps ?: 0 }

        return sortedVideos + sortedAudio
    }

    private suspend fun extractFacebook(
        url: String,
        instant: VideoMetadata,
        onPartialUpdate: (VideoMetadata) -> Unit
    ): VideoMetadata = coroutineScope {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", desktopUa)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Sec-Fetch-Mode", "navigate")
            .build()

        var html = httpClient.newCall(req).execute().use { res ->
            if (res.isSuccessful) res.body?.string().orEmpty() else ""
        }

        if (html.isBlank()) {
            val mobileReq = Request.Builder()
                .url(url)
                .header("User-Agent", mobileUa)
                .build()
            html = httpClient.newCall(mobileReq).execute().use { res ->
                if (res.isSuccessful) res.body?.string().orEmpty() else ""
            }
        }

        val title = extractMetaContent(html, "og:title")
            ?: extractMetaContent(html, "twitter:title")
            ?: "Facebook Video"
        val thumb = extractMetaContent(html, "og:image")
            ?.replace("&amp;", "&")
            ?.takeIf { it.startsWith("http") }

        val partial = instant.copy(
            title = decodeHtmlEntities(title),
            author = "Facebook",
            thumbnailUrl = thumb,
            isLoadingFormats = true,
            statusMessage = "Scanning HD & SD video streams…"
        )
        onPartialUpdate(partial)

        val hdUrl = findJsonUrl(
            html,
            listOf(
                "browser_native_hd_url",
                "playable_url_quality_hd",
                "hd_src_no_ratelimit",
                "hd_src"
            )
        )
        val sdUrl = findJsonUrl(
            html,
            listOf(
                "browser_native_sd_url",
                "playable_url",
                "sd_src_no_ratelimit",
                "sd_src"
            )
        )

        val hdLenDef = async { hdUrl?.let { fetchContentLength(it) } }
        val sdLenDef = async { sdUrl?.let { fetchContentLength(it) } }

        val formats = mutableListOf<MediaFormatOption>()
        if (hdUrl != null) {
            formats.add(
                MediaFormatOption(
                    id = "fb_hd",
                    label = "HD Quality • 1080p/720p",
                    resolutionTag = "HD MP4",
                    container = "mp4",
                    kind = MediaKind.VIDEO,
                    url = hdUrl,
                    mimeType = "video/mp4",
                    sizeBytes = hdLenDef.await(),
                    hasAudio = true,
                    note = "Facebook HD Stream"
                )
            )
        }
        if (sdUrl != null && sdUrl != hdUrl) {
            formats.add(
                MediaFormatOption(
                    id = "fb_sd",
                    label = "SD Quality • 480p/360p",
                    resolutionTag = "SD MP4",
                    container = "mp4",
                    kind = MediaKind.VIDEO,
                    url = sdUrl,
                    mimeType = "video/mp4",
                    sizeBytes = sdLenDef.await(),
                    hasAudio = true,
                    note = "Facebook Standard Stream"
                )
            )
        }

        partial.copy(
            formats = formats,
            isLoadingFormats = false,
            statusMessage = if (formats.isNotEmpty()) "${formats.size} Facebook quality options ready" else null,
            extractionError = if (formats.isEmpty()) {
                "Facebook may require login or restrict direct extraction for this post. Make sure the video is public."
            } else {
                null
            }
        )
    }

    private fun extractDirect(url: String, instant: VideoMetadata): VideoMetadata {
        val req = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", desktopUa)
            .build()

        return httpClient.newCall(req).execute().use { res ->
            val contentType = res.header("Content-Type").orEmpty().lowercase()
            val length = res.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0L }
            val isAudio = contentType.startsWith("audio/") || url.lowercase().let {
                it.endsWith(".mp3") || it.endsWith(".m4a") || it.endsWith(".aac") || it.endsWith(".wav")
            }
            val ext = when {
                url.lowercase().contains(".mp3") || contentType.contains("mpeg") -> "mp3"
                url.lowercase().contains(".m4a") || contentType.contains("audio/mp4") -> "m4a"
                url.lowercase().contains(".webm") || contentType.contains("webm") -> "webm"
                else -> if (isAudio) "mp3" else "mp4"
            }

            val format = MediaFormatOption(
                id = "direct_source",
                label = if (isAudio) "Direct Audio • ${ext.uppercase()}" else "Original Quality • ${ext.uppercase()}",
                resolutionTag = if (isAudio) "Audio" else "Original",
                container = ext,
                kind = if (isAudio) MediaKind.AUDIO else MediaKind.VIDEO,
                url = url,
                mimeType = contentType.ifBlank { if (isAudio) "audio/mpeg" else "video/mp4" },
                sizeBytes = length,
                hasAudio = true,
                note = "Direct Server Stream"
            )
            instant.copy(
                formats = listOf(format),
                isLoadingFormats = false,
                statusMessage = "Direct media stream ready"
            )
        }
    }

    private fun fetchContentLength(url: String): Long? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", desktopUa)
                .build()
            httpClient.newCall(req).execute().use { res ->
                res.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0L }
            }
        }.getOrNull()
    }

    private fun extractMetaContent(html: String, property: String): String? {
        val patterns = listOf(
            Pattern.compile("<meta[^>]+property=[\"']$property[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE),
            Pattern.compile("<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']$property[\"']", Pattern.CASE_INSENSITIVE),
            Pattern.compile("<meta[^>]+name=[\"']$property[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
        )
        for (p in patterns) {
            val m = p.matcher(html)
            if (m.find()) return m.group(1)
        }
        return null
    }

    private fun findJsonUrl(html: String, keys: List<String>): String? {
        for (key in keys) {
            val pattern = Pattern.compile("\"$key\"\\s*:\\s*\"([^\"]+)\"")
            val m = pattern.matcher(html)
            if (m.find()) {
                val raw = m.group(1) ?: continue
                val unescaped = raw
                    .replace("\\/", "/")
                    .replace("\\u0025", "%")
                    .replace("\\u0026", "&")
                    .replace("\\u003C", "<")
                    .replace("\\u003E", ">")
                    .replace("\\u003D", "=")
                if (unescaped.startsWith("http")) return unescaped
            }
        }
        return null
    }

    private fun decodeHtmlEntities(text: String): String {
        return text
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }

    private fun extractResolutionNumber(tag: String): Int {
        val m = Pattern.compile("(\\d{3,4})p").matcher(tag.lowercase())
        return if (m.find()) m.group(1)?.toIntOrNull() ?: 0 else 0
    }
}
