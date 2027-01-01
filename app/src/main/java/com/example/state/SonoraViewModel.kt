package com.example.state

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.AudioPreferencesStore
import com.example.data.LocalAudioRepository
import com.example.data.MediaTagOverride
import com.example.data.MetadataOverridesStore
import com.example.data.NetworkMediaStore
import com.example.data.PersistedAudioPrefs
import com.example.data.db.AuvoraDatabase
import com.example.data.db.AuvoraLibraryRepository
import com.example.data.db.MediaEntityType
import com.example.data.db.PlaylistKind
import com.example.media.AuvoraEqualizerManager
import com.example.media.AuvoraPlaybackService
import com.example.media.NetworkMediaHelper
import com.example.media.NetworkProtocol
import com.example.media.RecentNetworkLink
import com.example.model.AccentPalette
import com.example.model.Album
import com.example.model.AppearanceMode
import com.example.model.Artist
import com.example.model.ArtworkFallbackType
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.AudioEqualizerSettings
import com.example.model.AudioFilterOption
import com.example.model.AudioPermissionStatus
import com.example.model.AudioQuality
import com.example.model.AudioSortOption
import com.example.model.EqPreset
import com.example.model.HeroBanner
import com.example.model.HiddenArtist
import com.example.model.LibraryTab
import com.example.model.ListeningHistoryEntry
import com.example.model.LiveStation
import com.example.model.LocalVideo
import com.example.model.MediaKind
import com.example.model.MediaViewStyle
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
import com.example.util.MediaPermissions
import com.example.widget.AuvoraPlaybackWidgetProvider
import com.example.widget.AuvoraWidgetActionDispatcher
import java.util.Locale
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class TrackResumeOffer(
    val track: Track,
    val queue: List<Track>,
    val savedPositionSec: Int,
)

@Immutable
data class SonoraUiState(
    val showSplash: Boolean = true,
    val prefsLoaded: Boolean = false,
    val firstLaunchPermissionsPrompted: Boolean = false,
    val heroBanners: List<HeroBanner> = emptyList(),
    val albums: List<Album> = emptyList(),
    val tracks: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val podcastShows: List<PodcastShow> = emptyList(),
    val podcastEpisodes: List<PodcastEpisode> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val liveStations: List<LiveStation> = emptyList(),
    val categories: List<MusicCategory> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val history: List<ListeningHistoryEntry> = emptyList(),
    val outputDevices: List<OutputDevice> = listOf(
        OutputDevice("dev_phone", "This Device", "Phone Speaker / Wired Audio", true),
        OutputDevice("dev_bt", "Bluetooth Audio", "Connected headset or speaker", true),
    ),

    // Real device audio discovery via MediaStore
    val audioPermissionStatus: AudioPermissionStatus = AudioPermissionStatus.UNKNOWN,
    val isScanningLocalAudio: Boolean = false,
    val localAudioCount: Int = 0,
    val localTracks: List<Track> = emptyList(),
    val podcastPositionsSec: Map<String, Int> = emptyMap(),
    val trackPositionsSec: Map<String, Int> = emptyMap(),
    val pendingTrackResumeOffer: TrackResumeOffer? = null,
    val audioPlaybackSpeed: Float = 1.0f,

    // Playback state — starts empty until the user selects a real local track
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val isMiniPlayerHidden: Boolean = false,
    val positionSeconds: Int = 0,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val activeLiveStationId: String? = null,
    val activePodcastEpisodeId: String? = null,

    // User collections & preferences (persisted in Room / DataStore)
    val favoriteTrackIds: Set<String> = emptySet(),
    val favoriteAlbumIds: Set<String> = emptySet(),
    val favoriteEpisodeIds: Set<String> = emptySet(),
    val followedArtistIds: Set<String> = emptySet(),
    val hiddenArtistIds: Set<String> = emptySet(),
    val hiddenArtists: List<HiddenArtist> = emptyList(),
    val hiddenAudioIds: Set<String> = emptySet(),
    val hiddenTracks: List<Track> = emptyList(),
    val downloadedTrackIds: Set<String> = emptySet(),
    val downloadedAlbumIds: Set<String> = emptySet(),
    val downloadedEpisodeIds: Set<String> = emptySet(),
    val remindedLiveIds: Set<String> = emptySet(),

    // Screen-specific filter & search state
    val selectedLibraryTab: LibraryTab = LibraryTab.MUSIC,
    val audioSortOption: AudioSortOption = AudioSortOption.RECENT,
    val audioFilterOption: AudioFilterOption = AudioFilterOption.ALL,
    val isMultiSelectMode: Boolean = false,
    val selectedTrackIds: Set<String> = emptySet(),
    val selectedTrackOrder: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedSearchFilter: SearchFilter = SearchFilter.ALL,
    val recentSearches: List<String> = emptyList(),

    // Audio & Player sheets state
    val eqEnabled: Boolean = true,
    val selectedEqPreset: EqPreset = EqPreset.NORMAL,
    val customEqBands: List<Float> = EqPreset.NORMAL.bands,
    val bassBoostStrength: Float = EqPreset.NORMAL.defaultBassBoost,
    val selectedOutputDeviceId: String = "dev_phone",
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingMinutes: Int? = null,
    val sleepTimerRemainingSeconds: Int? = null,
    val abRepeatStartSec: Int? = null,
    val abRepeatEndSec: Int? = null,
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
    val playbackErrorMessage: String? = null,
    val recentNetworkLinks: List<RecentNetworkLink> = emptyList(),
    val audioPlayCounts: Map<String, Int> = emptyMap(),
) {
    val unreadNotificationCount: Int get() = notifications.count { it.isUnread }
    val selectedOutputDevice: OutputDevice
        get() = outputDevices.firstOrNull { it.id == selectedOutputDeviceId } ?: outputDevices.first()

    val filteredAndSortedTracks: List<Track>
        get() {
            val filtered = when (audioFilterOption) {
                AudioFilterOption.ALL -> tracks
                AudioFilterOption.WITH_ARTWORK -> tracks.filter {
                    it.artwork.artworkUriString != null || it.artwork.drawableRes != null
                }
                AudioFilterOption.FAVORITES -> tracks.filter { it.id in favoriteTrackIds }
                AudioFilterOption.RECENTLY_PLAYED -> {
                    val historyIds = history.map { it.trackId }
                    historyIds.mapNotNull { id -> tracks.firstOrNull { it.id == id } }
                }
            }
            return when (audioSortOption) {
                AudioSortOption.RECENT -> filtered
                AudioSortOption.TITLE_ASC -> filtered.sortedBy { it.title.lowercase() }
                AudioSortOption.ARTIST_ASC -> filtered.sortedBy { it.artistName.lowercase() }
                AudioSortOption.ALBUM_ASC -> filtered.sortedBy { it.albumTitle.lowercase() }
                AudioSortOption.DURATION_DESC -> filtered.sortedByDescending { it.durationSeconds }
            }
        }

    val smartPlaylists: List<Playlist>
        get() {
            val playedIds = history.mapTo(HashSet()) { it.trackId }
            fun buildSmart(id: String, title: String, list: List<Track>): Playlist {
                val mins = list.sumOf { it.durationSeconds } / 60
                val label = "${list.size} track${if (list.size == 1) "" else "s"} • $mins min"
                val cover = list.firstNotNullOfOrNull { tr ->
                    tr.artwork.takeIf { it.artworkUriString != null || it.drawableRes != null }
                } ?: ArtworkRef(null, ArtworkPreset.AURORA_WAVE, fallbackType = ArtworkFallbackType.ALBUM)
                return Playlist(
                    id = id,
                    title = title,
                    description = "Auto • $label",
                    trackIds = list.map { it.id },
                    totalDurationLabel = label,
                    artwork = cover,
                    isCurated = false,
                    isUserCreated = false,
                    isSmartPlaylist = true,
                )
            }
            val recentlyAddedTracks = tracks.sortedByDescending { it.dateAddedSeconds }.take(25)
            val mostPlayedTracks = tracks
                .filter { (audioPlayCounts[it.id] ?: 0) > 0 }
                .sortedByDescending { audioPlayCounts[it.id] ?: 0 }
                .take(25)
            val favoriteTracks = tracks.filter { it.id in favoriteTrackIds }
            val neverPlayedTracks = tracks.filter { (audioPlayCounts[it.id] ?: 0) == 0 && it.id !in playedIds }
            return listOf(
                buildSmart("smart_audio_recently_added", "Recently Added", recentlyAddedTracks),
                buildSmart("smart_audio_most_played", "Most Played", mostPlayedTracks),
                buildSmart("smart_audio_favorites", "Favorites", favoriteTracks),
                buildSmart("smart_audio_never_played", "Never Played", neverPlayedTracks),
            )
        }
}

class SonoraViewModel(application: Application) : AndroidViewModel(application) {

    private val audioRepository = LocalAudioRepository(application)
    private val audioPrefsStore = AudioPreferencesStore(application)
    private val metadataOverridesStore = MetadataOverridesStore(application)
    private val networkMediaStore = NetworkMediaStore(application)
    private val libraryRepository = AuvoraLibraryRepository(AuvoraDatabase.getInstance(application).auvoraDao())
    private val refreshTrigger = MutableStateFlow(0)

    private val _uiState = MutableStateFlow(SonoraUiState())
    val uiState: StateFlow<SonoraUiState> = _uiState.asStateFlow()

    private var latestPrefs = PersistedAudioPrefs()
    private var latestAudioOverrides: Map<String, MediaTagOverride> = emptyMap()
    private var allScannedTracks: List<Track> = emptyList()
    private var allScannedArtists: List<Artist> = emptyList()
    private var observerJob: Job? = null
    private var playbackJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var bannerDismissJob: Job? = null
    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var unregisterWidgetController: (() -> Unit)? = null

