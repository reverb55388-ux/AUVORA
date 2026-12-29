package com.example.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.VisibleForTesting
import androidx.core.content.ContextCompat
import com.example.data.DualPreferencesStore
import com.example.model.Playlist
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.state.DualEarbudUiState
import com.example.state.DualSideState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Process-wide coordinator for the secret Dual Earbud Player.
 * Owns the single [DualAudioEngine] instance and playback state across navigation,
 * screen changes, and background foreground-service lifecycle so music continues
 * playing without duplicate engine instances or lost positions.
 */
class DualPlaybackCoordinator private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefsStore = DualPreferencesStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    private val _uiState = MutableStateFlow(DualEarbudUiState())
    val uiState: StateFlow<DualEarbudUiState> = _uiState.asStateFlow()

    val engine: DualAudioEngine = DualAudioEngine(
        context = appContext,
        onSideEnded = { side ->
            scope.launch { handleSideTrackEnded(side) }
        },
        onForcePauseBoth = { reason ->
            scope.launch {
                val st = _uiState.value
                val activeBefore = buildSet {
                    if (st.left.isPlaying) add(DualSide.LEFT)
                    if (st.right.isPlaying) add(DualSide.RIGHT)
                }
                if (activeBefore.isNotEmpty()) {
                    lastResumeSides = activeBefore
                }
                _uiState.update { state ->
                    state.copy(
                        left = state.left.copy(isPlaying = false),
                        right = state.right.copy(isPlaying = false),
                        statusMessage = reason,
                    )
                }
                notifyServiceStateChanged()
            }
        },
    )

    private var savedLeftTrackId: String? = null
    private var savedRightTrackId: String? = null
    private var tickerJob: Job? = null
    private var lastResumeSides: Set<DualSide> = emptySet()
    private var pauseSinglePlayerCallback: (() -> Unit)? = null
    private var serviceStateListener: (() -> Unit)? = null

    init {
        scope.launch {
            engine.routeInfo.collect { info ->
                _uiState.update {
                    it.copy(
                        audioRoute = info,
                        outputDevices = engine.routeMonitor.scanOutputDevices(),
                    )
                }
            }
        }
        scope.launch {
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

    fun registerPauseSinglePlayerCallback(callback: () -> Unit) {
        pauseSinglePlayerCallback = callback
    }

    fun setServiceStateListener(listener: (() -> Unit)?) {
        serviceStateListener = listener
    }

    fun isAnySidePlaying(): Boolean {
        val st = _uiState.value
        return st.isDualModeEnabled && (st.left.isPlaying || st.right.isPlaying)
    }

    fun primaryPositionMs(): Long {
        val st = _uiState.value
        return when {
            st.left.isPlaying -> st.left.positionSeconds * 1000L
            st.right.isPlaying -> st.right.positionSeconds * 1000L
            st.left.selectedTrack != null -> st.left.positionSeconds * 1000L
            else -> st.right.positionSeconds * 1000L
        }
    }

    fun primaryDurationMs(): Long {
        val st = _uiState.value
        return maxOf(st.left.durationSeconds, st.right.durationSeconds, 1) * 1000L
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
                statusMessage = if (devices.isEmpty()) {
                    "No Bluetooth or wired earbuds detected"
                } else {
                    "Found ${devices.size} connected audio output${if (devices.size == 1) "" else "s"}"
                },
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
        scope.launch {
            val resultLabel = withContext(Dispatchers.IO) {
                runCatching(block).getOrElse { "Channel Test Failed" }
            }
            _uiState.update { it.copy(isRunningChannelTest = false, channelTestStatus = resultLabel) }
        }
    }

    fun setDualMode(enabled: Boolean, onPauseSinglePlayer: () -> Unit = {}) {
        if (enabled) {
            onPauseSinglePlayer()
            pauseSinglePlayerCallback?.invoke()
            engine.activateDualMode()
            _uiState.update {
                it.copy(
                    isDualModeEnabled = true,
                    audioRoute = engine.routeMonitor.refresh(),
                    statusMessage = "Dual Earbud Mode enabled",
                )
            }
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
            syncPlaybackService()
        } else {
            disableDualMode()
        }
    }

    fun disableDualMode() {
        tickerJob?.cancel()
        tickerJob = null
        lastResumeSides = emptySet()
        engine.deactivateDualMode()
        _uiState.update { state ->
            state.copy(
                isDualModeEnabled = false,
                left = state.left.copy(isPlaying = false),
                right = state.right.copy(isPlaying = false),
                statusMessage = "Switched back to Single Mode",
            )
        }
        notifyServiceStateChanged()
        stopPlaybackService()
    }

    fun pauseBothIfPlaying(reason: String? = null) {
        val st = _uiState.value
        if (!st.left.isPlaying && !st.right.isPlaying) return
        val activeBefore = buildSet {
            if (st.left.isPlaying) add(DualSide.LEFT)
            if (st.right.isPlaying) add(DualSide.RIGHT)
        }
        if (activeBefore.isNotEmpty()) {
            lastResumeSides = activeBefore
        }
        engine.setSidePlaying(DualSide.LEFT, false)
        engine.setSidePlaying(DualSide.RIGHT, false)
        _uiState.update { state ->
            state.copy(
                left = state.left.copy(isPlaying = false),
                right = state.right.copy(isPlaying = false),
                statusMessage = reason ?: state.statusMessage,
            )
        }
        notifyServiceStateChanged()
    }

    fun resumeFromMediaSession() {
        val st = _uiState.value
        val sidesToPlay = lastResumeSides.filter { side ->
            getSideState(side).selectedTrack != null
        }.ifEmpty {
            buildList {
                if (st.left.selectedTrack != null) add(DualSide.LEFT)
                if (st.right.selectedTrack != null) add(DualSide.RIGHT)
            }
        }
        if (sidesToPlay.isEmpty()) return
        if (!st.isDualModeEnabled) {
            setDualMode(true)
        } else {
            pauseSinglePlayerCallback?.invoke()
            engine.activateDualMode()
        }
        sidesToPlay.forEach { side ->
            engine.setSidePlaying(side, true)
        }
        _uiState.update { cur ->
            cur.copy(
                isDualModeEnabled = true,
                left = if (DualSide.LEFT in sidesToPlay) cur.left.copy(isPlaying = true) else cur.left,
                right = if (DualSide.RIGHT in sidesToPlay) cur.right.copy(isPlaying = true) else cur.right,
            )
        }
        startProgressTicker()
        syncPlaybackService()
    }

    fun pauseBothFromMediaSession() {
        pauseBothIfPlaying(reason = null)
    }

    fun skipNextFromMediaSession() {
        val st = _uiState.value
        val targets = buildList {
            if (st.left.isPlaying) add(DualSide.LEFT)
            if (st.right.isPlaying) add(DualSide.RIGHT)
        }.ifEmpty {
            buildList {
                if (st.left.selectedTrack != null) add(DualSide.LEFT)
                if (st.right.selectedTrack != null) add(DualSide.RIGHT)
            }
        }
        targets.forEach { skipNext(it) }
    }

    fun skipPreviousFromMediaSession() {
        val st = _uiState.value
        val targets = buildList {
            if (st.left.isPlaying) add(DualSide.LEFT)
            if (st.right.isPlaying) add(DualSide.RIGHT)
        }.ifEmpty {
            buildList {
                if (st.left.selectedTrack != null) add(DualSide.LEFT)
                if (st.right.selectedTrack != null) add(DualSide.RIGHT)
            }
        }
        targets.forEach { skipPrevious(it) }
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
        } else if (autoPlay) {
            onPauseSinglePlayer()
            pauseSinglePlayerCallback?.invoke()
        }
        loadTrackIntoSide(side, track, queue, autoPlay = autoPlay)
        scope.launch {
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
            lastResumeSides = lastResumeSides + side
            startProgressTicker()
        } else {
            engine.setSidePlaying(side, false)
        }
        syncPlaybackService()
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
        } else if (willPlay) {
            onPauseSinglePlayer()
            pauseSinglePlayerCallback?.invoke()
        }
        engine.setSidePlaying(side, willPlay)
        _uiState.update { state ->
            val cur = if (side == DualSide.LEFT) state.left else state.right
            val updated = cur.copy(isPlaying = willPlay)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
        lastResumeSides = if (willPlay) {
            lastResumeSides + side
        } else {
            (lastResumeSides - side).ifEmpty {
                buildSet {
                    val other = if (side == DualSide.LEFT) DualSide.RIGHT else DualSide.LEFT
                    if (getSideState(other).selectedTrack != null) add(other)
                }
            }
        }
        if (willPlay) {
            startProgressTicker()
        }
        syncPlaybackService()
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
        notifyServiceStateChanged()
    }

    fun setVolume(side: DualSide, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        engine.setSideVolume(side, clamped)
        _uiState.update { state ->
            val cur = if (side == DualSide.LEFT) state.left else state.right
            val updated = cur.copy(volume = clamped)
            if (side == DualSide.LEFT) state.copy(left = updated) else state.copy(right = updated)
        }
        scope.launch {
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
        scope.launch {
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
        scope.launch {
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
        scope.launch {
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
        scope.launch {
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
                    syncPlaybackService()
                }
            }
        }
    }

    private fun startProgressTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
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

    private fun notifyServiceStateChanged() {
        serviceStateListener?.invoke()
    }

    private fun syncPlaybackService() {
        notifyServiceStateChanged()
        if (isRobolectric) return
        val state = _uiState.value
        val shouldRunForeground = state.isDualModeEnabled && (state.left.isPlaying || state.right.isPlaying)
        if (shouldRunForeground) {
            runCatching {
                val intent = Intent(appContext, DualPlaybackService::class.java)
                ContextCompat.startForegroundService(appContext, intent)
            }
        } else if (!state.isDualModeEnabled) {
            stopPlaybackService()
        }
    }

    private fun stopPlaybackService() {
        if (isRobolectric) return
        runCatching {
            appContext.stopService(Intent(appContext, DualPlaybackService::class.java))
        }
    }

    private fun getSideState(side: DualSide): DualSideState =
        if (side == DualSide.LEFT) _uiState.value.left else _uiState.value.right

    @VisibleForTesting
    internal fun resetForTest() {
        tickerJob?.cancel()
        tickerJob = null
        lastResumeSides = emptySet()
        serviceStateListener = null
        pauseSinglePlayerCallback = null
        engine.deactivateDualMode()
        _uiState.value = DualEarbudUiState()
    }

    companion object {
        @Volatile
        private var instance: DualPlaybackCoordinator? = null

        fun getInstance(context: Context): DualPlaybackCoordinator {
            return instance ?: synchronized(this) {
                instance ?: DualPlaybackCoordinator(context.applicationContext).also { instance = it }
            }
        }
    }
}
