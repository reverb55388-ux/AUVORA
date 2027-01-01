package com.example.state

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalVideoRepository
import com.example.data.MediaSourceDetector
import com.example.data.MediaTagOverride
import com.example.data.MetadataOverridesStore
import com.example.data.PersistedVideoPrefs
import com.example.data.VideoPreferencesStore
import com.example.data.db.AuvoraDatabase
import com.example.data.db.AuvoraLibraryRepository
import com.example.data.db.MediaEntityType
import com.example.data.db.PlaylistKind
import com.example.model.DiscoveredSourceRecord
import com.example.model.LocalVideo
import com.example.model.MediaSourceFilter
import com.example.model.MediaSourceType
import com.example.model.VideoFolder
import com.example.model.VideoHistoryEntry
import com.example.model.VideoLibraryFilter
import com.example.model.VideoPermissionStatus
import com.example.model.VideoPlayerSettings
import com.example.model.VideoPlaylist
import com.example.model.VideoSortOption
import com.example.model.VideoSubtitleConfig
import com.example.util.MediaPermissions
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicInteger

@Immutable
data class VideoLibraryUiState(
    val videos: List<LocalVideo> = emptyList(),
    val hiddenVideos: List<LocalVideo> = emptyList(),
    val videoPlaylists: List<VideoPlaylist> = emptyList(),
    val isLoading: Boolean = false,
    val permissionStatus: VideoPermissionStatus = VideoPermissionStatus.UNKNOWN,
    val selectedFilter: VideoLibraryFilter = VideoLibraryFilter.ALL_VIDEOS,
    val selectedSourceFilter: MediaSourceFilter = MediaSourceFilter.ALL,
    val selectedFolderId: String? = null,
    val selectedPlaylistId: String? = null,
    val sortOption: VideoSortOption = VideoSortOption.DATE_ADDED_DESC,
    val searchQuery: String = "",
    val favoriteUris: Set<String> = emptySet(),
    val hiddenUris: Set<String> = emptySet(),
    val pinnedUris: Set<String> = emptySet(),
    val playbackPositionsMs: Map<String, Long> = emptyMap(),
    val history: List<VideoHistoryEntry> = emptyList(),
    val preferredSpeed: Float = 1.0f,
    val playerSettings: VideoPlayerSettings = VideoPlayerSettings(),
    val activeVideoUri: String? = null,
    val activePlaylistUris: List<String> = emptyList(),
    val videoForOptionsSheet: LocalVideo? = null,
    val videoForInfoDialog: LocalVideo? = null,
    val videoForAddToPlaylist: LocalVideo? = null,
    val showNewPlaylistDialog: Boolean = false,
    val isMultiSelectMode: Boolean = false,
    val selectedVideoUris: Set<String> = emptySet(),
    val selectedVideoOrder: List<String> = emptyList(),
    val discoveredSources: List<DiscoveredSourceRecord> = emptyList(),
    val hasSeenPlayerTutorial: Boolean = false,
    val subtitleConfigsByVideo: Map<String, VideoSubtitleConfig> = emptyMap(),
    val privateVideos: List<LocalVideo> = emptyList(),
    val privateVideoUris: Set<String> = emptySet(),
    val hasPrivatePin: Boolean = false,
    val isPrivateFolderUnlocked: Boolean = false,
    val privatePinError: String? = null,
    val showPrivateFolderSheet: Boolean = false,
    val pendingPrivateVideoToMove: LocalVideo? = null,
    val transientNetworkVideo: LocalVideo? = null,
    val videoPlayCounts: Map<String, Int> = emptyMap(),
    val statusMessage: String? = null,
) {
    val recentlyAdded: List<LocalVideo>
        get() = videos.sortedByDescending { it.dateAddedSeconds }.take(10)

    val pinnedVideos: List<LocalVideo>
        get() = videos.filter { it.uriString in pinnedUris }

    val continueWatching: List<LocalVideo>
        get() = videos.filter { v ->
            val pos = playbackPositionsMs[v.uriString] ?: 0L
            pos > 0L && (v.durationMs <= 0L || pos < v.durationMs - 2500L)
        }
            .sortedByDescending { v -> history.firstOrNull { it.uriString == v.uriString }?.playedAtEpochMs ?: 0L }
            .take(8)

    val favoriteVideos: List<LocalVideo>
        get() = videos.filter { it.uriString in favoriteUris }

    val recentlyPlayed: List<LocalVideo>
        get() = history.mapNotNull { entry -> videos.firstOrNull { it.uriString == entry.uriString } }

    val availableSourceFilters: List<MediaSourceFilter>
        get() {
            val detected = videos.map { it.sourceType }.toSet()
            val dynamicExtras = listOf(
                MediaSourceFilter.SNAPCHAT,
                MediaSourceFilter.MESSENGER,
                MediaSourceFilter.INSTAGRAM,
                MediaSourceFilter.TIKTOK,
                MediaSourceFilter.MOVIES,
                MediaSourceFilter.INTERNAL_STORAGE,
            ).filter { it.sourceType in detected || it == selectedSourceFilter }

            return buildList {
                add(MediaSourceFilter.ALL)
                add(MediaSourceFilter.WHATSAPP)
                add(MediaSourceFilter.TELEGRAM)
                add(MediaSourceFilter.IMO)
                add(MediaSourceFilter.CAMERA)
                add(MediaSourceFilter.DOWNLOAD)
                add(MediaSourceFilter.SCREEN_RECORDING)
                addAll(dynamicExtras)
                add(MediaSourceFilter.OTHER)
            }
        }

    val folders: List<VideoFolder>
        get() = videos.groupBy { it.folderId }.map { (folderId, list) ->
            val first = list.first()
            val primarySource = list
                .groupingBy { it.sourceType }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key ?: MediaSourceType.OTHER
            VideoFolder(
                id = folderId,
                name = first.folderName,
                videoCount = list.size,
                totalSizeBytes = list.sumOf { it.sizeBytes },
                coverVideoUri = first.uriString,
                sourceType = primarySource,
                relativePath = first.relativePath,
            )
        }.sortedByDescending { it.videoCount }

    val filteredFolders: List<VideoFolder>
        get() {
            val q = searchQuery.trim()
            val base = if (selectedSourceFilter == MediaSourceFilter.ALL) {
                folders
            } else {
                folders.filter { selectedSourceFilter.matches(it.sourceType) }
            }
            return if (q.isEmpty()) base else base.filter { folder ->
                folder.name.contains(q, ignoreCase = true) ||
                    folder.relativePath.contains(q, ignoreCase = true) ||
                    folder.sourceType.folderLabel.contains(q, ignoreCase = true) ||
                    folder.sourceType.videoBadgeLabel.contains(q, ignoreCase = true) ||
                    folder.sourceType.shortLabel.contains(q, ignoreCase = true)
            }
        }

    val smartVideoPlaylists: List<VideoPlaylist>
        get() {
            val playedUris = history.mapTo(HashSet()) { it.uriString }
            val recentUris = videos.sortedByDescending { it.dateAddedSeconds }.take(25).map { it.uriString }
            val mostPlayedUris = videos
                .filter { (videoPlayCounts[it.uriString] ?: 0) > 0 }
                .sortedByDescending { videoPlayCounts[it.uriString] ?: 0 }
                .take(25)
                .map { it.uriString }
            val favUrisList = videos.filter { it.uriString in favoriteUris }.map { it.uriString }
            val neverPlayedUris = videos
                .filter { (videoPlayCounts[it.uriString] ?: 0) == 0 && it.uriString !in playedUris }
                .map { it.uriString }
            val longVideoUris = videos
                .filter { it.durationMs >= 300_000L }
                .sortedByDescending { it.durationMs }
                .map { it.uriString }
            return listOf(
                VideoPlaylist(
                    id = "smart_video_recently_added",
                    title = "Recently Added",
                    description = "Auto • Newest videos",
                    videoUris = recentUris,
                    isSmartPlaylist = true,
                ),
                VideoPlaylist(
                    id = "smart_video_most_played",
                    title = "Most Played",
                    description = "Auto • Most watched",
                    videoUris = mostPlayedUris,
                    isSmartPlaylist = true,
                ),
                VideoPlaylist(
                    id = "smart_video_favorites",
                    title = "Favorites",
                    description = "Auto • Favorite videos",
                    videoUris = favUrisList,
                    isSmartPlaylist = true,
                ),
                VideoPlaylist(
                    id = "smart_video_never_played",
                    title = "Never Played",
                    description = "Auto • Unwatched videos",
                    videoUris = neverPlayedUris,
                    isSmartPlaylist = true,
                ),
                VideoPlaylist(
                    id = "smart_video_long_videos",
                    title = "Long Videos",
                    description = "Auto • 5 min or longer",
                    videoUris = longVideoUris,
                    isSmartPlaylist = true,
                ),
            )
        }

    val activePlaylist: VideoPlaylist?
        get() = (videoPlaylists + smartVideoPlaylists).firstOrNull { it.id == selectedPlaylistId }

    val filteredVideos: List<LocalVideo>
        get() {
            val base = when {
                selectedPlaylistId != null -> {
                    val uris = activePlaylist?.videoUris.orEmpty()
                    uris.mapNotNull { uri -> videos.firstOrNull { it.uriString == uri } }
                }
                selectedFolderId != null -> videos.filter { it.folderId == selectedFolderId }
                selectedFilter == VideoLibraryFilter.FAVORITES -> videos.filter { it.uriString in favoriteUris }
                selectedFilter == VideoLibraryFilter.HISTORY -> recentlyPlayed
                else -> videos
            }

            val bySource = if (selectedFolderId == null && selectedPlaylistId == null && selectedSourceFilter != MediaSourceFilter.ALL) {
                base.filter { selectedSourceFilter.matches(it.sourceType) }
            } else {
                base
            }

            val q = searchQuery.trim()
            val searched = if (q.isEmpty()) bySource else bySource.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.displayName.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true) ||
                    it.resolutionLabel.contains(q, ignoreCase = true) ||
                    it.relativePath.contains(q, ignoreCase = true) ||
                    it.sourceType.folderLabel.contains(q, ignoreCase = true) ||
                    it.sourceType.videoBadgeLabel.contains(q, ignoreCase = true) ||
                    it.sourceType.shortLabel.contains(q, ignoreCase = true)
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
        get() = (videos + privateVideos + listOfNotNull(transientNetworkVideo)).firstOrNull { it.uriString == activeVideoUri }
}

class VideoLibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LocalVideoRepository(application)
    private val prefsStore = VideoPreferencesStore(application)
    private val metadataOverridesStore = MetadataOverridesStore(application)
    private val libraryRepository = AuvoraLibraryRepository(AuvoraDatabase.getInstance(application).auvoraDao())

    private val _uiState = MutableStateFlow(VideoLibraryUiState())
    val uiState: StateFlow<VideoLibraryUiState> = _uiState.asStateFlow()

    private var latestPrefs = PersistedVideoPrefs()
    private var latestVideoOverrides: Map<String, MediaTagOverride> = emptyMap()
    private val refreshTrigger = MutableStateFlow(0)
    private var observerJob: Job? = null
    private var pendingBatchAddToNewPlaylist = false
    private val playlistWriteMutex = Mutex()
    private val pendingPlaylistWrites = AtomicInteger(0)
    private val pendingPlayCountsLock = Any()
    private val pendingVideoPlayCounts = mutableMapOf<String, Int>()

    init {
        val initialStatus = MediaPermissions.refresh(application).videoStatus
        _uiState.update { it.copy(permissionStatus = initialStatus) }
        if (initialStatus == VideoPermissionStatus.GRANTED || initialStatus == VideoPermissionStatus.PARTIAL) {
            startMediaObserver()
        }

        viewModelScope.launch {
            MediaPermissions.state.collect { permState ->
                applyVideoPermissionStatus(permState.videoStatus)
            }
        }

        viewModelScope.launch {
            prefsStore.prefsFlow.collect { prefs ->
                val hiddenChanged = latestPrefs.hiddenUris != prefs.hiddenUris ||
                    latestPrefs.privateVideoUris != prefs.privateVideoUris
                val attributionChanged = latestPrefs.sourceAttributions != prefs.sourceAttributions
                latestPrefs = prefs
                val resolvedPlayCounts = synchronized(pendingPlayCountsLock) {
                    val merged = prefs.playCounts.toMutableMap()
                    val resolved = mutableListOf<String>()
                    pendingVideoPlayCounts.forEach { (uri, target) ->
                        val persisted = prefs.playCounts[uri] ?: 0
                        if (persisted >= target) resolved.add(uri)
                        else merged[uri] = target
                    }
                    resolved.forEach { pendingVideoPlayCounts.remove(it) }
                    merged
                }
                _uiState.update { state ->
                    val updatedVideos = if (attributionChanged) state.videos.map(::applyOverrideToVideo) else state.videos
                    val updatedHidden = if (attributionChanged) state.hiddenVideos.map(::applyOverrideToVideo) else state.hiddenVideos
                    val updatedPrivate = if (attributionChanged) state.privateVideos.map(::applyOverrideToVideo) else state.privateVideos
                    state.copy(
                        hiddenUris = prefs.hiddenUris,
                        privateVideoUris = prefs.privateVideoUris,
                        hasPrivatePin = !prefs.privatePinHash.isNullOrBlank(),
                        pinnedUris = prefs.pinnedUris,
                        playbackPositionsMs = prefs.positionsMs,
                        preferredSpeed = prefs.playbackSpeed,
                        playerSettings = prefs.playerSettings,
                        discoveredSources = prefs.discoveredSources,
                        hasSeenPlayerTutorial = prefs.hasSeenPlayerTutorial,
                        subtitleConfigsByVideo = prefs.subtitleConfigsByVideo,
                        videoPlayCounts = resolvedPlayCounts,
                        videos = updatedVideos,
                        hiddenVideos = updatedHidden,
                        privateVideos = updatedPrivate,
                    )
                }
                if (hiddenChanged) {
                    refreshTrigger.value += 1
                }
            }
        }

        viewModelScope.launch {
            refreshTrigger.collect {
                performScan(latestPrefs)
            }
        }

        viewModelScope.launch {
            libraryRepository.videoPlaylistsFlow.collect { list ->
                if (pendingPlaylistWrites.get() > 0) return@collect
                _uiState.update { state ->
                    state.copy(
                        videoPlaylists = list.map { row ->
                            VideoPlaylist(
                                id = row.playlist.id,
                                title = row.playlist.title,
                                description = row.playlist.description,
                                videoUris = row.mediaIds,
                                createdAtMs = row.playlist.createdAtMs,
                            )
                        },
                    )
                }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteVideoUrisFlow.collect { favs ->
                _uiState.update { it.copy(favoriteUris = favs) }
            }
        }

        viewModelScope.launch {
            libraryRepository.videoHistoryFlow.collect { entries ->
                _uiState.update { state ->
                    state.copy(
                        history = entries.map { e ->
                            VideoHistoryEntry(
                                uriString = e.mediaId,
                                playedAtEpochMs = e.playedAtMs,
                            )
                        },
                    )
                }
            }
        }

        viewModelScope.launch {
            metadataOverridesStore.videoOverridesFlow.collect { overrides ->
                latestVideoOverrides = overrides
                _uiState.update { state ->
                    state.copy(
                        videos = state.videos.map(::applyOverrideToVideo),
                        hiddenVideos = state.hiddenVideos.map(::applyOverrideToVideo),
                        privateVideos = state.privateVideos.map(::applyOverrideToVideo),
                    )
                }
            }
        }

        // MediaStore observer started/restarted when permission is granted via startMediaObserver()
    }

    private fun startMediaObserver() {
        observerJob?.cancel()
        observerJob = viewModelScope.launch {
            repository.observeMediaStoreChanges().collect {
                refreshTrigger.value += 1
            }
        }
    }

    private fun applyVideoPermissionStatus(status: VideoPermissionStatus) {
        val changed = _uiState.value.permissionStatus != status
        _uiState.update { it.copy(permissionStatus = status) }
        val allowed = status == VideoPermissionStatus.GRANTED || status == VideoPermissionStatus.PARTIAL
        if (allowed && (changed || observerJob == null)) {
            startMediaObserver()
            refreshLibrary()
        } else if (changed && !allowed) {
            observerJob?.cancel()
            observerJob = null
            refreshLibrary()
        }
    }

    fun updatePermissionStatus(status: VideoPermissionStatus) {
        MediaPermissions.refresh(getApplication())
        applyVideoPermissionStatus(status)
    }

    fun refreshLibrary() {
        refreshTrigger.value += 1
    }

    private suspend fun performScan(prefs: PersistedVideoPrefs) {
        val status = MediaPermissions.evaluateVideoStatus(getApplication())
        if (status != VideoPermissionStatus.GRANTED && status != VideoPermissionStatus.PARTIAL) {
            _uiState.update {
                it.copy(
                    permissionStatus = status,
                    videos = emptyList(),
                    hiddenVideos = emptyList(),
                    isLoading = false,
                )
            }
            return
        }
        _uiState.update { it.copy(permissionStatus = status, isLoading = true) }
        val scanned = repository.scanVideosWithHidden(
            hiddenUris = prefs.hiddenUris + prefs.privateVideoUris,
            recordedAttributions = prefs.sourceAttributions,
        )
        if (scanned.discoveredUnregisteredSources.isNotEmpty()) {
            prefsStore.recordDiscoveredSources(scanned.discoveredUnregisteredSources)
        }
        val excludedSet = prefs.privateVideoUris
        val hiddenOnly = scanned.hiddenVideos.filter { it.uriString !in excludedSet }
        val privateOnly = scanned.hiddenVideos.filter { it.uriString in excludedSet }
        // Prune hidden/private URIs that no longer exist in MediaStore ONLY on full GRANTED scan with real scan context.
        if (status == VideoPermissionStatus.GRANTED &&
            (prefs.hiddenUris.isNotEmpty() || prefs.privateVideoUris.isNotEmpty()) &&
            (scanned.videos.isNotEmpty() || scanned.hiddenVideos.isNotEmpty())
        ) {
            val presentUris = (scanned.videos + scanned.hiddenVideos).mapTo(HashSet()) { it.uriString }
            val staleHiddenUris = prefs.hiddenUris.filter { uri ->
                uri !in presentUris && !com.example.util.MediaActionsHelper.uriExists(getApplication(), uri)
            }
            if (staleHiddenUris.isNotEmpty()) {
                prefsStore.unhideVideos(staleHiddenUris)
            }
            val stalePrivateUris = prefs.privateVideoUris.filter { uri ->
                uri !in presentUris && !com.example.util.MediaActionsHelper.uriExists(getApplication(), uri)
            }
            if (stalePrivateUris.isNotEmpty()) {
                prefsStore.removeVideosFromPrivateFolder(stalePrivateUris)
            }
        }
        _uiState.update {
            it.copy(
                videos = scanned.videos.map(::applyOverrideToVideo),
                hiddenVideos = hiddenOnly.map(::applyOverrideToVideo),
                privateVideos = privateOnly.map(::applyOverrideToVideo),
                isLoading = false,
            )
        }
    }

    private fun applyOverrideToVideo(video: LocalVideo): LocalVideo {
        val recordedAttr = latestPrefs.sourceAttributions[video.uriString]
        val mergedAttr = if (recordedAttr != null) {
            MediaSourceDetector.resolveAttribution(
                videoUriString = video.uriString,
                relativeDirectoryPath = video.relativePath,
                bucketDisplayName = video.folderName,
                volumeName = video.volumeName,
                recordedSourceUrl = recordedAttr.sourceUrl ?: video.sourceAttribution?.sourceUrl,
                recordedDownloadedByApp = recordedAttr.downloadedByApp ?: video.sourceAttribution?.downloadedByApp,
                metadataFields = listOf(video.description),
            ).let { resolved ->
                if (resolved.sourceWebsite == null && recordedAttr.sourceWebsite != null) {
                    resolved.copy(sourceWebsite = recordedAttr.sourceWebsite)
                } else {
                    resolved
                }
            }
        } else {
            video.sourceAttribution
        }
        val effectiveSourceType = mergedAttr?.let { MediaSourceDetector.primarySourceType(it) } ?: video.sourceType
        val ov = latestVideoOverrides[video.uriString]
        val customTitle = ov?.title?.takeIf { it.isNotBlank() } ?: video.title
        val customThumb = ov?.coverUriString ?: video.customThumbnailUriString
        val customDesc = ov?.description ?: video.description
        return video.copy(
            title = customTitle,
            customThumbnailUriString = customThumb,
            description = customDesc,
            sourceAttribution = mergedAttr,
            sourceType = effectiveSourceType,
        )
    }

    suspend fun loadThumbnail(video: LocalVideo): Bitmap? {
        val customUri = video.customThumbnailUriString
        if (!customUri.isNullOrBlank()) {
            val customBmp = runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val uri = android.net.Uri.parse(customUri)
                    val ctx = getApplication<Application>()
                    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 2 }
                    if (uri.scheme == "file" && uri.path != null) {
                        android.graphics.BitmapFactory.decodeFile(uri.path, opts)
                    } else {
                        ctx.contentResolver.openInputStream(uri)?.use {
                            android.graphics.BitmapFactory.decodeStream(it, null, opts)
                        }
                    }
                }
            }.getOrNull()
            if (customBmp != null) return customBmp
        }
        return repository.loadThumbnail(video)
    }

    fun selectFilter(filter: VideoLibraryFilter) {
        _uiState.update {
            it.copy(
                selectedFilter = filter,
                selectedSourceFilter = MediaSourceFilter.ALL,
                selectedFolderId = if (filter != VideoLibraryFilter.FOLDERS) null else it.selectedFolderId,
                selectedPlaylistId = if (filter != VideoLibraryFilter.PLAYLISTS) null else it.selectedPlaylistId,
            )
        }
    }

    fun selectSourceFilter(filter: MediaSourceFilter) {
        _uiState.update { it.copy(selectedSourceFilter = filter) }
    }

    fun selectFolder(folderId: String?) {
        _uiState.update { it.copy(selectedFolderId = folderId) }
    }

    fun selectPlaylist(playlistId: String?) {
        _uiState.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun selectSortOption(option: VideoSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setNewPlaylistDialogVisible(visible: Boolean) {
        if (!visible) pendingBatchAddToNewPlaylist = false
        _uiState.update { it.copy(showNewPlaylistDialog = visible) }
    }

    fun prepareBatchNewPlaylist() {
        pendingBatchAddToNewPlaylist = true
        setNewPlaylistDialogVisible(true)
    }

    fun openAddToPlaylist(video: LocalVideo?) {
        _uiState.update { it.copy(videoForAddToPlaylist = video, videoForOptionsSheet = null) }
    }

    fun createVideoPlaylist(title: String, description: String = "") {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val state = _uiState.value
        if (state.videoPlaylists.any { it.title.equals(cleanTitle, ignoreCase = true) }) {
            showMessage("Playlist \"$cleanTitle\" already exists")
            return
        }
        val batchUris = if (pendingBatchAddToNewPlaylist) {
            state.selectedVideoOrder.filter { it in state.selectedVideoUris }
                .ifEmpty { state.selectedVideoUris.toList() }
        } else {
            emptyList()
        }
        pendingBatchAddToNewPlaylist = false
        val id = "vpl_${System.currentTimeMillis()}"
        val cleanDesc = description.trim().ifEmpty { "Offline video playlist" }
        val newPl = VideoPlaylist(
            id = id,
            title = cleanTitle,
            description = cleanDesc,
            videoUris = batchUris,
            createdAtMs = System.currentTimeMillis(),
        )
        _uiState.update {
            it.copy(
                videoPlaylists = listOf(newPl) + it.videoPlaylists,
                showNewPlaylistDialog = false,
                isMultiSelectMode = if (batchUris.isNotEmpty()) false else it.isMultiSelectMode,
                selectedVideoUris = if (batchUris.isNotEmpty()) emptySet() else it.selectedVideoUris,
                selectedVideoOrder = if (batchUris.isNotEmpty()) emptyList() else it.selectedVideoOrder,
            )
        }
        pendingPlaylistWrites.incrementAndGet()
        viewModelScope.launch {
            playlistWriteMutex.withLock {
                try {
                    libraryRepository.createPlaylist(
                        id = id,
                        title = cleanTitle,
                        description = cleanDesc,
                        kind = PlaylistKind.VIDEO,
                    )
                    batchUris.forEach { uri ->
                        libraryRepository.addMediaToPlaylist(id, uri)
                    }
                } finally {
                    pendingPlaylistWrites.decrementAndGet()
                }
            }
        }
        showMessage(
            if (batchUris.isNotEmpty()) "Created \"$cleanTitle\" with ${batchUris.size} video${if (batchUris.size == 1) "" else "s"}"
            else "Created video playlist \"$cleanTitle\""
        )
    }

    fun recordDownloadSource(
        videoUriString: String,
        sourceUrl: String?,
        downloadedByApp: MediaSourceType? = null,
    ) {
        val existingVideo = _uiState.value.videos.firstOrNull { it.uriString == videoUriString }
            ?: _uiState.value.hiddenVideos.firstOrNull { it.uriString == videoUriString }
        val attribution = MediaSourceDetector.resolveAttribution(
            videoUriString = videoUriString,
            relativeDirectoryPath = existingVideo?.relativePath,
            bucketDisplayName = existingVideo?.folderName,
            volumeName = existingVideo?.volumeName,
            recordedSourceUrl = sourceUrl,
            recordedDownloadedByApp = downloadedByApp,
            metadataFields = listOf(existingVideo?.description),
        )
        latestPrefs = latestPrefs.copy(
            sourceAttributions = latestPrefs.sourceAttributions + (videoUriString to attribution),
        )
        _uiState.update { state ->
            state.copy(
                videos = state.videos.map(::applyOverrideToVideo),
                hiddenVideos = state.hiddenVideos.map(::applyOverrideToVideo),
            )
        }
        viewModelScope.launch {
            prefsStore.saveSourceAttribution(attribution)
            attribution.discoveredUnverifiedSourceKey?.let { key ->
                prefsStore.recordDiscoveredSources(
                    listOf(
                        DiscoveredSourceRecord(
                            sourceKey = key,
                            displayHint = attribution.sourceDomain ?: key,
                            evidenceType = "URL_DOMAIN",
                            matchedLogoId = null,
                            status = "UNREGISTERED_NEEDS_OFFICIAL_ASSET",
                        )
                    )
                )
            }
        }
    }

    fun addVideoToPlaylist(videoUri: String, playlistId: String) {
        _uiState.update { state ->
            state.copy(
                videoPlaylists = state.videoPlaylists.map { pl ->
                    if (pl.id == playlistId && videoUri !in pl.videoUris) {
                        pl.copy(videoUris = pl.videoUris + videoUri)
                    } else pl
                },
                videoForAddToPlaylist = null,
            )
        }
        pendingPlaylistWrites.incrementAndGet()
        viewModelScope.launch {
            playlistWriteMutex.withLock {
                try {
                    libraryRepository.addMediaToPlaylist(playlistId, videoUri)
                } finally {
                    pendingPlaylistWrites.decrementAndGet()
                }
            }
        }
        showMessage("Added video to playlist")
    }

    fun removeVideoFromPlaylist(videoUri: String, playlistId: String) {
        _uiState.update { state ->
            state.copy(
                videoPlaylists = state.videoPlaylists.map { pl ->
                    if (pl.id == playlistId) pl.copy(videoUris = pl.videoUris - videoUri) else pl
                },
            )
        }
        pendingPlaylistWrites.incrementAndGet()
        viewModelScope.launch {
            playlistWriteMutex.withLock {
                try {
                    libraryRepository.removeMediaFromPlaylist(playlistId, videoUri)
                } finally {
                    pendingPlaylistWrites.decrementAndGet()
                }
            }
        }
    }

    fun deleteVideoPlaylist(playlistId: String) {
        _uiState.update { state ->
            state.copy(
                videoPlaylists = state.videoPlaylists.filterNot { it.id == playlistId },
                selectedPlaylistId = if (state.selectedPlaylistId == playlistId) null else state.selectedPlaylistId,
            )
        }
        pendingPlaylistWrites.incrementAndGet()
        viewModelScope.launch {
            playlistWriteMutex.withLock {
                try {
                    libraryRepository.deletePlaylist(playlistId)
                } finally {
                    pendingPlaylistWrites.decrementAndGet()
                }
            }
        }
        showMessage("Deleted video playlist")
    }

    fun prepareVideoPlayback(video: LocalVideo, playlist: List<LocalVideo>? = null) {
        val list = (playlist ?: _uiState.value.filteredVideos.ifEmpty { _uiState.value.videos })
            .map { it.uriString }
            .ifEmpty { listOf(video.uriString) }
        val nextCount = (_uiState.value.videoPlayCounts[video.uriString] ?: 0) + 1
        synchronized(pendingPlayCountsLock) {
            val curPending = pendingVideoPlayCounts[video.uriString] ?: 0
            pendingVideoPlayCounts[video.uriString] = maxOf(curPending, nextCount)
        }
        _uiState.update {
            it.copy(
                activeVideoUri = video.uriString,
                activePlaylistUris = list,
                transientNetworkVideo = null,
                videoPlayCounts = it.videoPlayCounts + (video.uriString to nextCount),
            )
        }
        viewModelScope.launch {
            libraryRepository.recordHistory(video.uriString, MediaEntityType.VIDEO)
            prefsStore.incrementPlayCount(video.uriString)
        }
    }

    fun prepareNetworkVideoPlayback(video: LocalVideo) {
        _uiState.update {
            it.copy(
                activeVideoUri = video.uriString,
                activePlaylistUris = listOf(video.uriString),
                transientNetworkVideo = video,
            )
        }
    }

    fun savePlaybackPosition(uriString: String, positionMs: Long, durationMs: Long) {
        val normalizedPos = if (durationMs > 0L && positionMs >= durationMs - 2500L) 0L else positionMs.coerceAtLeast(0L)
        _uiState.update { state ->
            val updated = state.playbackPositionsMs.toMutableMap()
            if (normalizedPos <= 0L) updated.remove(uriString) else updated[uriString] = normalizedPos
            state.copy(playbackPositionsMs = updated)
        }
        viewModelScope.launch {
            prefsStore.savePosition(uriString, normalizedPos)
        }
    }

    fun savePreferredSpeed(speed: Float) {
        _uiState.update { state ->
            state.copy(
                preferredSpeed = speed,
                playerSettings = state.playerSettings.copy(defaultSpeed = speed),
            )
        }
        viewModelScope.launch {
            prefsStore.savePlaybackSpeed(speed)
        }
    }

    fun updatePlayerSettings(transform: (VideoPlayerSettings) -> VideoPlayerSettings) {
        val updated = transform(_uiState.value.playerSettings)
        _uiState.update {
            it.copy(
                preferredSpeed = updated.defaultSpeed,
                playerSettings = updated,
            )
        }
        viewModelScope.launch {
            prefsStore.savePlayerSettings(updated)
        }
    }

    fun markPlayerTutorialSeen() {
        if (_uiState.value.hasSeenPlayerTutorial) return
        _uiState.update { it.copy(hasSeenPlayerTutorial = true) }
        viewModelScope.launch {
            prefsStore.setPlayerTutorialSeen(true)
        }
    }

    fun saveSubtitleConfig(config: VideoSubtitleConfig) {
        if (config.videoUriString.isBlank()) return
        latestPrefs = latestPrefs.copy(
            subtitleConfigsByVideo = latestPrefs.subtitleConfigsByVideo + (config.videoUriString to config),
        )
        _uiState.update { state ->
            state.copy(
                subtitleConfigsByVideo = state.subtitleConfigsByVideo + (config.videoUriString to config),
            )
        }
        viewModelScope.launch {
            prefsStore.saveSubtitleConfig(config)
        }
    }

    fun toggleFavorite(uriString: String) {
        val nowFav = uriString !in _uiState.value.favoriteUris
        _uiState.update { state ->
            val updated = if (nowFav) state.favoriteUris + uriString else state.favoriteUris - uriString
            state.copy(favoriteUris = updated)
        }
        viewModelScope.launch {
            libraryRepository.setFavorite(uriString, MediaEntityType.VIDEO, nowFav)
        }
    }

    fun removeFromLibraryOnly(video: LocalVideo) {
        val alreadyHidden = _uiState.value.hiddenUris + video.uriString
        _uiState.update { state ->
            state.copy(
                hiddenUris = alreadyHidden,
                videos = state.videos.filterNot { it.uriString == video.uriString },
                hiddenVideos = (listOf(video) + state.hiddenVideos.filterNot { it.uriString == video.uriString }),
                videoForOptionsSheet = null,
            )
        }
        viewModelScope.launch {
            prefsStore.hideFromLibrary(video.uriString)
        }
        showMessage("Hidden \"${video.title}\" in AUVORA (original file kept)")
    }

    fun unhideVideo(uriString: String) {
        val target = _uiState.value.hiddenVideos.firstOrNull { it.uriString == uriString }
        _uiState.update { state ->
            state.copy(
                hiddenUris = state.hiddenUris - uriString,
                hiddenVideos = state.hiddenVideos.filterNot { it.uriString == uriString },
                videos = if (target != null && state.videos.none { it.uriString == uriString }) {
                    listOf(target) + state.videos
                } else state.videos,
            )
        }
        viewModelScope.launch {
            prefsStore.unhideVideo(uriString)
        }
        showMessage(if (target != null) "Unhidden \"${target.title}\"" else "Video unhidden")
    }

    fun unhideVideos(uris: Collection<String>) {
        if (uris.isEmpty()) return
        val uriSet = uris.toSet()
        _uiState.update { state ->
            val restored = state.hiddenVideos.filter { it.uriString in uriSet }
            val existingUris = state.videos.map { it.uriString }.toSet()
            state.copy(
                hiddenUris = state.hiddenUris - uriSet,
                hiddenVideos = state.hiddenVideos.filterNot { it.uriString in uriSet },
                videos = restored.filterNot { it.uriString in existingUris } + state.videos,
            )
        }
        viewModelScope.launch {
            prefsStore.unhideVideos(uriSet)
        }
        showMessage("Unhidden ${uriSet.size} video${if (uriSet.size == 1) "" else "s"}")
    }

    fun restoreHiddenVideos() {
        _uiState.update { state ->
            val existingUris = state.videos.map { it.uriString }.toSet()
            state.copy(
                hiddenUris = emptySet(),
                videos = state.hiddenVideos.filterNot { it.uriString in existingUris } + state.videos,
                hiddenVideos = emptyList(),
            )
        }
        viewModelScope.launch {
            prefsStore.restoreHiddenVideos()
        }
        showMessage("All hidden videos restored to library")
    }

    fun openPrivateFolderSheet() {
        _uiState.update {
            it.copy(
                showPrivateFolderSheet = true,
                privatePinError = null,
            )
        }
    }

    fun dismissPrivateFolderSheet() {
        _uiState.update {
            it.copy(
                showPrivateFolderSheet = false,
                isPrivateFolderUnlocked = false,
                privatePinError = null,
                pendingPrivateVideoToMove = null,
            )
        }
    }

    fun lockPrivateFolder() {
        _uiState.update {
            it.copy(
                isPrivateFolderUnlocked = false,
                showPrivateFolderSheet = false,
                privatePinError = null,
                pendingPrivateVideoToMove = null,
            )
        }
        showMessage("Private Folder locked")
    }

    fun setupPrivatePin(pin: String, confirmPin: String) {
        val cleanPin = pin.trim()
        val cleanConfirm = confirmPin.trim()
        if (cleanPin.length != 4 || !cleanPin.all { it.isDigit() }) {
            _uiState.update { it.copy(privatePinError = "PIN must be exactly 4 digits.") }
            return
        }
        if (cleanPin != cleanConfirm) {
            _uiState.update { it.copy(privatePinError = "PINs do not match. Please try again.") }
            return
        }
        val hashed = VideoPreferencesStore.hashPrivatePin(cleanPin)
        val pendingVideo = _uiState.value.pendingPrivateVideoToMove
        latestPrefs = latestPrefs.copy(privatePinHash = hashed)
        _uiState.update { state ->
            if (pendingVideo != null) {
                val updatedPrivateUris = state.privateVideoUris + pendingVideo.uriString
                latestPrefs = latestPrefs.copy(privateVideoUris = updatedPrivateUris)
                state.copy(
                    hasPrivatePin = true,
                    privatePinError = null,
                    isPrivateFolderUnlocked = false,
                    showPrivateFolderSheet = false,
                    pendingPrivateVideoToMove = null,
                    privateVideoUris = updatedPrivateUris,
                    pinnedUris = state.pinnedUris - pendingVideo.uriString,
                    videos = state.videos.filterNot { it.uriString == pendingVideo.uriString },
                    privateVideos = listOf(pendingVideo) + state.privateVideos.filterNot { it.uriString == pendingVideo.uriString },
                )
            } else {
                state.copy(
                    hasPrivatePin = true,
                    isPrivateFolderUnlocked = true,
                    privatePinError = null,
                )
            }
        }
        viewModelScope.launch {
            prefsStore.setPrivatePin(cleanPin)
            if (pendingVideo != null) {
                prefsStore.addVideoToPrivateFolder(pendingVideo.uriString)
            }
        }
        if (pendingVideo != null) {
            showMessage("Private PIN set & moved \"${pendingVideo.title}\" to Private Folder (original file kept)")
        } else {
            showMessage("4-digit Private Folder PIN created")
        }
    }

    fun unlockPrivateFolder(pin: String) {
        val clean = pin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            _uiState.update { it.copy(privatePinError = "Enter your 4-digit PIN.") }
            return
        }
        if (VideoPreferencesStore.verifyPrivatePin(clean, latestPrefs.privatePinHash)) {
            _uiState.update {
                it.copy(
                    isPrivateFolderUnlocked = true,
                    privatePinError = null,
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isPrivateFolderUnlocked = false,
                    privatePinError = "Incorrect PIN. Please try again.",
                )
            }
        }
    }

    fun moveToPrivateFolder(video: LocalVideo) {
        val state = _uiState.value
        val pinMissing = !state.hasPrivatePin && latestPrefs.privatePinHash.isNullOrBlank()
        if (pinMissing) {
            _uiState.update {
                it.copy(
                    videoForOptionsSheet = null,
                    pendingPrivateVideoToMove = video,
                    showPrivateFolderSheet = true,
                    privatePinError = null,
                )
            }
            return
        }
        val updatedPrivateUris = state.privateVideoUris + video.uriString
        latestPrefs = latestPrefs.copy(privateVideoUris = updatedPrivateUris)
        _uiState.update { cur ->
            cur.copy(
                videoForOptionsSheet = null,
                privateVideoUris = updatedPrivateUris,
                pinnedUris = cur.pinnedUris - video.uriString,
                hiddenUris = cur.hiddenUris - video.uriString,
                videos = cur.videos.filterNot { it.uriString == video.uriString },
                hiddenVideos = cur.hiddenVideos.filterNot { it.uriString == video.uriString },
                privateVideos = listOf(video) + cur.privateVideos.filterNot { it.uriString == video.uriString },
            )
        }
        viewModelScope.launch {
            prefsStore.addVideoToPrivateFolder(video.uriString)
        }
        showMessage("Moved \"${video.title}\" to Private Folder (original file kept)")
    }

    fun removeFromPrivateFolder(uriString: String) {
        val target = _uiState.value.privateVideos.firstOrNull { it.uriString == uriString }
        val updatedPrivateUris = _uiState.value.privateVideoUris - uriString
        latestPrefs = latestPrefs.copy(privateVideoUris = updatedPrivateUris)
        _uiState.update { cur ->
            cur.copy(
                privateVideoUris = updatedPrivateUris,
                privateVideos = cur.privateVideos.filterNot { it.uriString == uriString },
                videos = if (target != null && cur.videos.none { it.uriString == uriString }) {
                    listOf(target) + cur.videos
                } else cur.videos,
            )
        }
        viewModelScope.launch {
            prefsStore.removeVideoFromPrivateFolder(uriString)
        }
        showMessage(
            if (target != null) "Restored \"${target.title}\" to Video library"
            else "Restored video to Video library"
        )
    }

    fun clearVideoHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        viewModelScope.launch {
            libraryRepository.clearHistory(MediaEntityType.VIDEO)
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

    fun setMultiSelectMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isMultiSelectMode = enabled,
                selectedVideoUris = if (enabled) it.selectedVideoUris else emptySet(),
                selectedVideoOrder = if (enabled) it.selectedVideoOrder else emptyList(),
            )
        }
    }

    fun toggleVideoSelection(uriString: String) {
        _uiState.update { state ->
            val removing = uriString in state.selectedVideoUris
            val updated = if (removing) state.selectedVideoUris - uriString else state.selectedVideoUris + uriString
            val updatedOrder = if (removing) {
                state.selectedVideoOrder.filterNot { it == uriString }
            } else {
                state.selectedVideoOrder.filterNot { it == uriString } + uriString
            }
            state.copy(
                selectedVideoUris = updated,
                selectedVideoOrder = updatedOrder,
                isMultiSelectMode = true,
            )
        }
    }

    fun selectAllFilteredVideos() {
        _uiState.update { state ->
            val ordered = state.filteredVideos.map { it.uriString }
            state.copy(
                selectedVideoUris = ordered.toSet(),
                selectedVideoOrder = ordered,
                isMultiSelectMode = true,
            )
        }
    }

    fun deselectAllVideos() {
        _uiState.update { it.copy(selectedVideoUris = emptySet(), selectedVideoOrder = emptyList()) }
    }

    fun clearVideoSelection() {
        _uiState.update {
            it.copy(
                selectedVideoUris = emptySet(),
                selectedVideoOrder = emptyList(),
                isMultiSelectMode = false,
            )
        }
    }

    fun addSelectedVideosToPlaylist(playlistId: String) {
        val state = _uiState.value
        val orderedUris = state.selectedVideoOrder.filter { it in state.selectedVideoUris }
            .ifEmpty { state.selectedVideoUris.toList() }
        if (orderedUris.isEmpty()) return
        val existing = state.videoPlaylists.firstOrNull { it.id == playlistId }?.videoUris?.toSet().orEmpty()
        val toAdd = orderedUris.filterNot { it in existing }
        val skipped = orderedUris.size - toAdd.size

        if (toAdd.isNotEmpty()) {
            _uiState.update { cur ->
                cur.copy(
                    videoPlaylists = cur.videoPlaylists.map { pl ->
                        if (pl.id == playlistId) pl.copy(videoUris = pl.videoUris + toAdd) else pl
                    },
                    isMultiSelectMode = false,
                    selectedVideoUris = emptySet(),
                    selectedVideoOrder = emptyList(),
                )
            }
            pendingPlaylistWrites.incrementAndGet()
            viewModelScope.launch {
                playlistWriteMutex.withLock {
                    try {
                        toAdd.forEach { uri -> libraryRepository.addMediaToPlaylist(playlistId, uri) }
                    } finally {
                        pendingPlaylistWrites.decrementAndGet()
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(isMultiSelectMode = false, selectedVideoUris = emptySet(), selectedVideoOrder = emptyList())
            }
        }

        val msg = when {
            toAdd.isEmpty() -> "All ${orderedUris.size} selected video${if (orderedUris.size == 1) "" else "s"} already in playlist"
            skipped > 0 -> "Added ${toAdd.size} video${if (toAdd.size == 1) "" else "s"} ($skipped already in playlist)"
            else -> "Added ${toAdd.size} video${if (toAdd.size == 1) "" else "s"} to playlist"
        }
        showMessage(msg)
    }

    fun hideSelectedVideos() {
        val uris = _uiState.value.selectedVideoUris.toSet()
        if (uris.isEmpty()) return
        val toHide = _uiState.value.videos.filter { it.uriString in uris }
        _uiState.update { state ->
            state.copy(
                hiddenUris = state.hiddenUris + uris,
                videos = state.videos.filterNot { it.uriString in uris },
                hiddenVideos = toHide + state.hiddenVideos.filterNot { it.uriString in uris },
                selectedVideoUris = emptySet(),
                selectedVideoOrder = emptyList(),
                isMultiSelectMode = false,
            )
        }
        viewModelScope.launch {
            uris.forEach { prefsStore.hideFromLibrary(it) }
        }
        showMessage("Hidden ${uris.size} video${if (uris.size == 1) "" else "s"} in AUVORA (files kept)")
    }

    fun togglePinToHome(uriString: String) {
        val nowPinned = uriString !in _uiState.value.pinnedUris
        _uiState.update { state ->
            state.copy(
                pinnedUris = if (nowPinned) state.pinnedUris + uriString else state.pinnedUris - uriString,
            )
        }
        viewModelScope.launch {
            prefsStore.setPinned(uriString, nowPinned)
        }
        showMessage(if (nowPinned) "Pinned video to Home" else "Removed video from Home (file kept)")
    }

    fun removePinnedFromHome(uriString: String) {
        _uiState.update { state -> state.copy(pinnedUris = state.pinnedUris - uriString) }
        viewModelScope.launch {
            prefsStore.setPinned(uriString, false)
        }
        showMessage("Removed video from Home (original file kept)")
    }

    fun removeDeletedVideoUris(deletedUris: Set<String>) {
        if (deletedUris.isEmpty()) return
        latestPrefs = latestPrefs.copy(
            hiddenUris = latestPrefs.hiddenUris - deletedUris,
            privateVideoUris = latestPrefs.privateVideoUris - deletedUris,
        )
        _uiState.update { state ->
            state.copy(
                videos = state.videos.filterNot { it.uriString in deletedUris },
                hiddenVideos = state.hiddenVideos.filterNot { it.uriString in deletedUris },
                privateVideos = state.privateVideos.filterNot { it.uriString in deletedUris },
                hiddenUris = state.hiddenUris - deletedUris,
                privateVideoUris = state.privateVideoUris - deletedUris,
                pinnedUris = state.pinnedUris - deletedUris,
                selectedVideoUris = emptySet(),
                selectedVideoOrder = emptyList(),
                isMultiSelectMode = false,
            )
        }
        viewModelScope.launch {
            prefsStore.unhideVideos(deletedUris)
            prefsStore.removeVideosFromPrivateFolder(deletedUris)
            prefsStore.unpinAll(deletedUris)
        }
    }

    suspend fun copyCustomThumbnail(videoUriString: String, sourceUri: android.net.Uri): String? =
        metadataOverridesStore.copyCoverToInternalStorage("vid_${videoUriString.hashCode()}", sourceUri)

    fun applyVideoTitleOverride(uriString: String, title: String, statusNote: String) {
        val existing = latestVideoOverrides[uriString]
        val ov = MediaTagOverride(
            title = title.trim(),
            coverUriString = existing?.coverUriString,
            description = existing?.description,
        )
        latestVideoOverrides = latestVideoOverrides + (uriString to ov)
        _uiState.update { state ->
            state.copy(
                videos = state.videos.map(::applyOverrideToVideo),
                hiddenVideos = state.hiddenVideos.map(::applyOverrideToVideo),
            )
        }
        viewModelScope.launch {
            metadataOverridesStore.saveVideoOverride(uriString, ov)
        }
        showMessage(statusNote)
    }

    fun applyVideoMetadataOverride(
        uriString: String,
        title: String,
        description: String,
        customThumbnailUri: String?,
        statusNote: String,
    ) {
        val ov = MediaTagOverride(
            title = title.trim(),
            description = description.trim(),
            coverUriString = customThumbnailUri,
        )
        latestVideoOverrides = latestVideoOverrides + (uriString to ov)
        _uiState.update { state ->
            state.copy(
                videos = state.videos.map(::applyOverrideToVideo),
                hiddenVideos = state.hiddenVideos.map(::applyOverrideToVideo),
            )
        }
        viewModelScope.launch {
            metadataOverridesStore.saveVideoOverride(uriString, ov)
        }
        showMessage(statusNote)
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    override fun onCleared() {
        observerJob?.cancel()
        super.onCleared()
    }
}
