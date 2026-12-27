package com.example.state

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalVideoRepository
import com.example.data.PersistedVideoPrefs
import com.example.data.VideoPreferencesStore
import com.example.model.LocalVideo
import com.example.model.VideoFolder
import com.example.model.VideoHistoryEntry
import com.example.model.VideoLibraryFilter
import com.example.model.VideoPermissionStatus
import com.example.model.VideoSortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class VideoLibraryUiState(
    val videos: List<LocalVideo> = emptyList(),
    val isLoading: Boolean = false,
    val permissionStatus: VideoPermissionStatus = VideoPermissionStatus.UNKNOWN,
    val selectedFilter: VideoLibraryFilter = VideoLibraryFilter.ALL_VIDEOS,
    val selectedFolderId: String? = null,
    val sortOption: VideoSortOption = VideoSortOption.DATE_ADDED_DESC,
    val searchQuery: String = "",
    val favoriteUris: Set<String> = emptySet(),
    val hiddenUris: Set<String> = emptySet(),
    val playbackPositionsMs: Map<String, Long> = emptyMap(),
    val history: List<VideoHistoryEntry> = emptyList(),
    val preferredSpeed: Float = 1.0f,
    val activeVideoUri: String? = null,
    val activePlaylistUris: List<String> = emptyList(),
    val videoForOptionsSheet: LocalVideo? = null,
    val videoForInfoDialog: LocalVideo? = null,
    val statusMessage: String? = null,
) {
    val recentlyAdded: List<LocalVideo>
        get() = videos.sortedByDescending { it.dateAddedSeconds }.take(10)

    val recentlyPlayed: List<LocalVideo>
        get() = history.mapNotNull { entry -> videos.firstOrNull { it.uriString == entry.uriString } }

    val folders: List<VideoFolder>
        get() = videos.groupBy { it.folderId }.map { (folderId, list) ->
            val first = list.first()
            VideoFolder(
                id = folderId,
                name = first.folderName,
                videoCount = list.size,
                totalSizeBytes = list.sumOf { it.sizeBytes },
                coverVideoUri = first.uriString,
            )
        }.sortedByDescending { it.videoCount }

    val filteredVideos: List<LocalVideo>
        get() {
            val base = when {
                selectedFolderId != null -> videos.filter { it.folderId == selectedFolderId }
                selectedFilter == VideoLibraryFilter.FAVORITES -> videos.filter { it.uriString in favoriteUris }
                selectedFilter == VideoLibraryFilter.HISTORY -> recentlyPlayed
                selectedFilter == VideoLibraryFilter.RECENT -> recentlyAdded
                else -> videos
            }

            val q = searchQuery.trim()
            val searched = if (q.isEmpty()) base else base.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true) ||
                    it.resolutionLabel.contains(q, ignoreCase = true)
            }

            return when (sortOption) {
                VideoSortOption.DATE_ADDED_DESC -> searched.sortedByDescending { it.dateAddedSeconds }
                VideoSortOption.TITLE_ASC -> searched.sortedBy { it.title.lowercase() }
                VideoSortOption.DURATION_DESC -> searched.sortedByDescending { it.durationMs }
                VideoSortOption.SIZE_DESC -> searched.sortedByDescending { it.sizeBytes }
                VideoSortOption.RESOLUTION_DESC -> searched.sortedByDescending { it.width * it.height }
            }
        }

    val activeVideo: LocalVideo?
        get() = videos.firstOrNull { it.uriString == activeVideoUri }
}

class VideoLibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LocalVideoRepository(application)
    private val prefsStore = VideoPreferencesStore(application)

    private val _uiState = MutableStateFlow(VideoLibraryUiState())
    val uiState: StateFlow<VideoLibraryUiState> = _uiState.asStateFlow()

    private var latestPrefs = PersistedVideoPrefs()
    private val refreshTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(prefsStore.prefsFlow, refreshTrigger) { prefs, _ -> prefs }
                .collect { prefs ->
                    latestPrefs = prefs
                    _uiState.update {
                        it.copy(
                            favoriteUris = prefs.favoriteUris,
                            hiddenUris = prefs.hiddenUris,
                            playbackPositionsMs = prefs.positionsMs,
                            history = prefs.history,
                            preferredSpeed = prefs.playbackSpeed,
                        )
                    }
                    performScan(prefs)
                }
        }

        viewModelScope.launch {
            repository.observeMediaStoreChanges().collect {
                refreshTrigger.value += 1
            }
        }
    }

    fun updatePermissionStatus(status: VideoPermissionStatus) {
        val changed = _uiState.value.permissionStatus != status
        _uiState.update { it.copy(permissionStatus = status) }
        if (changed && (status == VideoPermissionStatus.GRANTED || status == VideoPermissionStatus.PARTIAL)) {
            refreshLibrary()
        }
    }

    fun refreshLibrary() {
        refreshTrigger.value += 1
    }

    private suspend fun performScan(prefs: PersistedVideoPrefs) {
        _uiState.update { it.copy(isLoading = true) }
        val scanned = repository.scanLocalVideos(
            pickedUris = prefs.pickedUris,
            hiddenUris = prefs.hiddenUris,
        )
        _uiState.update {
            it.copy(
                videos = scanned,
                isLoading = false,
            )
        }
    }

    suspend fun loadThumbnail(video: LocalVideo): Bitmap? = repository.loadThumbnail(video)

    fun importPickedVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        uris.forEach { uri ->
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        viewModelScope.launch {
            prefsStore.addPickedUris(uris.map { it.toString() })
            showMessage("Added ${uris.size} video${if (uris.size > 1) "s" else ""} to AUVORA")
        }
    }

    fun selectFilter(filter: VideoLibraryFilter) {
        _uiState.update {
            it.copy(
                selectedFilter = filter,
                selectedFolderId = if (filter != VideoLibraryFilter.FOLDERS) null else it.selectedFolderId,
            )
        }
    }

    fun selectFolder(folderId: String?) {
        _uiState.update { it.copy(selectedFolderId = folderId) }
    }

    fun selectSortOption(option: VideoSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun prepareVideoPlayback(video: LocalVideo, playlist: List<LocalVideo>? = null) {
        val list = (playlist ?: _uiState.value.filteredVideos.ifEmpty { _uiState.value.videos })
            .map { it.uriString }
            .ifEmpty { listOf(video.uriString) }
        _uiState.update {
            it.copy(
                activeVideoUri = video.uriString,
                activePlaylistUris = list,
            )
        }
        viewModelScope.launch {
            prefsStore.recordHistory(video.uriString)
        }
    }

    fun savePlaybackPosition(uriString: String, positionMs: Long, durationMs: Long) {
        val normalizedPos = if (durationMs > 0L && positionMs >= durationMs - 2500L) 0L else positionMs
        viewModelScope.launch {
            prefsStore.savePosition(uriString, normalizedPos)
        }
    }

    fun savePreferredSpeed(speed: Float) {
        viewModelScope.launch {
            prefsStore.savePlaybackSpeed(speed)
        }
    }

    fun toggleFavorite(uriString: String) {
        viewModelScope.launch {
            prefsStore.toggleFavorite(uriString)
        }
    }

    fun removeFromLibraryOnly(video: LocalVideo) {
        viewModelScope.launch {
            prefsStore.hideFromLibrary(video.uriString)
            _uiState.update { it.copy(videoForOptionsSheet = null) }
            showMessage("Removed \"${video.title}\" from AUVORA (original file kept)")
        }
    }

    fun restoreHiddenVideos() {
        viewModelScope.launch {
            prefsStore.restoreHiddenVideos()
            showMessage("Restored hidden videos to library")
        }
    }

    fun clearVideoHistory() {
        viewModelScope.launch {
            prefsStore.clearHistory()
            showMessage("Video playback history cleared")
        }
    }

    fun openOriginalLocation(video: LocalVideo) {
        val msg = repository.openOriginalLocation(video)
        showMessage(msg)
    }

    fun openVideoOptions(video: LocalVideo?) {
        _uiState.update { it.copy(videoForOptionsSheet = video) }
    }

    fun openVideoInfo(video: LocalVideo?) {
        _uiState.update { it.copy(videoForInfoDialog = video, videoForOptionsSheet = null) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }
}