    private val pendingLock = Any()
    private var requestedSpeed: Float? = null
    private var requestedSettings: UserSettings? = null
    private var requestedEqSettings: AudioEqualizerSettings? = null
    private var requestedFirstLaunchPrompted: Boolean? = null
    private val pendingPodcastPositions = mutableMapOf<String, Int>()
    private val pendingTrackPositions = mutableMapOf<String, Int>()
    private val pendingAudioPlayCounts = mutableMapOf<String, Int>()
    private val pendingFavoriteTracks = mutableMapOf<String, Boolean>()
    private val pendingFavoriteAlbums = mutableMapOf<String, Boolean>()
    private val pendingFavoriteEpisodes = mutableMapOf<String, Boolean>()
    private val pendingCreatedPlaylists = mutableMapOf<String, Playlist>()
    private val pendingHiddenArtists = mutableMapOf<String, HiddenArtist?>()
    private var pendingRestoreAllHidden = false
    private val pendingHiddenAudio = mutableMapOf<String, Boolean>()
    private var pendingUnhideAllAudio = false
    private var pendingBatchAddToNewPlaylist = false

    private val supportedSpeeds = listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f)

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val current = _uiState.value.currentTrack ?: return
            if (current.mediaUriString != null) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startPlaybackTicker() else playbackJob?.cancel()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val state = _uiState.value
            val matched = state.queue.firstOrNull { it.id == id } ?: state.tracks.firstOrNull { it.id == id }
            if (matched != null && matched.id != state.currentTrack?.id) {
                val newHistoryEntry = ListeningHistoryEntry(
                    id = "hist_${System.currentTimeMillis()}",
                    trackId = matched.id,
                    playedAtLabel = "Just now",
                    groupLabel = "Today",
                )
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                    state.sleepTimerOption == SleepTimerOption.END_OF_TRACK
                ) {
                    viewModelScope.launch { triggerGentleSleepPause() }
                    return
                }
                val nextCount = (_uiState.value.audioPlayCounts[matched.id] ?: 0) + 1
                synchronized(pendingLock) {
                    val curPending = pendingAudioPlayCounts[matched.id] ?: 0
                    pendingAudioPlayCounts[matched.id] = maxOf(curPending, nextCount)
                }
                _uiState.update {
                    it.copy(
                        currentTrack = matched,
                        positionSeconds = 0,
                        abRepeatStartSec = null,
                        abRepeatEndSec = null,
                        history = (listOf(newHistoryEntry) + it.history.filterNot { h -> h.trackId == matched.id }).take(25),
                        audioPlayCounts = it.audioPlayCounts + (matched.id to nextCount),
                    )
                }
                viewModelScope.launch {
                    libraryRepository.recordHistory(matched.id, MediaEntityType.TRACK)
                    audioPrefsStore.incrementTrackPlayCount(matched.id)
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val current = _uiState.value.currentTrack ?: return
            if (current.mediaUriString != null && playbackState == Player.STATE_READY) {
                if (_uiState.value.playbackErrorMessage != null) {
                    _uiState.update { it.copy(playbackErrorMessage = null) }
                }
            } else if (current.mediaUriString != null && playbackState == Player.STATE_ENDED) {
                saveActiveTrackPositionIfAny(explicitSeconds = 0)
                if (_uiState.value.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                    viewModelScope.launch { triggerGentleSleepPause() }
                } else {
                    _uiState.update { it.copy(isPlaying = false, positionSeconds = 0) }
                    playbackJob?.cancel()
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            handleAudioPlaybackError(error)
        }
    }

    init {
        connectMediaController()
        observeRoomCollections()

        // Refresh and observe the centralized shared media permission state
        val initialStatus = MediaPermissions.refresh(application).audioStatus
        _uiState.update { it.copy(audioPermissionStatus = initialStatus) }
        if (initialStatus == AudioPermissionStatus.GRANTED) {
            startMediaObserver()
        }

        viewModelScope.launch {
            MediaPermissions.state.collect { permState ->
                applyAudioPermissionStatus(permState.audioStatus)
            }
        }

        viewModelScope.launch {
            audioPrefsStore.prefsFlow.collect { prefs ->
                latestPrefs = prefs
                val resolvedSpeed: Float
                val resolvedPositions: Map<String, Int>
                val resolvedTrackPositions: Map<String, Int>
                val resolvedSettings: UserSettings
                val resolvedPrompted: Boolean
                synchronized(pendingLock) {
                    val reqSpeed = requestedSpeed
                    resolvedSpeed = if (reqSpeed != null) {
                        if (kotlin.math.abs(prefs.playbackSpeed - reqSpeed) < 0.001f) {
                            requestedSpeed = null
                            prefs.playbackSpeed
                        } else {
                            reqSpeed
                        }
                    } else {
                        prefs.playbackSpeed
                    }

                    val mergedPositions = prefs.podcastPositionsSec.toMutableMap()
                    val resolvedEpisodes = mutableListOf<String>()
                    pendingPodcastPositions.forEach { (epId, targetSec) ->
                        val persistedSec = prefs.podcastPositionsSec[epId] ?: 0
                        val expectedPersisted = if (targetSec <= 1) 0 else targetSec
                        if (persistedSec == expectedPersisted) {
                            resolvedEpisodes.add(epId)
                        } else if (expectedPersisted == 0) {
                            mergedPositions.remove(epId)
                        } else {
                            mergedPositions[epId] = expectedPersisted
                        }
                    }
                    resolvedEpisodes.forEach { pendingPodcastPositions.remove(it) }
                    resolvedPositions = mergedPositions

                    val mergedTrackPositions = prefs.trackPositionsSec.toMutableMap()
                    val resolvedTrackIds = mutableListOf<String>()
                    pendingTrackPositions.forEach { (trId, targetSec) ->
                        val persistedSec = prefs.trackPositionsSec[trId] ?: 0
                        val expectedPersisted = if (targetSec <= 1) 0 else targetSec
                        if (persistedSec == expectedPersisted) {
                            resolvedTrackIds.add(trId)
                        } else if (expectedPersisted == 0) {
                            mergedTrackPositions.remove(trId)
                        } else {
                            mergedTrackPositions[trId] = expectedPersisted
                        }
                    }
                    resolvedTrackIds.forEach { pendingTrackPositions.remove(it) }
                    resolvedTrackPositions = mergedTrackPositions

                    val reqSettings = requestedSettings
                    resolvedSettings = if (reqSettings != null) {
                        if (prefs.userSettings == reqSettings) {
                            requestedSettings = null
                            prefs.userSettings
                        } else {
                            reqSettings
                        }
                    } else {
                        prefs.userSettings
                    }

                    val reqPrompted = requestedFirstLaunchPrompted
                    resolvedPrompted = if (reqPrompted != null) {
                        if (prefs.firstLaunchPermissionsPrompted == reqPrompted) {
                            requestedFirstLaunchPrompted = null
                            prefs.firstLaunchPermissionsPrompted
                        } else {
                            reqPrompted
                        }
                    } else {
                        prefs.firstLaunchPermissionsPrompted
                    }
                }
                val resolvedEq: AudioEqualizerSettings = synchronized(pendingLock) {
                    val reqEq = requestedEqSettings
                    if (reqEq != null) {
                        if (prefs.equalizerSettings == reqEq) {
                            requestedEqSettings = null
                            prefs.equalizerSettings
                        } else {
                            reqEq
                        }
                    } else {
                        prefs.equalizerSettings
                    }
                }
                val resolvedHiddenAudioIds = resolvePendingHiddenAudio(prefs.hiddenAudioIds)
                val resolvedAudioPlayCounts = synchronized(pendingLock) {
                    val mergedCounts = prefs.audioPlayCounts.toMutableMap()
                    val resolvedCountIds = mutableListOf<String>()
                    pendingAudioPlayCounts.forEach { (trId, targetCount) ->
                        val persistedCount = prefs.audioPlayCounts[trId] ?: 0
                        if (persistedCount >= targetCount) {
                            resolvedCountIds.add(trId)
                        } else {
                            mergedCounts[trId] = targetCount
                        }
                    }
                    resolvedCountIds.forEach { pendingAudioPlayCounts.remove(it) }
                    mergedCounts
                }
                val hiddenAudioChanged = resolvedHiddenAudioIds != _uiState.value.hiddenAudioIds
                _uiState.update {
                    it.copy(
                        prefsLoaded = true,
                        firstLaunchPermissionsPrompted = resolvedPrompted,
                        podcastPositionsSec = resolvedPositions,
                        trackPositionsSec = resolvedTrackPositions,
                        audioPlayCounts = resolvedAudioPlayCounts,
                        audioPlaybackSpeed = resolvedSpeed,
                        settings = resolvedSettings,
                        eqEnabled = resolvedEq.enabled,
                        selectedEqPreset = resolvedEq.preset,
                        customEqBands = resolvedEq.bands,
                        bassBoostStrength = resolvedEq.bassBoost,
                        hiddenAudioIds = resolvedHiddenAudioIds,
                    )
                }
                AuvoraEqualizerManager.applySettings(resolvedEq)
                if (hiddenAudioChanged) {
                    applyHiddenAudioPartition(resolvedHiddenAudioIds)
                }
                mediaController?.setPlaybackSpeed(resolvedSpeed)
            }
        }

        viewModelScope.launch {
            refreshTrigger.collect {
                performAudioScan()
            }
        }

        viewModelScope.launch {
            metadataOverridesStore.audioOverridesFlow.collect { overrides ->
                latestAudioOverrides = overrides
                if (allScannedTracks.isNotEmpty() || _uiState.value.tracks.isNotEmpty()) {
                    applyHiddenAudioPartition(_uiState.value.hiddenAudioIds)
                }
            }
        }

        viewModelScope.launch {
            networkMediaStore.recentLinksFlow.collect { links ->
                _uiState.update { it.copy(recentNetworkLinks = links) }
            }
        }

        unregisterWidgetController = AuvoraWidgetActionDispatcher.registerAudioController(
            onPlayPause = ::togglePlayPause,
            onNext = ::skipNext,
            onPrevious = ::skipPrevious,
        )

        viewModelScope.launch {
            uiState
                .map { Triple(it.currentTrack?.title, it.currentTrack?.artistName, it.isPlaying) }
                .distinctUntilChanged()
                .collect { (title, artist, playing) ->
                    if (!AuvoraWidgetActionDispatcher.isVideoControllerActive() || playing) {
                        AuvoraPlaybackWidgetProvider.updateWidgetState(
                            context = getApplication(),
                            title = title,
                            subtitle = artist,
                            isPlaying = playing,
                            isVideo = false,
                        )
                    }
                }
        }
    }

    private fun startMediaObserver() {
        observerJob?.cancel()
        observerJob = viewModelScope.launch {
            audioRepository.observeMediaStoreChanges().collect {
                refreshTrigger.value += 1
            }
        }
    }

    private fun observeRoomCollections() {
        viewModelScope.launch {
            libraryRepository.musicPlaylistsFlow.collect { rows ->
                _uiState.update { state ->
                    val mapped = rows.map { item ->
                        val ids = item.mediaIds
                        val totalMins = ids.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                            .sumOf { it.durationSeconds } / 60
                        val label = "${ids.size} track${if (ids.size == 1) "" else "s"} • $totalMins min"
                        val coverArtwork = ids.firstNotNullOfOrNull { id ->
                            state.tracks.firstOrNull { it.id == id && it.artwork.artworkUriString != null }?.artwork
                        } ?: ArtworkRef(null, ArtworkPreset.AURORA_WAVE, fallbackType = ArtworkFallbackType.ALBUM)
                        Playlist(
                            id = item.playlist.id,
                            title = item.playlist.title,
                            description = item.playlist.description.ifBlank { label },
                            trackIds = ids,
                            totalDurationLabel = label,
                            artwork = coverArtwork,
                            isCurated = false,
                            isUserCreated = true,
                        )
                    }
                    val persistedIds = mapped.map { it.id }.toSet()
                    val stillPending = synchronized(pendingLock) {
                        persistedIds.forEach { pendingCreatedPlaylists.remove(it) }
                        pendingCreatedPlaylists.values.toList()
                    }
                    state.copy(playlists = stillPending + mapped)
                }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteTrackIdsFlow.collect { favTracks ->
                val merged = mergePendingFavorites(favTracks, pendingFavoriteTracks)
                _uiState.update { it.copy(favoriteTrackIds = merged) }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteAlbumIdsFlow.collect { favAlbums ->
                val merged = mergePendingFavorites(favAlbums, pendingFavoriteAlbums)
                _uiState.update { it.copy(favoriteAlbumIds = merged) }
            }
        }

        viewModelScope.launch {
            libraryRepository.favoriteEpisodeIdsFlow.collect { favEpisodes ->
                val merged = mergePendingFavorites(favEpisodes, pendingFavoriteEpisodes)
                _uiState.update { it.copy(favoriteEpisodeIds = merged) }
            }
        }

        viewModelScope.launch {
            libraryRepository.musicHistoryFlow.collect { entries ->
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

        viewModelScope.launch {
            libraryRepository.hiddenArtistsFlow.collect { rows ->
                val resolvedHidden = synchronized(pendingLock) {
                    val base = if (pendingRestoreAllHidden) {
                        if (rows.isEmpty()) pendingRestoreAllHidden = false
                        linkedMapOf<String, HiddenArtist>()
                    } else {
                        rows.associateTo(linkedMapOf()) {
                            it.artistId to HiddenArtist(id = it.artistId, name = it.artistName, hiddenAtMs = it.hiddenAtMs)
                        }
                    }
                    val rowIds = rows.map { it.artistId }.toSet()
                    val resolvedKeys = mutableListOf<String>()
                    pendingHiddenArtists.forEach { (id, pendingEntry) ->
                        if (pendingEntry != null) {
                            if (id in rowIds) {
                                resolvedKeys.add(id)
                            } else {
                                base[id] = pendingEntry
                            }
                        } else {
                            if (id !in rowIds) {
                                resolvedKeys.add(id)
                            } else {
                                base.remove(id)
                            }
                        }
                    }
                    resolvedKeys.forEach { pendingHiddenArtists.remove(it) }
                    base.values.toList()
                }
                val hiddenIds = resolvedHidden.map { it.id }.toSet()
                _uiState.update { state ->
                    state.copy(
                        hiddenArtistIds = hiddenIds,
                        hiddenArtists = resolvedHidden,
                        artists = allScannedArtists.filterNot { it.id in hiddenIds },
                    )
                }
            }
        }
    }

    private fun mergePendingFavorites(
        persisted: Set<String>,
        pendingMap: MutableMap<String, Boolean>,
    ): Set<String> = synchronized(pendingLock) {
        if (pendingMap.isEmpty()) return persisted
        val merged = persisted.toMutableSet()
        val resolved = mutableListOf<String>()
        pendingMap.forEach { (id, shouldBeFavorite) ->
            if ((id in persisted) == shouldBeFavorite) {
                resolved.add(id)
            } else if (shouldBeFavorite) {
                merged.add(id)
            } else {
                merged.remove(id)
            }
        }
        resolved.forEach { pendingMap.remove(it) }
        merged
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

    private fun resolvePendingHiddenAudio(persisted: Set<String>): Set<String> = synchronized(pendingLock) {
        val merged = if (pendingUnhideAllAudio) {
            if (persisted.isEmpty()) pendingUnhideAllAudio = false
            mutableSetOf()
        } else {
            persisted.toMutableSet()
        }
        val resolved = mutableListOf<String>()
        pendingHiddenAudio.forEach { (id, shouldHide) ->
            if ((id in persisted) == shouldHide) {
                resolved.add(id)
            } else if (shouldHide) {
                merged.add(id)
            } else {
                merged.remove(id)
            }
        }
        resolved.forEach { pendingHiddenAudio.remove(it) }
        merged
    }

    private fun applyOverrideToTrack(track: Track): Track {
        val ov = latestAudioOverrides[track.id] ?: return track
        val updatedArt = if (!ov.coverUriString.isNullOrBlank()) {
            track.artwork.copy(artworkUriString = ov.coverUriString)
        } else {
            val baseUri = track.artwork.artworkUriString?.takeUnless { it.contains("/custom_covers/") }
            track.artwork.copy(artworkUriString = baseUri)
        }
        val updatedArtist = ov.artist?.takeIf { it.isNotBlank() } ?: track.artistName
        val updatedAlbum = ov.album?.takeIf { it.isNotBlank() } ?: track.albumTitle
        return track.copy(
            title = ov.title?.takeIf { it.isNotBlank() } ?: track.title,
            artistName = updatedArtist,
            albumTitle = updatedAlbum,
            artwork = updatedArt,
        )
    }

    private fun applyHiddenAudioPartition(hiddenIds: Set<String>) {
        if (allScannedTracks.isEmpty()) {
            _uiState.update { state ->
                val combined = (state.tracks + state.hiddenTracks).distinctBy { it.id }.map(::applyOverrideToTrack)
                if (combined.isEmpty()) {
                    state.copy(hiddenAudioIds = hiddenIds)
                } else {
                    val (hiddenList, visibleList) = combined.partition { tr ->
                        tr.id in hiddenIds || (tr.mediaUriString != null && tr.mediaUriString in hiddenIds)
                    }
                    state.copy(
                        hiddenAudioIds = hiddenIds,
                        tracks = visibleList,
                        localTracks = visibleList,
                        localAudioCount = visibleList.size,
                        hiddenTracks = hiddenList,
                        currentTrack = state.currentTrack?.let(::applyOverrideToTrack),
                        queue = state.queue.map(::applyOverrideToTrack),
                    )
                }
            }
            return
        }
        val mappedAll = allScannedTracks.map(::applyOverrideToTrack)
        val (hiddenList, visibleList) = mappedAll.partition { tr ->
            tr.id in hiddenIds || (tr.mediaUriString != null && tr.mediaUriString in hiddenIds)
        }
        val albums = buildAlbumsFromTracks(visibleList)
        val artists = buildArtistsFromTracks(visibleList)
        allScannedArtists = artists
        val categories = buildCategoriesFromTracks(visibleList)
        _uiState.update { state ->
            state.copy(
                hiddenAudioIds = hiddenIds,
                tracks = visibleList,
                localTracks = visibleList,
                localAudioCount = visibleList.size,
                hiddenTracks = hiddenList,
                albums = albums,
                artists = artists.filterNot { it.id in state.hiddenArtistIds },
                categories = categories,
                currentTrack = state.currentTrack?.let(::applyOverrideToTrack),
                queue = state.queue.map(::applyOverrideToTrack),
            )
        }
    }

    private fun buildAlbumsFromTracks(tracks: List<Track>): List<Album> =
        tracks.groupBy { it.albumId }.map { (albId, trs) ->
            val first = trs.first()
            val realAlbumArtUri = trs.firstNotNullOfOrNull { it.artwork.artworkUriString }
            Album(
                id = albId,
                title = first.albumTitle,
                artistId = first.artistId,
                artistName = first.artistName,
                year = 0,
                genre = first.genre,
                trackCount = trs.size,
                totalMinutes = (trs.sumOf { it.durationSeconds } / 60).coerceAtLeast(1),
                artwork = ArtworkRef(null, ArtworkPreset.VELVET_PETALS, 0xFF8B35FF, realAlbumArtUri, ArtworkFallbackType.ALBUM),
                description = "${trs.size} track${if (trs.size == 1) "" else "s"} stored on your phone.",
                isHiRes = false,
            )
        }.sortedBy { it.title.lowercase(Locale.US) }

    private fun buildArtistsFromTracks(tracks: List<Track>): List<Artist> =
        tracks.groupBy { it.artistId }.map { (artId, trs) ->
            val first = trs.first()
            val realArtistArtUri = trs.firstNotNullOfOrNull { it.artwork.artworkUriString }
            Artist(
                id = artId,
                name = first.artistName,
                genre = first.genre,
                monthlyListeners = "${trs.size} track${if (trs.size == 1) "" else "s"}",
                bio = "Discovered on this device.",
                artwork = ArtworkRef(null, ArtworkPreset.GLASS_ORB, 0xFF8B35FF, realArtistArtUri, ArtworkFallbackType.ARTIST),
                isVerified = false,
            )
        }.sortedBy { it.name.lowercase(Locale.US) }

    private fun buildCategoriesFromTracks(tracks: List<Track>): List<MusicCategory> =
        tracks.groupBy { it.genre }.entries.mapIndexed { idx, (format, trs) ->
            MusicCategory(
                id = "cat_${format.lowercase(Locale.US)}",
                title = format,
                subtitle = "Local $format audio files",
                trackCountLabel = "${trs.size} track${if (trs.size == 1) "" else "s"}",
                artwork = trs.first().artwork,
                primaryHex = if (idx % 2 == 0) 0xFF8B35FF else 0xFF6024B8,
                secondaryHex = 0xFF15101F,
            )
        }

    private suspend fun performAudioScan() {
        val permStatus = MediaPermissions.evaluateAudioStatus(getApplication())
        if (permStatus != AudioPermissionStatus.GRANTED) {
            allScannedTracks = emptyList()
            allScannedArtists = emptyList()
            _uiState.update { state ->
                val shouldClearCurrent = state.currentTrack?.mediaUriString != null
                state.copy(
                    audioPermissionStatus = permStatus,
                    isScanningLocalAudio = false,
                    localAudioCount = 0,
                    localTracks = emptyList(),
                    tracks = emptyList(),
                    hiddenTracks = emptyList(),
                    albums = emptyList(),
                    artists = emptyList(),
                    podcastEpisodes = emptyList(),
                    podcastShows = emptyList(),
                    categories = emptyList(),
                    currentTrack = if (shouldClearCurrent) null else state.currentTrack,
                    queue = if (shouldClearCurrent) emptyList() else state.queue,
                    isPlaying = if (shouldClearCurrent) false else state.isPlaying,
                )
            }
            return
        }

        _uiState.update { it.copy(audioPermissionStatus = permStatus, isScanningLocalAudio = true) }
        val currentHidden = _uiState.value.hiddenAudioIds
        val scan = audioRepository.scanLocalAudio(hiddenAudioIds = currentHidden)
        allScannedTracks = scan.tracks + scan.hiddenTracks
        if (currentHidden.isNotEmpty() && allScannedTracks.isNotEmpty()) {
            val presentKeys = buildSet {
                allScannedTracks.forEach { tr ->
                    add(tr.id)
                    tr.mediaUriString?.let { add(it) }
                }
            }
            val staleIds = currentHidden.filter { id ->
                id !in presentKeys && (id.startsWith("local_tr_") || id.startsWith("content://"))
            }
            if (staleIds.isNotEmpty()) {
                audioPrefsStore.unhideAudioIds(staleIds)
            }
        }
        val mappedVisible = scan.tracks.map(::applyOverrideToTrack)
        val mappedHidden = scan.hiddenTracks.map(::applyOverrideToTrack)
        val mappedAlbums = buildAlbumsFromTracks(mappedVisible)
        val mappedArtists = buildArtistsFromTracks(mappedVisible)
        val mappedCategories = buildCategoriesFromTracks(mappedVisible)
        allScannedArtists = mappedArtists
        val realShows = if (scan.podcastEpisodes.isNotEmpty()) {
            listOf(
                PodcastShow(
                    id = "show_local_podcasts",
                    title = "Device Podcasts",
                    subtitle = "Local Offline Episodes",
                    host = "Stored on Device",
                    category = "Offline",
                    episodeCount = scan.podcastEpisodes.size,
                    artwork = scan.podcastEpisodes.first().artwork,
                    description = "Podcast and spoken-word audio files stored locally on your device.",
                )
            )
        } else {
            emptyList()
        }

        _uiState.update { state ->
            val validCurrent = state.currentTrack?.takeIf { cur ->
                cur.mediaUriString == null ||
                    mappedVisible.any { it.id == cur.id } ||
                    mappedHidden.any { it.id == cur.id } ||
                    scan.podcastEpisodes.any { it.id == cur.id }
            }?.let(::applyOverrideToTrack)
            state.copy(
                isScanningLocalAudio = false,
                localAudioCount = mappedVisible.size,
                localTracks = mappedVisible,
                tracks = mappedVisible,
                hiddenTracks = mappedHidden,
                albums = mappedAlbums,
                artists = mappedArtists.filterNot { it.id in state.hiddenArtistIds },
                podcastEpisodes = scan.podcastEpisodes,
                podcastShows = realShows,
                categories = mappedCategories,
                currentTrack = validCurrent,
                queue = state.queue.map(::applyOverrideToTrack),
                isPlaying = if (validCurrent == null) false else state.isPlaying,
            )
        }
    }

    private fun applyAudioPermissionStatus(status: AudioPermissionStatus) {
        val changed = _uiState.value.audioPermissionStatus != status
        _uiState.update { it.copy(audioPermissionStatus = status) }
        if (status == AudioPermissionStatus.GRANTED && (changed || observerJob == null)) {
            startMediaObserver()
            refreshAudioLibrary()
        } else if (changed && status != AudioPermissionStatus.GRANTED) {
            observerJob?.cancel()
            observerJob = null
            refreshAudioLibrary()
        }
    }

    fun updateAudioPermissionStatus(status: AudioPermissionStatus) {
        MediaPermissions.refresh(getApplication())
        applyAudioPermissionStatus(status)
    }

    fun markFirstLaunchPermissionsPrompted() {
        synchronized(pendingLock) { requestedFirstLaunchPrompted = true }
        _uiState.update { it.copy(firstLaunchPermissionsPrompted = true) }
        viewModelScope.launch {
            audioPrefsStore.markFirstLaunchPermissionsPrompted()
        }
    }

    fun refreshAudioLibrary() {
        refreshTrigger.value += 1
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

    fun playTrack(
        track: Track,
        newQueue: List<Track>? = null,
        startSeconds: Int? = null,
        offerResume: Boolean = true,
    ) {
        val updatedQueue = newQueue ?: if (_uiState.value.queue.any { it.id == track.id }) {
            _uiState.value.queue
        } else {
            listOf(track) + _uiState.value.queue
        }
        val savedPos = _uiState.value.trackPositionsSec[track.id] ?: 0
        val shouldOfferResume = offerResume &&
            startSeconds == null &&
            track.kind == MediaKind.TRACK &&
            _uiState.value.currentTrack?.id != track.id &&
            savedPos > 2 &&
            (track.durationSeconds <= 3 || savedPos < track.durationSeconds - 3)
        if (shouldOfferResume) {
            _uiState.update {
                it.copy(pendingTrackResumeOffer = TrackResumeOffer(track, updatedQueue, savedPos))
            }
            return
        }

        com.example.media.DualPlaybackCoordinator.getInstance(getApplication()).pauseBothIfPlaying()
        saveActivePodcastPositionIfAny()
        saveActiveTrackPositionIfAny()
        val initialPos = (startSeconds ?: 0).coerceIn(0, track.durationSeconds.coerceAtLeast(1))
        val nextPlayCount = (_uiState.value.audioPlayCounts[track.id] ?: 0) + 1
        synchronized(pendingLock) {
            val curPending = pendingAudioPlayCounts[track.id] ?: 0
            pendingAudioPlayCounts[track.id] = maxOf(curPending, nextPlayCount)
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
                isMiniPlayerHidden = false,
                positionSeconds = initialPos,
                abRepeatStartSec = null,
                abRepeatEndSec = null,
                activeLiveStationId = null,
                activePodcastEpisodeId = null,
                playbackErrorMessage = null,
                pendingTrackResumeOffer = null,
                history = (listOf(newHistoryEntry) + state.history.filterNot { it.trackId == track.id }).take(25),
                audioPlayCounts = state.audioPlayCounts + (track.id to nextPlayCount),
            )
        }
        viewModelScope.launch {
            libraryRepository.recordHistory(track.id, MediaEntityType.TRACK)
            audioPrefsStore.incrementTrackPlayCount(track.id)
        }
        playViaMediaControllerOrTicker(track = track, queue = updatedQueue, startPositionSec = initialPos)
    }

    fun confirmTrackResume(resumeFromSaved: Boolean) {
        val offer = _uiState.value.pendingTrackResumeOffer ?: return
        _uiState.update { it.copy(pendingTrackResumeOffer = null) }
        val startAt = if (resumeFromSaved) offer.savedPositionSec else 0
        if (!resumeFromSaved) {
            synchronized(pendingLock) { pendingTrackPositions[offer.track.id] = 0 }
            _uiState.update { cur ->
                val mutable = cur.trackPositionsSec.toMutableMap()
                mutable.remove(offer.track.id)
                cur.copy(trackPositionsSec = mutable)
            }
            viewModelScope.launch {
                audioPrefsStore.saveTrackPosition(offer.track.id, 0)
            }
        }
        playTrack(
            track = offer.track,
            newQueue = offer.queue,
            startSeconds = startAt,
            offerResume = false,
        )
    }

    fun dismissTrackResumeOffer() {
        _uiState.update { it.copy(pendingTrackResumeOffer = null) }
    }

    /**
     * Plays a local video's audio stream through the existing AuvoraPlaybackService / MediaController.
     * Supports background playback, lock-screen controls, and notification controls without duplicating services.
     */
    fun playVideoAsAudio(video: LocalVideo) {
        val durationSec = (video.durationMs / 1000L).toInt().coerceAtLeast(1)
        val audioTrack = Track(
            id = "video_audio_${video.uriString.hashCode()}",
            title = video.title,
            artistId = "video_folder_${video.folderName.hashCode()}",
            artistName = video.folderName.ifBlank { "Local Video" },
            albumId = "video_audio_album",
            albumTitle = "Video Audio",
            trackNumber = 1,
            durationSeconds = durationSec,
            artwork = ArtworkRef(
                drawableRes = null,
                preset = ArtworkPreset.AURORA_WAVE,
                accentHex = 0xFF8B35FF,
                artworkUriString = video.customThumbnailUriString,
                fallbackType = ArtworkFallbackType.VIDEO,
            ),
            genre = "Video Audio",
            bitrateLabel = video.formatBadge,
            kind = MediaKind.TRACK,
            mediaUriString = video.uriString,
            isLocalFile = true,
            displayName = video.displayName,
            relativePath = video.relativePath,
            sizeBytes = video.sizeBytes,
            dateAddedSeconds = video.dateAddedSeconds,
        )
        playTrack(audioTrack, listOf(audioTrack))
        showBanner("Playing audio: ${video.title}")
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
        val playlist = (state.playlists + state.smartPlaylists).firstOrNull { it.id == playlistId } ?: return
        val playlistTracks = playlist.trackIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
        if (playlistTracks.isEmpty()) return
        val ordered = if (shuffled) playlistTracks.shuffled() else playlistTracks
        _uiState.update { it.copy(isShuffleEnabled = shuffled) }
        playTrack(ordered.first(), ordered)
    }

    fun playPodcastEpisode(episode: PodcastEpisode, startSeconds: Int? = null) {
        saveActivePodcastPositionIfAny()
        val resumeSec = (startSeconds ?: _uiState.value.podcastPositionsSec[episode.id] ?: 0)
            .coerceIn(0, episode.durationSeconds.coerceAtLeast(1))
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
            bitrateLabel = "Local Audio • On Device",
            kind = MediaKind.PODCAST_EPISODE,
            mediaUriString = episode.mediaUriString,
            isLocalFile = episode.isLocalFile,
        )
        _uiState.update {
            it.copy(
                currentTrack = asTrack,
                queue = listOf(asTrack),
                isPlaying = true,
                isMiniPlayerHidden = false,
                positionSeconds = resumeSec,
                abRepeatStartSec = null,
                abRepeatEndSec = null,
                activeLiveStationId = null,
                activePodcastEpisodeId = episode.id,
            )
        }
        playViaMediaControllerOrTicker(track = asTrack, queue = listOf(asTrack), startPositionSec = resumeSec)
    }

    fun playLiveStation(station: LiveStation) {
        // Offline-only local media player: no online radio streaming.
    }

    private fun playViaMediaControllerOrTicker(track: Track, queue: List<Track>, startPositionSec: Int) {
        val controller = mediaController
        if (track.mediaUriString != null && controller != null) {
            val playResult = runCatching {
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
            playResult.onFailure {
                val friendly = "Unable to play \"${track.title.ifBlank { track.displayName }}\". This audio format isn't supported or the file is unavailable."
                _uiState.update { it.copy(isPlaying = false, playbackErrorMessage = friendly) }
                showBanner(friendly)
                playbackJob?.cancel()
                return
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
        val current = _uiState.value.currentTrack ?: return
        val willPlay = !_uiState.value.isPlaying
        _uiState.update { it.copy(isPlaying = willPlay) }
        val controller = mediaController
        if (current.mediaUriString != null && controller != null) {
            runCatching {
                if (willPlay) controller.play() else controller.pause()
            }
        }
        if (willPlay) {
            startPlaybackTicker()
        } else {
            playbackJob?.cancel()
            saveActivePodcastPositionIfAny()
            saveActiveTrackPositionIfAny()
        }
    }

    fun pauseIfPlaying() {
        if (_uiState.value.isPlaying) {
            _uiState.update { it.copy(isPlaying = false) }
            runCatching { mediaController?.pause() }
            playbackJob?.cancel()
            saveActivePodcastPositionIfAny()
            saveActiveTrackPositionIfAny()
        }
    }

    /**
     * Hides ONLY the in-app Mini Player Bar.
     * Does NOT pause/stop playback, clear the active track, modify collections,
     * close the app, or remove the Android media notification.
     */
    fun dismissMiniPlayer() {
        _uiState.update { it.copy(isMiniPlayerHidden = true) }
    }

    fun restoreMiniPlayer() {
        _uiState.update { it.copy(isMiniPlayerHidden = false) }
    }

    fun setAudioSortOption(option: AudioSortOption) {
        _uiState.update { it.copy(audioSortOption = option) }
        showBanner("Sorted by ${option.label}")
    }

    fun setAudioFilterOption(option: AudioFilterOption) {
        _uiState.update { it.copy(audioFilterOption = option) }
        showBanner("Showing ${option.label}")
    }

    fun setMultiSelectMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isMultiSelectMode = enabled,
                selectedTrackIds = if (enabled) it.selectedTrackIds else emptySet(),
                selectedTrackOrder = if (enabled) it.selectedTrackOrder else emptyList(),
            )
        }
    }

    fun toggleTrackSelection(trackId: String) {
        _uiState.update { state ->
            val removing = trackId in state.selectedTrackIds
            val updatedIds = if (removing) state.selectedTrackIds - trackId else state.selectedTrackIds + trackId
            val updatedOrder = if (removing) {
                state.selectedTrackOrder.filterNot { it == trackId }
            } else {
                state.selectedTrackOrder.filterNot { it == trackId } + trackId
            }
            state.copy(
                selectedTrackIds = updatedIds,
                selectedTrackOrder = updatedOrder,
                isMultiSelectMode = true,
            )
        }
    }

    fun selectAllFilteredTracks() {
        _uiState.update { state ->
            val allOrdered = state.filteredAndSortedTracks.map { it.id }
            state.copy(
                selectedTrackIds = allOrdered.toSet(),
                selectedTrackOrder = allOrdered,
                isMultiSelectMode = true,
            )
        }
    }

    fun deselectAllTracks() {
        _uiState.update { it.copy(selectedTrackIds = emptySet(), selectedTrackOrder = emptyList()) }
    }

    fun clearTrackSelection() {
        _uiState.update {
            it.copy(
                selectedTrackIds = emptySet(),
                selectedTrackOrder = emptyList(),
                isMultiSelectMode = false,
            )
        }
    }

    fun favoriteSelectedTracks() {
        val selected = _uiState.value.selectedTrackIds.toList()
        if (selected.isEmpty()) return
        val currentlyAllFav = selected.all { it in _uiState.value.favoriteTrackIds }
        val targetFav = !currentlyAllFav
        synchronized(pendingLock) {
            selected.forEach { pendingFavoriteTracks[it] = targetFav }
        }
        _uiState.update { state ->
            val updatedFavs = if (targetFav) {
                state.favoriteTrackIds + selected
            } else {
                state.favoriteTrackIds - selected.toSet()
            }
            state.copy(
                favoriteTrackIds = updatedFavs,
                isMultiSelectMode = false,
                selectedTrackIds = emptySet(),
                selectedTrackOrder = emptyList(),
            )
        }
        viewModelScope.launch {
            selected.forEach { id ->
                libraryRepository.setFavorite(id, MediaEntityType.TRACK, targetFav)
            }
        }
        showBanner(
            if (targetFav) "Added ${selected.size} track${if (selected.size == 1) "" else "s"} to Favorites"
            else "Removed ${selected.size} track${if (selected.size == 1) "" else "s"} from Favorites"
        )
    }

    fun addSelectedTracksToPlaylist(playlistId: String) {
        val state = _uiState.value
        val orderedIds = state.selectedTrackOrder.filter { it in state.selectedTrackIds }
            .ifEmpty { state.selectedTrackIds.toList() }
        if (orderedIds.isEmpty()) return
        val existingIds = state.playlists.firstOrNull { it.id == playlistId }?.trackIds?.toSet().orEmpty()
        val toAdd = orderedIds.filterNot { it in existingIds }
        val skipped = orderedIds.size - toAdd.size

        if (toAdd.isNotEmpty()) {
            _uiState.update { cur ->
                val updatedPlaylists = cur.playlists.map { playlist ->
                    if (playlist.id != playlistId) playlist
                    else {
                        val newIds = playlist.trackIds + toAdd
                        val totalMins = newIds.mapNotNull { id -> cur.tracks.firstOrNull { it.id == id } }
                            .sumOf { it.durationSeconds } / 60
                        val label = "${newIds.size} track${if (newIds.size == 1) "" else "s"} • $totalMins min"
                        val updated = playlist.copy(trackIds = newIds, description = label, totalDurationLabel = label)
                        synchronized(pendingLock) {
                            if (playlistId in pendingCreatedPlaylists) pendingCreatedPlaylists[playlistId] = updated
                        }
                        updated
                    }
                }
                cur.copy(
                    playlists = updatedPlaylists,
                    isMultiSelectMode = false,
                    selectedTrackIds = emptySet(),
                    selectedTrackOrder = emptyList(),
                )
            }
            viewModelScope.launch {
                toAdd.forEach { trackId ->
                    libraryRepository.addMediaToPlaylist(playlistId, trackId)
                }
            }
        } else {
            _uiState.update {
                it.copy(isMultiSelectMode = false, selectedTrackIds = emptySet(), selectedTrackOrder = emptyList())
            }
        }

        val banner = when {
            toAdd.isEmpty() -> "All ${orderedIds.size} selected track${if (orderedIds.size == 1) "" else "s"} already in playlist"
            skipped > 0 -> "Added ${toAdd.size} track${if (toAdd.size == 1) "" else "s"} ($skipped already in playlist)"
            else -> "Added ${toAdd.size} track${if (toAdd.size == 1) "" else "s"} to playlist"
        }
        showBanner(banner)
    }

    /**
     * Inserts selected tracks directly after the currently playing track preserving selection order
     * without interrupting active playback.
     */
    fun playSelectedTracksNext() {
        val state = _uiState.value
        val orderedIds = state.selectedTrackOrder.filter { it in state.selectedTrackIds }
            .ifEmpty { state.selectedTrackIds.toList() }
        val toInsert = orderedIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
        if (toInsert.isEmpty()) return

        val insertIds = toInsert.map { it.id }.toSet()
        val current = state.currentTrack
        val updatedQueue = if (current == null || state.queue.isEmpty()) {
            toInsert
        } else {
            val baseWithoutDuplicates = state.queue.filterNot { it.id in insertIds && it.id != current.id }
            val currentIdx = baseWithoutDuplicates.indexOfFirst { it.id == current.id }
            if (currentIdx >= 0) {
                val filteredInsert = toInsert.filterNot { it.id == current.id }
                buildList {
                    addAll(baseWithoutDuplicates.subList(0, currentIdx + 1))
                    addAll(filteredInsert)
                    addAll(baseWithoutDuplicates.subList(currentIdx + 1, baseWithoutDuplicates.size))
                }
            } else {
                listOf(current) + toInsert.filterNot { it.id == current.id } + baseWithoutDuplicates.filterNot { it.id == current.id }
            }
        }

        _uiState.update {
            it.copy(
                queue = updatedQueue,
                isMultiSelectMode = false,
                selectedTrackIds = emptySet(),
                selectedTrackOrder = emptyList(),
            )
        }
        // Sync Media3 queue without interrupting current playback when active
        val controller = mediaController
        if (current != null && controller != null) {
            runCatching {
                val playable = updatedQueue.filter { it.mediaUriString != null }
                val curIdx = playable.indexOfFirst { it.id == current.id }
                if (curIdx >= 0) {
                    val before = playable.subList(0, curIdx)
                    val after = playable.subList(curIdx + 1, playable.size)
                    val ctrlIdx = controller.currentMediaItemIndex
                    if (ctrlIdx >= 0) {
                        if (ctrlIdx + 1 < controller.mediaItemCount) {
                            controller.removeMediaItems(ctrlIdx + 1, controller.mediaItemCount)
                        }
                        if (after.isNotEmpty()) {
                            controller.addMediaItems(ctrlIdx + 1, after.map { it.toMediaItem() })
                        }
                        if (before.isNotEmpty() && ctrlIdx == 0) {
                            controller.addMediaItems(0, before.map { it.toMediaItem() })
                        }
                    }
                }
            }
        }
        showBanner("Queued ${toInsert.size} track${if (toInsert.size == 1) "" else "s"} to play next")
    }

    fun hideSelectedTracks() {
        val ids = _uiState.value.selectedTrackIds.toList()
        if (ids.isEmpty()) return
        hideTracks(ids)
    }

    fun removeDeletedTrackIds(deletedUris: Set<String>) {
        if (deletedUris.isEmpty()) return
        val deletedTrackIds = allScannedTracks.filter { tr ->
            tr.id in deletedUris || (tr.mediaUriString != null && tr.mediaUriString in deletedUris)
        }.map { it.id }.toSet()
        val removeKeys = deletedUris + deletedTrackIds
        allScannedTracks = allScannedTracks.filterNot { tr ->
            tr.id in removeKeys || (tr.mediaUriString != null && tr.mediaUriString in removeKeys)
        }
        _uiState.update { state ->
            val keep: (Track) -> Boolean = { tr ->
                tr.id !in removeKeys && (tr.mediaUriString == null || tr.mediaUriString !in removeKeys)
            }
            val visible = state.tracks.filter(keep)
            val cur = state.currentTrack?.takeIf(keep)
            state.copy(
                tracks = visible,
                localTracks = visible,
                localAudioCount = visible.size,
                hiddenTracks = state.hiddenTracks.filter(keep),
                hiddenAudioIds = state.hiddenAudioIds - removeKeys,
                queue = state.queue.filter(keep),
                currentTrack = cur,
                isPlaying = if (cur == null) false else state.isPlaying,
                selectedTrackIds = emptySet(),
                selectedTrackOrder = emptyList(),
                isMultiSelectMode = false,
            )
        }
        viewModelScope.launch {
            audioPrefsStore.unhideAudioIds(removeKeys)
        }
    }

    suspend fun copyCustomCover(trackId: String, sourceUri: Uri): String? =
        metadataOverridesStore.copyCoverToInternalStorage(trackId, sourceUri)

    fun applyAudioTagOverride(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        coverUriString: String?,
        statusNote: String,
    ) {
        val ov = MediaTagOverride(
            title = title.trim(),
            artist = artist.trim(),
            album = album.trim(),
            coverUriString = coverUriString,
        )
        latestAudioOverrides = latestAudioOverrides + (trackId to ov)
        applyHiddenAudioPartition(_uiState.value.hiddenAudioIds)
        viewModelScope.launch {
            metadataOverridesStore.saveAudioOverride(trackId, ov)
        }
        showBanner(statusNote)
    }

    fun seekTo(seconds: Int) {
        val current = _uiState.value.currentTrack ?: return
        val clamped = seconds.coerceIn(0, current.durationSeconds.coerceAtLeast(1))
        _uiState.update { it.copy(positionSeconds = clamped) }
        if (current.mediaUriString != null) {
            runCatching { mediaController?.seekTo(clamped * 1000L) }
        }
        saveActivePodcastPositionIfAny(explicitSeconds = clamped)
        saveActiveTrackPositionIfAny(explicitSeconds = clamped)
    }

    fun setAudioPlaybackSpeed(speed: Float) {
        val normalized = supportedSpeeds.minByOrNull { kotlin.math.abs(it - speed) } ?: 1.0f
        synchronized(pendingLock) { requestedSpeed = normalized }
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
        val current = state.currentTrack ?: return
        val epId = state.activePodcastEpisodeId ?: return
        val pos = (explicitSeconds ?: state.positionSeconds).coerceAtLeast(0)
        val duration = current.durationSeconds.coerceAtLeast(1)
        val persisted = if (pos >= duration - 5) 0 else pos
        synchronized(pendingLock) { pendingPodcastPositions[epId] = persisted }
        _uiState.update {
            val mutable = it.podcastPositionsSec.toMutableMap()
            if (persisted <= 1) mutable.remove(epId) else mutable[epId] = persisted
            it.copy(podcastPositionsSec = mutable)
        }
        viewModelScope.launch {
            audioPrefsStore.savePodcastPosition(epId, persisted)
        }
    }

    private fun saveActiveTrackPositionIfAny(explicitSeconds: Int? = null) {
        val state = _uiState.value
        val current = state.currentTrack ?: return
        if (state.activePodcastEpisodeId != null || current.kind != MediaKind.TRACK) return
        val pos = (explicitSeconds ?: state.positionSeconds).coerceAtLeast(0)
        val duration = current.durationSeconds.coerceAtLeast(1)
        val persisted = if (duration > 5 && pos >= duration - 3) 0 else pos
        synchronized(pendingLock) { pendingTrackPositions[current.id] = persisted }
        _uiState.update {
            val mutable = it.trackPositionsSec.toMutableMap()
            if (persisted <= 1) mutable.remove(current.id) else mutable[current.id] = persisted
            it.copy(trackPositionsSec = mutable)
        }
        viewModelScope.launch {
            audioPrefsStore.saveTrackPosition(current.id, persisted)
        }
    }

    fun skipNext() {
        val state = _uiState.value
        val current = state.currentTrack ?: return
        if (state.queue.isEmpty()) return
        val controller = mediaController
        if (current.mediaUriString != null && controller != null && controller.hasNextMediaItem()) {
            runCatching { controller.seekToNextMediaItem() }
            return
        }
        val currentIdx = state.queue.indexOfFirst { it.id == current.id }
        val nextTrack = if (state.isShuffleEnabled && state.queue.size > 1) {
            state.queue.filter { it.id != current.id }.random()
        } else if (currentIdx in 0 until state.queue.lastIndex) {
            state.queue[currentIdx + 1]
        } else {
            state.queue.first()
        }
        playTrack(nextTrack, state.queue, startSeconds = 0, offerResume = false)
    }

    fun skipPrevious() {
        val state = _uiState.value
        val current = state.currentTrack ?: return
        if (state.positionSeconds > 4) {
            seekTo(0)
            return
        }
        if (state.queue.isEmpty()) return
        val controller = mediaController
        if (current.mediaUriString != null && controller != null && controller.hasPreviousMediaItem()) {
            runCatching { controller.seekToPreviousMediaItem() }
            return
        }
        val currentIdx = state.queue.indexOfFirst { it.id == current.id }
        val prevTrack = if (currentIdx > 0) state.queue[currentIdx - 1] else state.queue.last()
        playTrack(prevTrack, state.queue, startSeconds = 0, offerResume = false)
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
        synchronized(pendingLock) { pendingFavoriteTracks[trackId] = nowFav }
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
        synchronized(pendingLock) { pendingFavoriteAlbums[albumId] = nowFav }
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
        synchronized(pendingLock) { pendingFavoriteEpisodes[episodeId] = nowFav }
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

    fun hideArtist(artist: Artist) {
        val nowHiddenIds = _uiState.value.hiddenArtistIds + artist.id
        val newEntry = HiddenArtist(id = artist.id, name = artist.name, hiddenAtMs = System.currentTimeMillis())
        synchronized(pendingLock) { pendingHiddenArtists[artist.id] = newEntry }
        _uiState.update { state ->
            state.copy(
                hiddenArtistIds = nowHiddenIds,
                hiddenArtists = (listOf(newEntry) + state.hiddenArtists.filterNot { it.id == artist.id }),
                artists = state.artists.filterNot { it.id == artist.id },
            )
        }
        viewModelScope.launch {
            libraryRepository.hideArtist(artist.id, artist.name)
        }
        showBanner("Removed \"${artist.name}\" from library (files kept)")
    }

    fun restoreArtist(artistId: String) {
        val restoredName = _uiState.value.hiddenArtists.firstOrNull { it.id == artistId }?.name
        synchronized(pendingLock) { pendingHiddenArtists[artistId] = null }
        _uiState.update { state ->
            val updatedIds = state.hiddenArtistIds - artistId
            state.copy(
                hiddenArtistIds = updatedIds,
                hiddenArtists = state.hiddenArtists.filterNot { it.id == artistId },
                artists = allScannedArtists.filterNot { it.id in updatedIds },
            )
        }
        viewModelScope.launch {
            libraryRepository.restoreArtist(artistId)
        }
        showBanner(if (restoredName != null) "Restored \"$restoredName\"" else "Artist restored")
    }

    fun restoreAllHiddenArtists() {
        synchronized(pendingLock) {
            pendingRestoreAllHidden = true
            pendingHiddenArtists.clear()
        }
        _uiState.update { state ->
            state.copy(
                hiddenArtistIds = emptySet(),
                hiddenArtists = emptyList(),
                artists = allScannedArtists,
            )
        }
        viewModelScope.launch {
            libraryRepository.restoreAllHiddenArtists()
        }
        showBanner("All hidden artists restored")
    }

    /**
     * App-level hiding only: removes the track from AUVORA's visible library & search views
     * without deleting, moving, renaming, or modifying the original audio file.
     */
    fun hideTrack(track: Track) {
        val id = track.id
        synchronized(pendingLock) { pendingHiddenAudio[id] = true }
        val nextHiddenIds = _uiState.value.hiddenAudioIds + id
        if (allScannedTracks.none { it.id == id }) {
            allScannedTracks = allScannedTracks + track
        }
        _uiState.update { it.copy(trackForOptionsSheet = null, selectedTrackIds = it.selectedTrackIds - id) }
        applyHiddenAudioPartition(nextHiddenIds)
        viewModelScope.launch {
            audioPrefsStore.hideAudioIds(listOf(id))
        }
        showBanner("Hidden \"${track.title}\" in AUVORA (original file kept)")
    }

    fun hideTracks(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        synchronized(pendingLock) { idSet.forEach { pendingHiddenAudio[it] = true } }
        val nextHiddenIds = _uiState.value.hiddenAudioIds + idSet
        _uiState.update {
            it.copy(
                isMultiSelectMode = false,
                selectedTrackIds = emptySet(),
                selectedTrackOrder = emptyList(),
            )
        }
        applyHiddenAudioPartition(nextHiddenIds)
        viewModelScope.launch {
            audioPrefsStore.hideAudioIds(idSet)
        }
        showBanner("Hidden ${idSet.size} track${if (idSet.size == 1) "" else "s"} in AUVORA (files kept)")
    }

    fun unhideTrack(trackId: String) {
        val restoredTitle = _uiState.value.hiddenTracks.firstOrNull { it.id == trackId }?.title
        synchronized(pendingLock) { pendingHiddenAudio[trackId] = false }
        val nextHiddenIds = _uiState.value.hiddenAudioIds - trackId
        applyHiddenAudioPartition(nextHiddenIds)
        viewModelScope.launch {
            audioPrefsStore.unhideAudioIds(listOf(trackId))
        }
        showBanner(if (restoredTitle != null) "Unhidden \"$restoredTitle\"" else "Audio file unhidden")
    }

    fun unhideTracks(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        synchronized(pendingLock) { idSet.forEach { pendingHiddenAudio[it] = false } }
        val nextHiddenIds = _uiState.value.hiddenAudioIds - idSet
        applyHiddenAudioPartition(nextHiddenIds)
        viewModelScope.launch {
            audioPrefsStore.unhideAudioIds(idSet)
        }
        showBanner("Unhidden ${idSet.size} audio file${if (idSet.size == 1) "" else "s"}")
    }

    fun unhideAllAudio() {
        synchronized(pendingLock) {
            pendingUnhideAllAudio = true
            pendingHiddenAudio.clear()
        }
        applyHiddenAudioPartition(emptySet())
        viewModelScope.launch {
            audioPrefsStore.unhideAllAudio()
        }
        showBanner("All hidden audio files restored to library")
    }

    fun toggleDownloadTrack(trackId: String) {
        _uiState.update { state ->
            val removing = trackId in state.downloadedTrackIds
            val updated = if (removing) state.downloadedTrackIds - trackId else state.downloadedTrackIds + trackId
            state.copy(downloadedTrackIds = updated)
        }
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
    }

    fun toggleDownloadEpisode(episodeId: String) {
        val removing = episodeId in _uiState.value.downloadedEpisodeIds
        _uiState.update { state ->
            val updated = if (removing) state.downloadedEpisodeIds - episodeId else state.downloadedEpisodeIds + episodeId
            state.copy(downloadedEpisodeIds = updated)
        }
    }

    fun toggleLiveReminder(stationId: String) {
        // Offline-only player.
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
        val state = _uiState.value
        val batchIds = if (pendingBatchAddToNewPlaylist) {
            state.selectedTrackOrder.filter { it in state.selectedTrackIds }
                .ifEmpty { state.selectedTrackIds.toList() }
        } else {
            emptyList()
        }
        pendingBatchAddToNewPlaylist = false
        val playlistId = "pl_user_${System.currentTimeMillis()}"
        val totalMins = batchIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
            .sumOf { it.durationSeconds } / 60
        val countLabel = "${batchIds.size} track${if (batchIds.size == 1) "" else "s"} • $totalMins min"
        val cleanDesc = description.trim().ifEmpty { countLabel }
        val coverArtwork = batchIds.firstNotNullOfOrNull { id ->
            state.tracks.firstOrNull { it.id == id && it.artwork.artworkUriString != null }?.artwork
        } ?: ArtworkRef(null, ArtworkPreset.AURORA_WAVE, fallbackType = ArtworkFallbackType.ALBUM)
        val newPlaylist = Playlist(
            id = playlistId,
            title = cleanTitle,
            description = cleanDesc,
            trackIds = batchIds,
            totalDurationLabel = countLabel,
            artwork = coverArtwork,
            isCurated = false,
            isUserCreated = true,
        )
        synchronized(pendingLock) { pendingCreatedPlaylists[playlistId] = newPlaylist }
        _uiState.update { cur ->
            cur.copy(
                playlists = listOf(newPlaylist) + cur.playlists,
                showNewPlaylistDialog = false,
                isMultiSelectMode = if (batchIds.isNotEmpty()) false else cur.isMultiSelectMode,
                selectedTrackIds = if (batchIds.isNotEmpty()) emptySet() else cur.selectedTrackIds,
                selectedTrackOrder = if (batchIds.isNotEmpty()) emptyList() else cur.selectedTrackOrder,
            )
        }
        viewModelScope.launch {
            libraryRepository.createPlaylist(
                id = playlistId,
                title = cleanTitle,
                description = cleanDesc,
                kind = PlaylistKind.MUSIC,
            )
            batchIds.forEach { trackId ->
                libraryRepository.addMediaToPlaylist(playlistId, trackId)
            }
        }
        showBanner(
            if (batchIds.isNotEmpty()) "Created \"$cleanTitle\" with ${batchIds.size} track${if (batchIds.size == 1) "" else "s"}"
            else "Created playlist \"$cleanTitle\""
        )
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
                    val label = "${newIds.size} track${if (newIds.size == 1) "" else "s"} • $totalMins min"
                    val updated = playlist.copy(trackIds = newIds, description = label, totalDurationLabel = label)
                    synchronized(pendingLock) {
                        if (playlistId in pendingCreatedPlaylists) pendingCreatedPlaylists[playlistId] = updated
                    }
                    updated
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
                    val label = "${newIds.size} track${if (newIds.size == 1) "" else "s"} • $totalMins min"
                    val updated = playlist.copy(trackIds = newIds, description = label, totalDurationLabel = label)
                    synchronized(pendingLock) {
                        if (playlistId in pendingCreatedPlaylists) pendingCreatedPlaylists[playlistId] = updated
                    }
                    updated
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

    fun currentEqualizerSettings(): AudioEqualizerSettings = AudioEqualizerSettings(
        enabled = _uiState.value.eqEnabled,
        preset = _uiState.value.selectedEqPreset,
        bands = _uiState.value.customEqBands,
        bassBoost = _uiState.value.bassBoostStrength,
    )

    private fun applyAndPersistEq(eq: AudioEqualizerSettings) {
        synchronized(pendingLock) { requestedEqSettings = eq }
        _uiState.update {
            it.copy(
                eqEnabled = eq.enabled,
                selectedEqPreset = eq.preset,
                customEqBands = eq.bands,
                bassBoostStrength = eq.bassBoost,
            )
        }
        AuvoraEqualizerManager.applySettings(eq)
        viewModelScope.launch {
            audioPrefsStore.saveEqualizerSettings(eq)
        }
    }

    fun setEqEnabled(enabled: Boolean) {
        applyAndPersistEq(currentEqualizerSettings().copy(enabled = enabled))
    }

    fun selectEqPreset(preset: EqPreset) {
        applyAndPersistEq(
            AudioEqualizerSettings(
                enabled = _uiState.value.eqEnabled,
                preset = preset,
                bands = preset.bands,
                bassBoost = preset.defaultBassBoost,
            ),
        )
    }

    fun updateEqBand(index: Int, value: Float) {
        val updated = _uiState.value.customEqBands.toMutableList()
        if (index in updated.indices) {
            updated[index] = value.coerceIn(0f, 1f)
        }
        applyAndPersistEq(currentEqualizerSettings().copy(bands = updated))
    }

    fun updateBassBoost(strength: Float) {
        applyAndPersistEq(currentEqualizerSettings().copy(bassBoost = strength.coerceIn(0f, 1f)))
    }

    fun resetEqualizer() {
        applyAndPersistEq(AudioEqualizerSettings(enabled = true, preset = EqPreset.NORMAL, bands = EqPreset.NORMAL.bands, bassBoost = 0f))
    }

    fun selectOutputDevice(deviceId: String) {
        _uiState.update { it.copy(selectedOutputDeviceId = deviceId, showCastSheet = false) }
        val device = _uiState.value.outputDevices.firstOrNull { it.id == deviceId }
        if (device != null) showBanner("Audio routed to ${device.name}")
    }

    fun selectSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        val minutes = option.minutes
        val initialSeconds = if (minutes != null && minutes > 0) minutes * 60 else null
        _uiState.update {
            it.copy(
                sleepTimerOption = option,
                sleepTimerRemainingMinutes = minutes,
                sleepTimerRemainingSeconds = initialSeconds,
                showSleepTimerSheet = false,
            )
        }
        if (initialSeconds != null && initialSeconds > 0) {
            sleepTimerJob = viewModelScope.launch {
                var remaining = initialSeconds
                while (remaining > 0) {
                    delay(1000L)
                    remaining -= 1
                    _uiState.update { cur ->
                        if (cur.sleepTimerOption != option) cur
                        else cur.copy(
                            sleepTimerRemainingSeconds = remaining,
                            sleepTimerRemainingMinutes = ((remaining + 59) / 60).coerceAtLeast(if (remaining > 0) 1 else 0),
                        )
                    }
                }
                if (_uiState.value.sleepTimerOption == option) {
                    triggerGentleSleepPause()
                }
            }
        }
        showBanner(
            if (option == SleepTimerOption.OFF) "Sleep timer turned off"
            else "Sleep timer set: ${option.label}"
        )
    }

    suspend fun triggerGentleSleepPause() {
        sleepTimerJob?.cancel()
        val controller = mediaController
        if (controller != null) {
            val steps = listOf(0.75f, 0.50f, 0.25f, 0.08f, 0.0f)
            for (v in steps) {
                runCatching { controller.volume = v }
                delay(220L)
            }
        }
        pauseIfPlaying()
        runCatching { controller?.volume = 1.0f }
        _uiState.update {
            it.copy(
                sleepTimerOption = SleepTimerOption.OFF,
                sleepTimerRemainingMinutes = null,
                sleepTimerRemainingSeconds = null,
            )
        }
        showBanner("Sleep timer paused playback gently")
    }

    fun setAbRepeatPointA(explicitSeconds: Int? = null) {
        val state = _uiState.value
        val maxDur = state.currentTrack?.durationSeconds?.coerceAtLeast(1) ?: Int.MAX_VALUE
        val targetA = (explicitSeconds ?: state.positionSeconds).coerceIn(0, maxDur)
        val clearedB = state.abRepeatEndSec?.takeIf { it > targetA }
        _uiState.update {
            it.copy(
                abRepeatStartSec = targetA,
                abRepeatEndSec = clearedB,
            )
        }
        showBanner("Point A set at ${formatDuration(targetA)}")
    }

    fun setAbRepeatPointB(explicitSeconds: Int? = null) {
        val state = _uiState.value
        val startA = state.abRepeatStartSec ?: 0
        val maxDur = state.currentTrack?.durationSeconds?.coerceAtLeast(startA + 1) ?: Int.MAX_VALUE
        val candidateB = (explicitSeconds ?: state.positionSeconds).coerceIn(startA + 1, maxDur)
        _uiState.update {
            it.copy(
                abRepeatStartSec = startA,
                abRepeatEndSec = candidateB,
            )
        }
        if (state.positionSeconds >= candidateB) {
            seekTo(startA)
        }
        showBanner("Looping A–B (${formatDuration(startA)} → ${formatDuration(candidateB)})")
    }

    fun clearAbRepeat() {
        _uiState.update { it.copy(abRepeatStartSec = null, abRepeatEndSec = null) }
        showBanner("A–B repeat cleared")
    }

    fun updateAudioQuality(quality: AudioQuality) {
        val updated = _uiState.value.settings.copy(audioQuality = quality)
        synchronized(pendingLock) { requestedSettings = updated }
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            audioPrefsStore.saveUserSettings(updated)
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(_uiState.value.settings)
        synchronized(pendingLock) { requestedSettings = updated }
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch {
            audioPrefsStore.saveUserSettings(updated)
        }
    }

    fun updateThemePreferences(
        appearanceMode: AppearanceMode = _uiState.value.settings.appearanceMode,
        mediaViewStyle: MediaViewStyle = _uiState.value.settings.mediaViewStyle,
        accentPalette: AccentPalette = _uiState.value.settings.accentPalette,
    ) {
        updateSettings {
            it.copy(
                appearanceMode = appearanceMode,
                mediaViewStyle = mediaViewStyle,
                accentPalette = accentPalette,
            )
        }
    }

    fun updateLanguage(languageTag: String) {
        updateSettings { it.copy(languageTag = languageTag) }
    }

    // Sheet/Dialog visibility controllers
    fun setNotificationsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showNotificationsSheet = visible) }
    }

    fun setNewPlaylistDialogVisible(visible: Boolean) {
        if (!visible) pendingBatchAddToNewPlaylist = false
        _uiState.update { it.copy(showNewPlaylistDialog = visible) }
    }

    fun prepareBatchNewPlaylist() {
        pendingBatchAddToNewPlaylist = true
        setNewPlaylistDialogVisible(true)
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

    fun handleAudioPlaybackError(error: PlaybackException) {
        val current = _uiState.value.currentTrack
        val label = current?.displayName?.takeIf { it.isNotBlank() } ?: current?.title.orEmpty()
        val message = com.example.media.MediaPlaybackFactory.friendlyPlaybackErrorMessage(
            error = error,
            mediaLabel = label,
            isVideo = false,
        )
        playbackJob?.cancel()
        _uiState.update { it.copy(isPlaying = false, playbackErrorMessage = message) }
        showBanner(message)
    }

    fun dismissAudioPlaybackError() {
        _uiState.update { it.copy(playbackErrorMessage = null) }
    }

    fun retryAudioPlayback() {
        val cur = _uiState.value.currentTrack ?: return
        _uiState.update { it.copy(playbackErrorMessage = null, isPlaying = true) }
        playViaMediaControllerOrTicker(
            track = cur,
            queue = _uiState.value.queue.ifEmpty { listOf(cur) },
            startPositionSec = _uiState.value.positionSeconds,
        )
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun recordRecentNetworkLink(link: RecentNetworkLink) {
        viewModelScope.launch {
            networkMediaStore.saveRecentLink(link)
        }
    }

    fun removeRecentNetworkLink(url: String) {
        viewModelScope.launch {
            networkMediaStore.removeRecentLink(url)
        }
    }

    fun clearRecentNetworkLinks() {
        viewModelScope.launch {
            networkMediaStore.clearRecentLinks()
        }
    }

    fun playNetworkAudio(url: String, title: String, protocol: NetworkProtocol) {
        val streamTrack = NetworkMediaHelper.buildTrack(url = url, title = title, protocol = protocol)
        playTrack(streamTrack, listOf(streamTrack))
        showBanner("Opening stream: $title")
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
                val current = _uiState.value.currentTrack ?: break
                val stepDelay = if (current.mediaUriString != null) 500L else (1000L / speed).toLong().coerceIn(350L, 1400L)
                delay(stepDelay)
                val state = _uiState.value
                val track = state.currentTrack ?: break
                if (!state.isPlaying) break

                tickCounter++
                val controller = mediaController
                val abA = state.abRepeatStartSec
                val abB = state.abRepeatEndSec
                if (track.mediaUriString != null && controller != null) {
                    val posSec = (controller.currentPosition / 1000L).toInt().coerceIn(0, track.durationSeconds.coerceAtLeast(1))
                    if (abA != null && abB != null && abB > abA && posSec >= abB) {
                        seekTo(abA)
                    } else {
                        _uiState.update { it.copy(positionSeconds = posSec) }
                        if (tickCounter % 6 == 0) {
                            if (state.activePodcastEpisodeId != null) {
                                saveActivePodcastPositionIfAny(explicitSeconds = posSec)
                            } else {
                                saveActiveTrackPositionIfAny(explicitSeconds = posSec)
                            }
                        }
                    }
                    continue
                }

                val nextPos = state.positionSeconds + 1
                if (abA != null && abB != null && abB > abA && nextPos >= abB) {
                    seekTo(abA)
                    continue
                }
                if (tickCounter % 5 == 0) {
                    if (state.activePodcastEpisodeId != null) {
                        saveActivePodcastPositionIfAny(explicitSeconds = nextPos)
                    } else {
                        saveActiveTrackPositionIfAny(explicitSeconds = nextPos)
                    }
                }
                if (nextPos >= track.durationSeconds.coerceAtLeast(1)) {
                    if (state.activePodcastEpisodeId != null) {
                        saveActivePodcastPositionIfAny(explicitSeconds = 0)
                    } else {
                        saveActiveTrackPositionIfAny(explicitSeconds = 0)
                    }
                    if (state.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                        triggerGentleSleepPause()
                        _uiState.update { it.copy(positionSeconds = 0) }
                        break
                    }
                    when (state.repeatMode) {
                        RepeatMode.ONE -> _uiState.update { it.copy(positionSeconds = 0) }
                        RepeatMode.ALL -> skipNext()
                        RepeatMode.OFF -> {
                            val idx = state.queue.indexOfFirst { it.id == track.id }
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
        unregisterWidgetController?.invoke()
        unregisterWidgetController = null
        saveActivePodcastPositionIfAny()
        saveActiveTrackPositionIfAny()
        observerJob?.cancel()
        sleepTimerJob?.cancel()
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
