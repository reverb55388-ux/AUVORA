package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.AudioQuality
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap

private val audioPrefsDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getAudioPrefsDataStore(context: Context): DataStore<Preferences> {
    val file = context.applicationContext.preferencesDataStoreFile("auvora_audio_prefs")
    val key = file.canonicalPath
    return audioPrefsDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.create(produceFile = { file })
    }
}

data class PersistedAudioPrefs(
    val podcastPositionsSec: Map<String, Int> = emptyMap(),
    val playbackSpeed: Float = 1.0f,
    val firstLaunchPermissionsPrompted: Boolean = false,
    val userSettings: UserSettings = UserSettings(),
)

class AudioPreferencesStore(context: Context) {

    private val dataStore: DataStore<Preferences> = getAudioPrefsDataStore(context)

    private object Keys {
        val PODCAST_POSITIONS = stringPreferencesKey("podcast_positions_sec")
        val PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
        val FIRST_LAUNCH_PROMPTED = booleanPreferencesKey("first_launch_permissions_prompted")
        val AUDIO_QUALITY = stringPreferencesKey("setting_audio_quality")
        val CROSSFADE_SECONDS = intPreferencesKey("setting_crossfade_seconds")
        val GAPLESS = booleanPreferencesKey("setting_gapless_playback")
        val NORMALIZE_VOLUME = booleanPreferencesKey("setting_normalize_volume")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("setting_wifi_only_downloads")
        val SPATIAL_AUDIO = booleanPreferencesKey("setting_spatial_audio")
        val AMBIENT_GLOW = booleanPreferencesKey("setting_ambient_glow")
        val RELEASE_NOTIFS = booleanPreferencesKey("setting_release_notifications")
        val LIVE_ALERTS = booleanPreferencesKey("setting_live_alerts")
    }

    val prefsFlow: Flow<PersistedAudioPrefs> = dataStore.data.map { prefs ->
        val quality = prefs[Keys.AUDIO_QUALITY]?.let { name ->
            AudioQuality.entries.firstOrNull { it.name == name }
        } ?: AudioQuality.HIFI_LOSSLESS

        PersistedAudioPrefs(
            podcastPositionsSec = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()),
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            firstLaunchPermissionsPrompted = prefs[Keys.FIRST_LAUNCH_PROMPTED] ?: false,
            userSettings = UserSettings(
                audioQuality = quality,
                crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 4,
                gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
                normalizeVolume = prefs[Keys.NORMALIZE_VOLUME] ?: true,
                wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: true,
                spatialAudio = prefs[Keys.SPATIAL_AUDIO] ?: true,
                ambientGlowEnabled = prefs[Keys.AMBIENT_GLOW] ?: true,
                releaseNotifications = prefs[Keys.RELEASE_NOTIFS] ?: true,
                liveSessionAlerts = prefs[Keys.LIVE_ALERTS] ?: true,
            ),
        )
    }

    suspend fun savePodcastPosition(episodeId: String, seconds: Int) {
        dataStore.edit { prefs ->
            val current = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()).toMutableMap()
            if (seconds <= 1) current.remove(episodeId) else current[episodeId] = seconds
            prefs[Keys.PODCAST_POSITIONS] = encodePositions(current)
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed
        }
    }

    suspend fun markFirstLaunchPermissionsPrompted() {
        dataStore.edit { prefs ->
            prefs[Keys.FIRST_LAUNCH_PROMPTED] = true
        }
    }

    suspend fun saveUserSettings(settings: UserSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.AUDIO_QUALITY] = settings.audioQuality.name
            prefs[Keys.CROSSFADE_SECONDS] = settings.crossfadeSeconds
            prefs[Keys.GAPLESS] = settings.gaplessPlayback
            prefs[Keys.NORMALIZE_VOLUME] = settings.normalizeVolume
            prefs[Keys.WIFI_ONLY_DOWNLOADS] = settings.wifiOnlyDownloads
            prefs[Keys.SPATIAL_AUDIO] = settings.spatialAudio
            prefs[Keys.AMBIENT_GLOW] = settings.ambientGlowEnabled
            prefs[Keys.RELEASE_NOTIFS] = settings.releaseNotifications
            prefs[Keys.LIVE_ALERTS] = settings.liveSessionAlerts
        }
    }

    private fun decodePositions(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split("\n").mapNotNull { line ->
            val idx = line.lastIndexOf('=')
            if (idx <= 0) null
            else line.substring(0, idx) to (line.substring(idx + 1).toIntOrNull() ?: 0)
        }.toMap()
    }

    private fun encodePositions(map: Map<String, Int>): String {
        return map.entries.joinToString("\n") { "${it.key}=${it.value}" }
    }
}
