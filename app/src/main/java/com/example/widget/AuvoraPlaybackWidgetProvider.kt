package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.media.AuvoraPlaybackService

data class WidgetPlaybackSnapshot(
    val title: String,
    val subtitle: String,
    val isPlaying: Boolean,
    val isVideo: Boolean,
)

object AuvoraWidgetActionDispatcher {
    private val lock = Any()
    private var audioController: PlaybackCallbacks? = null
    private var videoController: PlaybackCallbacks? = null

    private data class PlaybackCallbacks(
        val onPlayPause: () -> Unit,
        val onNext: () -> Unit,
        val onPrevious: () -> Unit,
    )

    fun registerAudioController(
        onPlayPause: () -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit,
    ): () -> Unit {
        val cb = PlaybackCallbacks(onPlayPause, onNext, onPrevious)
        synchronized(lock) { audioController = cb }
        return {
            synchronized(lock) {
                if (audioController === cb) audioController = null
            }
        }
    }

    fun registerVideoController(
        onPlayPause: () -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit,
    ): () -> Unit {
        val cb = PlaybackCallbacks(onPlayPause, onNext, onPrevious)
        synchronized(lock) { videoController = cb }
        return {
            synchronized(lock) {
                if (videoController === cb) videoController = null
            }
        }
    }

    fun isVideoControllerActive(): Boolean = synchronized(lock) { videoController != null }

    fun dispatch(context: Context, action: String): Boolean {
        val active = synchronized(lock) { videoController ?: audioController }
        if (active != null) {
            when (action) {
                AuvoraPlaybackWidgetProvider.ACTION_WIDGET_PLAY_PAUSE -> active.onPlayPause()
                AuvoraPlaybackWidgetProvider.ACTION_WIDGET_NEXT -> active.onNext()
                AuvoraPlaybackWidgetProvider.ACTION_WIDGET_PREVIOUS -> active.onPrevious()
                else -> return false
            }
            return true
        }
        val serviceAction = when (action) {
            AuvoraPlaybackWidgetProvider.ACTION_WIDGET_PLAY_PAUSE -> AuvoraPlaybackService.ACTION_WIDGET_PLAY_PAUSE
            AuvoraPlaybackWidgetProvider.ACTION_WIDGET_NEXT -> AuvoraPlaybackService.ACTION_WIDGET_NEXT
            AuvoraPlaybackWidgetProvider.ACTION_WIDGET_PREVIOUS -> AuvoraPlaybackService.ACTION_WIDGET_PREVIOUS
            else -> return false
        }
        runCatching {
            context.startService(
                Intent(context, AuvoraPlaybackService::class.java).setAction(serviceAction),
            )
        }
        return true
    }
}

class AuvoraPlaybackWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val snapshot = readSnapshot(context)
        appWidgetIds.forEach { appWidgetId ->
            appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(context, snapshot))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_WIDGET_PLAY_PAUSE ||
            action == ACTION_WIDGET_NEXT ||
            action == ACTION_WIDGET_PREVIOUS
        ) {
            AuvoraWidgetActionDispatcher.dispatch(context, action)
            refreshAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.widget.ACTION_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.example.widget.ACTION_NEXT"
        const val ACTION_WIDGET_PREVIOUS = "com.example.widget.ACTION_PREVIOUS"

        private const val PREFS_NAME = "auvora_widget_state"
        private const val KEY_TITLE = "media_title"
        private const val KEY_SUBTITLE = "media_subtitle"
        private const val KEY_IS_PLAYING = "is_playing"
        private const val KEY_IS_VIDEO = "is_video"

        fun updateWidgetState(
            context: Context,
            title: String?,
            subtitle: String?,
            isPlaying: Boolean,
            isVideo: Boolean,
        ) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_TITLE, title?.trim().orEmpty())
                .putString(KEY_SUBTITLE, subtitle?.trim().orEmpty())
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .putBoolean(KEY_IS_VIDEO, isVideo)
                .apply()
            refreshAllWidgets(context)
        }

        fun readSnapshot(context: Context): WidgetPlaybackSnapshot {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedTitle = prefs.getString(KEY_TITLE, null)?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.widget_idle_title)
            val savedSubtitle = prefs.getString(KEY_SUBTITLE, null)?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.widget_idle_subtitle)
            return WidgetPlaybackSnapshot(
                title = savedTitle,
                subtitle = savedSubtitle,
                isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
                isVideo = prefs.getBoolean(KEY_IS_VIDEO, false),
            )
        }

        fun refreshAllWidgets(context: Context) {
            val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            val component = ComponentName(context, AuvoraPlaybackWidgetProvider::class.java)
            val ids = runCatching { manager.getAppWidgetIds(component) }.getOrNull() ?: return
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, readSnapshot(context))
            ids.forEach { id ->
                runCatching { manager.updateAppWidget(id, views) }
            }
        }

        fun buildRemoteViews(context: Context, snapshot: WidgetPlaybackSnapshot): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_auvora_player)
            views.setTextViewText(R.id.widget_title, snapshot.title)
            views.setTextViewText(R.id.widget_subtitle, snapshot.subtitle)
            views.setImageViewResource(
                R.id.widget_media_icon,
                if (snapshot.isVideo) R.drawable.ic_widget_video else R.drawable.ic_widget_music_note,
            )
            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPending = PendingIntent.getActivity(
                context,
                100,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPending)
            views.setOnClickPendingIntent(
                R.id.widget_btn_prev,
                actionPendingIntent(context, ACTION_WIDGET_PREVIOUS, 101),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_play_pause,
                actionPendingIntent(context, ACTION_WIDGET_PLAY_PAUSE, 102),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                actionPendingIntent(context, ACTION_WIDGET_NEXT, 103),
            )
            return views
        }

        private fun actionPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, AuvoraPlaybackWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }
    }
}
