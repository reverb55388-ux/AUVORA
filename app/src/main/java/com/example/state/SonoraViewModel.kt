package com.example.state

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.AudioPreferencesStore
import com.example.data.LocalAudioRepository
import com.example.data.PersistedAudioPrefs
import com.example.data.SonoraCatalog
import com.example.data.db.AuvoraDatabase
import com.example.data.db.AuvoraLibraryRepository
import com.example.data.db.MediaEntityType
import com.example.data.db.PlaylistKind
import com.example.media.AuvoraPlaybackService
import com.example.model.Album
import com.example.model.Artist
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.AudioPermissionStatus
import com.example.model.AudioQuality
import com.example.model.EqPreset
import com.example.model.HeroBanner
import com.example.model.LibraryTab
import com.example.model.ListeningHistoryEntry
import com.example.model.LiveStation
import com.example.model.MediaKind
import com.example.model.MusicCategory
import com.example.model.NotificationItem
import com.example.model.OutputDevice
import com.example.model.Playlist
import com.example.model.PodcastEpisode
import com.example.model.PodcastShow
import com.example.model.RepeatMode
import com.example.model.SearchFilter
import com.example.model.SleepTimerOption
import com.example.model.Track
import com.example.model.UserSettings
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SonoraUiState(
    val showSplash: Boolean = true,
    val heroBanners: List<HeroBanner> = SonoraCatalog.heroBanners,
    val albums: List<Album> = SonoraCatalog.albums,
    val tracks: List<Track> = SonoraCatalog.tracks,
    val artists: List<Artist> = SonoraCatalog.artists,
    val podcastShows: List<PodcastShow> = SonoraCatalog.podcastShows,
    val podcastEpisodes: List<PodcastEpisode> = SonoraCatalog.podcastEpisodes,
    val playlists: List<Playlist> = SonoraCatalog.initialPlaylists,
    val liveStations: List<LiveStation> = SonoraCatalog.liveStations,
    val categories: List<MusicCategory> = SonoraCatalog.musicCategories,
    val notifications: List<NotificationItem> = SonoraCatalog.initialNotifications,
    val history: List<ListeningHistoryEntry> = SonoraCatalog.initialHistory,
    val outputDevices: List<OutputDevice> = SonoraCatalog.outputDevices,

    // Local device audio discovery & persistence
    val audioPermissionStatus: AudioPermissionStatus = AudioPermissionStatus.UNKNOWN,
    val isScanningLocalAudio: Boolean = false,
    val localAudioCount: Int = 0,
    val localTracks: List<Track> = emptyList(),
    val podcastPositionsSec: Map<String, Int> = emptyMap(),
    val audioPlaybackSpeed: Float = 1.0f,

    // Playback state
    val currentTrack: Track = SonoraCatalog.tracks.first(),
    val queue: List<Track> = SonoraCatalog.tracks.take(12),
    val isPlaying: Boolean = false,
    val positionSeconds: Int = 102, // 1:42 default matching reference
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val activeLiveStationId: String? = null,
    val activePodcastEpisodeId: String? = null,

    // User collections & preferences
    val favoriteTrackIds: Set<String> = setOf("tr_dawn_in_indigo", "tr_velvet_horizon", "tr_solstice_1"),
    val favoriteAlbumIds: Set<String> = setOf("album_velvet_horizon"),
    val favoriteEpisodeIds: Set<String> = setOf("ep_34"),
    val followedArtistIds: Set<String> = setOf("artist_auralis", "artist_mira"),
    val downloadedTrackIds: Set<String> = setOf("tr_dawn_in_indigo", "tr_glass_tides", "tr_lanterns", "tr_velvet_horizon"),
    val downloadedAlbumIds: Set<String> = setOf("album_velvet_horizon"),
    val downloadedEpisodeIds: Set<String> = setOf("ep_34"),
    val remindedLiveIds: Set<String> = emptySet(),

    // Screen-specific filter & search state
    val selectedLibraryTab: LibraryTab = LibraryTab.PLAYLISTS,
    val searchQuery: String = "",
    val selectedSearchFilter: SearchFilter = SearchFilter.ALL,
    val recentSearches: List<String> = listOf("Velvet Horizon", "The Auralis", "The Sound Table", "Dawn in Indigo"),

    // Audio & Player sheets state
    val selectedEqPreset: EqPreset = EqPreset.STUDIO_HIFI,
    val customEqBands: List<Float> = EqPreset.STUDIO_HIFI.bands,
    val selectedOutputDeviceId: String = "dev_headphones",
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingMinutes: Int? = null,
    val settings: UserSettings = UserSettings(),

    // Active modal sheets / dialogs
    val showNotificationsSheet: Boolean = false,
    val showNewPlaylistDialog: Boolean = false,
    val trackForOptionsSheet: Track? = null,
    val trackForAddToPlaylist: Track? = null,
    val showQueueSheet: Boolean = false,
    val showEqualizerSheet: Boolean = false,
    val showHiFiSheet: Boolean = false,
    val showCastSheet: Boolean = false,
    val showSleepTimerSheet: Boolean = false,
    val statusBannerMessage: String? = null,
) {
    val unreadNotificationCount: Int get() = notifications.count { it.isUnread }
    val selectedOutputDevice: OutputDevice
        get() = outputDevices.firstOrNull { it.id == selectedOutputDeviceId } ?: outputDevices.first()
}

