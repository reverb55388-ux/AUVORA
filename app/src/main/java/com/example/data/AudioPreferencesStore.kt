package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioPrefsDataStore by preferencesDataStore(name = "auvora_audio_prefs")

data class PersistedAudioPrefs(
    val pickedAudioUris: Set<String> = emptySet(),
    val podcastPositionsSec: Map<String, Int> = emptyMap(),
    val playbackSpeed: Float = 1.0f,
)

class AudioPreferencesStore(private val context: Context) {

    private object Keys {
        val PICKED_URIS = stringSetPreferencesKey("picked_audio_uris")
        val PODCAST_POSITIONS = stringPreferencesKey("podcast_positions_sec")
        val PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
    }

    val prefsFlow: Flow<PersistedAudioPrefs> = context.audioPrefsDataStore.data.map { prefs ->
        PersistedAudioPrefs(
            pickedAudioUris = prefs[Keys.PICKED_URIS] ?: emptySet(),
            podcastPositionsSec = decodePositions(prefs[Keys.PODCAST_POSITIONS].orEmpty()),
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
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
