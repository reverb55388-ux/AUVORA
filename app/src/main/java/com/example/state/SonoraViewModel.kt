package com.example.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SonoraCatalog
import com.example.model.Album
import com.example.model.Artist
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

class SonoraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SonoraUiState())
    val uiState: StateFlow<SonoraUiState> = _uiState.asStateFlow()

    private var playbackJob: Job? = null
    private var bannerDismissJob: Job? = null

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
        _uiState.update { state ->
            val queueToUse = newQueue ?: if (state.queue.any { it.id == track.id }) state.queue else listOf(track) + state.queue
            val newHistoryEntry = ListeningHistoryEntry(
                id = "hist_${System.currentTimeMillis()}",
                trackId = track.id,
                playedAtLabel = "Just now",
                groupLabel = "Today",
            )
            state.copy(
                currentTrack = track,
                queue = queueToUse,
                isPlaying = true,
                positionSeconds = 0,
                activeLiveStationId = null,
                activePodcastEpisodeId = null,
                history = (listOf(newHistoryEntry) + state.history.filterNot { it.trackId == track.id }).take(25),
            )
        }
        startPlaybackTicker()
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

    fun playPodcastEpisode(episode: PodcastEpisode, startSeconds: Int = 0) {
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
            bitrateLabel = "Studio Voice • Spatial",
            kind = MediaKind.PODCAST_EPISODE,
        )
        _uiState.update {
            it.copy(
                currentTrack = asTrack,
                queue = listOf(asTrack),
                isPlaying = true,
                positionSeconds = startSeconds.coerceIn(0, episode.durationSeconds),
                activeLiveStationId = null,
                activePodcastEpisodeId = episode.id,
            )
        }
        startPlaybackTicker()
    }

    fun playLiveStation(station: LiveStation) {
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
        startPlaybackTicker()
    }

    fun togglePlayPause() {
        val willPlay = !_uiState.value.isPlaying
        _uiState.update { it.copy(isPlaying = willPlay) }
        if (willPlay) {
            startPlaybackTicker()
        } else {
            playbackJob?.cancel()
        }
    }

    fun pauseIfPlaying() {
        if (_uiState.value.isPlaying) {
            _uiState.update { it.copy(isPlaying = false) }
            playbackJob?.cancel()
        }
    }

    fun seekTo(seconds: Int) {
        _uiState.update { state ->
            state.copy(positionSeconds = seconds.coerceIn(0, state.currentTrack.durationSeconds))
        }
    }

    fun skipNext() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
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
        val currentIdx = state.queue.indexOfFirst { it.id == state.currentTrack.id }
        val prevTrack = if (currentIdx > 0) state.queue[currentIdx - 1] else state.queue.last()
        playTrack(prevTrack, state.queue)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val nextMode = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            state.copy(repeatMode = nextMode)
        }
    }

    fun toggleFavoriteTrack(trackId: String) {
        _uiState.update { state ->
            val updated = if (trackId in state.favoriteTrackIds) {
                state.favoriteTrackIds - trackId
            } else {
                state.favoriteTrackIds + trackId
            }
            state.copy(favoriteTrackIds = updated)
        }
    }

    fun toggleFavoriteAlbum(albumId: String) {
        _uiState.update { state ->
            val updated = if (albumId in state.favoriteAlbumIds) {
                state.favoriteAlbumIds - albumId
            } else {
                state.favoriteAlbumIds + albumId
            }
            state.copy(favoriteAlbumIds = updated)
        }
    }

    fun toggleFavoriteEpisode(episodeId: String) {
        _uiState.update { state ->
            val updated = if (episodeId in state.favoriteEpisodeIds) {
                state.favoriteEpisodeIds - episodeId
            } else {
                state.favoriteEpisodeIds + episodeId
            }
            state.copy(favoriteEpisodeIds = updated)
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
        val newPlaylist = Playlist(
            id = "pl_user_${System.currentTimeMillis()}",
            title = cleanTitle,
            description = description.trim().ifEmpty { "0 tracks • 0 min" },
            trackIds = emptyList(),
            totalDurationLabel = "0 tracks • 0 min",
            artwork = com.example.model.ArtworkRef(null, com.example.model.ArtworkPreset.AURORA_WAVE),
            isCurated = false,
            isUserCreated = true,
        )
        _uiState.update { state ->
            state.copy(
                playlists = listOf(newPlaylist) + state.playlists,
                showNewPlaylistDialog = false,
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
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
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
        _uiState.update { it.copy(settings = it.settings.copy(audioQuality = quality)) }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _uiState.update { it.copy(settings = transform(it.settings)) }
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
            while (true) {
                delay(1000L)
                val state = _uiState.value
                if (!state.isPlaying) break
                val nextPos = state.positionSeconds + 1
                if (nextPos >= state.currentTrack.durationSeconds) {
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
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