class SonoraViewModel(application: Application) : AndroidViewModel(application) {

    private val audioRepository = LocalAudioRepository(application)
    private val audioPrefsStore = AudioPreferencesStore(application)
    private val libraryRepository = AuvoraLibraryRepository(AuvoraDatabase.getInstance(application).auvoraDao())
    private val refreshTrigger = MutableStateFlow(0)

    private val _uiState = MutableStateFlow(SonoraUiState())
    val uiState: StateFlow<SonoraUiState> = _uiState.asStateFlow()

    private var latestPrefs = PersistedAudioPrefs()
    private var didSeedRoom = false
    private var playbackJob: Job? = null
    private var bannerDismissJob: Job? = null
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val supportedSpeeds = listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f)

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val current = _uiState.value.currentTrack
            if (current.mediaUriString != null) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startPlaybackTicker() else playbackJob?.cancel()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val state = _uiState.value
            val matched = state.queue.firstOrNull { it.id == id } ?: state.tracks.firstOrNull { it.id == id }
            if (matched != null && matched.id != state.currentTrack.id) {
                val newHistoryEntry = ListeningHistoryEntry(
                    id = "hist_${System.currentTimeMillis()}",
                    trackId = matched.id,
                    playedAtLabel = "Just now",
                    groupLabel = "Today",
                )
                _uiState.update {
                    it.copy(
                        currentTrack = matched,
                        positionSeconds = 0,
                        history = (listOf(newHistoryEntry) + it.history.filterNot { h -> h.trackId == matched.id }).take(25),
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val current = _uiState.value.currentTrack
            if (current.mediaUriString != null && playbackState == Player.STATE_ENDED) {
                _uiState.update { it.copy(isPlaying = false, positionSeconds = 0) }
                playbackJob?.cancel()
            }
        }
    }

    init {
        connectMediaController()
        observeRoomCollections()

        viewModelScope.launch {
            combine(audioPrefsStore.prefsFlow, refreshTrigger) { prefs, _ -> prefs }
                .collect { prefs ->
                    latestPrefs = prefs
                    if (!prefs.roomCatalogSeeded && !didSeedRoom) {
                        didSeedRoom = true
                        seedInitialRoomData()
                    }
                    _uiState.update {
                        it.copy(
                            podcastPositionsSec = prefs.podcastPositionsSec,
                            audioPlaybackSpeed = prefs.playbackSpeed,
                            settings = prefs.userSettings,
                        )
                    }
                    mediaController?.setPlaybackSpeed(prefs.playbackSpeed)
                    performAudioScan(prefs)
                }
        }

        viewModelScope.launch {
            audioRepository.observeMediaStoreChanges().collect {
                refreshTrigger.value += 1
            }
        }
    }

    private suspend fun seedInitialRoomData() {
        SonoraCatalog.initialPlaylists.forEach { playlist ->
            libraryRepository.createPlaylist(
                id = playlist.id,
                title = playlist.title,
                description = playlist.description,
                kind = PlaylistKind.MUSIC,
            )
            playlist.trackIds.forEach { trackId ->
                libraryRepository.addMediaToPlaylist(playlist.id, trackId)
            }
        }
        _uiState.value.favoriteTrackIds.forEach { id ->
            libraryRepository.setFavorite(id, MediaEntityType.TRACK, true)
        }
        _uiState.value.favoriteAlbumIds.forEach { id ->
            libraryRepository.setFavorite(id, MediaEntityType.ALBUM, true)
        }
        _uiState.value.favoriteEpisodeIds.forEach { id ->
            libraryRepository.setFavorite(id, MediaEntityType.EPISODE, true)
        }
        SonoraCatalog.initialHistory.forEach { entry ->
            libraryRepository.recordHistory(entry.trackId, MediaEntityType.TRACK)
        }
        audioPrefsStore.markRoomCatalogSeeded()
    }

    private fun observeRoomCollections() {
        viewModelScope.launch {
            libraryRepository.musicPlaylistsFlow.collect { rows ->
                if (rows.isEmpty() && !latestPrefs.roomCatalogSeeded) return@collect
                _uiState.update { state ->
                    val mapped = rows.map { item ->
                        val catalogTemplate = SonoraCatalog.initialPlaylists.firstOrNull { it.id == item.playlist.id }
                        val ids = item.mediaIds
                        val totalMins = ids.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                            .sumOf { it.durationSeconds } / 60
                        val durationLabel = if (catalogTemplate != null && ids == catalogTemplate.trackIds) {
                            catalogTemplate.totalDurationLabel
                        } else {
                            "${ids.size} tracks • $totalMins min"
                        }
                        Playlist(
                            id = item.playlist.id,
                            title = item.playlist.title,
                            description = item.playlist.description.ifBlank { durationLabel },
                            trackIds = ids,
                            totalDurationLabel = durationLabel,
                            artwork = catalogTemplate?.artwork ?: ArtworkRef(null, ArtworkPreset.AURORA_WAVE),
                            isCurated = catalogTemplate != null,
                            isUserCreated = catalogTemplate == null,
                        )
                    }
                    state.copy(playlists = mapped)
                }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteTrackIdsFlow.collect { favTracks ->
                if (favTracks.isEmpty() && !latestPrefs.roomCatalogSeeded) return@collect
                _uiState.update { it.copy(favoriteTrackIds = favTracks) }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteAlbumIdsFlow.collect { favAlbums ->
                if (favAlbums.isEmpty() && !latestPrefs.roomCatalogSeeded) return@collect
                _uiState.update { it.copy(favoriteAlbumIds = favAlbums) }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteEpisodeIdsFlow.collect { favEpisodes ->
                if (favEpisodes.isEmpty() && !latestPrefs.roomCatalogSeeded) return@collect
                _uiState.update { it.copy(favoriteEpisodeIds = favEpisodes) }
            }
        }

        viewModelScope.launch {
            libraryRepository.musicHistoryFlow.collect { entries ->
                if (entries.isEmpty() && !latestPrefs.roomCatalogSeeded) return@collect
                _uiState.update { state ->
                    val mapped = entries.map { e ->
                        ListeningHistoryEntry(
                            id = "hist_${e.mediaId}_${e.playedAtMs}",
                            trackId = e.mediaId,
                            playedAtLabel = formatRelativePlayedTime(e.playedAtMs),
                            groupLabel = formatHistoryDayGroup(e.playedAtMs),
                        )
                    }
                    state.copy(history = mapped)
                }
            }
        }
    }

    private fun connectMediaController() {
        if (android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        runCatching {
            val app = getApplication<Application>()
            val token = SessionToken(app, ComponentName(app, AuvoraPlaybackService::class.java))
            val future = MediaController.Builder(app, token).buildAsync()
            controllerFuture = future
            future.addListener({
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    controller.setPlaybackSpeed(_uiState.value.audioPlaybackSpeed)
                }
            }, ContextCompat.getMainExecutor(app))
        }
    }

    private suspend fun performAudioScan(prefs: PersistedAudioPrefs) {
        _uiState.update { it.copy(isScanningLocalAudio = true) }
        val scan = audioRepository.scanLocalAudio(prefs.pickedAudioUris)
        _uiState.update { state ->
            val mergedTracks = (scan.tracks + SonoraCatalog.tracks).distinctBy { it.id }
            val mergedAlbums = (scan.albums + SonoraCatalog.albums).distinctBy { it.id }
            val mergedArtists = (scan.artists + SonoraCatalog.artists).distinctBy { it.id }
            val mergedPodcasts = (scan.podcastEpisodes + SonoraCatalog.podcastEpisodes).distinctBy { it.id }
            val mergedShows = if (scan.podcastEpisodes.isNotEmpty() && state.podcastShows.none { it.id == "show_local_podcasts" }) {
                listOf(
                    PodcastShow(
                        id = "show_local_podcasts",
                        title = "Device Podcasts",
                        subtitle = "Local Offline Episodes",
                        host = "Stored on Device",
                        category = "Offline",
                        episodeCount = scan.podcastEpisodes.size,
                        artwork = ArtworkRef(null, ArtworkPreset.PODCAST_ORBIT),
                        description = "Podcast and spoken-word audio files stored locally on your device.",
                    )
                ) + SonoraCatalog.podcastShows
            } else {
                SonoraCatalog.podcastShows
            }
            state.copy(
                isScanningLocalAudio = false,
                localAudioCount = scan.tracks.size,
                localTracks = scan.tracks,
                tracks = mergedTracks,
                albums = mergedAlbums,
                artists = mergedArtists,
                podcastEpisodes = mergedPodcasts,
                podcastShows = mergedShows,
            )
        }
    }

    fun updateAudioPermissionStatus(status: AudioPermissionStatus) {
        val changed = _uiState.value.audioPermissionStatus != status
        _uiState.update { it.copy(audioPermissionStatus = status) }
        if (changed && status == AudioPermissionStatus.GRANTED) {
            refreshAudioLibrary()
        }
    }

    fun refreshAudioLibrary() {
        refreshTrigger.value += 1
    }

    fun importPickedAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val resolver = getApplication<Application>().contentResolver
        uris.forEach { uri ->
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        viewModelScope.launch {
            audioPrefsStore.addPickedAudioUris(uris.map { it.toString() })
            showBanner("Added ${uris.size} audio file${if (uris.size > 1) "s" else ""} to AUVORA")
        }
    }

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun selectLibraryTab(tab: LibraryTab) {
        _uiState.update { it.copy(selectedLibraryTab = tab) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun submitSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val updated = (listOf(trimmed) + state.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
            state.copy(searchQuery = trimmed, recentSearches = updated)
        }
    }

    fun removeRecentSearch(term: String) {
        _uiState.update { state ->
            state.copy(recentSearches = state.recentSearches.filterNot { it == term })
        }
    }

    fun selectSearchFilter(filter: SearchFilter) {
        _uiState.update { it.copy(selectedSearchFilter = filter) }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        saveActivePodcastPositionIfAny()
        val updatedQueue = newQueue ?: if (_uiState.value.queue.any { it.id == track.id }) {
            _uiState.value.queue
        } else {
            listOf(track) + _uiState.value.queue
        }
        _uiState.update { state ->
            val newHistoryEntry = ListeningHistoryEntry(
                id = "hist_${System.currentTimeMillis()}",
                trackId = track.id,
                playedAtLabel = "Just now",
                groupLabel = "Today",
            )
            state.copy(
                currentTrack = track,
                queue = updatedQueue,
                isPlaying = true,
                positionSeconds = 0,
                activeLiveStationId = null,
                activePodcastEpisodeId = null,
                history = (listOf(newHistoryEntry) + state.history.filterNot { it.trackId == track.id }).take(25),
            )
        }
        viewModelScope.launch {
            libraryRepository.recordHistory(track.id, MediaEntityType.TRACK)
        }
        playViaMediaControllerOrTicker(track = track, queue = updatedQueue, startPositionSec = 0)
    }

    fun playAlbum(albumId: String, shuffled: Boolean = false) {
        val albumTracks = _uiState.value.tracks.filter { it.albumId == albumId }
        if (albumTracks.isEmpty()) return
        val ordered = if (shuffled) albumTracks.shuffled() else albumTracks
        _uiState.update { it.copy(isShuffleEnabled = shuffled) }
        playTrack(ordered.first(), ordered)
    }

    fun playPlaylist(playlistId: String, shuffled: Boolean = false) {
        val state = _uiState.value
        val playlist = state.playlists.firstOrNull { it.id == playlistId } ?: return
        val playlistTracks = playlist.trackIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
        if (playlistTracks.isEmpty()) return
        val ordered = if (shuffled) playlistTracks.shuffled() else playlistTracks
        _uiState.update { it.copy(isShuffleEnabled = shuffled) }
        playTrack(ordered.first(), ordered)
    }

    fun playPodcastEpisode(episode: PodcastEpisode, startSeconds: Int? = null) {
        saveActivePodcastPositionIfAny()
        val resumeSec = (startSeconds ?: _uiState.value.podcastPositionsSec[episode.id] ?: 0)
            .coerceIn(0, episode.durationSeconds)
        val asTrack = Track(
            id = episode.id,
            title = episode.title,
            artistId = episode.showId,
            artistName = episode.showTitle,
            albumId = episode.showId,
            albumTitle = episode.showTitle,
            trackNumber = episode.episodeNumber,
            durationSeconds = episode.durationSeconds,
            artwork = episode.artwork,
            genre = "Podcast",
            bitrateLabel = if (episode.isLocalFile) "Local Podcast • On Device" else "Studio Voice • Spatial",
            kind = MediaKind.PODCAST_EPISODE,
            mediaUriString = episode.mediaUriString,
            isLocalFile = episode.isLocalFile,
        )
        _uiState.update {
            it.copy(
                currentTrack = asTrack,
                queue = listOf(asTrack),
                isPlaying = true,
                positionSeconds = resumeSec,
                activeLiveStationId = null,
                activePodcastEpisodeId = episode.id,
            )
        }
        playViaMediaControllerOrTicker(track = asTrack, queue = listOf(asTrack), startPositionSec = resumeSec)
    }

    fun playLiveStation(station: LiveStation) {
        saveActivePodcastPositionIfAny()
        val asTrack = Track(
            id = station.id,
            title = station.title,
            artistId = station.id,
            artistName = station.hostOrDj,
            albumId = station.id,
            albumTitle = station.genre,
            trackNumber = 1,
            durationSeconds = 3600,
            artwork = station.artwork,
            genre = station.genre,
            bitrateLabel = station.audioQuality,
            kind = MediaKind.LIVE_STREAM,
        )
        _uiState.update {
            it.copy(
                currentTrack = asTrack,
                queue = listOf(asTrack),
                isPlaying = true,
                positionSeconds = 0,
                activeLiveStationId = station.id,
                activePodcastEpisodeId = null,
            )
        }
        playViaMediaControllerOrTicker(track = asTrack, queue = listOf(asTrack), startPositionSec = 0)
    }

    private fun playViaMediaControllerOrTicker(track: Track, queue: List<Track>, startPositionSec: Int) {
        val controller = mediaController
        if (track.mediaUriString != null && controller != null) {
            runCatching {
                val playableQueue = queue.filter { it.mediaUriString != null }.ifEmpty { listOf(track) }
                val targetIndex = playableQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                val items = playableQueue.map { it.toMediaItem() }
                controller.setMediaItems(items, targetIndex, startPositionSec * 1000L)
                controller.repeatMode = _uiState.value.repeatMode.toPlayerRepeatMode()
                controller.shuffleModeEnabled = _uiState.value.isShuffleEnabled
                controller.setPlaybackSpeed(_uiState.value.audioPlaybackSpeed)
                controller.prepare()
                controller.play()
            }
        } else {
            runCatching { controller?.pause() }
        }
        startPlaybackTicker()
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artistName)
            .setAlbumTitle(albumTitle)
            .apply {
                artwork.artworkUriString?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(Uri.parse(mediaUriString))
            .setMediaMetadata(metadata)
            .build()
    }

    fun togglePlayPause() {
        val willPlay = !_uiState.value.isPlaying
        _uiState.update { it.copy(isPlaying = willPlay) }
        val controller = mediaController
        val isLocal = _uiState.value.currentTrack.mediaUriString != null
        if (isLocal && controller != null) {
            runCatching {
                if (willPlay) controller.play() else controller.pause()
            }
        }
        if (willPlay) {
            startPlaybackTicker()
        } else {
            playbackJob?.cancel()
            saveActivePodcastPositionIfAny()
        }
    }

    fun pauseIfPlaying() {
        if (_uiState.value.isPlaying) {
            _uiState.update { it.copy(isPlaying = false) }
            runCatching { mediaController?.pause() }
            playbackJob?.cancel()
            saveActivePodcastPositionIfAny()
        }
    }

    fun seekTo(seconds: Int) {
        val clamped = seconds.coerceIn(0, _uiState.value.currentTrack.durationSeconds)
        _uiState.update { it.copy(positionSeconds = clamped) }
        if (_uiState.value.currentTrack.mediaUriString != null) {
            runCatching { mediaController?.seekTo(clamped * 1000L) }
        }
        saveActivePodcastPositionIfAny(explicitSeconds = clamped)
    }

    fun setAudioPlaybackSpeed(speed: Float) {
        val normalized = supportedSpeeds.minByOrNull { kotlin.math.abs(it - speed) } ?: 1.0f
        _uiState.update { it.copy(audioPlaybackSpeed = normalized) }
        runCatching { mediaController?.setPlaybackSpeed(normalized) }
        viewModelScope.launch {
            audioPrefsStore.savePlaybackSpeed(normalized)
        }
        showBanner("Playback speed: ${formatSpeedLabel(normalized)}")
    }

    fun cycleAudioPlaybackSpeed() {
        val current = _uiState.value.audioPlaybackSpeed
        val idx = supportedSpeeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        val next = supportedSpeeds[(idx + 1) % supportedSpeeds.size]
        setAudioPlaybackSpeed(next)
    }

    private fun saveActivePodcastPositionIfAny(explicitSeconds: Int? = null) {
        val state = _uiState.value
        val epId = state.activePodcastEpisodeId ?: return
        val pos = (explicitSeconds ?: state.positionSeconds).coerceAtLeast(0)
        val duration = state.currentTrack.durationSeconds.coerceAtLeast(1)
        val persisted = if (pos >= duration - 5) 0 else pos
        _uiState.update {
            val mutable = it.podcastPositionsSec.toMutableMap()
            if (persisted <= 1) mutable.remove(epId) else mutable[epId] = persisted
            it.copy(podcastPositionsSec = mutable)
        }
        viewModelScope.launch {
            audioPrefsStore.savePodcastPosition(epId, persisted)
        }
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        val controller = mediaController
        if (state.currentTrack.mediaUriString != null && controller != null && controller.hasNextMediaItem()) {
            runCatching { controller.seekToNextMediaItem() }
            return
        }
        val currentIdx = state.queue.indexOfFirst { it.id == state.currentTrack.id }
        val nextTrack = if (state.isShuffleEnabled && state.queue.size > 1) {
            state.queue.filter { it.id != state.currentTrack.id }.random()
        } else if (currentIdx in 0 until state.queue.lastIndex) {
            state.queue[currentIdx + 1]
        } else {
            state.queue.first()
        }
        playTrack(nextTrack, state.queue)
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.positionSeconds > 4) {
            seekTo(0)
            return
        }
        if (state.queue.isEmpty()) return
        val controller = mediaController
        if (state.currentTrack.mediaUriString != null && controller != null && controller.hasPreviousMediaItem()) {
            runCatching { controller.seekToPreviousMediaItem() }
            return
        }
        val currentIdx = state.queue.indexOfFirst { it.id == state.currentTrack.id }
        val prevTrack = if (currentIdx > 0) state.queue[currentIdx - 1] else state.queue.last()
        playTrack(prevTrack, state.queue)
    }

    fun toggleShuffle() {
        _uiState.update { state ->
            val enabled = !state.isShuffleEnabled
            runCatching { mediaController?.shuffleModeEnabled = enabled }
            state.copy(isShuffleEnabled = enabled)
        }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val nextMode = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            runCatching { mediaController?.repeatMode = nextMode.toPlayerRepeatMode() }
            state.copy(repeatMode = nextMode)
        }
    }

    fun toggleFavoriteTrack(trackId: String) {
        val nowFav = trackId !in _uiState.value.favoriteTrackIds
        _uiState.update { state ->
            val updated = if (nowFav) state.favoriteTrackIds + trackId else state.favoriteTrackIds - trackId
            state.copy(favoriteTrackIds = updated)
        }
        viewModelScope.launch {
            libraryRepository.setFavorite(trackId, MediaEntityType.TRACK, nowFav)
        }
    }

    fun toggleFavoriteAlbum(albumId: String) {
        val nowFav = albumId !in _uiState.value.favoriteAlbumIds
        _uiState.update { state ->
            val updated = if (nowFav) state.favoriteAlbumIds + albumId else state.favoriteAlbumIds - albumId
            state.copy(favoriteAlbumIds = updated)
        }
        viewModelScope.launch {
            libraryRepository.setFavorite(albumId, MediaEntityType.ALBUM, nowFav)
        }
    }

    fun toggleFavoriteEpisode(episodeId: String) {
        val nowFav = episodeId !in _uiState.value.favoriteEpisodeIds
        _uiState.update { state ->
            val updated = if (nowFav) state.favoriteEpisodeIds + episodeId else state.favoriteEpisodeIds - episodeId
            state.copy(favoriteEpisodeIds = updated)
        }
        viewModelScope.launch {
            libraryRepository.setFavorite(episodeId, MediaEntityType.EPISODE, nowFav)
        }
    }

    fun toggleFollowArtist(artistId: String) {
        _uiState.update { state ->
            val updated = if (artistId in state.followedArtistIds) {
                state.followedArtistIds - artistId
            } else {
                state.followedArtistIds + artistId
            }
            state.copy(followedArtistIds = updated)
        }
    }

    fun toggleDownloadTrack(trackId: String) {
        _uiState.update { state ->
            val removing = trackId in state.downloadedTrackIds
            val updated = if (removing) state.downloadedTrackIds - trackId else state.downloadedTrackIds + trackId
            state.copy(downloadedTrackIds = updated)
        }
        showBanner(if (_uiState.value.downloadedTrackIds.contains(trackId)) "Saved for offline listening" else "Removed from downloads")
    }

    fun toggleDownloadAlbum(albumId: String) {
        val state = _uiState.value
        val albumTracks = state.tracks.filter { it.albumId == albumId }.map { it.id }.toSet()
        val removing = albumId in state.downloadedAlbumIds
        _uiState.update { current ->
            current.copy(
                downloadedAlbumIds = if (removing) current.downloadedAlbumIds - albumId else current.downloadedAlbumIds + albumId,
                downloadedTrackIds = if (removing) current.downloadedTrackIds - albumTracks else current.downloadedTrackIds + albumTracks,
            )
        }
        showBanner(if (removing) "Album removed from downloads" else "Album downloaded in Hi-Fi")
    }

    fun toggleDownloadEpisode(episodeId: String) {
        val removing = episodeId in _uiState.value.downloadedEpisodeIds
        _uiState.update { state ->
            val updated = if (removing) state.downloadedEpisodeIds - episodeId else state.downloadedEpisodeIds + episodeId
            state.copy(downloadedEpisodeIds = updated)
        }
        showBanner(if (removing) "Episode removed from downloads" else "Episode saved for offline playback")
    }

    fun toggleLiveReminder(stationId: String) {
        val removing = stationId in _uiState.value.remindedLiveIds
        _uiState.update { state ->
            val updated = if (removing) state.remindedLiveIds - stationId else state.remindedLiveIds + stationId
            state.copy(remindedLiveIds = updated)
        }
        showBanner(if (removing) "Reminder removed" else "You'll be notified when live stream starts")
    }

    fun addTrackToQueue(track: Track) {
        _uiState.update { state ->
            val updated = if (state.queue.any { it.id == track.id }) state.queue else state.queue + track
            state.copy(queue = updated)
        }
        showBanner("Added \"${track.title}\" to Up Next")
    }

    fun removeFromQueue(trackId: String) {
        _uiState.update { state ->
            if (state.queue.size <= 1) return@update state
            state.copy(queue = state.queue.filterNot { it.id == trackId })
        }
    }

    fun createPlaylist(title: String, description: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val playlistId = "pl_user_${System.currentTimeMillis()}"
        val cleanDesc = description.trim().ifEmpty { "0 tracks • 0 min" }
        val newPlaylist = Playlist(
            id = playlistId,
            title = cleanTitle,
            description = cleanDesc,
            trackIds = emptyList(),
            totalDurationLabel = "0 tracks • 0 min",
            artwork = ArtworkRef(null, ArtworkPreset.AURORA_WAVE),
            isCurated = false,
            isUserCreated = true,
        )
        _uiState.update { state ->
            state.copy(
                playlists = listOf(newPlaylist) + state.playlists,
                showNewPlaylistDialog = false,
            )
        }
        viewModelScope.launch {
            libraryRepository.createPlaylist(
                id = playlistId,
                title = cleanTitle,
                description = cleanDesc,
                kind = PlaylistKind.MUSIC,
            )
        }
        showBanner("Created playlist \"$cleanTitle\"")
    }

    fun addTrackToPlaylist(trackId: String, playlistId: String) {
        _uiState.update { state ->
            val updatedPlaylists = state.playlists.map { playlist ->
                if (playlist.id != playlistId) playlist
                else if (trackId in playlist.trackIds) playlist
                else {
                    val newIds = playlist.trackIds + trackId
                    val totalMins = newIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                        .sumOf { it.durationSeconds } / 60
                    val label = "${newIds.size} tracks • $totalMins min"
                    playlist.copy(trackIds = newIds, description = label, totalDurationLabel = label)
                }
            }
            state.copy(playlists = updatedPlaylists, trackForAddToPlaylist = null)
        }
        viewModelScope.launch {
            libraryRepository.addMediaToPlaylist(playlistId, trackId)
        }
        showBanner("Added to playlist")
    }

    fun removeTrackFromPlaylist(trackId: String, playlistId: String) {
        _uiState.update { state ->
            val updatedPlaylists = state.playlists.map { playlist ->
                if (playlist.id != playlistId) playlist
                else {
                    val newIds = playlist.trackIds.filterNot { it == trackId }
                    val totalMins = newIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                        .sumOf { it.durationSeconds } / 60
                    val label = "${newIds.size} tracks • $totalMins min"
                    playlist.copy(trackIds = newIds, description = label, totalDurationLabel = label)
                }
            }
            state.copy(playlists = updatedPlaylists)
        }
        viewModelScope.launch {
            libraryRepository.removeMediaFromPlaylist(playlistId, trackId)
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        viewModelScope.launch {
            libraryRepository.clearHistory(MediaEntityType.TRACK)
        }
        showBanner("Listening history cleared")
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isUnread = false) })
        }
    }

    fun selectEqPreset(preset: EqPreset) {
        _uiState.update { it.copy(selectedEqPreset = preset, customEqBands = preset.bands) }
    }

    fun updateEqBand(index: Int, value: Float) {
        _uiState.update { state ->
            val updated = state.customEqBands.toMutableList()
            if (index in updated.indices) {
                updated[index] = value.coerceIn(0f, 1f)
            }
            state.copy(customEqBands = updated)
        }
    }

    fun selectOutputDevice(deviceId: String) {
        _uiState.update { it.copy(selectedOutputDeviceId = deviceId, showCastSheet = false) }
        val device = _uiState.value.outputDevices.firstOrNull { it.id == deviceId }
        if (device != null) showBanner("Audio routed to ${device.name}")
    }

    fun selectSleepTimer(option: SleepTimerOption) {
        _uiState.update {
            it.copy(
                sleepTimerOption = option,
                sleepTimerRemainingMinutes = option.minutes,
                showSleepTimerSheet = false,
            )
        }
        showBanner(
            if (option == SleepTimerOption.OFF) "Sleep timer turned off"
            else "Sleep timer set: ${option.label}"
        )
    }

    fun updateAudioQuality(quality: AudioQuality) {
        val updated = _uiState.value.settings.copy(audioQuality = quality)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            audioPrefsStore.saveUserSettings(updated)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            audioPrefsStore.saveUserSettings(updated)
        }
    }

    // Sheet/Dialog visibility controllers
    fun setNotificationsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = visible) }
    }

    fun setNewPlaylistDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showNewPlaylistDialog = visible) }
    }

    fun openTrackOptions(track: Track?) {
        _uiState.update { it.copy(trackForOptionsSheet = track) }
    }

    fun openAddToPlaylist(track: Track?) {
        _uiState.update { it.copy(trackForAddToPlaylist = track, trackForOptionsSheet = null) }
    }

    fun setQueueSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showQueueSheet = visible) }
    }

    fun setEqualizerSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showEqualizerSheet = visible) }
    }

    fun setHiFiSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHiFiSheet = visible) }
    }

    fun setCastSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showCastSheet = visible) }
    }

    fun setSleepTimerSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSleepTimerSheet = visible) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun showBanner(message: String) {
        bannerDismissJob?.cancel()
        _uiState.update { it.copy(statusBannerMessage = message) }
        bannerDismissJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(statusBannerMessage = null) }
        }
    }

    private fun startPlaybackTicker() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var tickCounter = 0
            while (true) {
                val speed = _uiState.value.audioPlaybackSpeed.coerceIn(0.5f, 2.5f)
                val stepDelay = if (_uiState.value.currentTrack.mediaUriString != null) 500L else (1000L / speed).toLong().coerceIn(350L, 1400L)
                delay(stepDelay)
                val state = _uiState.value
                if (!state.isPlaying) break

                tickCounter++
                val controller = mediaController
                if (state.currentTrack.mediaUriString != null && controller != null) {
                    val posSec = (controller.currentPosition / 1000L).toInt().coerceIn(0, state.currentTrack.durationSeconds)
                    _uiState.update { it.copy(positionSeconds = posSec) }
                    if (state.activePodcastEpisodeId != null && tickCounter % 10 == 0) {
                        saveActivePodcastPositionIfAny(explicitSeconds = posSec)
                    }
                    continue
                }

                val nextPos = state.positionSeconds + 1
                if (state.activePodcastEpisodeId != null && tickCounter % 5 == 0) {
                    saveActivePodcastPositionIfAny(explicitSeconds = nextPos)
                }
                if (nextPos >= state.currentTrack.durationSeconds) {
                    if (state.activePodcastEpisodeId != null) {
                        saveActivePodcastPositionIfAny(explicitSeconds = 0)
                    }
                    if (state.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        _uiState.update {
                            it.copy(
                                isPlaying = false,
                                positionSeconds = 0,
                                sleepTimerOption = SleepTimerOption.OFF,
                                sleepTimerRemainingMinutes = null,
                            )
                        }
                        break
                    }
                    when (state.repeatMode) {
                        RepeatMode.ONE -> _uiState.update { it.copy(positionSeconds = 0) }
                        RepeatMode.ALL -> skipNext()
                        RepeatMode.OFF -> {
                            val idx = state.queue.indexOfFirst { it.id == state.currentTrack.id }
                            if (idx in 0 until state.queue.lastIndex) {
                                skipNext()
                            } else {
                                _uiState.update { it.copy(isPlaying = false, positionSeconds = 0) }
                                break
                            }
                        }
                    }
                } else {
                    _uiState.update { it.copy(positionSeconds = nextPos) }
                }
            }
        }
    }

    override fun onCleared() {
        saveActivePodcastPositionIfAny()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}

