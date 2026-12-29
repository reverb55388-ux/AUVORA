package com.example.media

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Manages a single non-conflicting ongoing notification when Dual Earbud Mode is active.
 * Always canceled immediately when returning to Single Mode or stopping Dual Mode.
 */
class DualNotificationHelper(
    private val context: Context,
    private val onStopDualMode: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val notificationManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private var receiverRegistered = false

    private val actionReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == ACTION_STOP_DUAL_MODE) {
                onStopDualMode()
            }
        }
    }

    fun ensureChannelAndReceiver() {
        if (notificationManager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dual Earbud Player",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Controls for Dual Earbud stereo split playback"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
        if (!receiverRegistered) {
            runCatching {
                ContextCompat.registerReceiver(
                    appContext,
                    actionReceiver,
                    IntentFilter(ACTION_STOP_DUAL_MODE),
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                receiverRegistered = true
            }
        }
    }

    fun updateNotification(
        leftTitle: String?,
        rightTitle: String?,
        leftPlaying: Boolean,
        rightPlaying: Boolean,
    ) {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        ensureChannelAndReceiver()
        val mgr = notificationManager ?: return

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            appContext,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(ACTION_STOP_DUAL_MODE).apply {
            setPackage(appContext.packageName)
        }
        val stopPending = PendingIntent.getBroadcast(
            appContext,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val leftLabel = leftTitle ?: "No track"
        val rightLabel = rightTitle ?: "No track"
        val statusIcon = if (leftPlaying || rightPlaying) "Playing" else "Paused"

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Dual Earbud Player • $statusIcon")
            .setContentText("L: $leftLabel  •  R: $rightLabel")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPending)
            .addAction(0, "Stop Dual Mode", stopPending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .build()

        runCatching {
            mgr.notify(NOTIFICATION_ID, notification)
        }
    }

    fun cancelNotification() {
        runCatching { notificationManager?.cancel(NOTIFICATION_ID) }
    }

    fun release() {
        cancelNotification()
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(actionReceiver) }
            receiverRegistered = false
        }
    }

    companion object {
        const val CHANNEL_ID = "auvora_dual_player"
        const val NOTIFICATION_ID = 4401
        const val ACTION_STOP_DUAL_MODE = "com.example.ACTION_STOP_DUAL_MODE"
    }
}
