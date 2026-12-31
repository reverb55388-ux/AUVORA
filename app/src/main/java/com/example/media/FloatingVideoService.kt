package com.example.media

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.MainActivity
import kotlin.math.abs

@UnstableApi
class FloatingVideoService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var exoPlayer: ExoPlayer? = null
    private var currentUriString: String = ""
    private var currentTitle: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val uriString = intent?.getStringExtra(EXTRA_VIDEO_URI).orEmpty()
        val title = intent?.getStringExtra(EXTRA_VIDEO_TITLE).orEmpty()
        val startPosMs = intent?.getLongExtra(EXTRA_START_POSITION_MS, 0L) ?: 0L
        val speed = intent?.getFloatExtra(EXTRA_PLAYBACK_SPEED, 1f) ?: 1f

        if (uriString.isBlank() || !canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            currentUriString = uriString
            currentTitle = title
            return START_NOT_STICKY
        }

        currentUriString = uriString
        currentTitle = title

        if (overlayView == null) {
            setupOverlayWindow()
        }
        startPlayback(uriString, title, startPosMs, speed)
        return START_NOT_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOverlayWindow() {
        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val widthPx = dpToPx(268)
        val heightPx = dpToPx(176)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dpToPx(24)
            y = dpToPx(120)
        }

        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(16).toFloat()
                setColor(Color.parseColor("#0B0714"))
                setStroke(dpToPx(2), Color.parseColor("#8B5CF6"))
            }
            clipToOutline = true
        }

        val playerView = PlayerView(this).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            setShutterBackgroundColor(Color.BLACK)
        }
        container.addView(
            playerView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )

        val controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(10), dpToPx(4), dpToPx(6), dpToPx(4))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#AA090510"))
            }
        }

        val titleView = TextView(this).apply {
            tag = TAG_TITLE
            text = currentTitle.ifBlank { "AUVORA Video" }
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val playPauseBtn = ImageButton(this).apply {
            tag = TAG_PLAY_PAUSE
            setImageResource(android.R.drawable.ic_media_pause)
            setColorFilter(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            contentDescription = "Play or pause floating video"
            setOnClickListener {
                val player = exoPlayer ?: return@setOnClickListener
                if (player.isPlaying) {
                    player.pause()
                } else {
                    player.play()
                }
            }
        }

        val expandBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_crop)
            setColorFilter(Color.parseColor("#C4B5FD"))
            setBackgroundColor(Color.TRANSPARENT)
            contentDescription = "Open in AUVORA"
            setOnClickListener {
                val openIntent = Intent(this@FloatingVideoService, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(EXTRA_EXPAND_VIDEO_URI, currentUriString)
                }
                startActivity(openIntent)
                stopSelf()
            }
        }

        val closeBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(Color.parseColor("#F87171"))
            setBackgroundColor(Color.TRANSPARENT)
            contentDescription = "Close floating window"
            setOnClickListener { stopSelf() }
        }

        val iconSize = dpToPx(36)
        controlsBar.addView(titleView)
        controlsBar.addView(playPauseBtn, LinearLayout.LayoutParams(iconSize, iconSize))
        controlsBar.addView(expandBtn, LinearLayout.LayoutParams(iconSize, iconSize))
        controlsBar.addView(closeBtn, LinearLayout.LayoutParams(iconSize, iconSize))

        container.addView(
            controlsBar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM,
            ),
        )

        val player = MediaPlaybackFactory.createExoPlayer(
            context = this,
            audioUsage = C.USAGE_MEDIA,
            audioContentType = C.AUDIO_CONTENT_TYPE_MOVIE,
            handleAudioFocus = true,
            handleAudioBecomingNoisy = true,
        )
        player.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playPauseBtn.setImageResource(
                        if (isPlaying) android.R.drawable.ic_media_pause
                        else android.R.drawable.ic_media_play,
                    )
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    val friendly = MediaPlaybackFactory.friendlyPlaybackErrorMessage(
                        error = error,
                        mediaLabel = currentTitle,
                        isVideo = true,
                    )
                    android.widget.Toast.makeText(this@FloatingVideoService, friendly, android.widget.Toast.LENGTH_SHORT).show()
                    stopSelf()
                }
            },
        )
        exoPlayer = player
        playerView.player = player

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    try {
                        wm.updateViewLayout(container, params)
                    } catch (_: Throwable) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        controlsBar.visibility =
                            if (controlsBar.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(container, params)
            overlayView = container
        } catch (_: Throwable) {
            stopSelf()
        }
    }

    private fun startPlayback(uriString: String, title: String, startPosMs: Long, speed: Float) {
        val player = exoPlayer ?: return
        overlayView?.findViewWithTag<TextView>(TAG_TITLE)?.text = title.ifBlank { "AUVORA Video" }
        player.setMediaItem(MediaItem.fromUri(Uri.parse(uriString)), startPosMs.coerceAtLeast(0L))
        player.setPlaybackSpeed(speed.coerceIn(0.25f, 4.0f))
        player.prepare()
        player.playWhenReady = true
    }

    override fun onDestroy() {
        exoPlayer?.release()
        exoPlayer = null
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Throwable) {
            }
        }
        overlayView = null
        windowManager = null
        super.onDestroy()
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics,
        ).toInt()
    }

    companion object {
        const val ACTION_STOP = "com.example.media.FLOATING_VIDEO_STOP"
        const val EXTRA_VIDEO_URI = "extra_video_uri"
        const val EXTRA_VIDEO_TITLE = "extra_video_title"
        const val EXTRA_START_POSITION_MS = "extra_start_position_ms"
        const val EXTRA_PLAYBACK_SPEED = "extra_playback_speed"
        const val EXTRA_EXPAND_VIDEO_URI = "extra_expand_video_uri"

        private const val TAG_TITLE = "floating_title"
        private const val TAG_PLAY_PAUSE = "floating_play_pause"

        fun canDrawOverlays(context: Context): Boolean {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.canDrawOverlays(context)
                } else {
                    true
                }
            } catch (_: Throwable) {
                false
            }
        }

        fun buildOverlayPermissionIntent(context: Context): Intent {
            return Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun start(
            context: Context,
            uriString: String,
            title: String,
            positionMs: Long,
            speed: Float,
        ): Boolean {
            if (!canDrawOverlays(context) || uriString.isBlank()) return false
            val intent = Intent(context, FloatingVideoService::class.java).apply {
                putExtra(EXTRA_VIDEO_URI, uriString)
                putExtra(EXTRA_VIDEO_TITLE, title)
                putExtra(EXTRA_START_POSITION_MS, positionMs)
                putExtra(EXTRA_PLAYBACK_SPEED, speed)
            }
            context.startService(intent)
            return true
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, FloatingVideoService::class.java))
            } catch (_: Throwable) {
            }
        }
    }
}