private fun RepeatMode.toPlayerRepeatMode(): Int = when (this) {
    RepeatMode.OFF -> Player.REPEAT_MODE_OFF
    RepeatMode.ALL -> Player.REPEAT_MODE_ALL
    RepeatMode.ONE -> Player.REPEAT_MODE_ONE
}

fun formatSpeedLabel(speed: Float): String {
    return when {
        kotlin.math.abs(speed - 0.8f) < 0.05f -> "0.8x"
        kotlin.math.abs(speed - 1.25f) < 0.05f -> "1.25x"
        kotlin.math.abs(speed - 1.5f) < 0.05f -> "1.5x"
        kotlin.math.abs(speed - 2.0f) < 0.05f -> "2.0x"
        else -> "1.0x"
    }
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

private fun formatRelativePlayedTime(epochMs: Long): String {
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 2L -> "Just now"
        mins < 60L -> "$mins min ago"
        mins < 1440L -> "${mins / 60L}h ago"
        else -> "${mins / 1440L}d ago"
    }
}

private fun formatHistoryDayGroup(epochMs: Long): String {
    val diffDays = ((System.currentTimeMillis() - epochMs).coerceAtLeast(0L)) / 86_400_000L
    return when {
        diffDays == 0L -> "Today"
        diffDays == 1L -> "Yesterday"
        else -> "Earlier"
    }
}

