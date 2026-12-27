package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DownloadEntity
import com.example.data.local.UserPrefsData
import com.example.data.network.PlatformUrlParser
import com.example.data.repository.MediaRepository
import com.example.model.ActiveDownloadState
import com.example.model.DownloadDestination
import com.example.model.DownloadStatus
import com.example.model.MainTab
import com.example.model.MediaFormatOption
import com.example.model.MediaKind
import com.example.model.VideoMetadata
import com.example.model.VideoPlatform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClipPulseUiState(
    val selectedTab: MainTab = MainTab.FETCH,
    val urlInput: String = "",
    val detectedPlatform: VideoPlatform = VideoPlatform.UNKNOWN,
    val metadata: VideoMetadata? = null,
    val selectedMediaKind: MediaKind = MediaKind.VIDEO,
    val selectedFormatId: String? = null,
    val showFolderPickerSheet: Boolean = false,
    val activeDownload: ActiveDownloadState? = null,
    val clipboardSuggestion: String? = null,
    val statusSnackbar: String? = null
) {
    val visibleFormats: List<MediaFormatOption>
        get() = when (selectedMediaKind) {
            MediaKind.VIDEO -> metadata?.videoFormats.orEmpty()
            MediaKind.AUDIO -> metadata?.audioFormats.orEmpty()
        }

    val selectedFormat: MediaFormatOption?
        get() = metadata?.formats?.firstOrNull { it.id == selectedFormatId }
            ?: visibleFormats.firstOrNull()
            ?: metadata?.formats?.firstOrNull()
}

class ClipPulseViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClipPulseUiState())
    val uiState: StateFlow<ClipPulseUiState> = _uiState.asStateFlow()

    val downloadsHistory: StateFlow<List<DownloadEntity>> = repository.downloadsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val preferences: StateFlow<UserPrefsData> = repository.prefsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPrefsData()
        )

    private var fetchJob: Job? = null
    private var downloadJob: Job? = null
    private var lastFetchedUrl: String? = null
    private var lastDbSyncMs: Long = 0L

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onUrlInputChanged(newText: String, triggerInstantFetch: Boolean = false) {
        val extracted = PlatformUrlParser.extractFirstUrl(newText)
        val platform = extracted?.let { PlatformUrlParser.detectPlatform(it) } ?: VideoPlatform.UNKNOWN
        _uiState.update {
            it.copy(
                urlInput = newText,
                detectedPlatform = platform,
                clipboardSuggestion = if (extracted == it.clipboardSuggestion) null else it.clipboardSuggestion
            )
        }

        if (extracted != null && platform != VideoPlatform.UNKNOWN) {
            val isNewUrl = extracted != lastFetchedUrl
            if (triggerInstantFetch || (isNewUrl && newText.trim().length > 16)) {
                fetchVideoInfo(extracted)
            }
        } else if (newText.isBlank()) {
            fetchJob?.cancel()
            lastFetchedUrl = null
            _uiState.update {
                it.copy(
                    metadata = null,
                    selectedFormatId = null,
                    detectedPlatform = VideoPlatform.UNKNOWN
                )
            }
        }
    }

    fun onPasteUrl(pastedText: String) {
        val url = PlatformUrlParser.extractFirstUrl(pastedText)
        if (url == null) {
            _uiState.update {
                it.copy(
                    urlInput = pastedText,
                    statusSnackbar = "No valid URL found in clipboard"
                )
            }
            return
        }
        lastFetchedUrl = null
        onUrlInputChanged(url, triggerInstantFetch = true)
    }

    fun clearUrl() {
        fetchJob?.cancel()
        lastFetchedUrl = null
        _uiState.update {
            it.copy(
                urlInput = "",
                detectedPlatform = VideoPlatform.UNKNOWN,
                metadata = null,
                selectedFormatId = null
            )
        }
    }

    fun checkClipboardSuggestion(clipboardText: String?) {
        if (!preferences.value.autoDetectClipboard) return
        val url = clipboardText?.let { PlatformUrlParser.extractFirstUrl(it) } ?: return
        val platform = PlatformUrlParser.detectPlatform(url)
        if (platform == VideoPlatform.UNKNOWN) return
        if (url == lastFetchedUrl || url == _uiState.value.urlInput.trim()) return
        _uiState.update { it.copy(clipboardSuggestion = url) }
    }

    fun dismissClipboardSuggestion() {
        _uiState.update { it.copy(clipboardSuggestion = null) }
    }

    fun acceptClipboardSuggestion() {
        val url = _uiState.value.clipboardSuggestion ?: return
        _uiState.update { it.copy(clipboardSuggestion = null, selectedTab = MainTab.FETCH) }
        onPasteUrl(url)
    }

    fun fetchVideoInfo(explicitUrl: String? = null) {
        val raw = explicitUrl ?: _uiState.value.urlInput
        val url = PlatformUrlParser.extractFirstUrl(raw)
        if (url == null) {
            _uiState.update { it.copy(statusSnackbar = "Please paste a valid video link first") }
            return
        }
        val platform = PlatformUrlParser.detectPlatform(url)
        if (platform == VideoPlatform.UNKNOWN) {
            _uiState.update { it.copy(statusSnackbar = "Unsupported link. Use YouTube, TikTok, or Facebook.") }
            return
        }

        fetchJob?.cancel()
        lastFetchedUrl = url

        // Immediately emit 0ms instant preview thumbnail before coroutine even hits network
        val instant = PlatformUrlParser.buildInstantPreview(url)
        _uiState.update {
            it.copy(
                urlInput = url,
                detectedPlatform = platform,
                metadata = instant,
                selectedFormatId = null,
                clipboardSuggestion = null
            )
        }

        fetchJob = viewModelScope.launch {
            val result = repository.extractVideo(url) { partial ->
                _uiState.update { current ->
                    if (current.urlInput.trim() != url) current
                    else current.copy(metadata = partial)
                }
            }

            val preferredQuality = preferences.value.defaultQuality
            val nextKind = when {
                preferredQuality == "Audio Only" && result.audioFormats.isNotEmpty() -> MediaKind.AUDIO
                result.videoFormats.isNotEmpty() -> MediaKind.VIDEO
                result.audioFormats.isNotEmpty() -> MediaKind.AUDIO
                else -> MediaKind.VIDEO
            }
            val bestFormat = pickBestFormat(result, nextKind, preferredQuality)

            _uiState.update { current ->
                if (current.urlInput.trim() != url) current
                else current.copy(
                    metadata = result,
                    selectedMediaKind = nextKind,
                    selectedFormatId = bestFormat?.id
                )
            }
        }
    }

    fun selectMediaKind(kind: MediaKind) {
        val meta = _uiState.value.metadata
        val preferred = preferences.value.defaultQuality
        val nextFormat = meta?.let { pickBestFormat(it, kind, preferred) }
        _uiState.update {
            it.copy(
                selectedMediaKind = kind,
                selectedFormatId = nextFormat?.id ?: it.selectedFormatId
            )
        }
    }

    fun selectFormat(format: MediaFormatOption) {
        _uiState.update {
            it.copy(
                selectedMediaKind = format.kind,
                selectedFormatId = format.id
            )
        }
    }

    fun requestDownloadWithFolderPrompt() {
        val state = _uiState.value
        if (state.metadata == null) {
            _uiState.update { it.copy(statusSnackbar = "Paste a video link first") }
            return
        }
        val format = state.selectedFormat
        if (format == null) {
            _uiState.update { it.copy(statusSnackbar = "No downloadable stream available for this link") }
            return
        }
        if (state.activeDownload?.status == DownloadStatus.DOWNLOADING ||
            state.activeDownload?.status == DownloadStatus.PREPARING
        ) {
            _uiState.update { it.copy(statusSnackbar = "A download is already in progress") }
            return
        }
        _uiState.update { it.copy(showFolderPickerSheet = true) }
    }

    fun dismissFolderPicker() {
        _uiState.update { it.copy(showFolderPickerSheet = false) }
    }

    fun onCustomSafFolderPicked(uriString: String, displayName: String, startDownloadImmediately: Boolean) {
        viewModelScope.launch {
            repository.saveSafFolder(uriString, displayName)
        }
        val dest = DownloadDestination.SafFolder(uriString, displayName)
        if (startDownloadImmediately && _uiState.value.showFolderPickerSheet) {
            startDownload(dest)
        } else {
            _uiState.update { it.copy(statusSnackbar = "Default folder set to $displayName") }
        }
    }

    fun startDownload(destination: DownloadDestination) {
        val state = _uiState.value
        val metadata = state.metadata ?: return
        val format = state.selectedFormat ?: return

        _uiState.update { it.copy(showFolderPickerSheet = false) }

        if (destination is DownloadDestination.MediaStorePreset) {
            viewModelScope.launch { repository.saveLastPreset(destination.id) }
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            val recordId = repository.createDownloadRecord(metadata, format, destination)
            val initialTotal = format.sizeBytes ?: -1L

            _uiState.update {
                it.copy(
                    activeDownload = ActiveDownloadState(
                        recordId = recordId,
                        title = metadata.title,
                        platform = metadata.platform,
                        thumbnailUrl = metadata.thumbnailUrl ?: metadata.fallbackThumbnailUrl,
                        resolutionLabel = format.resolutionTag,
                        fileExtension = format.fileExtension,
                        destinationLabel = destination.shortPath,
                        kind = format.kind,
                        status = DownloadStatus.PREPARING,
                        bytesDownloaded = 0L,
                        totalBytes = initialTotal
                    )
                )
            }

            try {
                val completion = repository.executeDownload(
                    recordId = recordId,
                    metadata = metadata,
                    format = format,
                    destination = destination,
                    onProgress = { chunk ->
                        _uiState.update { current ->
                            val active = current.activeDownload ?: return@update current
                            current.copy(
                                activeDownload = active.copy(
                                    status = DownloadStatus.DOWNLOADING,
                                    bytesDownloaded = chunk.bytesDownloaded,
                                    totalBytes = chunk.totalBytes,
                                    speedBytesPerSec = chunk.speedBytesPerSec,
                                    etaSeconds = chunk.etaSeconds
                                )
                            )
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastDbSyncMs > 1200L) {
                            lastDbSyncMs = now
                            viewModelScope.launch {
                                repository.markDownloadProgress(
                                    recordId,
                                    chunk.bytesDownloaded,
                                    chunk.totalBytes,
                                    DownloadStatus.DOWNLOADING
                                )
                            }
                        }
                    }
                )

                repository.finishDownload(
                    recordId = recordId,
                    status = DownloadStatus.COMPLETED,
                    savedUri = completion.savedUri,
                    totalBytes = completion.totalBytes,
                    bytesDownloaded = completion.totalBytes
                )

                _uiState.update { current ->
                    current.copy(
                        activeDownload = current.activeDownload?.copy(
                            status = DownloadStatus.COMPLETED,
                            bytesDownloaded = completion.totalBytes,
                            totalBytes = completion.totalBytes,
                            etaSeconds = 0L,
                            savedUri = completion.savedUri
                        ),
                        statusSnackbar = "Saved to ${destination.shortPath}"
                    )
                }
            } catch (_: CancellationException) {
                repository.finishDownload(
                    recordId = recordId,
                    status = DownloadStatus.CANCELLED,
                    savedUri = null,
                    totalBytes = initialTotal,
                    bytesDownloaded = _uiState.value.activeDownload?.bytesDownloaded ?: 0L,
                    errorMessage = "Cancelled by user"
                )
                _uiState.update { current ->
                    current.copy(
                        activeDownload = current.activeDownload?.copy(
                            status = DownloadStatus.CANCELLED,
                            speedBytesPerSec = 0.0,
                            etaSeconds = null
                        ),
                        statusSnackbar = "Download cancelled"
                    )
                }
            } catch (ex: Throwable) {
                val msg = ex.message ?: "Network error while downloading"
                repository.finishDownload(
                    recordId = recordId,
                    status = DownloadStatus.FAILED,
                    savedUri = null,
                    totalBytes = initialTotal,
                    bytesDownloaded = _uiState.value.activeDownload?.bytesDownloaded ?: 0L,
                    errorMessage = msg
                )
                _uiState.update { current ->
                    current.copy(
                        activeDownload = current.activeDownload?.copy(
                            status = DownloadStatus.FAILED,
                            speedBytesPerSec = 0.0,
                            etaSeconds = null,
                            errorMessage = msg
                        ),
                        statusSnackbar = "Download failed: $msg"
                    )
                }
            }
        }
    }

    fun cancelActiveDownload() {
        downloadJob?.cancel()
    }

    fun dismissActiveDownloadCard() {
        val status = _uiState.value.activeDownload?.status
        if (status == DownloadStatus.COMPLETED ||
            status == DownloadStatus.FAILED ||
            status == DownloadStatus.CANCELLED
        ) {
            _uiState.update { it.copy(activeDownload = null) }
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteDownload(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _uiState.update { it.copy(statusSnackbar = "Download history cleared") }
        }
    }

    fun setAutoDetectClipboard(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoDetectClipboard(enabled) }
    }

    fun setNeonGlowEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNeonGlowEnabled(enabled) }
    }

    fun setDefaultQuality(quality: String) {
        viewModelScope.launch { repository.setDefaultQuality(quality) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(statusSnackbar = null) }
    }

    private fun pickBestFormat(
        metadata: VideoMetadata,
        kind: MediaKind,
        preferredQuality: String
    ): MediaFormatOption? {
        val pool = if (kind == MediaKind.VIDEO) metadata.videoFormats else metadata.audioFormats
        if (pool.isEmpty()) return null
        if (kind == MediaKind.AUDIO) return pool.first()

        val target = preferredQuality.lowercase()
        return pool.firstOrNull { it.resolutionTag.lowercase().contains(target) && it.hasAudio }
            ?: pool.firstOrNull { it.resolutionTag.lowercase().contains(target) }
            ?: pool.firstOrNull { it.hasAudio }
            ?: pool.first()
    }

    class Factory(private val repository: MediaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClipPulseViewModel(repository) as T
        }
    }
}
