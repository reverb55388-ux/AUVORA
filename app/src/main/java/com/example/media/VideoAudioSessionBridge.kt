package com.example.media

import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates sharing an active video [Player] with [AuvoraPlaybackService]'s [androidx.media3.session.MediaSession]
 * when the user switches directly to background audio mode without restarting or seeking playback.
 */
object VideoAudioSessionBridge {
    private val _attachedPlayer = MutableStateFlow<Player?>(null)
    val attachedPlayer: StateFlow<Player?> = _attachedPlayer.asStateFlow()

    fun attach(player: Player) {
        _attachedPlayer.value = player
    }

    fun detach(player: Player) {
        if (_attachedPlayer.value === player) {
            _attachedPlayer.value = null
        }
    }
}
