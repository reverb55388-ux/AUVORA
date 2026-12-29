package com.example.media

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Dedicated Foreground MediaSessionService for background Dual Earbud playback.
 * Exposes standard Android MediaSession transport controls (Play, Pause, Next, Previous)
 * and keeps the stereo PCM mixer running across tab navigation and app backgrounding.
 */
@OptIn(UnstableApi::class)
class DualPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var dualPlayer: DualMediaSessionPlayer? = null

    private val stopDualCommand = SessionCommand(ACTION_STOP_DUAL_MODE, Bundle.EMPTY)

    private val stopDualButton: CommandButton by lazy {
        CommandButton.Builder(CommandButton.ICON_STOP)
            .setDisplayName("Stop Dual")
            .setSessionCommand(stopDualCommand)
            .build()
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(stopDualCommand)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setCustomLayout(listOf(stopDualButton))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_STOP_DUAL_MODE) {
                DualPlaybackCoordinator.getInstance(applicationContext).disableDualMode()
                stopSelf()
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val coordinator = DualPlaybackCoordinator.getInstance(applicationContext)
        val player = DualMediaSessionPlayer(Looper.getMainLooper(), coordinator)
        dualPlayer = player

        coordinator.setServiceStateListener {
            player.invalidateStateOnMain()
        }

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setNotificationId(DUAL_NOTIFICATION_ID)
                .setChannelId(DualNotificationHelper.CHANNEL_ID)
                .setChannelName(R.string.dual_earbud_title)
                .build(),
        )

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            202,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaSession = MediaSession.Builder(this, player)
            .setId(SESSION_ID)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .setCustomLayout(listOf(stopDualButton))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val coordinator = DualPlaybackCoordinator.getInstance(applicationContext)
        if (!coordinator.isAnySidePlaying()) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        DualPlaybackCoordinator.getInstance(applicationContext).setServiceStateListener(null)
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        dualPlayer = null
        super.onDestroy()
    }

    companion object {
        const val SESSION_ID = "auvora_dual_session"
        const val DUAL_NOTIFICATION_ID = 4402
        const val ACTION_STOP_DUAL_MODE = "com.example.media.ACTION_STOP_DUAL_MODE"
    }
}

/**
 * Lightweight Media3 [SimpleBasePlayer] adapter wrapping [DualPlaybackCoordinator]
 * so system notifications, lockscreen controls, and Bluetooth buttons control Dual Earbud playback.
 */
@OptIn(UnstableApi::class)
class DualMediaSessionPlayer(
    looper: Looper,
    private val coordinator: DualPlaybackCoordinator,
) : SimpleBasePlayer(looper) {

    private val mainHandler = Handler(looper)

    private val mediaAudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    fun invalidateStateOnMain() {
        if (Looper.myLooper() == applicationLooper) {
            invalidateState()
        } else {
            mainHandler.post { invalidateState() }
        }
    }

    override fun getState(): State {
        val st = coordinator.uiState.value
        val hasTracks = st.left.selectedTrack != null || st.right.selectedTrack != null
        val anyPlaying = st.isDualModeEnabled && (st.left.isPlaying || st.right.isPlaying)

        val commands = Player.Commands.Builder()
            .add(Player.COMMAND_PLAY_PAUSE)
            .add(Player.COMMAND_PREPARE)
            .add(Player.COMMAND_STOP)
            .add(Player.COMMAND_SEEK_TO_NEXT)
            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
            .add(Player.COMMAND_GET_TIMELINE)
            .add(Player.COMMAND_GET_METADATA)
            .add(Player.COMMAND_GET_AUDIO_ATTRIBUTES)
            .build()

        val builder = State.Builder()
            .setAvailableCommands(commands)
            .setAudioAttributes(mediaAudioAttributes)
            .setPlayWhenReady(anyPlaying, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(
                if (st.isDualModeEnabled && hasTracks) Player.STATE_READY else Player.STATE_IDLE,
            )

        if (st.isDualModeEnabled && hasTracks) {
            val leftTitle = st.left.selectedTrack?.title ?: "No Left Track"
            val rightTitle = st.right.selectedTrack?.title ?: "No Right Track"
            val leftArtist = st.left.selectedTrack?.artistName
            val rightArtist = st.right.selectedTrack?.artistName
            val combinedArtist = listOfNotNull(leftArtist, rightArtist)
                .distinct()
                .joinToString(" • ")
                .ifBlank { "Dual Earbud Player" }
            val artUri = (st.left.selectedTrack?.artwork?.artworkUriString
                ?: st.right.selectedTrack?.artwork?.artworkUriString)
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }

            val metadata = MediaMetadata.Builder()
                .setTitle("L: $leftTitle  •  R: $rightTitle")
                .setArtist(combinedArtist)
                .setAlbumTitle("Dual Earbud Player")
                .apply {
                    if (artUri != null) setArtworkUri(artUri)
                }
                .build()

            val currentMediaItem = MediaItem.Builder()
                .setMediaId("dual_current")
                .setMediaMetadata(metadata)
                .build()

            val prevMediaItem = MediaItem.Builder()
                .setMediaId("dual_prev")
                .setMediaMetadata(metadata)
                .build()

            val nextMediaItem = MediaItem.Builder()
                .setMediaId("dual_next")
                .setMediaMetadata(metadata)
                .build()

            val durationUs = coordinator.primaryDurationMs().coerceAtLeast(1000L) * 1000L
            val playlist = listOf(
                MediaItemData.Builder("dual_prev")
                    .setMediaItem(prevMediaItem)
                    .setDurationUs(durationUs)
                    .setIsSeekable(true)
                    .build(),
                MediaItemData.Builder("dual_current")
                    .setMediaItem(currentMediaItem)
                    .setDurationUs(durationUs)
                    .setIsSeekable(true)
                    .build(),
                MediaItemData.Builder("dual_next")
                    .setMediaItem(nextMediaItem)
                    .setDurationUs(durationUs)
                    .setIsSeekable(true)
                    .build(),
            )
            builder.setPlaylist(playlist)
            builder.setCurrentMediaItemIndex(1)
            builder.setContentPositionMs { coordinator.primaryPositionMs() }
        }

        return builder.build()
    }

    override fun handlePrepare(): ListenableFuture<*> {
        return Futures.immediateVoidFuture()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        if (playWhenReady) {
            coordinator.resumeFromMediaSession()
        } else {
            coordinator.pauseBothFromMediaSession()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: @Player.Command Int,
    ): ListenableFuture<*> {
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            -> coordinator.skipNextFromMediaSession()
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            -> coordinator.skipPreviousFromMediaSession()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        coordinator.disableDualMode()
        return Futures.immediateVoidFuture()
    }
}
