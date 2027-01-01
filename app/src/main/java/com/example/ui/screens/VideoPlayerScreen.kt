package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.OrientationEventListener
import android.view.TextureView
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.example.R
import com.example.media.AuvoraEqualizerManager
import com.example.media.AuvoraPlaybackService
import com.example.media.FloatingVideoService
import com.example.media.MediaExportResult
import com.example.media.MediaPlaybackFactory
import com.example.media.SubtitleParserHelper
import com.example.media.TimedSubtitleCue
import com.example.media.VideoAudioSessionBridge
import com.example.media.VideoCapabilities
import com.example.media.VideoMediaProcessor
import com.example.media.VideoRotationHelper
import com.example.model.AudioEqualizerSettings
import com.example.model.EqPreset
import com.example.model.LocalVideo
import com.example.model.SUPPORTED_VIDEO_SPEEDS
import com.example.model.SubtitleColorOption
import com.example.model.SubtitlePositionOption
import com.example.model.SubtitleSizeOption
import com.example.model.VideoBrightnessMode
import com.example.model.VideoLoopMode
import com.example.model.VideoOrientationMode
import com.example.model.VideoPlayerSettings
import com.example.model.VideoPlaylist
import com.example.model.VideoResizeMode
import com.example.model.VideoSubtitleConfig
import com.example.model.VideoTrackOption
import com.example.model.formatVideoDuration
import kotlin.math.roundToInt
import com.example.ui.components.AuvoraFallbackArtworkImage
import com.example.ui.components.EqualizerSheet
import com.example.ui.components.SonoraFilterPill
import com.example.widget.AuvoraPlaybackWidgetProvider
import com.example.widget.AuvoraWidgetActionDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val NeonViolet = Color(0xFF8B5CF6)
private val NeonVioletBright = Color(0xFFA78BFA)
private val AmoledPanel = Color(0xFF0E091A)
private val AmoledSheet = Color(0xFF130B22)
private val DangerRed = Color(0xFFEF4444)
private val TutorialGreen = Color(0xFF22C55E)
private val TutorialGreenLabel = Color(0xFF4ADE80)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

