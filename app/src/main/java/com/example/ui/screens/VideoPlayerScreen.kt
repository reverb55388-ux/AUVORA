package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.model.LocalVideo
import com.example.model.VideoBrightnessMode
import com.example.model.VideoLoopMode
import com.example.model.VideoResizeMode
import com.example.model.VideoTrackOption
import com.example.model.formatVideoDuration
import com.example.ui.components.AuvoraFallbackArtworkImage
import com.example.ui.components.SonoraFilterPill
import kotlinx.coroutines.delay
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoPlayerScreen(
    video: LocalVideo,
    playlist: List<LocalVideo>,
    savedPositionMs: Long,
    initialSpeed: Float,
    isFavorite: Boolean,
    isInPipMode: Boolean = false,
    onBackClick: () -> Unit,
    onSelectVideo: (LocalVideo) -> Unit,
    onToggleFavorite: () -> Unit,
    onSavePosition: (uriString: String, positionMs: Long, durationMs: Long) -> Unit,
    onSaveSpeed: (Float) -> Unit,
    onPauseMusicPlayback: () -> Unit,
    onPlayAsAudio: (LocalVideo) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var isFullscreen by remember { mutableStateOf(true) }
    var isLandscape by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var isControlsLocked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(VideoResizeMode.FIT) }
    var loopMode by remember { mutableStateOf(VideoLoopMode.OFF) }
    var playbackSpeed by remember { mutableFloatStateOf(initialSpeed) }

    var isPlaying by remember { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(video.uriString) { mutableStateOf(false) }
    var currentPositionMs by remember(video.uriString) { mutableLongStateOf(savedPositionMs) }
    var totalDurationMs by remember(video.uriString) { mutableLongStateOf(video.durationMs.coerceAtLeast(1L)) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosMs by remember { mutableFloatStateOf(0f) }

    var resumedBannerText by remember(video.uriString) {
        mutableStateOf(
            if (savedPositionMs > 2000L && (video.durationMs <= 0L || savedPositionMs < video.durationMs - 3000L)) {
                "Resumed from ${formatVideoDuration(savedPositionMs)}"
            } else null
        )
    }

    var showSpeedSheet by remember { mutableStateOf(false) }
    var showTracksSheet by remember { mutableStateOf(false) }
    var showDisplayAudioSheet by remember { mutableStateOf(false) }
    var externalSubtitleUri by remember(video.uriString) { mutableStateOf<Uri?>(null) }

    // Brightness & Volume state
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        val currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2)
        mutableFloatStateOf((currentVol.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f))
    }
    var brightnessMode by remember { mutableStateOf(VideoBrightnessMode.AUTO) }
    var brightnessFraction by remember {
        val currentAttr = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (currentAttr in 0f..1f) currentAttr else 0.72f)
    }
    var hudLabel by remember { mutableStateOf<String?>(null) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }

    var subtitleOptions by remember { mutableStateOf<List<VideoTrackOption>>(emptyList()) }
    var audioTrackOptions by remember { mutableStateOf<List<VideoTrackOption>>(emptyList()) }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            externalSubtitleUri = uri
        }
    }

    // Pause AUVORA music player when opening local video player
    LaunchedEffect(video.uriString) {
        onPauseMusicPlayback()
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    fun extractTrackOptions(tracks: Tracks) {
        val subs = mutableListOf<VideoTrackOption>()
        val audios = mutableListOf<VideoTrackOption>()
        tracks.groups.forEachIndexed { groupIdx, group ->
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val lang = format.language
                val displayLang = lang?.let { Locale.forLanguageTag(it).displayLanguage }
                    ?.takeIf { it.isNotBlank() }
                val rawLabel = format.label ?: displayLang ?: "Track ${trackIdx + 1}"
                val opt = VideoTrackOption(
                    groupIndex = groupIdx,
                    trackIndex = trackIdx,
                    label = rawLabel,
                    language = lang,
                    isSelected = group.isTrackSelected(trackIdx),
                    isSupported = group.isTrackSupported(trackIdx),
                )
                when (group.type) {
                    C.TRACK_TYPE_TEXT -> subs.add(opt)
                    C.TRACK_TYPE_AUDIO -> audios.add(opt)
                }
            }
        }
        subtitleOptions = subs
        audioTrackOptions = audios
    }

    // Load media item (with optional external subtitle) and seek to saved resume position
    LaunchedEffect(video.uriString, externalSubtitleUri) {
        val mediaBuilder = MediaItem.Builder().setUri(Uri.parse(video.uriString))
        externalSubtitleUri?.let { subUri ->
            val mime = when {
                subUri.toString().endsWith(".vtt", ignoreCase = true) -> MimeTypes.TEXT_VTT
                subUri.toString().endsWith(".ass", ignoreCase = true) -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
            val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                .setMimeType(mime)
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            mediaBuilder.setSubtitleConfigurations(listOf(subConfig))
        }

        val resumeTarget = if (externalSubtitleUri != null) {
            exoPlayer.currentPosition.coerceAtLeast(0L)
        } else if (savedPositionMs > 1500L && (video.durationMs <= 0L || savedPositionMs < video.durationMs - 3000L)) {
            savedPositionMs
        } else {
            0L
        }

        exoPlayer.setMediaItem(mediaBuilder.build(), resumeTarget)
        exoPlayer.setPlaybackSpeed(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Player listener & lifecycle cleanup
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    onSavePosition(video.uriString, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(video.durationMs))
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    totalDurationMs = exoPlayer.duration
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSavePosition(video.uriString, 0L, totalDurationMs)
                    when (loopMode) {
                        VideoLoopMode.LOOP_ONE -> {
                            exoPlayer.seekTo(0L)
                            exoPlayer.playWhenReady = true
                        }
                        VideoLoopMode.REPEAT_ALL -> {
                            val idx = playlist.indexOfFirst { it.uriString == video.uriString }
                            if (playlist.isNotEmpty()) {
                                val nextIdx = if (idx in 0 until playlist.lastIndex) idx + 1 else 0
                                onSelectVideo(playlist[nextIdx])
                            }
                        }
                        VideoLoopMode.OFF -> {
                            val idx = playlist.indexOfFirst { it.uriString == video.uriString }
                            if (idx in 0 until playlist.lastIndex) {
                                onSelectVideo(playlist[idx + 1])
                            }
                        }
                    }
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onTracksChanged(tracks: Tracks) {
                extractTrackOptions(tracks)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSavePosition(
                video.uriString,
                exoPlayer.currentPosition,
                exoPlayer.duration.coerceAtLeast(video.durationMs),
            )
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Poll progress & periodically save playback position
    LaunchedEffect(exoPlayer, video.uriString) {
        var tick = 0
        while (true) {
            if (!isScrubbing) {
                currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.duration > 0L) {
                    totalDurationMs = exoPlayer.duration
                }
            }
            if (tick % 4 == 0 && exoPlayer.isPlaying) {
                onSavePosition(video.uriString, exoPlayer.currentPosition, totalDurationMs)
            }
            tick++
            delay(500L)
        }
    }

    // Auto-hide overlay controls after 3.5s when playing
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(3600L)
            showControls = false
        }
    }

    // Clear temporary HUD indicator
    LaunchedEffect(hudLabel) {
        if (hudLabel != null) {
            delay(1400L)
            hudLabel = null
        }
    }

    LaunchedEffect(doubleTapHint) {
        if (doubleTapHint != null) {
            delay(900L)
            doubleTapHint = null
        }
    }

    LaunchedEffect(resumedBannerText) {
        if (resumedBannerText != null) {
            delay(4000L)
            resumedBannerText = null
        }
    }

    // Sync loop mode to ExoPlayer
    LaunchedEffect(exoPlayer, loopMode) {
        exoPlayer.repeatMode = when (loopMode) {
            VideoLoopMode.LOOP_ONE -> Player.REPEAT_MODE_ONE
            VideoLoopMode.REPEAT_ALL -> Player.REPEAT_MODE_OFF // handled explicitly via playlist index wrap
            VideoLoopMode.OFF -> Player.REPEAT_MODE_OFF
        }
    }

    // Keep screen on & preserve window brightness independently of fullscreen/orientation toggles
    DisposableEffect(activity) {
        val window = activity?.window
        val initialBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = initialBrightness
                window.attributes = lp
            }
        }
    }

    // Apply selected brightness mode/level whenever changed (without touching system brightness setting)
    LaunchedEffect(activity, brightnessMode, brightnessFraction) {
        val window = activity?.window ?: return@LaunchedEffect
        val lp = window.attributes
        lp.screenBrightness = when (brightnessMode) {
            VideoBrightnessMode.AUTO -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            VideoBrightnessMode.FULL -> 1.0f
            VideoBrightnessMode.MANUAL -> brightnessFraction.coerceIn(0.05f, 1.0f)
        }
        window.attributes = lp
    }

    // Handle fullscreen system bars & orientation cleanly (NEVER resets window brightness!)
    DisposableEffect(isFullscreen, isLandscape) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        onDispose {
            val w = activity?.window
            if (w != null) {
                WindowCompat.getInsetsController(w, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler {
        if (isControlsLocked) {
            isControlsLocked = false
            showControls = true
        } else {
            onSavePosition(video.uriString, exoPlayer.currentPosition, totalDurationMs)
            onBackClick()
        }
    }

    val currentIndex = playlist.indexOfFirst { it.uriString == video.uriString }
    val hasPrev = currentIndex > 0
    val hasNext = currentIndex in 0 until playlist.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("video_player_screen"),
    ) {
        // Real Media3 Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { playerView ->
                playerView.player = exoPlayer
                playerView.keepScreenOn = true
                playerView.resizeMode = when (resizeMode) {
                    VideoResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    VideoResizeMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    VideoResizeMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        if (!hasRenderedFirstFrame) {
            AuvoraFallbackArtworkImage(
                drawableRes = R.drawable.img_fallback_video,
                contentDescription = video.title,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("video_player_fallback_artwork"),
            )
        }

        // Gesture layer: disabled while locked or in PiP
        if (!isInPipMode) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(video.uriString, isControlsLocked) {
                        detectTapGestures(
                            onTap = {
                                if (!isControlsLocked) {
                                    showControls = !showControls
                                }
                            },
                            onDoubleTap = { offset ->
                                if (isControlsLocked) return@detectTapGestures
                                val isLeft = offset.x < size.width / 2f
                                if (isLeft) {
                                    val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                    exoPlayer.seekTo(target)
                                    doubleTapHint = "↺ -10s"
                                } else {
                                    val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(totalDurationMs)
                                    exoPlayer.seekTo(target)
                                    doubleTapHint = "+10s ↻"
                                }
                            },
                        )
                    },
            ) {
                // Left half vertical drag = Screen Brightness
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .pointerInput(activity, isControlsLocked) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (isControlsLocked) return@detectVerticalDragGestures
                                val delta = -dragAmount / size.height.coerceAtLeast(1)
                                val updated = (brightnessFraction + delta).coerceIn(0.05f, 1f)
                                brightnessMode = VideoBrightnessMode.MANUAL
                                brightnessFraction = updated
                                hudLabel = "Brightness ${(updated * 100).toInt()}%"
                            }
                        },
                )
                // Right half vertical drag = Media Volume
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .pointerInput(audioManager, isControlsLocked) {
                            detectVerticalDragGestures { _, dragAmount ->
                                if (isControlsLocked) return@detectVerticalDragGestures
                                val delta = -dragAmount / size.height.coerceAtLeast(1)
                                val updated = (volumeFraction + delta).coerceIn(0f, 1f)
                                volumeFraction = updated
                                audioManager?.setStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    (updated * maxVolume).toInt().coerceIn(0, maxVolume),
                                    0,
                                )
                                hudLabel = "Volume ${(updated * 100).toInt()}%"
                            }
                        },
                )
            }
        }

        // Floating Unlock button when Screen Lock is enabled
        if (isControlsLocked && !isInPipMode) {
            Surface(
                onClick = {
                    isControlsLocked = false
                    showControls = true
                },
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
                    .border(1.dp, cs.primary.copy(alpha = 0.75f), RoundedCornerShape(50))
                    .testTag("video_unlock_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = "Unlock screen", tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unlock", style = MaterialTheme.typography.labelLarge.copy(color = Color.White))
                }
            }
        }

        // Player Controls Overlay
        AnimatedVisibility(
            visible = showControls && !isControlsLocked && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.85f),
                            0.35f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.92f),
                        )
                    )
                    .then(
                        if (!isFullscreen) {
                            Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        } else {
                            Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        }
                    ),
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            onSavePosition(video.uriString, exoPlayer.currentPosition, totalDurationMs)
                            onBackClick()
                        },
                        modifier = Modifier.testTag("video_player_back"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${video.resolutionLabel} • ${video.folderName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite video",
                            tint = if (isFavorite) cs.primary else Color.White,
                        )
                    }
                    IconButton(
                        onClick = { onPlayAsAudio(video) },
                        modifier = Modifier.testTag("video_play_as_audio_button"),
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = "Play as Audio", tint = Color.White)
                    }
                    IconButton(
                        onClick = { showTracksSheet = true },
                        modifier = Modifier.testTag("video_tracks_button"),
                    ) {
                        Icon(Icons.Filled.Subtitles, contentDescription = "Subtitles and Audio", tint = Color.White)
                    }
                    IconButton(
                        onClick = { showDisplayAudioSheet = true },
                        modifier = Modifier.testTag("video_brightness_volume_button"),
                    ) {
                        Icon(Icons.Filled.BrightnessHigh, contentDescription = "Brightness and Volume", tint = Color.White)
                    }
                }

                // Center Transport Controls: Prev | -10s | Play/Pause | +10s | Next
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { if (hasPrev) onSelectVideo(playlist[currentIndex - 1]) },
                        enabled = hasPrev,
                        modifier = Modifier.testTag("video_prev_button"),
                    ) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous video",
                            tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier.testTag("video_rewind_button"),
                    ) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White, modifier = Modifier.size(32.dp))
                    }

                    Surface(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        shape = CircleShape,
                        color = cs.primary,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .size(66.dp)
                            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            .testTag("video_play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play or pause video",
                                tint = cs.onPrimary,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(totalDurationMs)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier.testTag("video_forward_button"),
                    ) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(32.dp))
                    }

                    IconButton(
                        onClick = { if (hasNext) onSelectVideo(playlist[currentIndex + 1]) },
                        enabled = hasNext,
                        modifier = Modifier.testTag("video_next_button"),
                    ) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next video",
                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                // Bottom Timeline + Action Pills
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    val displayPos = if (isScrubbing) scrubPosMs.toLong() else currentPositionMs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(formatVideoDuration(displayPos), style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Text(formatVideoDuration(totalDurationMs), style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.78f)))
                    }

                    Slider(
                        value = displayPos.toFloat().coerceIn(0f, totalDurationMs.toFloat().coerceAtLeast(1f)),
                        onValueChange = {
                            isScrubbing = true
                            scrubPosMs = it
                        },
                        onValueChangeFinished = {
                            isScrubbing = false
                            exoPlayer.seekTo(scrubPosMs.toLong())
                            currentPositionMs = scrubPosMs.toLong()
                        },
                        valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = cs.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_seek_bar"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlayerMiniChip(
                                icon = Icons.Filled.Speed,
                                label = "${playbackSpeed}x",
                                onClick = { showSpeedSheet = true },
                                modifier = Modifier.testTag("video_speed_button"),
                            )
                            PlayerMiniChip(
                                icon = Icons.Filled.AspectRatio,
                                label = resizeMode.label,
                                onClick = {
                                    resizeMode = when (resizeMode) {
                                        VideoResizeMode.FIT -> VideoResizeMode.ZOOM
                                        VideoResizeMode.ZOOM -> VideoResizeMode.FILL
                                        VideoResizeMode.FILL -> VideoResizeMode.FIT
                                    }
                                },
                                modifier = Modifier.testTag("video_resize_button"),
                            )
                            PlayerMiniChip(
                                icon = if (loopMode == VideoLoopMode.LOOP_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                                label = loopMode.label,
                                onClick = {
                                    loopMode = when (loopMode) {
                                        VideoLoopMode.OFF -> VideoLoopMode.LOOP_ONE
                                        VideoLoopMode.LOOP_ONE -> VideoLoopMode.REPEAT_ALL
                                        VideoLoopMode.REPEAT_ALL -> VideoLoopMode.OFF
                                    }
                                },
                                modifier = Modifier.testTag("video_loop_button"),
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    isControlsLocked = true
                                    showControls = false
                                },
                                modifier = Modifier.testTag("video_lock_button"),
                            ) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Lock screen controls",
                                    tint = Color.White,
                                )
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                IconButton(
                                    onClick = {
                                        val act = activity ?: return@IconButton
                                        val rawRatio = if (video.width > 0 && video.height > 0) {
                                            video.width.toFloat() / video.height.toFloat()
                                        } else {
                                            16f / 9f
                                        }
                                        val safeRatio = rawRatio.coerceIn(0.45f, 2.35f)
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational((safeRatio * 1000).toInt(), 1000))
                                            .build()
                                        runCatching { act.enterPictureInPictureMode(params) }
                                    },
                                    modifier = Modifier.testTag("video_pip_button"),
                                ) {
                                    Icon(
                                        Icons.Filled.PictureInPictureAlt,
                                        contentDescription = "Picture in Picture",
                                        tint = Color.White,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isLandscape = !isLandscape },
                                modifier = Modifier.testTag("video_rotate_button"),
                            ) {
                                Icon(
                                    Icons.Filled.ScreenRotation,
                                    contentDescription = "Toggle portrait and landscape",
                                    tint = if (isLandscape) cs.primary else Color.White,
                                )
                            }
                            IconButton(
                                onClick = { isFullscreen = !isFullscreen },
                                modifier = Modifier.testTag("video_fullscreen_button"),
                            ) {
                                Icon(
                                    if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                    contentDescription = "Toggle fullscreen",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Resume Notification Chip
        resumedBannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 68.dp)
                    .border(0.75.dp, cs.primary.copy(alpha = 0.65f), RoundedCornerShape(50)),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(msg, style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
                    TextButton(
                        onClick = {
                            exoPlayer.seekTo(0L)
                            currentPositionMs = 0L
                            resumedBannerText = null
                        },
                    ) {
                        Text("Restart", color = cs.secondary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Gesture Feedback HUD (Brightness / Volume / Double-Tap Skip)
        val activeToast = hudLabel ?: doubleTapHint
        if (activeToast != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(0.75.dp, cs.primary.copy(alpha = 0.7f), RoundedCornerShape(50)),
            ) {
                Text(
                    text = activeToast,
                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }
    }

    // Playback Speed Bottom Sheet (0.25x..2.0x)
    if (showSpeedSheet) {
        val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = cs.surfaceContainerLow,
            contentColor = cs.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    speeds.forEach { sp ->
                        SonoraFilterPill(
                            label = "${sp}x",
                            selected = playbackSpeed == sp,
                            onClick = {
                                playbackSpeed = sp
                                exoPlayer.setPlaybackSpeed(sp)
                                onSaveSpeed(sp)
                                showSpeedSheet = false
                            },
                            modifier = Modifier.testTag("video_speed_option_$sp"),
                        )
                    }
                }
            }
        }
    }

    // Brightness & Volume Sheet (with Auto / Manual / Full modes)
    if (showDisplayAudioSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDisplayAudioSheet = false },
            containerColor = cs.surfaceContainerLow,
            contentColor = cs.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Brightness & Volume", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                Text("Brightness Mode (Screen Stays On)", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoBrightnessMode.entries.forEach { mode ->
                        SonoraFilterPill(
                            label = mode.label,
                            selected = brightnessMode == mode,
                            onClick = {
                                brightnessMode = mode
                                if (mode == VideoBrightnessMode.FULL) {
                                    brightnessFraction = 1.0f
                                }
                            },
                            modifier = Modifier.testTag("video_brightness_mode_${mode.name}"),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BrightnessHigh, contentDescription = null, tint = cs.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = if (brightnessMode == VideoBrightnessMode.FULL) 1f else brightnessFraction,
                        onValueChange = { updated ->
                            brightnessMode = VideoBrightnessMode.MANUAL
                            brightnessFraction = updated
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = cs.primary,
                            activeTrackColor = cs.primary,
                            inactiveTrackColor = cs.outlineVariant,
                        ),
                        modifier = Modifier.weight(1f).testTag("video_brightness_slider"),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when (brightnessMode) {
                            VideoBrightnessMode.AUTO -> "Auto"
                            VideoBrightnessMode.FULL -> "100%"
                            VideoBrightnessMode.MANUAL -> "${(brightnessFraction * 100).toInt()}%"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = cs.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = volumeFraction,
                        onValueChange = { updated ->
                            volumeFraction = updated
                            audioManager?.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                (updated * maxVolume).toInt().coerceIn(0, maxVolume),
                                0,
                            )
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = cs.primary,
                            activeTrackColor = cs.primary,
                            inactiveTrackColor = cs.outlineVariant,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("${(volumeFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
            }
        }
    }

    // Subtitles & Audio Tracks Sheet
    if (showTracksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTracksSheet = false },
            containerColor = cs.surfaceContainerLow,
            contentColor = cs.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Subtitles & Audio", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    TextButton(onClick = { subtitlePicker.launch(arrayOf("*/*")) }) {
                        Text("+ Load .SRT / .VTT", color = cs.primary)
                    }
                }

                Text("Subtitles", style = MaterialTheme.typography.titleSmall.copy(color = cs.primary))
                if (subtitleOptions.isEmpty()) {
                    Text("No embedded subtitle tracks in this video. Tap '+ Load .SRT / .VTT' to attach one.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceVariant)
                            .clickable {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                                showTracksSheet = false
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Off", style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                        if (subtitleOptions.none { it.isSelected }) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary)
                        }
                    }
                    subtitleOptions.forEach { opt ->
                        TrackSelectRow(
                            icon = Icons.Filled.Subtitles,
                            label = opt.label,
                            selected = opt.isSelected,
                            onClick = {
                                val group = exoPlayer.currentTracks.groups.getOrNull(opt.groupIndex)?.mediaTrackGroup
                                if (group != null) {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(TrackSelectionOverride(group, opt.trackIndex))
                                        .build()
                                }
                                showTracksSheet = false
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("Audio Tracks", style = MaterialTheme.typography.titleSmall.copy(color = cs.primary))
                if (audioTrackOptions.isEmpty()) {
                    Text("Default Audio Stream", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } else {
                    audioTrackOptions.forEach { opt ->
                        TrackSelectRow(
                            icon = Icons.Filled.Audiotrack,
                            label = opt.label,
                            selected = opt.isSelected,
                            onClick = {
                                val group = exoPlayer.currentTracks.groups.getOrNull(opt.groupIndex)?.mediaTrackGroup
                                if (group != null) {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setOverrideForType(TrackSelectionOverride(group, opt.trackIndex))
                                        .build()
                                }
                                showTracksSheet = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerMiniChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.72f),
        modifier = modifier
            .height(36.dp)
            .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = Color.White))
        }
    }
}

@Composable
private fun TrackSelectRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant)
            .border(0.75.dp, if (selected) cs.primary else cs.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) cs.primary else cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary)
    }
}
