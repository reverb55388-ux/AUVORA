package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private val metadataOverridesDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getMetadataOverridesDataStore(context: Context): DataStore<Preferences> {
    val file = context.applicationContext.preferencesDataStoreFile("auvora_metadata_overrides")
    val key = file.canonicalPath
    return metadataOverridesDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.create(produceFile = { file })
    }
}

data class MediaTagOverride(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val coverUriString: String? = null,
    val description: String? = null,
)

/**
 * Persists user-edited metadata tags and custom cover art paths locally so edits survive
 * MediaStore rescans and app restarts even on read-only scoped-storage files.
 */
class MetadataOverridesStore(private val context: Context) {

    private val dataStore = getMetadataOverridesDataStore(context)

    private object Keys {
        val AUDIO_OVERRIDES = stringPreferencesKey("audio_tag_overrides_json")
        val VIDEO_OVERRIDES = stringPreferencesKey("video_tag_overrides_json")
    }

    val audioOverridesFlow: Flow<Map<String, MediaTagOverride>> = dataStore.data.map { prefs ->
        decodeMap(prefs[Keys.AUDIO_OVERRIDES])
    }

    val videoOverridesFlow: Flow<Map<String, MediaTagOverride>> = dataStore.data.map { prefs ->
        decodeMap(prefs[Keys.VIDEO_OVERRIDES])
    }

    suspend fun saveAudioOverride(trackId: String, override: MediaTagOverride) {
        dataStore.edit { prefs ->
            val current = decodeMap(prefs[Keys.AUDIO_OVERRIDES]).toMutableMap()
            current[trackId] = override
            prefs[Keys.AUDIO_OVERRIDES] = encodeMap(current)
        }
    }

    suspend fun saveVideoOverride(videoUriString: String, override: MediaTagOverride) {
        dataStore.edit { prefs ->
            val current = decodeMap(prefs[Keys.VIDEO_OVERRIDES]).toMutableMap()
            current[videoUriString] = override
            prefs[Keys.VIDEO_OVERRIDES] = encodeMap(current)
        }
    }

    suspend fun removeAudioOverride(trackId: String) {
        dataStore.edit { prefs ->
            val current = decodeMap(prefs[Keys.AUDIO_OVERRIDES]).toMutableMap()
            current.remove(trackId)
            prefs[Keys.AUDIO_OVERRIDES] = encodeMap(current)
        }
    }

    /**
     * Copies an image selected via Android Photo Picker into internal app storage
     * so the custom album cover remains readable after app restarts without storage permissions.
     */
    suspend fun copyCoverToInternalStorage(mediaId: String, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = mediaId.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(60)
            val coversDir = File(context.applicationContext.filesDir, "custom_covers").apply { mkdirs() }
            val outFile = File(coversDir, "cover_${safeName}_${System.currentTimeMillis()}.jpg")
            context.applicationContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(outFile).toString()
        }.getOrNull()
    }

    private fun encodeMap(map: Map<String, MediaTagOverride>): String {
        val root = JSONObject()
        map.forEach { (key, ov) ->
            val obj = JSONObject()
            if (ov.title != null) obj.put("title", ov.title)
            if (ov.artist != null) obj.put("artist", ov.artist)
            if (ov.album != null) obj.put("album", ov.album)
            if (ov.coverUriString != null) obj.put("cover", ov.coverUriString)
            if (ov.description != null) obj.put("description", ov.description)
            root.put(key, obj)
        }
        return root.toString()
    }

    private fun decodeMap(raw: String?): Map<String, MediaTagOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val out = linkedMapOf<String, MediaTagOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                out[k] = MediaTagOverride(
                    title = if (obj.has("title")) obj.optString("title") else null,
                    artist = if (obj.has("artist")) obj.optString("artist") else null,
                    album = if (obj.has("album")) obj.optString("album") else null,
                    coverUriString = if (obj.has("cover")) obj.optString("cover") else null,
                    description = if (obj.has("description")) obj.optString("description") else null,
                )
            }
            out
        }.getOrDefault(emptyMap())
    }
}