enum class VideoSleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    FIFTEEN("15 minutes", 15),
    THIRTY("30 minutes", 30),
    FORTY_FIVE("45 minutes", 45),
    SIXTY("60 minutes", 60),
    END_OF_VIDEO("End of video", 0),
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
    playerSettings: VideoPlayerSettings = VideoPlayerSettings(defaultSpeed = initialSpeed),
    videoPlaylists: List<VideoPlaylist> = emptyList(),
    isPinnedToHome: Boolean = false,
    onBackClick: () -> Unit,
    onSelectVideo: (LocalVideo) -> Unit,
    onToggleFavorite: () -> Unit,
    onSavePosition: (uriString: String, positionMs: Long, durationMs: Long) -> Unit,
    onSaveSpeed: (Float) -> Unit,
    onPauseMusicPlayback: () -> Unit,
    onPlayAsAudio: (LocalVideo) -> Unit = {},
    onOpenEditor: (LocalVideo) -> Unit = {},
    onOpenVideoToAudio: (LocalVideo) -> Unit = {},
    onTogglePinToHome: (LocalVideo) -> Unit = {},
    onAddVideoToPlaylist: (videoUri: String, playlistId: String) -> Unit = { _, _ -> },
    onDeleteVideo: (LocalVideo) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onUpdatePlayerSettings: ((VideoPlayerSettings) -> VideoPlayerSettings) -> Unit = {},
    subtitleConfig: VideoSubtitleConfig? = null,
    onSaveSubtitleConfig: (VideoSubtitleConfig) -> Unit = {},
    eqSettings: AudioEqualizerSettings = AudioEqualizerSettings(),
    onToggleEqEnabled: (Boolean) -> Unit = {},
    onSelectEqPreset: (EqPreset) -> Unit = {},
    onUpdateEqBand: (Int, Float) -> Unit = { _, _ -> },
    onUpdateBassBoost: (Float) -> Unit = {},
    onResetEq: () -> Unit = {},
    hasSeenGestureTutorial: Boolean = true,
    onMarkGestureTutorialSeen: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val hdrInfo = remember(context, view) { VideoCapabilities.inspectHdrCapabilities(context, view) }
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }

    var isFullscreen by remember { mutableStateOf(true) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var orientationMode by remember(playerSettings.autoRotationEnabled) {
        mutableStateOf(
            if (playerSettings.autoRotationEnabled) VideoOrientationMode.AUTO else VideoOrientationMode.PORTRAIT_LOCK,
        )
    }
    var sensorDetectedLandscape by remember { mutableStateOf(false) }
    var videoPixelWidth by remember(video.uriString) {
        mutableIntStateOf(video.width.takeIf { it > 0 } ?: 16)
    }
    var videoPixelHeight by remember(video.uriString) {
        mutableIntStateOf(video.height.takeIf { it > 0 } ?: 9)
    }
    var subtitleCues by remember(video.uriString) { mutableStateOf<List<Cue>>(emptyList()) }
    var showControls by remember { mutableStateOf(true) }
    var isControlsLocked by remember { mutableStateOf(false) }
    var resizeMode by remember(playerSettings.defaultAspectRatio) { mutableStateOf(playerSettings.defaultAspectRatio) }
    var loopMode by remember { mutableStateOf(VideoLoopMode.OFF) }
    var playbackSpeed by remember(initialSpeed) { mutableFloatStateOf(initialSpeed) }
    var keepScreenOn by remember(playerSettings.keepScreenOn) { mutableStateOf(playerSettings.keepScreenOn) }

    var isPlaying by remember { mutableStateOf(true) }
    var hasRenderedFirstFrame by remember(video.uriString) { mutableStateOf(false) }
    var currentPositionMs by remember(video.uriString) {
        mutableLongStateOf(if (playerSettings.resumePlaybackEnabled) savedPositionMs else 0L)
    }
    var totalDurationMs by remember(video.uriString) { mutableLongStateOf(video.durationMs.coerceAtLeast(1L)) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosMs by remember { mutableFloatStateOf(0f) }
    var playbackErrorMessage by remember(video.uriString) { mutableStateOf<String?>(null) }

    var resumedBannerText by remember(video.uriString) {
        mutableStateOf(
            if (playerSettings.resumePlaybackEnabled &&
                savedPositionMs > 1500L &&
                (video.durationMs <= 0L || savedPositionMs < video.durationMs - 2500L)
            ) {
                "Continue from ${formatVideoDuration(savedPositionMs)}?"
            } else null,
        )
    }

    // Sheet, Dialog & Background Audio Visibility State
    val scope = rememberCoroutineScope()
    var showMoreOptionsSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showAspectSheet by remember { mutableStateOf(false) }
    var showRotationSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var videoSleepTimer by remember { mutableStateOf(VideoSleepTimerOption.OFF) }
    var sleepRemainingSeconds by remember { mutableStateOf<Int?>(null) }
    var abRepeatStartMs by remember(video.uriString) { mutableStateOf<Long?>(null) }
    var abRepeatEndMs by remember(video.uriString) { mutableStateOf<Long?>(null) }
    var showAbRepeatBar by remember(video.uriString) { mutableStateOf(false) }
    var isAudioOnlyMode by remember { mutableStateOf(false) }
    var isSavingMp3 by remember { mutableStateOf(false) }
    var mp3Progress by remember { mutableFloatStateOf(0f) }
    var mp3StatusLabel by remember { mutableStateOf("Converting to MP3…") }
    var mp3SaveResult by remember(video.uriString) { mutableStateOf<MediaExportResult?>(null) }
    var mp3SaveJob by remember { mutableStateOf<Job?>(null) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }

    var hasLocalSubtitleEdit by remember(video.uriString) { mutableStateOf(false) }
    var externalSubtitleUri by remember(video.uriString) {
        mutableStateOf(subtitleConfig?.externalSubtitleUriString?.let { runCatching { Uri.parse(it) }.getOrNull() })
    }
    var externalSubtitleName by remember(video.uriString) {
        mutableStateOf(subtitleConfig?.externalSubtitleName)
    }
    var parsedExternalCues by remember(video.uriString) { mutableStateOf<List<TimedSubtitleCue>>(emptyList()) }
    var subtitlesEnabled by remember(video.uriString) { mutableStateOf(subtitleConfig?.enabled ?: true) }
    var subtitleTimingOffsetMs by remember(video.uriString) { mutableLongStateOf(subtitleConfig?.timingOffsetMs ?: 0L) }
    var subSizeOverride by remember(video.uriString) { mutableStateOf(subtitleConfig?.sizeOption) }
    var subColorOverride by remember(video.uriString) { mutableStateOf(subtitleConfig?.colorOption) }
    var subPosOverride by remember(video.uriString) { mutableStateOf(subtitleConfig?.positionOption) }

    LaunchedEffect(video.uriString, subtitleConfig) {
        if (subtitleConfig != null && !hasLocalSubtitleEdit) {
            externalSubtitleUri = subtitleConfig.externalSubtitleUriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
            externalSubtitleName = subtitleConfig.externalSubtitleName
            subtitlesEnabled = subtitleConfig.enabled
            subtitleTimingOffsetMs = subtitleConfig.timingOffsetMs
            subSizeOverride = subtitleConfig.sizeOption
            subColorOverride = subtitleConfig.colorOption
            subPosOverride = subtitleConfig.positionOption
        }
    }

    fun persistSubtitleConfig(
        extUri: Uri? = externalSubtitleUri,
        extName: String? = externalSubtitleName,
        enabled: Boolean = subtitlesEnabled,
        timingMs: Long = subtitleTimingOffsetMs,
        sizeOpt: SubtitleSizeOption? = subSizeOverride,
        colorOpt: SubtitleColorOption? = subColorOverride,
        posOpt: SubtitlePositionOption? = subPosOverride,
    ) {
        hasLocalSubtitleEdit = true
        onSaveSubtitleConfig(
            VideoSubtitleConfig(
                videoUriString = video.uriString,
                externalSubtitleUriString = extUri?.toString(),
                externalSubtitleName = extName,
                enabled = enabled,
                timingOffsetMs = timingMs,
                sizeOption = sizeOpt,
                colorOption = colorOpt,
                positionOption = posOpt,
            ),
        )
    }

    LaunchedEffect(video.uriString, externalSubtitleUri) {
        val extUri = externalSubtitleUri
        if (extUri == null) {
            parsedExternalCues = emptyList()
        } else {
            val (name, cues) = withContext(Dispatchers.IO) {
                SubtitleParserHelper.loadAndParseSubtitles(context, extUri)
            }
            parsedExternalCues = cues
            if (!name.isNullOrBlank() && externalSubtitleName != name) {
                externalSubtitleName = name
                persistSubtitleConfig(extUri = extUri, extName = name)
            }
        }
    }

    val seekMs = (playerSettings.seekDurationSeconds.coerceIn(5, 30) * 1000L)

    // Brightness & Volume state
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        val currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2)
        mutableFloatStateOf((currentVol.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f))
    }
    var brightnessMode by remember { mutableStateOf(VideoBrightnessMode.MANUAL) }
    var brightnessFraction by remember {
        val currentAttr = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (currentAttr in 0f..1f) currentAttr else 0.80f)
    }
    var hudLabel by remember { mutableStateOf<String?>(null) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }
    var doubleTapIsLeft by remember { mutableStateOf(false) }

    // First-time gesture tutorial & 4 sequential tooltip bubbles (0 = off, 1 = screen 1, 2 = screen 2, 3..6 = tooltips 1/4..4/4)
    var tutorialStep by remember { mutableIntStateOf(if (!hasSeenGestureTutorial) 1 else 0) }
    var userProgressedPastScreen2 by remember { mutableStateOf(false) }
    var containerBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var pipButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var speedButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var lockButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var headphoneButtonBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(hasSeenGestureTutorial) {
        if (hasSeenGestureTutorial && !userProgressedPastScreen2 && tutorialStep in 1..2) {
            tutorialStep = 0
        } else if (!hasSeenGestureTutorial && tutorialStep == 0 && !userProgressedPastScreen2) {
            tutorialStep = 1
        }
    }

    LaunchedEffect(tutorialStep) {
        if (tutorialStep in 3..6) {
            isControlsLocked = false
            showControls = true
        }
    }

    var subtitleOptions by remember { mutableStateOf<List<VideoTrackOption>>(emptyList()) }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val fallbackName = uri.lastPathSegment?.substringAfterLast('/')
            externalSubtitleUri = uri
            externalSubtitleName = fallbackName
            subtitlesEnabled = true
            persistSubtitleConfig(extUri = uri, extName = fallbackName, enabled = true)
        }
    }

    // Pause AUVORA music player when opening local video player
    LaunchedEffect(video.uriString) {
        onPauseMusicPlayback()
    }

    val exoPlayer = remember {
        MediaPlaybackFactory.createExoPlayer(
            context = context,
            audioUsage = C.USAGE_MEDIA,
            audioContentType = C.AUDIO_CONTENT_TYPE_MOVIE,
            handleAudioFocus = true,
            handleAudioBecomingNoisy = true,
        ).apply {
            playWhenReady = true
        }
    }

    var videoAudioSessionId by remember(exoPlayer) { mutableIntStateOf(exoPlayer.audioSessionId) }

    LaunchedEffect(videoAudioSessionId, eqSettings) {
        AuvoraEqualizerManager.attachSession(videoAudioSessionId, eqSettings)
    }

    fun extractTrackOptions(tracks: Tracks) {
        val subs = mutableListOf<VideoTrackOption>()
        tracks.groups.forEachIndexed { groupIdx, group ->
            if (group.type == C.TRACK_TYPE_TEXT) {
                for (trackIdx in 0 until group.length) {
                    val format = group.getTrackFormat(trackIdx)
                    val lang = format.language
                    val displayLang = lang?.let { Locale.forLanguageTag(it).displayLanguage }
                        ?.takeIf { it.isNotBlank() }
                    val rawLabel = format.label ?: displayLang ?: "Subtitle ${trackIdx + 1}"
                    subs.add(
                        VideoTrackOption(
                            groupIndex = groupIdx,
                            trackIndex = trackIdx,
                            label = rawLabel,
                            language = lang,
                            isSelected = group.isTrackSelected(trackIdx),
                            isSupported = group.isTrackSupported(trackIdx),
                        ),
                    )
                }
            }
        }
        subtitleOptions = subs
    }

    // Load media item (preserving metadata for lock-screen & notification controls; switching audio/video or external subs never reloads)
    LaunchedEffect(video.uriString) {
        playbackErrorMessage = null
        val displayTitle = video.title.ifBlank { video.displayName }
        val mediaBuilder = MediaItem.Builder()
            .setUri(Uri.parse(video.uriString))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(displayTitle)
                    .setDisplayTitle(displayTitle)
                    .setArtist(video.folderName.ifBlank { "AUVORA" })
                    .build(),
            )

        val resumeTarget = when {
            playerSettings.resumePlaybackEnabled &&
                savedPositionMs > 1500L &&
                (video.durationMs <= 0L || savedPositionMs < video.durationMs - 3000L) ->
                savedPositionMs
            else -> 0L
        }

        runCatching {
            exoPlayer.setMediaItem(mediaBuilder.build(), resumeTarget)
            exoPlayer.setPlaybackSpeed(playbackSpeed.coerceIn(0.25f, 4.0f))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }.onFailure { err ->
            playbackErrorMessage = err.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to open \"${video.displayName.ifBlank { video.title }}\". This video format isn't supported or the file is damaged."
            isPlaying = false
        }
    }

    // Player listener & lifecycle cleanup
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) {
                    onSavePosition(
                        video.uriString,
                        exoPlayer.currentPosition,
                        exoPlayer.duration.coerceAtLeast(video.durationMs),
                    )
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    totalDurationMs = exoPlayer.duration
                    playbackErrorMessage = null
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSavePosition(video.uriString, 0L, totalDurationMs)
                    if (videoSleepTimer == VideoSleepTimerOption.END_OF_VIDEO) {
                        scope.launch {
                            listOf(0.75f, 0.50f, 0.25f, 0.08f, 0.0f).forEach { vol ->
                                runCatching { exoPlayer.volume = vol }
                                delay(220L)
                            }
                            runCatching {
                                exoPlayer.pause()
                                exoPlayer.volume = 1.0f
                            }
                            isPlaying = false
                            videoSleepTimer = VideoSleepTimerOption.OFF
                            sleepRemainingSeconds = null
                            hudLabel = "Sleep timer paused video"
                        }
                        return
                    }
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

            override fun onPlayerError(error: PlaybackException) {
                playbackErrorMessage = MediaPlaybackFactory.friendlyPlaybackErrorMessage(
                    error = error,
                    mediaLabel = video.displayName.ifBlank { video.title },
                    isVideo = true,
                )
                isPlaying = false
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val sarAdjustedW = (videoSize.width * videoSize.pixelWidthHeightRatio)
                        .roundToInt()
                        .coerceAtLeast(1)
                    videoPixelWidth = sarAdjustedW
                    videoPixelHeight = videoSize.height.coerceAtLeast(1)
                }
            }

            override fun onCues(cueGroup: CueGroup) {
                subtitleCues = cueGroup.cues
            }

            override fun onTracksChanged(tracks: Tracks) {
                extractTrackOptions(tracks)
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (videoAudioSessionId != C.AUDIO_SESSION_ID_UNSET && videoAudioSessionId != audioSessionId) {
                    AuvoraEqualizerManager.detachSession(videoAudioSessionId)
                }
                videoAudioSessionId = audioSessionId
                AuvoraEqualizerManager.attachSession(audioSessionId, eqSettings)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            mp3SaveJob?.cancel()
            AuvoraEqualizerManager.detachSession(videoAudioSessionId)
            VideoAudioSessionBridge.detach(exoPlayer)
            onSavePosition(
                video.uriString,
                exoPlayer.currentPosition,
                exoPlayer.duration.coerceAtLeast(video.durationMs),
            )
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Sleep timer countdown with gentle volume fade-out pause
    LaunchedEffect(videoSleepTimer) {
        val mins = videoSleepTimer.minutes
        if (mins == null || mins <= 0) {
            sleepRemainingSeconds = null
            return@LaunchedEffect
        }
        var remaining = mins * 60
        sleepRemainingSeconds = remaining
        while (remaining > 0) {
            delay(1000L)
            remaining -= 1
            sleepRemainingSeconds = remaining
        }
        listOf(0.75f, 0.50f, 0.25f, 0.08f, 0.0f).forEach { vol ->
            runCatching { exoPlayer.volume = vol }
            delay(220L)
        }
        runCatching {
            exoPlayer.pause()
            exoPlayer.volume = 1.0f
        }
        isPlaying = false
        videoSleepTimer = VideoSleepTimerOption.OFF
        sleepRemainingSeconds = null
        hudLabel = "Sleep timer paused video"
    }

    // Poll progress, enforce A-B Repeat loop, & periodically save playback position
    LaunchedEffect(exoPlayer, video.uriString) {
        var tick = 0
        while (true) {
            if (!isScrubbing) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (exoPlayer.duration > 0L) {
                    totalDurationMs = exoPlayer.duration
                }
                val aMs = abRepeatStartMs
                val bMs = abRepeatEndMs
                if (aMs != null && bMs != null && bMs > aMs && pos >= bMs) {
                    exoPlayer.seekTo(aMs)
                    currentPositionMs = aMs
                } else {
                    currentPositionMs = pos
                }
            }
            if (tick % 10 == 0 && exoPlayer.isPlaying) {
                onSavePosition(video.uriString, exoPlayer.currentPosition, totalDurationMs)
            }
            tick++
            delay(200L)
        }
    }

    // Auto-hide overlay controls when playing and no sheet/tutorial/audio-only mode open
    val anySheetOpen = showMoreOptionsSheet || showSpeedSheet || showAspectSheet ||
        showRotationSheet || showSubtitleSheet || showEqualizerSheet || showSleepTimerSheet ||
        isAudioOnlyMode || showPlaylistSheet ||
        showDeleteConfirm || showOverlayPermissionDialog || tutorialStep > 0
    LaunchedEffect(showControls, isPlaying, anySheetOpen) {
        if (showControls && isPlaying && !anySheetOpen) {
            delay(4200L)
            showControls = false
        }
    }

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
            delay(8000L)
            resumedBannerText = null
        }
    }

    // Sync loop mode
    LaunchedEffect(exoPlayer, loopMode) {
        exoPlayer.repeatMode = when (loopMode) {
            VideoLoopMode.LOOP_ONE -> Player.REPEAT_MODE_ONE
            VideoLoopMode.REPEAT_ALL -> Player.REPEAT_MODE_OFF
            VideoLoopMode.OFF -> Player.REPEAT_MODE_OFF
        }
    }

    // Keep screen on & preserve initial window brightness (never alters system setting)
    DisposableEffect(activity) {
        val window = activity?.window
        val initialBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = initialBrightness
                window.attributes = lp
            }
        }
    }

    LaunchedEffect(activity, keepScreenOn) {
        val window = activity?.window ?: return@LaunchedEffect
        if (keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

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

    // Automatic device orientation detection when Auto Rotate mode is active
    DisposableEffect(context, orientationMode) {
        val listener = if (orientationMode == VideoOrientationMode.AUTO && !isRobolectric) {
            object : OrientationEventListener(context) {
                override fun onOrientationChanged(orientation: Int) {
                    val resolved = VideoRotationHelper.resolveSensorLandscape(orientation, sensorDetectedLandscape)
                    if (resolved != null && resolved != sensorDetectedLandscape) {
                        sensorDetectedLandscape = resolved
                    }
                }
            }.apply {
                if (canDetectOrientation()) enable()
            }
        } else null
        onDispose {
            listener?.disable()
        }
    }

    // Handle fullscreen system bars & orientation lock/auto mode cleanly without recreating ExoPlayer
    DisposableEffect(isFullscreen, orientationMode) {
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
        activity?.requestedOrientation = when (orientationMode) {
            VideoOrientationMode.PORTRAIT_LOCK -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            VideoOrientationMode.LANDSCAPE_LOCK -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            VideoOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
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

    fun enterBackgroundAudioMode() {
        showMoreOptionsSheet = false
        isAudioOnlyMode = true
        mp3SaveResult = null
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()
        VideoAudioSessionBridge.attach(exoPlayer)
        runCatching {
            context.startService(Intent(context, AuvoraPlaybackService::class.java))
        }
    }

    fun exitBackgroundAudioMode() {
        isAudioOnlyMode = false
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .build()
        VideoAudioSessionBridge.detach(exoPlayer)
        showControls = true
    }

    BackHandler {
        when {
            isAudioOnlyMode -> exitBackgroundAudioMode()
            isControlsLocked -> {
                isControlsLocked = false
                showControls = true
            }
            else -> {
                onSavePosition(video.uriString, exoPlayer.currentPosition, totalDurationMs)
                onBackClick()
            }
        }
    }

    val currentIndex = playlist.indexOfFirst { it.uriString == video.uriString }
    val hasPrev = currentIndex > 0
    val hasNext = currentIndex in 0 until playlist.lastIndex

    LaunchedEffect(video.uriString, isPlaying) {
        AuvoraPlaybackWidgetProvider.updateWidgetState(
            context = context,
            title = video.title.ifBlank { video.displayName },
            subtitle = video.folderName.ifBlank { "Video" },
            isPlaying = isPlaying,
            isVideo = true,
        )
    }

    DisposableEffect(exoPlayer, video.uriString, playlist) {
        val unregister = AuvoraWidgetActionDispatcher.registerVideoController(
            onPlayPause = {
                if (exoPlayer.isPlaying || exoPlayer.playWhenReady) {
                    exoPlayer.pause()
                    exoPlayer.playWhenReady = false
                    isPlaying = false
                } else {
                    exoPlayer.playWhenReady = true
                    exoPlayer.play()
                    isPlaying = true
                }
            },
            onNext = {
                if (hasNext) {
                    onSelectVideo(playlist[currentIndex + 1])
                }
            },
            onPrevious = {
                if (exoPlayer.currentPosition > 4000L || !hasPrev) {
                    exoPlayer.seekTo(0L)
                } else {
                    onSelectVideo(playlist[currentIndex - 1])
                }
            },
        )
        onDispose { unregister() }
    }

    fun applyVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        volumeFraction = clamped
        audioManager?.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            (clamped * maxVolume).toInt().coerceIn(0, maxVolume),
            0,
        )
        hudLabel = "Volume ${(clamped * 100).toInt()}%"
    }

    fun applyBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.05f, 1f)
        brightnessMode = VideoBrightnessMode.MANUAL
        brightnessFraction = clamped
        hudLabel = "Brightness ${(clamped * 100).toInt()}%"
    }

    fun launchPip() {
        val act = activity ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playerSettings.pipEnabled) {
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
        }
    }

    fun handleFloatingWindowClick() {
        showMoreOptionsSheet = false
        if (!FloatingVideoService.canDrawOverlays(context)) {
            showOverlayPermissionDialog = true
        } else {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val started = FloatingVideoService.start(
                context = context,
                uriString = video.uriString,
                title = video.title,
                positionMs = pos,
                speed = playbackSpeed,
            )
            if (started) {
                exoPlayer.pause()
                onSavePosition(video.uriString, pos, totalDurationMs)
                onBackClick()
            }
        }
    }

    fun rotateClockwise90() {
        val next = VideoRotationHelper.nextClockwiseRotation(rotationDegrees)
        rotationDegrees = next
        hudLabel = if (next == 0) "Rotation 360° → 0°" else "Rotated ${next}°"
    }

    fun resetRotation() {
        rotationDegrees = 0
        hudLabel = "Rotation Reset (0°)"
    }

    fun applyOrientationMode(mode: VideoOrientationMode) {
        orientationMode = mode
        if (mode == VideoOrientationMode.AUTO) {
            onUpdatePlayerSettings { it.copy(autoRotationEnabled = true) }
        } else if (mode == VideoOrientationMode.PORTRAIT_LOCK) {
            onUpdatePlayerSettings { it.copy(autoRotationEnabled = false) }
        }
        hudLabel = mode.label
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { containerBoundsInRoot = it.boundsInRoot() }
            .testTag("video_player_screen"),
    ) {
        // Aspect-Ratio-Preserving TextureView + 360° Matrix Transform + Live Subtitle Overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("video_surface_container"),
        ) {
            var surfaceSizePx by remember { mutableStateOf(IntSize.Zero) }
            var boundTextureView by remember { mutableStateOf<TextureView?>(null) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { surfaceSizePx = it },
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            keepScreenOn = keepScreenOn
                            isOpaque = false
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    update = { textureView ->
                        textureView.keepScreenOn = keepScreenOn
                        if (boundTextureView !== textureView) {
                            exoPlayer.setVideoTextureView(textureView)
                            boundTextureView = textureView
                        }
                        val vw = if (surfaceSizePx.width > 0) surfaceSizePx.width.toFloat() else textureView.width.toFloat()
                        val vh = if (surfaceSizePx.height > 0) surfaceSizePx.height.toFloat() else textureView.height.toFloat()
                        if (vw > 0f && vh > 0f) {
                            val matrix = VideoRotationHelper.buildTextureTransformMatrix(
                                viewWidth = vw,
                                viewHeight = vh,
                                videoWidth = videoPixelWidth,
                                videoHeight = videoPixelHeight,
                                rotationDegrees = rotationDegrees,
                                resizeMode = resizeMode,
                                outMatrix = Matrix(),
                            )
                            textureView.setTransform(matrix)
                        }
                    },
                    onRelease = { textureView ->
                        exoPlayer.clearVideoTextureView(textureView)
                        if (boundTextureView === textureView) {
                            boundTextureView = null
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                val activeSubSize = subSizeOverride ?: playerSettings.subtitleSize
                val activeSubColor = subColorOverride ?: playerSettings.subtitleColor
                val activeSubPos = subPosOverride ?: playerSettings.subtitlePosition
                val activeCues = when {
                    !subtitlesEnabled -> emptyList()
                    externalSubtitleUri != null -> SubtitleParserHelper.cuesAtPosition(
                        cues = parsedExternalCues,
                        positionMs = currentPositionMs,
                        timingOffsetMs = subtitleTimingOffsetMs,
                    )
                    else -> subtitleCues
                }

                AndroidView(
                    factory = { ctx ->
                        SubtitleView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    update = { subView ->
                        subView.setStyle(
                            CaptionStyleCompat(
                                activeSubColor.argb,
                                AndroidColor.argb(145, 0, 0, 0),
                                AndroidColor.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                                AndroidColor.BLACK,
                                null,
                            ),
                        )
                        subView.setFractionalTextSize(activeSubSize.fractionalSize)
                        subView.setBottomPaddingFraction(activeSubPos.bottomPaddingFraction)
                        subView.setApplyEmbeddedStyles(false)
                        subView.setCues(activeCues)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (!hasRenderedFirstFrame && playbackErrorMessage == null) {
            AuvoraFallbackArtworkImage(
                drawableRes = R.drawable.img_fallback_video,
                contentDescription = video.title,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("video_player_fallback_artwork"),
            )
        }

        // Touch Gesture Layer (single unified Box so taps, double-taps, and left/right vertical swipes never conflict)
        if (!isInPipMode) {
            val latestBrightness by rememberUpdatedState(brightnessFraction)
            val latestVolume by rememberUpdatedState(volumeFraction)
            var dragStartOnLeft by remember { mutableStateOf(true) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("video_gesture_layer")
                    .pointerInput(video.uriString, isControlsLocked, playerSettings.gesturesEnabled, playerSettings.doubleTapSeekEnabled, seekMs) {
                        detectTapGestures(
                            onTap = { offset ->
                                if (!isControlsLocked) {
                                    val isCenterTap = playerSettings.gesturesEnabled &&
                                        offset.x >= size.width * 0.25f &&
                                        offset.x <= size.width * 0.75f &&
                                        offset.y >= size.height * 0.22f &&
                                        offset.y <= size.height * 0.78f
                                    if (isCenterTap) {
                                        val currentlyPlaying = exoPlayer.isPlaying || isPlaying
                                        if (currentlyPlaying) {
                                            exoPlayer.pause()
                                            isPlaying = false
                                            hudLabel = "Paused"
                                        } else {
                                            exoPlayer.play()
                                            isPlaying = true
                                            hudLabel = "Playing"
                                        }
                                        showControls = true
                                    } else {
                                        showControls = !showControls
                                    }
                                }
                            },
                            onDoubleTap = { offset ->
                                if (isControlsLocked || !playerSettings.gesturesEnabled || !playerSettings.doubleTapSeekEnabled) {
                                    return@detectTapGestures
                                }
                                val isLeft = offset.x < size.width / 2f
                                val sec = (seekMs / 1000L).toInt()
                                val basePos = if (exoPlayer.currentPosition > 0L) exoPlayer.currentPosition else currentPositionMs
                                if (isLeft) {
                                    val target = (basePos - seekMs).coerceAtLeast(0L)
                                    exoPlayer.seekTo(target)
                                    currentPositionMs = target
                                    doubleTapIsLeft = true
                                    doubleTapHint = "↺ -${sec}s"
                                } else {
                                    val target = (basePos + seekMs).coerceAtMost(totalDurationMs)
                                    exoPlayer.seekTo(target)
                                    currentPositionMs = target
                                    doubleTapIsLeft = false
                                    doubleTapHint = "+${sec}s ↻"
                                }
                            },
                        )
                    }
                    .pointerInput(activity, audioManager, isControlsLocked, playerSettings.gesturesEnabled, playerSettings.brightnessGestureEnabled, playerSettings.volumeGestureEnabled) {
                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                dragStartOnLeft = startOffset.x < size.width / 2f
                            },
                            onVerticalDrag = { _, dragAmount ->
                                if (isControlsLocked || !playerSettings.gesturesEnabled) {
                                    return@detectVerticalDragGestures
                                }
                                val delta = -dragAmount / size.height.coerceAtLeast(1)
                                if (dragStartOnLeft) {
                                    if (playerSettings.brightnessGestureEnabled) {
                                        applyBrightness(latestBrightness + delta)
                                    }
                                } else {
                                    if (playerSettings.volumeGestureEnabled) {
                                        applyVolume(latestVolume + delta)
                                    }
                                }
                            },
                        )
                    },
            )
        }

        // Inline Playback Error Card (never crashes on bad/corrupt media)
        playbackErrorMessage?.let { errText ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AmoledSheet.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .border(1.dp, DangerRed.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .testTag("video_playback_error_card"),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(34.dp))
                    Text("Playback Error", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(errText, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = {
                            playbackErrorMessage = null
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }) {
                            Text("Retry", color = NeonVioletBright)
                        }
                        if (hasNext) {
                            TextButton(onClick = { onSelectVideo(playlist[currentIndex + 1]) }) {
                                Text("Next Video", color = Color.White)
                            }
                        }
                        TextButton(onClick = onBackClick) {
                            Text("Close", color = DangerRed)
                        }
                    }
                }
            }
        }

        // Floating Unlock button when locked
        if (isControlsLocked && !isInPipMode) {
            Surface(
                onClick = {
                    isControlsLocked = false
                    showControls = true
                },
                shape = RoundedCornerShape(50),
                color = AmoledPanel.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp)
                    .border(1.dp, NeonViolet.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .testTag("video_unlock_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = "Unlock screen", tint = NeonVioletBright, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unlock", style = MaterialTheme.typography.labelLarge.copy(color = Color.White))
                }
            }
        }

        // MAIN ADVANCED CONTROLS OVERLAY (matches attached reference screenshot)
        AnimatedVisibility(
            visible = showControls && !isControlsLocked && !isInPipMode && !isAudioOnlyMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xD806030D),
                            0.32f to Color.Transparent,
                            0.66f to Color.Transparent,
                            1.0f to Color(0xEC06030D),
                        ),
                    )
                    .then(
                        if (!isFullscreen) {
                            Modifier
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        } else {
                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        },
                    ),
            ) {
                // TOP BAR: Back | Title (+ HDR badge) | Favorite | Audio Track | CC | Settings | More (⋮)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = video.displayName.ifBlank { video.title },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (hdrInfo.displaySupportsHdr) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = NeonViolet.copy(alpha = 0.28f),
                                modifier = Modifier.border(0.75.dp, NeonVioletBright, RoundedCornerShape(4.dp)),
                            ) {
                                Text(
                                    text = "HDR",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFEDE9FE),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("video_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favorite video",
                            tint = if (isFavorite) NeonVioletBright else Color.White,
                        )
                    }
                    IconButton(
                        onClick = { enterBackgroundAudioMode() },
                        modifier = Modifier
                            .onGloballyPositioned { headphoneButtonBounds = it.boundsInRoot() }
                            .testTag("video_audio_track_button"),
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = "Background Audio", tint = Color.White)
                    }
                    IconButton(
                        onClick = { showSubtitleSheet = true },
                        modifier = Modifier.testTag("video_subtitle_button"),
                    ) {
                        Icon(Icons.Filled.Subtitles, contentDescription = "Subtitles CC", tint = if (subtitlesEnabled && externalSubtitleUri != null) NeonVioletBright else Color.White)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("video_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Video player settings", tint = Color.White)
                    }
                    IconButton(
                        onClick = { showMoreOptionsSheet = true },
                        modifier = Modifier.testTag("video_more_menu_button"),
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = Color.White)
                    }
                }

                // LEFT VERTICAL BRIGHTNESS SLIDER (matches reference)
                VerticalNeonSliderCard(
                    icon = Icons.Filled.WbSunny,
                    fraction = brightnessFraction,
                    percentLabel = "${(brightnessFraction * 100).toInt()}%",
                    contentDescription = "Screen brightness",
                    onValueChange = { applyBrightness(it) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .testTag("video_brightness_vertical_slider"),
                )

                // RIGHT VERTICAL VOLUME SLIDER (matches reference)
                VerticalNeonSliderCard(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    fraction = volumeFraction,
                    percentLabel = "${(volumeFraction * 100).toInt()}%",
                    contentDescription = "Media volume",
                    onValueChange = { applyVolume(it) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .testTag("video_volume_vertical_slider"),
                )

                // CENTER TRANSPORT CONTROLS: Prev | -seek | Large Neon-Violet Play/Pause | +seek | Next
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 64.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition - seekMs).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier.testTag("video_rewind_button"),
                    ) {
                        Icon(
                            Icons.Filled.Replay10,
                            contentDescription = "Rewind ${playerSettings.seekDurationSeconds} seconds",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    Surface(
                        onClick = {
                            if (exoPlayer.isPlaying || isPlaying) {
                                exoPlayer.pause()
                                isPlaying = false
                            } else {
                                exoPlayer.play()
                                isPlaying = true
                            }
                        },
                        shape = CircleShape,
                        color = NeonViolet,
                        shadowElevation = 16.dp,
                        modifier = Modifier
                            .size(66.dp)
                            .border(2.dp, Color(0xFFDDD6FE), CircleShape)
                            .testTag("video_play_pause_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Play or pause video",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val target = (exoPlayer.currentPosition + seekMs).coerceAtMost(totalDurationMs)
                            exoPlayer.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier.testTag("video_forward_button"),
                    ) {
                        Icon(
                            Icons.Filled.Forward10,
                            contentDescription = "Forward ${playerSettings.seekDurationSeconds} seconds",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }

                    IconButton(
                        onClick = { if (hasNext) onSelectVideo(playlist[currentIndex + 1]) },
                        enabled = hasNext,
                        modifier = Modifier.testTag("video_next_button"),
                    ) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next video",
                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }

                // BOTTOM TIMELINE + QUICK CONTROLS PILL ROW
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (videoSleepTimer != VideoSleepTimerOption.OFF) {
                        Surface(
                            onClick = { showSleepTimerSheet = true },
                            shape = RoundedCornerShape(50),
                            color = AmoledPanel.copy(alpha = 0.85f),
                            modifier = Modifier
                                .border(0.75.dp, NeonVioletBright.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .testTag("video_sleep_timer_badge"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Nightlight, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(15.dp))
                                val badgeText = if (videoSleepTimer == VideoSleepTimerOption.END_OF_VIDEO) {
                                    "Sleep: End of video"
                                } else {
                                    val secs = sleepRemainingSeconds ?: ((videoSleepTimer.minutes ?: 0) * 60)
                                    val m = secs / 60
                                    val s = secs % 60
                                    "Sleep: ${m}:${s.toString().padStart(2, '0')}"
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }

                    if (showAbRepeatBar || abRepeatStartMs != null || abRepeatEndMs != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AmoledPanel.copy(alpha = 0.88f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, NeonViolet.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                .testTag("video_ab_repeat_bar"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "A–B",
                                    style = MaterialTheme.typography.labelMedium.copy(color = NeonVioletBright, fontWeight = FontWeight.Bold),
                                )
                                Surface(
                                    onClick = {
                                        val pos = exoPlayer.currentPosition.coerceAtLeast(currentPositionMs).coerceAtLeast(0L)
                                        abRepeatStartMs = pos
                                        if (abRepeatEndMs != null && abRepeatEndMs!! <= pos) {
                                            abRepeatEndMs = null
                                        }
                                        hudLabel = "A set at ${formatVideoDuration(pos)}"
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (abRepeatStartMs != null) NeonViolet.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(34.dp)
                                        .testTag("video_ab_set_a"),
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = abRepeatStartMs?.let { "A ${formatVideoDuration(it)}" } ?: "Set A",
                                            style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        val start = abRepeatStartMs ?: 0L
                                        val current = exoPlayer.currentPosition.coerceAtLeast(currentPositionMs)
                                        val targetB = current.coerceAtLeast(start + 1000L)
                                        abRepeatStartMs = start
                                        abRepeatEndMs = targetB
                                        if (current >= targetB) {
                                            exoPlayer.seekTo(start)
                                            currentPositionMs = start
                                        }
                                        hudLabel = "Looping ${formatVideoDuration(start)} → ${formatVideoDuration(targetB)}"
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = if (abRepeatEndMs != null) NeonViolet.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(34.dp)
                                        .testTag("video_ab_set_b"),
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = abRepeatEndMs?.let { "B ${formatVideoDuration(it)}" } ?: "Set B",
                                            style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Surface(
                                    onClick = {
                                        abRepeatStartMs = null
                                        abRepeatEndMs = null
                                        showAbRepeatBar = false
                                        hudLabel = "A–B repeat cleared"
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.10f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(34.dp)
                                        .testTag("video_ab_clear"),
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                        Text("Clear", style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFE9D5FF)))
                                    }
                                }
                            }
                        }
                    }

                    val displayPos = if (isScrubbing) scrubPosMs.toLong() else currentPositionMs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatVideoDuration(displayPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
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
                                thumbColor = Color(0xFFEDE9FE),
                                activeTrackColor = NeonViolet,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("video_seek_bar"),
                        )
                        Text(
                            text = formatVideoDuration(totalDurationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("video_fullscreen_inline_button"),
                        ) {
                            Icon(
                                if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = "Toggle fullscreen",
                                tint = Color.White,
                            )
                        }
                    }

                    // Quick Controls Row: Speed | Fit | Repeat | Lock | PiP | Fullscreen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerQuickPill(
                            icon = Icons.Filled.Speed,
                            label = "${playbackSpeed}x",
                            onClick = { showSpeedSheet = true },
                            modifier = Modifier
                                .onGloballyPositioned { speedButtonBounds = it.boundsInRoot() }
                                .testTag("video_speed_button"),
                        )
                        PlayerQuickPill(
                            icon = Icons.Filled.AspectRatio,
                            label = resizeMode.label,
                            onClick = { showAspectSheet = true },
                            modifier = Modifier.testTag("video_resize_button"),
                        )
                        PlayerQuickPill(
                            icon = if (loopMode == VideoLoopMode.LOOP_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            label = if (loopMode == VideoLoopMode.OFF) "Repeat" else loopMode.label,
                            active = loopMode != VideoLoopMode.OFF,
                            onClick = {
                                loopMode = when (loopMode) {
                                    VideoLoopMode.OFF -> VideoLoopMode.LOOP_ONE
                                    VideoLoopMode.LOOP_ONE -> VideoLoopMode.REPEAT_ALL
                                    VideoLoopMode.REPEAT_ALL -> VideoLoopMode.OFF
                                }
                            },
                            modifier = Modifier.testTag("video_loop_button"),
                        )
                        PlayerQuickPill(
                            icon = Icons.AutoMirrored.Filled.RotateRight,
                            label = if (rotationDegrees == 0) "Rotate" else "${rotationDegrees}°",
                            active = rotationDegrees != 0,
                            onClick = { rotateClockwise90() },
                            modifier = Modifier.testTag("video_rotate_quick_button"),
                        )
                        PlayerQuickPill(
                            icon = Icons.Filled.Lock,
                            label = "Lock",
                            onClick = {
                                isControlsLocked = true
                                showControls = false
                            },
                            modifier = Modifier
                                .onGloballyPositioned { lockButtonBounds = it.boundsInRoot() }
                                .testTag("video_lock_button"),
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playerSettings.pipEnabled) {
                            PlayerQuickPill(
                                icon = Icons.Filled.PictureInPictureAlt,
                                label = "PiP",
                                onClick = { launchPip() },
                                modifier = Modifier
                                    .onGloballyPositioned { pipButtonBounds = it.boundsInRoot() }
                                    .testTag("video_pip_button"),
                            )
                        }
                        PlayerQuickPill(
                            icon = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            label = "Fullscreen",
                            active = isFullscreen,
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.testTag("video_fullscreen_button"),
                        )
                    }
                }
            }
        }

        // Continue Watching Offer Card (Continue vs Start Over)
        resumedBannerText?.let { msg ->
            Surface(
                shape = RoundedCornerShape(50),
                color = AmoledPanel.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp)
                    .border(0.9.dp, NeonViolet.copy(alpha = 0.78f), RoundedCornerShape(50))
                    .testTag("video_resume_offer_card"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(msg, style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Medium))
                    TextButton(
                        onClick = {
                            resumedBannerText = null
                        },
                        modifier = Modifier.testTag("video_resume_continue_button"),
                    ) {
                        Text("Continue", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = {
                            exoPlayer.seekTo(0L)
                            currentPositionMs = 0L
                            onSavePosition(video.uriString, 0L, totalDurationMs)
                            resumedBannerText = null
                        },
                        modifier = Modifier.testTag("video_resume_restart_button"),
                    ) {
                        Text("Start Over", color = NeonVioletBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Animated Double-Tap Seek Badge
        AnimatedVisibility(
            visible = doubleTapHint != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(if (doubleTapIsLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 44.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = AmoledPanel.copy(alpha = 0.92f),
                modifier = Modifier
                    .border(1.dp, NeonVioletBright.copy(alpha = 0.85f), RoundedCornerShape(50))
                    .testTag("video_double_tap_seek_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (doubleTapIsLeft) Icons.Filled.Replay10 else Icons.Filled.Forward10,
                        contentDescription = null,
                        tint = NeonVioletBright,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = doubleTapHint.orEmpty(),
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Gesture / Slider Feedback HUD
        hudLabel?.let { activeToast ->
            Surface(
                shape = RoundedCornerShape(50),
                color = AmoledPanel.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(0.85.dp, NeonVioletBright.copy(alpha = 0.8f), RoundedCornerShape(50))
                    .semantics(mergeDescendants = true) {}
                    .testTag("video_gesture_hud"),
            ) {
                Text(
                    text = activeToast,
                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        // DIRECT BACKGROUND AUDIO SCREEN (Music icon + Title + Notice + ONLY "Back to video" & "Save to mp3")
        if (isKidsLockActive && !isInPipMode && !isAudioOnlyMode) {
            val unlockedLabel = stringResource(R.string.video_kids_lock_unlocked)
            KidsLockOverlay(
                showPatternDialog = showKidsUnlockPad,
                onOpenPatternDialog = { showKidsUnlockPad = true },
                onKeepLocked = { showKidsUnlockPad = false },
                onPatternMatched = {
                    isKidsLockActive = false
                    showKidsUnlockPad = false
                    showControls = true
                    hudLabel = unlockedLabel
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (isAudioOnlyMode && !isInPipMode) {
            BackgroundAudioModeOverlay(
                videoTitle = video.displayName.ifBlank { video.title },
                isSavingMp3 = isSavingMp3,
                mp3Progress = mp3Progress,
                mp3StatusLabel = mp3StatusLabel,
                mp3SaveResult = mp3SaveResult,
                onBackToVideo = { exitBackgroundAudioMode() },
                onSaveToMp3 = {
                    if (isSavingMp3) return@BackgroundAudioModeOverlay
                    mp3SaveResult = null
                    isSavingMp3 = true
                    mp3Progress = 0.04f
                    mp3StatusLabel = "Preparing MP3 conversion…"
                    val targetName = video.title.ifBlank {
                        video.displayName.substringBeforeLast('.')
                    }.ifBlank { "auvora_audio" }
                    mp3SaveJob = scope.launch {
                        val res = VideoMediaProcessor.extractAudioToMp3(
                            context = context,
                            video = video,
                            desiredBaseName = targetName,
                            onProgress = { prog ->
                                mp3Progress = prog.fraction
                                mp3StatusLabel = prog.statusLabel
                            },
                        )
                        isSavingMp3 = false
                        mp3SaveResult = res
                    }
                },
            )
        }

        // FIRST-TIME VIDEO GESTURE TUTORIAL & CONTROL TOOLTIPS (1/4 .. 4/4)
        if (tutorialStep > 0 && !isInPipMode) {
            VideoPlayerGestureTutorialOverlay(
                step = tutorialStep,
                containerBoundsInRoot = containerBoundsInRoot,
                pipButtonBounds = pipButtonBounds,
                speedButtonBounds = speedButtonBounds,
                lockButtonBounds = lockButtonBounds,
                headphoneButtonBounds = headphoneButtonBounds,
                onSkip = {
                    tutorialStep = 0
                    userProgressedPastScreen2 = false
                    onMarkGestureTutorialSeen()
                },
                onNextFromScreen1 = { tutorialStep = 2 },
                onGotItFromScreen2 = {
                    userProgressedPastScreen2 = true
                    onMarkGestureTutorialSeen()
                    tutorialStep = 3
                    showControls = true
                },
                onAdvanceTooltip = {
                    if (tutorialStep < 6) {
                        tutorialStep += 1
                    } else {
                        tutorialStep = 0
                        userProgressedPastScreen2 = false
                    }
                },
            )
        }
    }

    // TWO-COLUMN MORE OPTIONS PANEL (matches attached reference screenshot)
    if (showMoreOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreOptionsSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
                    .testTag("video_more_options_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(NeonViolet.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "More Options",
                        style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { showMoreOptionsSheet = false },
                        modifier = Modifier.testTag("video_more_options_close"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close more options", tint = Color.White)
                    }
                }

                HorizontalDivider(color = NeonViolet.copy(alpha = 0.25f))

                // Two-column options grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // LEFT COLUMN
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MoreOptionItem(
                            icon = Icons.Filled.ContentCut,
                            label = "Video Editor",
                            testTag = "more_opt_video_editor",
                            onClick = {
                                showMoreOptionsSheet = false
                                exoPlayer.pause()
                                onOpenEditor(video)
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.MusicNote,
                            label = "Video to Audio",
                            testTag = "more_opt_video_to_audio",
                            onClick = {
                                showMoreOptionsSheet = false
                                exoPlayer.pause()
                                onOpenVideoToAudio(video)
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            label = "Floating Window",
                            testTag = "more_opt_floating_window",
                            onClick = { handleFloatingWindowClick() },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.Home,
                            label = if (isPinnedToHome) "Remove from Home" else "Add to Home",
                            testTag = "more_opt_pin_home",
                            onClick = {
                                showMoreOptionsSheet = false
                                onTogglePinToHome(video)
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = "Add to Playlist",
                            testTag = "more_opt_add_playlist",
                            onClick = {
                                showMoreOptionsSheet = false
                                showPlaylistSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            label = if (isFavorite) "Remove Favorite" else "Add to Favorites",
                            testTag = "more_opt_favorite",
                            onClick = {
                                onToggleFavorite()
                                showMoreOptionsSheet = false
                            },
                        )
                    }

                    // Subtle vertical divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(332.dp)
                            .background(NeonViolet.copy(alpha = 0.2f)),
                    )

                    // RIGHT COLUMN
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MoreOptionItem(
                            icon = Icons.Filled.Headphones,
                            label = "Background Audio",
                            testTag = "more_opt_audio_track",
                            onClick = { enterBackgroundAudioMode() },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.GraphicEq,
                            label = "Equalizer",
                            subtitle = if (eqSettings.enabled) eqSettings.preset.label else "Off",
                            testTag = "more_opt_equalizer",
                            onClick = {
                                showMoreOptionsSheet = false
                                showEqualizerSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.Subtitles,
                            label = "Subtitle / CC",
                            testTag = "more_opt_subtitle",
                            onClick = {
                                showMoreOptionsSheet = false
                                showSubtitleSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.Speed,
                            label = "Playback Speed",
                            subtitle = "${playbackSpeed}x",
                            testTag = "more_opt_speed",
                            onClick = {
                                showMoreOptionsSheet = false
                                showSpeedSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.AspectRatio,
                            label = "Aspect Ratio",
                            subtitle = resizeMode.label,
                            testTag = "more_opt_aspect_ratio",
                            onClick = {
                                showMoreOptionsSheet = false
                                showAspectSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.ScreenRotation,
                            label = "Screen Rotation",
                            subtitle = "${rotationDegrees}° • ${orientationMode.label}",
                            testTag = "more_opt_rotation",
                            onClick = {
                                showMoreOptionsSheet = false
                                showRotationSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.Nightlight,
                            label = "Sleep Timer",
                            subtitle = if (videoSleepTimer == VideoSleepTimerOption.OFF) "Off" else videoSleepTimer.label,
                            testTag = "more_opt_sleep_timer",
                            onClick = {
                                showMoreOptionsSheet = false
                                showSleepTimerSheet = true
                            },
                        )
                        MoreOptionItem(
                            icon = Icons.Filled.Repeat,
                            label = "A–B Repeat",
                            subtitle = if (abRepeatStartMs != null && abRepeatEndMs != null) {
                                "${formatVideoDuration(abRepeatStartMs!!)} – ${formatVideoDuration(abRepeatEndMs!!)}"
                            } else "Loop clip",
                            testTag = "more_opt_ab_repeat",
                            onClick = {
                                showMoreOptionsSheet = false
                                showAbRepeatBar = true
                            },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val next = !keepScreenOn
                                    keepScreenOn = next
                                    onUpdatePlayerSettings { it.copy(keepScreenOn = next) }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("more_opt_keep_screen_on"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.BrightnessHigh, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Keep On",
                                style = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = keepScreenOn,
                                onCheckedChange = { next ->
                                    keepScreenOn = next
                                    onUpdatePlayerSettings { it.copy(keepScreenOn = next) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = NeonViolet,
                                ),
                            )
                        }
                    }
                }

                HorizontalDivider(color = NeonViolet.copy(alpha = 0.25f))

                // Bottom Delete Video button
                Surface(
                    onClick = {
                        showMoreOptionsSheet = false
                        showDeleteConfirm = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = DangerRed.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .border(0.85.dp, DangerRed.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .testTag("more_opt_delete_video"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Delete Video",
                            style = MaterialTheme.typography.titleSmall.copy(color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }

    // Playback Speed Sheet (0.25x .. 4.0x)
    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SUPPORTED_VIDEO_SPEEDS.forEach { sp ->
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

    // Aspect Ratio Sheet (All 7 modes)
    if (showAspectSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAspectSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Aspect Ratio & Video Fit", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoResizeMode.entries.forEach { mode ->
                        SonoraFilterPill(
                            label = mode.label,
                            selected = resizeMode == mode,
                            onClick = {
                                resizeMode = mode
                                onUpdatePlayerSettings { it.copy(defaultAspectRatio = mode) }
                                showAspectSheet = false
                            },
                            modifier = Modifier.testTag("video_aspect_option_${mode.name}"),
                        )
                    }
                }
            }
        }
    }

    // 360-Degree Video Rotation & Orientation Lock Sheet
    if (showRotationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRotationSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("video_rotation_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Screen Rotation",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NeonViolet.copy(alpha = 0.24f),
                        modifier = Modifier
                            .border(0.75.dp, NeonVioletBright, RoundedCornerShape(50))
                            .testTag("video_rotation_current_badge"),
                    ) {
                        Text(
                            text = "${rotationDegrees}° • ${orientationMode.label}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { rotateClockwise90() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("video_rotate_90_cw_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rotate 90° CW", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { resetRotation() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_rotate_reset_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset", maxLines = 1)
                    }
                }

                Text("Rotation Angle", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 90, 180, 270).forEach { deg ->
                        SonoraFilterPill(
                            label = if (deg == 0) "0° (Default)" else "${deg}°",
                            selected = rotationDegrees == deg,
                            onClick = {
                                rotationDegrees = deg
                                hudLabel = if (deg == 0) "Rotation Reset (0°)" else "Rotated ${deg}°"
                            },
                            modifier = Modifier.testTag("video_rotate_angle_$deg"),
                        )
                    }
                }

                HorizontalDivider(color = NeonViolet.copy(alpha = 0.25f))
                Text("Orientation Mode", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoOrientationMode.entries.forEach { mode ->
                        SonoraFilterPill(
                            label = mode.label,
                            selected = orientationMode == mode,
                            onClick = { applyOrientationMode(mode) },
                            modifier = Modifier.testTag("video_orientation_${mode.name}"),
                        )
                    }
                }

                if (orientationMode == VideoOrientationMode.AUTO) {
                    Text(
                        text = "Auto Rotate active (${if (sensorDetectedLandscape) "Landscape" else "Portrait"} sensor detected)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.testTag("video_sensor_status_text"),
                    )
                }
            }
        }
    }

    // Subtitle / CC Sheet (Tracks + External SRT/VTT/ASS/SSA + Timing Offset ±0.5s + Size/Color/Position per video)
    if (showSubtitleSheet) {
        val activeSubSize = subSizeOverride ?: playerSettings.subtitleSize
        val activeSubColor = subColorOverride ?: playerSettings.subtitleColor
        val activeSubPos = subPosOverride ?: playerSettings.subtitlePosition

        ModalBottomSheet(
            onDismissRequest = { showSubtitleSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("video_subtitle_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Subtitles (CC)", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = { subtitlePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("video_load_external_subtitle_button"),
                    ) {
                        Text("+ .SRT / .VTT / .ASS / .SSA", color = NeonVioletBright)
                    }
                }

                externalSubtitleUri?.let { extUri ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonViolet.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, NeonVioletBright.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .testTag("video_external_subtitle_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Subtitles, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = externalSubtitleName ?: extUri.lastPathSegment ?: "External Subtitle",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${parsedExternalCues.size} cues loaded",
                                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFDDD6FE)),
                                )
                            }
                            IconButton(
                                onClick = {
                                    externalSubtitleUri = null
                                    externalSubtitleName = null
                                    parsedExternalCues = emptyList()
                                    persistSubtitleConfig(extUri = null, extName = null)
                                },
                                modifier = Modifier.testTag("video_clear_external_subtitle_button"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove external subtitle", tint = Color.White)
                            }
                        }
                    }
                }

                TrackSelectRow(
                    icon = Icons.Filled.Subtitles,
                    label = "Off",
                    selected = !subtitlesEnabled,
                    onClick = {
                        subtitlesEnabled = false
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                        persistSubtitleConfig(enabled = false)
                    },
                )

                if (subtitleOptions.isEmpty() && externalSubtitleUri == null) {
                    Text(
                        "No embedded subtitles. Load a local .SRT, .VTT, .ASS, or .SSA file above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                } else {
                    subtitleOptions.forEach { opt ->
                        TrackSelectRow(
                            icon = Icons.Filled.Subtitles,
                            label = opt.label,
                            selected = subtitlesEnabled && externalSubtitleUri == null && opt.isSelected,
                            onClick = {
                                subtitlesEnabled = true
                                val group = exoPlayer.currentTracks.groups.getOrNull(opt.groupIndex)?.mediaTrackGroup
                                if (group != null) {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(TrackSelectionOverride(group, opt.trackIndex))
                                        .build()
                                }
                                persistSubtitleConfig(enabled = true)
                            },
                        )
                    }
                }

                HorizontalDivider(color = NeonViolet.copy(alpha = 0.25f))
                Text("Timing Sync (0.5s)", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_sub_timing_section"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            subtitleTimingOffsetMs -= 500L
                            persistSubtitleConfig(timingMs = subtitleTimingOffsetMs)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_sub_timing_minus"),
                    ) {
                        Text("-0.5s", fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1A102D),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .border(0.75.dp, NeonViolet.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = SubtitleParserHelper.formatOffsetLabel(subtitleTimingOffsetMs),
                                style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                modifier = Modifier.testTag("video_sub_timing_label"),
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            subtitleTimingOffsetMs += 500L
                            persistSubtitleConfig(timingMs = subtitleTimingOffsetMs)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_sub_timing_plus"),
                    ) {
                        Text("+0.5s", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = {
                            subtitleTimingOffsetMs = 0L
                            persistSubtitleConfig(timingMs = 0L)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("video_sub_timing_reset"),
                    ) {
                        Text("Reset", color = NeonVioletBright)
                    }
                }

                HorizontalDivider(color = NeonViolet.copy(alpha = 0.25f))
                Text("Size", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleSizeOption.entries.forEach { size ->
                        SonoraFilterPill(
                            label = size.label,
                            selected = activeSubSize == size,
                            onClick = {
                                subSizeOverride = size
                                persistSubtitleConfig(sizeOpt = size)
                            },
                            modifier = Modifier.testTag("video_sub_size_${size.name}"),
                        )
                    }
                }
                Text("Color", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleColorOption.entries.forEach { color ->
                        SonoraFilterPill(
                            label = color.label,
                            selected = activeSubColor == color,
                            onClick = {
                                subColorOverride = color
                                persistSubtitleConfig(colorOpt = color)
                            },
                            modifier = Modifier.testTag("video_sub_color_${color.name}"),
                        )
                    }
                }
                Text("Position", style = MaterialTheme.typography.labelLarge, color = NeonVioletBright)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitlePositionOption.entries.forEach { pos ->
                        SonoraFilterPill(
                            label = pos.label,
                            selected = activeSubPos == pos,
                            onClick = {
                                subPosOverride = pos
                                persistSubtitleConfig(posOpt = pos)
                            },
                            modifier = Modifier.testTag("video_sub_pos_${pos.name}"),
                        )
                    }
                }
            }
        }
    }

    // Equalizer Sheet (shared 5-band Equalizer + Bass Boost applied to active video audio session)
    if (showEqualizerSheet) {
        EqualizerSheet(
            selectedPreset = eqSettings.preset,
            bands = eqSettings.bands,
            onSelectPreset = onSelectEqPreset,
            onBandChange = onUpdateEqBand,
            onDismiss = { showEqualizerSheet = false },
            eqEnabled = eqSettings.enabled,
            bassBoost = eqSettings.bassBoost,
            onToggleEnabled = onToggleEqEnabled,
            onBassBoostChange = onUpdateBassBoost,
            onReset = onResetEq,
        )
    }

    // Video Sleep Timer Sheet (15, 30, 45, 60 minutes, End of video)
    if (showSleepTimerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepTimerSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .testTag("video_sleep_timer_sheet"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Nightlight, contentDescription = null, tint = NeonVioletBright)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }
                Text(
                    text = "Gently fades volume out and pauses video playback when time is up.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC4B5FD),
                )
                VideoSleepTimerOption.entries.forEach { option ->
                    val selected = option == videoSleepTimer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) NeonViolet.copy(alpha = 0.25f) else AmoledPanel)
                            .border(
                                width = 0.75.dp,
                                color = if (selected) NeonVioletBright else NeonViolet.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                videoSleepTimer = option
                                showSleepTimerSheet = false
                                hudLabel = if (option == VideoSleepTimerOption.OFF) {
                                    "Sleep timer off"
                                } else {
                                    "Sleep timer: ${option.label}"
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("video_sleep_option_${option.name}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(option.label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = NeonVioletBright)
                        }
                    }
                }
            }
        }
    }

    // Add to Video Playlist Sheet
    if (showPlaylistSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylistSheet = false },
            containerColor = AmoledSheet,
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Add to Video Playlist", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                if (videoPlaylists.isEmpty()) {
                    Text(
                        "No video playlists yet. Create one in the Video tab under Playlists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                } else {
                    videoPlaylists.forEach { pl ->
                        val alreadyIn = video.uriString in pl.videoUris
                        TrackSelectRow(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = "${pl.title} (${pl.videoUris.size})",
                            selected = alreadyIn,
                            onClick = {
                                onAddVideoToPlaylist(video.uriString, pl.id)
                                showPlaylistSheet = false
                            },
                        )
                    }
                }
            }
        }
    }

    // Delete Video Confirmation Dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = AmoledSheet,
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = { Text("Delete Video?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${video.title}\" from your device? Android will ask you to confirm permanent deletion.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        exoPlayer.pause()
                        onDeleteVideo(video)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_delete_video_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
        )
    }

    // Floating Window Overlay Permission Explanation Dialog (only shown when user taps Floating Window)
    if (showOverlayPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayPermissionDialog = false },
            containerColor = AmoledSheet,
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = { Text("Floating Window Permission", fontWeight = FontWeight.Bold) },
            text = {
                Text("To show a draggable floating video window over other apps, please allow 'Display over other apps' for AUVORA in Android Settings.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverlayPermissionDialog = false
                        runCatching {
                            context.startActivity(FloatingVideoService.buildOverlayPermissionIntent(context))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = Color.White),
                    modifier = Modifier.testTag("overlay_permission_settings_button"),
                ) {
                    Text("Open Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverlayPermissionDialog = false }) {
                    Text("Cancel", color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun VerticalNeonSliderCard(
    icon: ImageVector,
    fraction: Float,
    percentLabel: String,
    contentDescription: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var trackHeightPx by remember { mutableLongStateOf(140L) }
    val clamped = fraction.coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AmoledPanel.copy(alpha = 0.72f),
        modifier = modifier
            .width(48.dp)
            .border(0.75.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 10.dp, horizontal = 4.dp)
                .pointerInput(contentDescription) {
                    detectTapGestures { offset ->
                        val h = trackHeightPx.coerceAtLeast(1L).toFloat()
                        val rel = 1f - ((offset.y - 24f) / h).coerceIn(0f, 1f)
                        onValueChange(rel)
                    }
                }
                .pointerInput(contentDescription, clamped) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val h = trackHeightPx.coerceAtLeast(1L).toFloat()
                        val delta = -dragAmount / h
                        onValueChange((clamped + delta).coerceIn(0f, 1f))
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )

            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(104.dp)
                    .onSizeChanged { trackHeightPx = it.height.toLong().coerceAtLeast(1L) }
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(clamped)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(NeonVioletBright, NeonViolet),
                            ),
                        ),
                )
            }

            Text(
                text = percentLabel,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlayerQuickPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (active) NeonViolet.copy(alpha = 0.30f) else AmoledPanel.copy(alpha = 0.78f),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                0.85.dp,
                if (active) NeonVioletBright else Color.White.copy(alpha = 0.24f),
                RoundedCornerShape(50),
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) NeonVioletBright else Color(0xFFC4B5FD),
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MoreOptionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = NeonVioletBright,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = NeonVioletBright),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TrackSelectRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NeonViolet.copy(alpha = 0.24f) else Color(0xFF1A102D))
            .border(0.75.dp, if (selected) NeonVioletBright else NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) NeonVioletBright else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = NeonVioletBright)
    }
}

@Composable
private fun VideoPlayerGestureTutorialOverlay(
    step: Int,
    containerBoundsInRoot: Rect,
    pipButtonBounds: Rect?,
    speedButtonBounds: Rect?,
    lockButtonBounds: Rect?,
    headphoneButtonBounds: Rect?,
    onSkip: () -> Unit,
    onNextFromScreen1: () -> Unit,
    onGotItFromScreen2: () -> Unit,
    onAdvanceTooltip: () -> Unit,
) {
    val isWelcomeScreen = step == 1 || step == 2
    val backdropAlpha = if (isWelcomeScreen) 0.82f else 0.52f
    val interactionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("video_gesture_tutorial_overlay"),
    ) {
        val density = LocalDensity.current

        // Separate background scrim so child Text semantics aren't merged by clickable()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        if (step in 3..6) onAdvanceTooltip()
                    },
                ),
        )

        when (step) {
            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Brightness
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WbSunny,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "50",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Brightness",
                            color = TutorialGreenLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Center: 100% display
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 56.dp)
                                .border(2.dp, Color.White, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "100% display",
                            color = TutorialGreenLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Right: Volume
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "50",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Volume",
                            color = TutorialGreenLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Button(
                    onClick = onNextFromScreen1,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TutorialGreen,
                        contentColor = Color(0xFF052E16),
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                        .heightIn(min = 48.dp)
                        .testTag("tutorial_next_button"),
                ) {
                    Text(
                        text = "NEXT",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }

            2 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Rewind -10s
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                            Icon(
                                imageVector = Icons.Filled.Replay10,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Rewind -10s",
                            color = TutorialGreenLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Center: Pause/Play
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Pause/Play",
                            color = TutorialGreenLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Right: Fast forward +10s
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                            Icon(
                                imageVector = Icons.Filled.Forward10,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Fast forward +10s",
                            color = TutorialGreenLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Button(
                    onClick = onGotItFromScreen2,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TutorialGreen,
                        contentColor = Color(0xFF052E16),
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                        .heightIn(min = 48.dp)
                        .testTag("tutorial_got_it_button"),
                ) {
                    Text(
                        text = "Got it",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            }

            in 3..6 -> {
                val (targetRect, tooltipText, arrowDown) = when (step) {
                    3 -> Triple(
                        pipButtonBounds,
                        "Watching videos in floating Pop-up window (1/4)",
                        true,
                    )
                    4 -> Triple(
                        speedButtonBounds,
                        "Adjust playback speed from 0.25x to 4.0x (2/4)",
                        true,
                    )
                    5 -> Triple(
                        lockButtonBounds,
                        "Lock screen controls to prevent accidental touches (3/4)",
                        true,
                    )
                    else -> Triple(
                        headphoneButtonBounds,
                        "Listen in background audio mode or save to MP3 (4/4)",
                        false,
                    )
                }

                val maxWidthPx = with(density) { maxWidth.toPx() }
                val bubbleWidthDp = 264.dp
                val bubbleWidthPx = with(density) { bubbleWidthDp.toPx() }.coerceAtMost(maxWidthPx - 24f)
                val sideMarginPx = with(density) { 12.dp.toPx() }

                val rawCenterX = if (targetRect != null && !containerBoundsInRoot.isEmpty) {
                    targetRect.center.x - containerBoundsInRoot.left
                } else {
                    maxWidthPx / 2f
                }
                val bubbleLeftPx = (rawCenterX - bubbleWidthPx / 2f)
                    .coerceIn(sideMarginPx, (maxWidthPx - bubbleWidthPx - sideMarginPx).coerceAtLeast(sideMarginPx))

                val offsetModifier = if (arrowDown) {
                    val bottomDistancePx = if (targetRect != null && !containerBoundsInRoot.isEmpty) {
                        (containerBoundsInRoot.bottom - targetRect.top + with(density) { 8.dp.toPx() })
                            .coerceAtLeast(with(density) { 68.dp.toPx() })
                    } else {
                        with(density) { 78.dp.toPx() }
                    }
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset {
                            IntOffset(
                                x = bubbleLeftPx.roundToInt(),
                                y = -bottomDistancePx.roundToInt(),
                            )
                        }
                } else {
                    val topDistancePx = if (targetRect != null && !containerBoundsInRoot.isEmpty) {
                        (targetRect.bottom - containerBoundsInRoot.top + with(density) { 8.dp.toPx() })
                            .coerceAtLeast(with(density) { 56.dp.toPx() })
                    } else {
                        with(density) { 64.dp.toPx() }
                    }
                    Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                x = bubbleLeftPx.roundToInt(),
                                y = topDistancePx.roundToInt(),
                            )
                        }
                }

                Column(
                    modifier = offsetModifier
                        .width(bubbleWidthDp)
                        .testTag("tutorial_tooltip_container"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!arrowDown) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = TutorialGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Surface(
                        onClick = onAdvanceTooltip,
                        shape = RoundedCornerShape(14.dp),
                        color = TutorialGreen,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tutorial_tooltip_bubble"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = tooltipText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color(0xFF052E16),
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = if (step < 6) "Tap to next" else "Tap to finish",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(0xFF064E3B),
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                    if (arrowDown) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = null,
                            tint = TutorialGreen,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Top-right "skip" button present on EVERY tutorial screen
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
                .heightIn(min = 48.dp)
                .testTag("tutorial_skip_button"),
        ) {
            Text(
                text = "skip",
                color = TutorialGreenLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
private fun BackgroundAudioModeOverlay(
    videoTitle: String,
    isSavingMp3: Boolean,
    mp3Progress: Float,
    mp3StatusLabel: String,
    mp3SaveResult: MediaExportResult?,
    onBackToVideo: () -> Unit,
    onSaveToMp3: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF0A0514),
                    0.5f to AmoledSheet,
                    1.0f to Color(0xFF05020A),
                ),
            )
            .testTag("background_audio_mode_screen"),
        contentAlignment = Alignment.Center,
    ) {
        // Consume background taps cleanly so underlying video gesture detectors don't trigger while in audio mode
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {},
                ),
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = AmoledPanel.copy(alpha = 0.94f),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(NeonViolet.copy(alpha = 0.24f))
                        .border(1.5.dp, NeonVioletBright.copy(alpha = 0.8f), CircleShape)
                        .testTag("bg_audio_music_icon"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Background audio",
                        tint = Color(0xFFEDE9FE),
                        modifier = Modifier.size(36.dp),
                    )
                }

                Text(
                    text = videoTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("bg_audio_video_title"),
                )

                Text(
                    text = "Audio can be background played while using other apps or lock screen",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFE9D5FF).copy(alpha = 0.86f),
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("bg_audio_notice_text"),
                )

                if (isSavingMp3) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { mp3Progress.coerceIn(0f, 1f) },
                            color = NeonVioletBright,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .testTag("bg_audio_mp3_progress"),
                        )
                        Text(
                            text = "$mp3StatusLabel (${(mp3Progress * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium.copy(color = NeonVioletBright),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                when (mp3SaveResult) {
                    is MediaExportResult.Success -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF14532D).copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, Color(0xFF22C55E).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .testTag("bg_audio_mp3_success_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4ADE80),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Saved ${mp3SaveResult.outputName} to ${mp3SaveResult.outputFolderLabel}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFDCFCE7)),
                                )
                            }
                        }
                    }

                    is MediaExportResult.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF7F1D1D).copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, DangerRed.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .testTag("bg_audio_mp3_error_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = mp3SaveResult.message,
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFEE2E2)),
                                )
                            }
                        }
                    }

                    MediaExportResult.Cancelled, null -> Unit
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onBackToVideo,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonVioletBright.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("bg_audio_back_to_video_button"),
                    ) {
                        Text(
                            text = "Back to video",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }

                    Button(
                        onClick = onSaveToMp3,
                        enabled = !isSavingMp3,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonViolet,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("bg_audio_save_mp3_button"),
                    ) {
                        Text(
                            text = if (isSavingMp3) "Saving mp3…" else "Save to mp3",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}


