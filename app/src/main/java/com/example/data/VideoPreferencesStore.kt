package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.VideoHistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap

private val videoPrefsDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getVideoPrefsDataStore(context: Context): DataStore<Preferences> {
    val file = context.applicationContext.preferencesDataStoreFile("sonora_video_prefs")
    val key = file.canonicalPath
    return videoPrefsDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.create(produceFile = { file })
    }
}

data class PersistedVideoPrefs(
    val favoriteUris: Set<String> = emptySet(),
    val hiddenUris: Set<String> = emptySet(),
    val pickedUris: Set<String> = emptySet(),
    val pinnedUris: Set<String> = emptySet(),
    val positionsMs: Map<String, Long> = emptyMap(),
    val history: List<VideoHistoryEntry> = emptyList(),
    val playbackSpeed: Float = 1.0f,
)

class VideoPreferencesStore(context: Context) {

    private val dataStore: DataStore<Preferences> = getVideoPrefsDataStore(context)

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_video_uris")
        val HIDDEN = stringSetPreferencesKey("hidden_video_uris")
        val PICKED = stringSetPreferencesKey("picked_video_uris")
        val PINNED = stringSetPreferencesKey("pinned_home_video_uris")
        val POSITIONS = stringSetPreferencesKey("video_positions_ms")
        val HISTORY = stringSetPreferencesKey("video_history")
        val PLAYBACK_SPEED = floatPreferencesKey("video_playback_speed")
    }

    val prefsFlow: Flow<PersistedVideoPrefs> = dataStore.data.map { prefs ->
        val posMap = (prefs[Keys.POSITIONS] ?: emptySet())
            .mapNotNull { entry ->
                val idx = entry.lastIndexOf('|')
                if (idx <= 0) null
                else {
                    val uri = entry.substring(0, idx)
                    val ms = entry.substring(idx + 1).toLongOrNull()
                    if (ms != null) uri to ms else null
                }
            }
            .toMap()

        val historyList = (prefs[Keys.HISTORY] ?: emptySet())
            .mapNotNull { entry ->
                val idx = entry.lastIndexOf('|')
                if (idx <= 0) null
                else {
                    val uri = entry.substring(0, idx)
                    val ts = entry.substring(idx + 1).toLongOrNull()
                    if (ts != null) VideoHistoryEntry(uri, ts) else null
                }
            }
            .sortedByDescending { it.playedAtEpochMs }

        PersistedVideoPrefs(
            favoriteUris = prefs[Keys.FAVORITES] ?: emptySet(),
            hiddenUris = prefs[Keys.HIDDEN] ?: emptySet(),
            pickedUris = prefs[Keys.PICKED] ?: emptySet(),
            pinnedUris = prefs[Keys.PINNED] ?: emptySet(),
            positionsMs = posMap,
            history = historyList,
            playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
        )
    }

    suspend fun toggleFavorite(uriString: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: emptySet()
            prefs[Keys.FAVORITES] = if (uriString in current) current - uriString else current + uriString
        }
    }

    suspend fun hideFromLibrary(uriString: String) {
        dataStore.edit { prefs ->
            val hidden = prefs[Keys.HIDDEN] ?: emptySet()
            prefs[Keys.HIDDEN] = hidden + uriString
            val picked = prefs[Keys.PICKED] ?: emptySet()
            if (uriString in picked) {
                prefs[Keys.PICKED] = picked - uriString
            }
        }
    }

    suspend fun restoreHiddenVideos() {
        dataStore.edit { prefs ->
            prefs[Keys.HIDDEN] = emptySet()
        }
    }

    suspend fun unhideVideo(uriString: String) {
        dataStore.edit { prefs ->
            val hidden = prefs[Keys.HIDDEN] ?: emptySet()
            prefs[Keys.HIDDEN] = hidden - uriString
        }
    }

    suspend fun unhideVideos(uris: Collection<String>) {
        if (uris.isEmpty()) return
        dataStore.edit { prefs ->
            val hidden = prefs[Keys.HIDDEN] ?: emptySet()
            prefs[Keys.HIDDEN] = hidden - uris.toSet()
        }
    }

    suspend fun addPickedUris(uris: List<String>) {
        if (uris.isEmpty()) return
        dataStore.edit { prefs ->
            val picked = prefs[Keys.PICKED] ?: emptySet()
            val hidden = prefs[Keys.HIDDEN] ?: emptySet()
            prefs[Keys.PICKED] = picked + uris
            prefs[Keys.HIDDEN] = hidden - uris.toSet()
        }
    }

    suspend fun savePosition(uriString: String, positionMs: Long) {
        dataStore.edit { prefs ->
            val current = (prefs[Keys.POSITIONS] ?: emptySet())
                .filterNot { it.startsWith("$uriString|") }
                .toMutableSet()
            if (positionMs > 0L) {
                current.add("$uriString|$positionMs")
            }
            prefs[Keys.POSITIONS] = current
        }
    }

    suspend fun recordHistory(uriString: String) {
        val now = System.currentTimeMillis()
        dataStore.edit { prefs ->
            val updated = (prefs[Keys.HISTORY] ?: emptySet())
                .filterNot { it.startsWith("$uriString|") }
                .toMutableList()
            updated.add("$uriString|$now")
            // Keep most recent 40 history entries
            val trimmed = updated.sortedByDescending { entry ->
                entry.substringAfterLast('|').toLongOrNull() ?: 0L
            }.take(40).toSet()
            prefs[Keys.HISTORY] = trimmed
        }
    }

    suspend fun clearHistory() {
        dataStore.edit { prefs ->
            prefs[Keys.HISTORY] = emptySet()
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed
        }
    }

    suspend fun setPinned(uriString: String, pinned: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED] ?: emptySet()
            prefs[Keys.PINNED] = if (pinned) current + uriString else current - uriString
        }
    }

    suspend fun unpinAll(uris: Collection<String>) {
        if (uris.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED] ?: emptySet()
            prefs[Keys.PINNED] = current - uris.toSet()
        }
    }
}
