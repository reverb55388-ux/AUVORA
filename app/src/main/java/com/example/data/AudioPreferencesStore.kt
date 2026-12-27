package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioQuality
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioPrefsDataStore by preferencesDataStore(name = "auvora_audio_prefs")

data class PersistedAudioPrefs(
    val pickedAudioUris: Set<String> = emptySet(),
    val podcastPositionsSec: Map<String, Int> = emptyMap(),
    val playbackSpeed: Float = 1.0f,
    val roomCatalogSeeded: Boolean = false,
    val userSettings: UserSettings = UserSettings(),
)

class AudioPreferencesStore(private val context: Context) {

    private object Keys {
        val PICKED_URIS = stringSetPreferencesKey("picked_audio_uris")
        val PODCAST_POSITIONS = stringPreferencesKey("podcast_positions_sec")
        val PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
        val ROOM_CATALOG_SEEDED = booleanPreferencesKey("room_catalog_seeded")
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

    val prefsFlow: Flow<PersistedAudioPrefs> = context.audioPrefsDataStore.data.map { prefs ->
        val quality = prefs[Keys.AUDIO_QUALITY]?.let { name ->
            AudioQuality.entries.firstOrNull { it.name == name }
        } ?: AudioQuality.HIFI_LOSSLESS

        PersistedAudioPrefs(
            pickedAudioUris = prefs[Keys.PICKED_URIS] ?: emptySet(),
            podcastPositionsSec = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()),
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            roomCatalogSeeded = prefs[Keys.ROOM_CATALOG_SEEDED] ?: false,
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

    suspend fun addPickedAudioUris(uris: List<String>) {
        context.audioPrefsDataStore.edit { prefs ->
            prefs[Keys.PICKED_URIS] = (prefs[Keys.PICKED_URIS] ?: emptySet()) + uris
        }
    }

    suspend fun savePodcastPosition(episodeId: String, seconds: Int) {
        context.audioPrefsDataStore.edit { prefs ->
            val current = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()).toMutableMap()
            if (seconds <= 1) current.remove(episodeId) else current[episodeId] = seconds
            prefs[Keys.PODCAST_POSITIONS] = encodePositions(current)
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        context.audioPrefsDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed
        }
    }

    suspend fun markRoomCatalogSeeded() {
        context.audioPrefsDataStore.edit { prefs ->
            prefs[Keys.ROOM_CATALOG_SEEDED] = true
        }
    }

    suspend fun saveUserSettings(settings: UserSettings) {
        context.audioPrefsDataStore.edit { prefs ->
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
