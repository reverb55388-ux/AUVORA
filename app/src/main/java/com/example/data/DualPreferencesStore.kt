package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.model.RepeatMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.ConcurrentHashMap

private val dualPrefsDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getDualPrefsDataStore(context: Context): DataStore<Preferences> {
    val file = context.applicationContext.preferencesDataStoreFile("auvora_dual_earbud_prefs")
    val key = file.canonicalPath
    return dualPrefsDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.create(produceFile = { file })
    }
}

data class PersistedDualPrefs(
    val leftTrackId: String? = null,
    val rightTrackId: String? = null,
    val leftVolume: Float = 0.85f,
    val rightVolume: Float = 0.85f,
    val leftRepeat: RepeatMode = RepeatMode.OFF,
    val rightRepeat: RepeatMode = RepeatMode.OFF,
    val leftShuffle: Boolean = false,
    val rightShuffle: Boolean = false,
)

class DualPreferencesStore(context: Context) {

    private val dataStore = getDualPrefsDataStore(context)

    private object Keys {
        val LEFT_TRACK_ID = stringPreferencesKey("dual_left_track_id")
        val RIGHT_TRACK_ID = stringPreferencesKey("dual_right_track_id")
        val LEFT_VOLUME = floatPreferencesKey("dual_left_volume")
        val RIGHT_VOLUME = floatPreferencesKey("dual_right_volume")
        val LEFT_REPEAT = stringPreferencesKey("dual_left_repeat")
        val RIGHT_REPEAT = stringPreferencesKey("dual_right_repeat")
        val LEFT_SHUFFLE = booleanPreferencesKey("dual_left_shuffle")
        val RIGHT_SHUFFLE = booleanPreferencesKey("dual_right_shuffle")
    }

    val prefsFlow: Flow<PersistedDualPrefs> = dataStore.data.map { prefs ->
        PersistedDualPrefs(
            leftTrackId = prefs[Keys.LEFT_TRACK_ID],
            rightTrackId = prefs[Keys.RIGHT_TRACK_ID],
            leftVolume = (prefs[Keys.LEFT_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            rightVolume = (prefs[Keys.RIGHT_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            leftRepeat = prefs[Keys.LEFT_REPEAT]?.let { name ->
                RepeatMode.entries.firstOrNull { it.name == name }
            } ?: RepeatMode.OFF,
            rightRepeat = prefs[Keys.RIGHT_REPEAT]?.let { name ->
                RepeatMode.entries.firstOrNull { it.name == name }
            } ?: RepeatMode.OFF,
            leftShuffle = prefs[Keys.LEFT_SHUFFLE] ?: false,
            rightShuffle = prefs[Keys.RIGHT_SHUFFLE] ?: false,
        )
    }

    suspend fun saveSideTrack(isLeft: Boolean, trackId: String?) {
        val key = if (isLeft) Keys.LEFT_TRACK_ID else Keys.RIGHT_TRACK_ID
        dataStore.edit { prefs ->
            if (trackId == null) prefs.remove(key) else prefs[key] = trackId
        }
    }

    suspend fun saveSideVolume(isLeft: Boolean, volume: Float) {
        val key = if (isLeft) Keys.LEFT_VOLUME else Keys.RIGHT_VOLUME
        dataStore.edit { prefs ->
            prefs[key] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun saveSideRepeat(isLeft: Boolean, repeatMode: RepeatMode) {
        val key = if (isLeft) Keys.LEFT_REPEAT else Keys.RIGHT_REPEAT
        dataStore.edit { prefs ->
            prefs[key] = repeatMode.name
        }
    }

    suspend fun saveSideShuffle(isLeft: Boolean, shuffle: Boolean) {
        val key = if (isLeft) Keys.LEFT_SHUFFLE else Keys.RIGHT_SHUFFLE
        dataStore.edit { prefs ->
            prefs[key] = shuffle
        }
    }
}
