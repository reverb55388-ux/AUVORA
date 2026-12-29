package com.example.state

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DualPreferencesStore
import com.example.media.AudioRouteInfo
import com.example.media.ConnectedAudioDeviceInfo
import com.example.media.DualAudioEngine
import com.example.media.DualNotificationHelper
import com.example.media.DualSide
import com.example.model.Playlist
import com.example.model.RepeatMode
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

class DualEarbudViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = DualPreferencesStore(application)
    private val _uiState = MutableStateFlow(DualEarbudUiState())
    val uiState: StateFlow<DualEarbudUiState> = _uiState.asStateFlow()

    private val notificationHelper = DualNotificationHelper(application) {
        viewModelScope.launch {
            disableDualMode()
        }
    }

    private val engine = DualAudioEngine(
        context = application,
        onSideEnded = { side ->
            viewModelScope.launch { handleSideTrackEnded(side) }
        },
        onForcePauseBoth = { reason ->
            viewModelScope.launch {
                _uiState.update { state ->
                    state.copy(
                        left = state.left.copy(isPlaying = false),
                        right = state.right.copy(isPlaying = false),
                        statusMessage = reason,
                    )
                }
                syncNotification()
            }
        },
    )

    private var savedLeftTrackId: String? = null
    private var savedRightTrackId: String? = null
    private var tickerJob: Job? = null

    init {
        viewModelScope.launch {
            engine.routeInfo.collect { info ->
                _uiState.update {
                    it.copy(
                        audioRoute = info,
                        outputDevices = engine.routeMonitor.scanOutputDevices(),
                    )
                }
            }
        }
        viewModelScope.launch {
            prefsStore.prefsFlow.collect { prefs ->
                savedLeftTrackId = prefs.leftTrackId
                savedRightTrackId = prefs.rightTrackId
                engine.setSideVolume(DualSide.LEFT, prefs.leftVolume)
                engine.setSideVolume(DualSide.RIGHT, prefs.rightVolume)
                _uiState.update { state ->
                    state.copy(
                        left = state.left.copy(
                            volume = prefs.leftVolume,
                            repeatMode = prefs.leftRepeat,
                            isShuffleEnabled = prefs.leftShuffle,
                        ),
                        right = state.right.copy(
                            volume = prefs.rightVolume,
                            repeatMode = prefs.rightRepeat,
                            isShuffleEnabled = prefs.rightShuffle,
                        ),
                    )
                }
            }
        }
    }

    fun restoreLastTracksIfAvailable(allTracks: List<Track>) {
        if (allTracks.isEmpty()) return
        val current = _uiState.value
        if (current.left.selectedTrack == null && savedLeftTrackId != null) {
            allTracks.firstOrNull { it.id == savedLeftTrackId }?.let { tr ->
                loadTrackIntoSide(DualSide.LEFT, tr, allTracks, autoPlay = false)
            }
        }
        if (current.right.selectedTrack == null && savedRightTrackId != null) {
            allTracks.firstOrNull { it.id == savedRightTrackId }?.let { tr ->
                loadTrackIntoSide(DualSide.RIGHT, tr, allTracks, autoPlay = false)
            }
        }
    }

    fun refreshAudioRoute() {
        val info = engine.routeMonitor.refresh()
        val devices = engine.routeMonitor.scanOutputDevices()
        _uiState.update {
            it.copy(
                audioRoute = info,
                outputDevices = devices,
                statusMessage = if (devices.isEmpty()) "No Bluetooth or wired earbuds detected" else "Found ${devices.size} connected audio output${if (devices.size == 1) "" else "s"}",
            )
        }
    }

    fun setDeviceInfoDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showDeviceInfoDialog = visible) }
    }

    fun runLeftChannelTest() {
        runChannelTestInternal("Testing Left channel (440 Hz)…") {
            engine.playChannelTestTone(DualSide.LEFT).label + " (Left channel signal only)"
        }
    }

    fun runRightChannelTest() {
        runChannelTestInternal("Testing Right channel (660 Hz)…") {
            engine.playChannelTestTone(DualSide.RIGHT).label + " (Right channel signal only)"
        }
    }

    fun runSeparationTest() {
        runChannelTestInternal("Testing Left then Right channel…") {
            engine.playChannelSeparationTest().label + " (L 440 Hz → R 660 Hz)"
        }
    }

    private fun runChannelTestInternal(pendingLabel: String, block: () -> String) {
        if (_uiState.value.isRunningChannelTest) return
        _uiState.update { it.copy(isRunningChannelTest = true, channelTestStatus = pendingLabel) }
        viewModelScope.launch {
            val resultLabel = withContext(Dispatchers.IO) {
                runCatching(block).getOrElse { "Channel Test Failed" }
            }
            _uiState.update { it.copy(isRunningChannelTest = false, channelTestStatus = resultLabel) }
        }
    }

    fun setDualMode(enabled: Boolean, onPauseSinglePlayer: () -> Unit = {}) {
        if (enabled) {
            onPauseSinglePlayer()
            engine.activateDualMode()
            _uiState.update {
                it.copy(
                    isDualModeEnabled = true,
                    audioRoute = engine.routeMonitor.refresh(),
                    statusMessage = "Dual Earbud Mode enabled",
                )
            }
            // Reload selected URIs into freshly activated decoders if needed
            val st = _uiState.value
            st.left.selectedTrack?.let { tr ->
                val uri = tr.mediaUriString?.let(Uri::parse)
                if (uri != null) {
                    engine.loadTrack(DualSide.LEFT, uri, tr.durationSeconds * 1000L)
                    if (st.left.positionSeconds > 0) engine.seekSide(DualSide.LEFT, st.left.positionSeconds * 1000L)
                }
            }
            st.right.selectedTrack?.let { tr ->
                val uri = tr.mediaUriString?.let(Uri::parse)
                if (uri != null) {
                    engine.loadTrack(DualSide.RIGHT, uri, tr.durationSeconds * 1000L)
                    if (st.right.positionSeconds > 0) engine.seekSide(DualSide.RIGHT, st.right.positionSeconds * 1000L)
                }
            }
            startProgressTicker()
            syncNotification()
        } else {
            disableDualMode()
        }
    }

    fun disableDualMode() {
        tickerJob?.cancel()
        tickerJob = null
        engine.deactivateDualMode()
        notificationHelper.cancelNotification()
        _uiState.update { state ->
            state.copy(
                isDualModeEnabled = false,
                left = state.left.copy(isPlaying = false),
                right = state.right.copy(isPlaying = false),
                statusMessage = "Switched back to Single Mode",
            )
        }
    }

    fun selectTrackForSide(
        side: DualSide,
        track: Track,
        queue: List<Track> = listOf(track),
        autoPlay: Boolean = false,
        onPauseSinglePlayer: () -> Unit = {},
    ) {
        if (autoPlay && !_uiState.value.isDualModeEnabled) {
            setDualMode(true, onPauseSinglePlayer)
        }
        loadTrackIntoSide(side, track, queue, autoPlay = autoPlay)
        viewModelScope.launch {
            prefsStore.saveSideTrack(isLeft = side == DualSide.LEFT, trackId = track.id)
        }
        _uiState.update { it.copy(pickerTargetSide = null) }
    }

    private fun loadTrackIntoSide(
        side: DualSide,
        track: Track,
        queue: List<Track>,
        autoPlay: Boolean,
    ) {
        val safeQueue = queue.ifEmpty { listOf(track) }.distinctBy { it.id }
        val uri = track.mediaUriString?.let(Uri::parse)
        val loaded = if (_uiState.value.isDualModeEnabled || autoPlay) {
            engine.loadTrack(side, uri, track.durationSeconds * 1000L)
        } else false

        val note = when {
            uri == null -> null
            _uiState.value.isDualModeEnabled && !loaded -> "Loaded track (hardware decoder unavailable in this environment)"
            else -> null
        }

        _uiState.update { state ->
            val updatedSide = (if (side == DualSide.LEFT) state.left else state.right).copy(
                selectedTrack = track,
                queue = safeQueue,
                isPlaying = autoPlay,
                positionSeconds = 0,
                durationSeconds = track.durationSeconds.coerceAtLeast(1),
                statusNote = note,
            )
            if (side == DualSide.LEFT) state.copy(left = updatedSide) else state.copy(right = updatedSide)
        }

        if (autoPlay) {
            engine.setSidePlaying(side, true)
            startProgressTicker()
        } else {
            engine.setSidePlaying(side, false)
        }
        syncNotification()
    }

    fun togglePlayPause(side: DualSide, onPauseSinglePlayer: () -> Unit = {}) {
        val sideState = getSideState(side)
        if (sideState.selectedTrack == null) {
            _uiState.update { it.copy(pickerTargetSide = side) }
            return
        }
        val willPlay = !sideState.isPlaying
        if (willPlay && !_uiState.value.isDualModeEnabled) {
            setDualMode(true, onPauseSinglePlayer)
        }
        engine.setSidePlaying(side, willPlay)
        _uiState.update { state ->
            val cur = if (side == DualSide.LEFT) state.left else state.right
            val updated = cur.copy(isPlaying = willPlay)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
        if (willPlay) {
            startProgressTicker()
        }
        syncNotification()
    }

    fun seekTo(side: DualSide, seconds: Int) {
        val sideState = getSideState(side)
        val clamped = seconds.coerceIn(0, sideState.durationSeconds.coerceAtLeast(1))
        engine.seekSide(side, clamped * 1000L)
        _uiState.update { state ->
            val cur = if (side == DualSide.LEFT) state.left else state.right
            val updated = cur.copy(positionSeconds = clamped)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
    }

    fun setVolume(side: DualSide, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        engine.setSideVolume(side, clamped)
        _uiState.update { state ->
            val cur = if (side == DualSide.LEFT) state.left else state.right
            val updated = cur.copy(volume = clamped)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
        viewModelScope.launch {
            prefsStore.saveSideVolume(isLeft = side == DualSide.LEFT, volume = clamped)
        }
    }

    fun cycleRepeat(side: DualSide) {
        val cur = getSideState(side).repeatMode
        val next = when (cur) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _uiState.update { state ->
            val s = if (side == DualSide.LEFT) state.left else state.right
            val updated = s.copy(repeatMode = next)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
        viewModelScope.launch {
            prefsStore.saveSideRepeat(isLeft = side == DualSide.LEFT, repeatMode = next)
        }
    }

    fun toggleShuffle(side: DualSide) {
        val next = !getSideState(side).isShuffleEnabled
        _uiState.update { state ->
            val s = if (side == DualSide.LEFT) state.left else state.right
            val updated = s.copy(isShuffleEnabled = next)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
        viewModelScope.launch {
            prefsStore.saveSideShuffle(isLeft = side == DualSide.LEFT, shuffle = next)
        }
    }

    fun skipNext(side: DualSide) {
        val sideState = getSideState(side)
        val current = sideState.selectedTrack ?: return
        val queue = sideState.queue
        if (queue.isEmpty()) return
        val nextTrack = if (sideState.isShuffleEnabled && queue.size > 1) {
            queue.filter { it.id != current.id }.random()
        } else {
            val idx = queue.indexOfFirst { it.id == current.id }
            if (idx in 0 until queue.lastIndex) queue[idx + 1] else queue.first()
        }
        loadTrackIntoSide(side, nextTrack, queue, autoPlay = sideState.isPlaying)
        viewModelScope.launch {
            prefsStore.saveSideTrack(isLeft = side == DualSide.LEFT, trackId = nextTrack.id)
        }
    }

    fun skipPrevious(side: DualSide) {
        val sideState = getSideState(side)
        val current = sideState.selectedTrack ?: return
        if (sideState.positionSeconds > 4) {
            seekTo(side, 0)
            return
        }
        val queue = sideState.queue
        if (queue.isEmpty()) return
        val idx = queue.indexOfFirst { it.id == current.id }
        val prevTrack = if (idx > 0) queue[idx - 1] else queue.last()
        loadTrackIntoSide(side, prevTrack, queue, autoPlay = sideState.isPlaying)
        viewModelScope.launch {
            prefsStore.saveSideTrack(isLeft = side == DualSide.LEFT, trackId = prevTrack.id)
        }
    }

    fun playPlaylistOnSide(
        side: DualSide,
        playlist: Playlist,
        allTracks: List<Track>,
        onPauseSinglePlayer: () -> Unit = {},
    ) {
        val tracks = playlist.trackIds.mapNotNull { id -> allTracks.firstOrNull { it.id == id } }
        if (tracks.isEmpty()) {
            _uiState.update { it.copy(playlistSheetSide = null, statusMessage = "Playlist has no visible local tracks") }
            return
        }
        val ordered = if (getSideState(side).isShuffleEnabled) tracks.shuffled() else tracks
        selectTrackForSide(side, ordered.first(), ordered, autoPlay = true, onPauseSinglePlayer = onPauseSinglePlayer)
        _uiState.update { it.copy(playlistSheetSide = null) }
    }

    fun removeFromQueue(side: DualSide, trackId: String) {
        _uiState.update { state ->
            val cur = if (side == DualSide.LEFT) state.left else state.right
            val updatedQueue = cur.queue.filterNot { it.id == trackId }
            val updated = cur.copy(queue = updatedQueue)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
    }

    fun openTrackPicker(side: DualSide?) {
        _uiState.update { it.copy(pickerTargetSide = side) }
    }

    fun openQueueSheet(side: DualSide?) {
        _uiState.update { it.copy(queueSheetSide = side) }
    }

    fun openPlaylistSheet(side: DualSide?) {
        _uiState.update { it.copy(playlistSheetSide = side) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun handleSideTrackEnded(side: DualSide) {
        val sideState = getSideState(side)
        val current = sideState.selectedTrack ?: return
        when (sideState.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(side, 0)
                engine.setSidePlaying(side, true)
            }
            RepeatMode.ALL -> {
                skipNext(side)
            }
            RepeatMode.OFF -> {
                val idx = sideState.queue.indexOfFirst { it.id == current.id }
                if (idx in 0 until sideState.queue.lastIndex) {
                    skipNext(side)
                } else {
                    engine.setSidePlaying(side, false)
                    _uiState.update { state ->
                        val cur = if (side == DualSide.LEFT) state.left else state.right
                        val updated = cur.copy(isPlaying = false, positionSeconds = 0)
                        if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
                    }
                    syncNotification()
                }
            }
        }
    }

    private fun startProgressTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val state = _uiState.value
                if (!state.isDualModeEnabled) break
                val snapL = if (state.left.isPlaying) engine.snapshot(DualSide.LEFT) else null
                val snapR = if (state.right.isPlaying) engine.snapshot(DualSide.RIGHT) else null

                _uiState.update { cur ->
                    val nextL = if (snapL != null && cur.left.isPlaying && snapL.positionMs > 0L) {
                        cur.left.copy(
                            positionSeconds = (snapL.positionMs / 1000L).toInt()
                                .coerceIn(0, cur.left.durationSeconds.coerceAtLeast(1)),
                        )
                    } else cur.left
                    val nextR = if (snapR != null && cur.right.isPlaying && snapR.positionMs > 0L) {
                        cur.right.copy(
                            positionSeconds = (snapR.positionMs / 1000L).toInt()
                                .coerceIn(0, cur.right.durationSeconds.coerceAtLeast(1)),
                        )
                    } else cur.right
                    cur.copy(left = nextL, right = nextR)
                }
            }
        }
    }

    private fun syncNotification() {
        val state = _uiState.value
        if (state.isDualModeEnabled) {
            notificationHelper.updateNotification(
                leftTitle = state.left.selectedTrack?.title,
                rightTitle = state.right.selectedTrack?.title,
                leftPlaying = state.left.isPlaying,
                rightPlaying = state.right.isPlaying,
            )
        } else {
            notificationHelper.cancelNotification()
        }
    }

    private fun getSideState(side: DualSide): DualSideState =
        if (side == DualSide.LEFT) _uiState.value.left else _uiState.value.right

    override fun onCleared() {
        tickerJob?.cancel()
        notificationHelper.release()
        engine.release()
        super.onCleared()
    }
}
