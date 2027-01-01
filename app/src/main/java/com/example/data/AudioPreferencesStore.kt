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
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.AccentPalette
import com.example.model.AppearanceMode
import com.example.model.AudioEqualizerSettings
import com.example.model.AudioQuality
import com.example.model.EqPreset
import com.example.model.MediaViewStyle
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
    val trackPositionsSec: Map<String, Int> = emptyMap(),
    val audioPlayCounts: Map<String, Int> = emptyMap(),
    val playbackSpeed: Float = 1.0f,
    val firstLaunchPermissionsPrompted: Boolean = false,
    val hiddenAudioIds: Set<String> = emptySet(),
    val userSettings: UserSettings = UserSettings(),
    val equalizerSettings: AudioEqualizerSettings = AudioEqualizerSettings(),
)

class AudioPreferencesStore(context: Context) {

    private val dataStore: DataStore<Preferences> = getAudioPrefsDataStore(context)

    private object Keys {
        val PODCAST_POSITIONS = stringPreferencesKey("podcast_positions_sec")
        val TRACK_POSITIONS = stringPreferencesKey("track_positions_sec")
        val AUDIO_PLAY_COUNTS = stringPreferencesKey("audio_play_counts")
        val PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
        val FIRST_LAUNCH_PROMPTED = booleanPreferencesKey("first_launch_permissions_prompted")
        val HIDDEN_AUDIO_IDS = stringSetPreferencesKey("hidden_audio_ids")
        val AUDIO_QUALITY = stringPreferencesKey("setting_audio_quality")
        val CROSSFADE_SECONDS = intPreferencesKey("setting_crossfade_seconds")
        val GAPLESS = booleanPreferencesKey("setting_gapless_playback")
        val NORMALIZE_VOLUME = booleanPreferencesKey("setting_normalize_volume")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("setting_wifi_only_downloads")
        val SPATIAL_AUDIO = booleanPreferencesKey("setting_spatial_audio")
        val AMBIENT_GLOW = booleanPreferencesKey("setting_ambient_glow")
        val RELEASE_NOTIFS = booleanPreferencesKey("setting_release_notifications")
        val LIVE_ALERTS = booleanPreferencesKey("setting_live_alerts")
        val APPEARANCE_MODE = stringPreferencesKey("setting_appearance_mode")
        val MEDIA_VIEW_STYLE = stringPreferencesKey("setting_media_view_style")
        val ACCENT_PALETTE = stringPreferencesKey("setting_accent_palette")
        val LANGUAGE_TAG = stringPreferencesKey("setting_language_tag")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val EQ_BASS_BOOST = floatPreferencesKey("eq_bass_boost")
    }

    val prefsFlow: Flow<PersistedAudioPrefs> = dataStore.data.map { prefs ->
        val quality = prefs[Keys.AUDIO_QUALITY]?.let { name ->
            AudioQuality.entries.firstOrNull { it.name == name }
        } ?: AudioQuality.HIFI_LOSSLESS
        val appearance = prefs[Keys.APPEARANCE_MODE]?.let { name ->
            AppearanceMode.entries.firstOrNull { it.name == name }
        } ?: AppearanceMode.DARK
        val viewStyle = prefs[Keys.MEDIA_VIEW_STYLE]?.let { name ->
            MediaViewStyle.entries.firstOrNull { it.name == name }
        } ?: MediaViewStyle.LIST
        val accent = prefs[Keys.ACCENT_PALETTE]?.let { name ->
            AccentPalette.entries.firstOrNull { it.name == name }
        } ?: AccentPalette.VIOLET
        val langTag = prefs[Keys.LANGUAGE_TAG] ?: "en"

        val eqPreset = prefs[Keys.EQ_PRESET]?.let { name ->
            EqPreset.entries.firstOrNull { it.name == name }
        } ?: EqPreset.NORMAL
        val decodedBands = decodeEqBands(prefs[Keys.EQ_BANDS]) ?: eqPreset.bands
        val eqSettings = AudioEqualizerSettings(
            enabled = prefs[Keys.EQ_ENABLED] ?: true,
            preset = eqPreset,
            bands = decodedBands,
            bassBoost = (prefs[Keys.EQ_BASS_BOOST] ?: eqPreset.defaultBassBoost).coerceIn(0f, 1f),
        )

        PersistedAudioPrefs(
            podcastPositionsSec = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()),
            trackPositionsSec = decodePositions(prefs[Keys.TRACK_POSITIONS].orEmpty()),
            audioPlayCounts = decodePositions(prefs[Keys.AUDIO_PLAY_COUNTS].orEmpty()),
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
            firstLaunchPermissionsPrompted = prefs[Keys.FIRST_LAUNCH_PROMPTED] ?: false,
            hiddenAudioIds = prefs[Keys.HIDDEN_AUDIO_IDS] ?: emptySet(),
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
                appearanceMode = appearance,
                mediaViewStyle = viewStyle,
                accentPalette = accent,
                languageTag = langTag,
            ),
            equalizerSettings = eqSettings,
        )
    }

    suspend fun savePodcastPosition(episodeId: String, seconds: Int) {
        dataStore.edit { prefs ->
            val current = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()).toMutableMap()
            if (seconds <= 1) current.remove(episodeId) else current[episodeId] = seconds
            prefs[Keys.PODCAST_POSITIONS] = encodePositions(current)
        }
    }

    suspend fun saveTrackPosition(trackId: String, seconds: Int) {
        if (trackId.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodePositions(prefs[Keys.TRACK_POSITIONS].orEmpty()).toMutableMap()
            if (seconds <= 1) current.remove(trackId) else current[trackId] = seconds
            prefs[Keys.TRACK_POSITIONS] = encodePositions(current)
        }
    }

    suspend fun incrementTrackPlayCount(trackId: String) {
        if (trackId.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodePositions(prefs[Keys.AUDIO_PLAY_COUNTS].orEmpty()).toMutableMap()
            current[trackId] = (current[trackId] ?: 0) + 1
            prefs[Keys.AUDIO_PLAY_COUNTS] = encodePositions(current)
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

    suspend fun hideAudioIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_AUDIO_IDS] ?: emptySet()
            prefs[Keys.HIDDEN_AUDIO_IDS] = current + ids
        }
    }

    suspend fun unhideAudioIds(ids: Collection<String>) {
        if (ids.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_AUDIO_IDS] ?: emptySet()
            prefs[Keys.HIDDEN_AUDIO_IDS] = current - ids.toSet()
        }
    }

    suspend fun unhideAllAudio() {
        dataStore.edit { prefs ->
            prefs[Keys.HIDDEN_AUDIO_IDS] = emptySet()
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
            prefs[Keys.APPEARANCE_MODE] = settings.appearanceMode.name
            prefs[Keys.MEDIA_VIEW_STYLE] = settings.mediaViewStyle.name
            prefs[Keys.ACCENT_PALETTE] = settings.accentPalette.name
            prefs[Keys.LANGUAGE_TAG] = settings.languageTag
        }
    }

    suspend fun saveEqualizerSettings(eq: AudioEqualizerSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = eq.enabled
            prefs[Keys.EQ_PRESET] = eq.preset.name
            prefs[Keys.EQ_BANDS] = eq.bands.take(5).joinToString(",")
            prefs[Keys.EQ_BASS_BOOST] = eq.bassBoost.coerceIn(0f, 1f)
        }
    }

    private fun decodeEqBands(raw: String?): List<Float>? {
        if (raw.isNullOrBlank()) return null
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull()?.coerceIn(0f, 1f) }
        return if (parsed.size == 5) parsed else null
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
