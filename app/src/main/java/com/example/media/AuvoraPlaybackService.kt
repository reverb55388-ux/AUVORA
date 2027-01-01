package com.example.media

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.data.AudioPreferencesStore
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class AuvoraPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var defaultPlayer: ExoPlayer? = null
    private var lastAttachedAudioSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val stopCommand = SessionCommand(ACTION_STOP_PLAYBACK, Bundle.EMPTY)

    private val stopCommandButton: CommandButton by lazy {
        CommandButton.Builder(CommandButton.ICON_STOP)
            .setDisplayName("Stop")
            .setSessionCommand(stopCommand)
            .build()
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(stopCommand)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setCustomLayout(listOf(stopCommandButton))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_STOP_PLAYBACK) {
                stopPlaybackAndService(session)
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val createdDefault = MediaPlaybackFactory.createExoPlayer(
            context = this,
            audioUsage = C.USAGE_MEDIA,
            audioContentType = C.AUDIO_CONTENT_TYPE_MUSIC,
            handleAudioFocus = true,
            handleAudioBecomingNoisy = true,
        )
        defaultPlayer = createdDefault

        createdDefault.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (lastAttachedAudioSessionId != C.AUDIO_SESSION_ID_UNSET && lastAttachedAudioSessionId != audioSessionId) {
                    AuvoraEqualizerManager.detachSession(lastAttachedAudioSessionId)
                }
                lastAttachedAudioSessionId = audioSessionId
                AuvoraEqualizerManager.attachSession(audioSessionId)
            }
        })
        if (createdDefault.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            lastAttachedAudioSessionId = createdDefault.audioSessionId
            AuvoraEqualizerManager.attachSession(createdDefault.audioSessionId)
        }
        serviceScope.launch {
            AudioPreferencesStore(applicationContext).prefsFlow.collect { prefs ->
                AuvoraEqualizerManager.applySettings(prefs.equalizerSettings)
            }
        }

        val initialPlayer: Player = VideoAudioSessionBridge.attachedPlayer.value ?: createdDefault

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, initialPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .setCustomLayout(listOf(stopCommandButton))
            .build()

        serviceScope.launch {
            VideoAudioSessionBridge.attachedPlayer.collect { attached ->
                val session = mediaSession ?: return@collect
                val target = attached ?: defaultPlayer ?: return@collect
                if (attached != null && createdDefault.isPlaying) {
                    createdDefault.pause()
                }
                if (session.player !== target) {
                    session.player = target
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        val player = mediaSession?.player
        when (intent?.action) {
            ACTION_WIDGET_PLAY_PAUSE -> if (player != null) {
                if (player.isPlaying) player.pause() else player.play()
            }
            ACTION_WIDGET_NEXT -> if (player != null && player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
            }
            ACTION_WIDGET_PREVIOUS -> if (player != null) {
                if (player.currentPosition > 4000L) player.seekTo(0L)
                else if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
                else player.seekTo(0L)
            }
        }
        return result
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        // Keep playing in background when active; only stop service if nothing is playing/queued.
        if (player == null ||
            (!player.playWhenReady && !player.isPlaying) ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    private fun stopPlaybackAndService(session: MediaSession) {
        session.player.playWhenReady = false
        session.player.stop()
        if (session.player === defaultPlayer) {
            session.player.clearMediaItems()
        } else {
            VideoAudioSessionBridge.detach(session.player)
        }
        stopSelf()
    }

    override fun onDestroy() {
        if (lastAttachedAudioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            AuvoraEqualizerManager.detachSession(lastAttachedAudioSessionId)
            lastAttachedAudioSessionId = C.AUDIO_SESSION_ID_UNSET
        }
        serviceScope.cancel()
        mediaSession?.release()
        mediaSession = null
        defaultPlayer?.release()
        defaultPlayer = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP_PLAYBACK = "com.example.media.ACTION_STOP_PLAYBACK"
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.media.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.media.ACTION_WIDGET_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "com.example.media.ACTION_WIDGET_PREVIOUS"
    }
}
