package com.example.state

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import com.example.media.AudioRouteInfo
import com.example.media.ConnectedAudioDeviceInfo
import com.example.media.DualPlaybackCoordinator
import com.example.media.DualSide
import com.example.model.Playlist
import com.example.model.RepeatMode
import com.example.model.Track
import kotlinx.coroutines.flow.StateFlow

@Immutable
data class DualSideState(
    val selectedTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val positionSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val volume: Float = 0.85f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffleEnabled: Boolean = false,
    val statusNote: String? = null,
)

@Immutable
data class DualEarbudUiState(
    val isDualModeEnabled: Boolean = false,
    val left: DualSideState = DualSideState(),
    val right: DualSideState = DualSideState(),
    val audioRoute: AudioRouteInfo = AudioRouteInfo(),
    val outputDevices: List<ConnectedAudioDeviceInfo> = emptyList(),
    val isRunningChannelTest: Boolean = false,
    val channelTestStatus: String? = null,
    val showDeviceInfoDialog: Boolean = false,
    val pickerTargetSide: DualSide? = null,
    val queueSheetSide: DualSide? = null,
    val playlistSheetSide: DualSide? = null,
    val statusMessage: String? = null,
)

/**
 * ViewModel wrapper around the process-wide [DualPlaybackCoordinator] singleton.
 * Because [DualPlaybackCoordinator] owns the active [com.example.media.DualAudioEngine] and
 * foreground [com.example.media.DualPlaybackService] lifecycle, leaving the Dual Earbud screen
 * or navigating to Home/Video/Audio/Profile keeps Dual playback active without losing position.
 */
class DualEarbudViewModel(application: Application) : AndroidViewModel(application) {

    private val coordinator: DualPlaybackCoordinator = DualPlaybackCoordinator.getInstance(application)
    val uiState: StateFlow<DualEarbudUiState> = coordinator.uiState

    fun registerPauseSinglePlayer(callback: () -> Unit) {
        coordinator.registerPauseSinglePlayerCallback(callback)
    }

    fun restoreLastTracksIfAvailable(allTracks: List<Track>) {
        coordinator.restoreLastTracksIfAvailable(allTracks)
    }

    fun refreshAudioRoute() = coordinator.refreshAudioRoute()

    fun setDeviceInfoDialogVisible(visible: Boolean) = coordinator.setDeviceInfoDialogVisible(visible)

    fun runLeftChannelTest() = coordinator.runLeftChannelTest()

    fun runRightChannelTest() = coordinator.runRightChannelTest()

    fun runSeparationTest() = coordinator.runSeparationTest()

    fun setDualMode(enabled: Boolean, onPauseSinglePlayer: () -> Unit = {}) {
        coordinator.setDualMode(enabled, onPauseSinglePlayer)
    }

    fun disableDualMode() = coordinator.disableDualMode()

    fun pauseBothIfPlaying(reason: String? = null) = coordinator.pauseBothIfPlaying(reason)

    fun selectTrackForSide(
        side: DualSide,
        track: Track,
        queue: List<Track> = listOf(track),
        autoPlay: Boolean = false,
        onPauseSinglePlayer: () -> Unit = {},
    ) {
        coordinator.selectTrackForSide(side, track, queue, autoPlay, onPauseSinglePlayer)
    }

    fun togglePlayPause(side: DualSide, onPauseSinglePlayer: () -> Unit = {}) {
        coordinator.togglePlayPause(side, onPauseSinglePlayer)
    }

    fun seekTo(side: DualSide, seconds: Int) = coordinator.seekTo(side, seconds)

    fun setVolume(side: DualSide, volume: Float) = coordinator.setVolume(side, volume)

    fun cycleRepeat(side: DualSide) = coordinator.cycleRepeat(side)

    fun toggleShuffle(side: DualSide) = coordinator.toggleShuffle(side)

    fun skipNext(side: DualSide) = coordinator.skipNext(side)

    fun skipPrevious(side: DualSide) = coordinator.skipPrevious(side)

    fun playPlaylistOnSide(
        side: DualSide,
        playlist: Playlist,
        allTracks: List<Track>,
        onPauseSinglePlayer: () -> Unit = {},
    ) {
        coordinator.playPlaylistOnSide(side, playlist, allTracks, onPauseSinglePlayer)
    }

    fun removeFromQueue(side: DualSide, trackId: String) = coordinator.removeFromQueue(side, trackId)

    fun openTrackPicker(side: DualSide?) = coordinator.openTrackPicker(side)

    fun openQueueSheet(side: DualSide?) = coordinator.openQueueSheet(side)

    fun openPlaylistSheet(side: DualSide?) = coordinator.openPlaylistSheet(side)

    fun clearStatusMessage() = coordinator.clearStatusMessage()
}
