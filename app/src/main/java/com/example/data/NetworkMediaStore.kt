package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.media.NetworkMediaKind
import com.example.media.NetworkProtocol
import com.example.media.RecentNetworkLink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private val networkPrefsDataStores = ConcurrentHashMap<String, DataStore<Preferences>>()

private fun getNetworkPrefsDataStore(context: Context): DataStore<Preferences> {
    val file = context.applicationContext.preferencesDataStoreFile("auvora_network_prefs")
    val key = file.canonicalPath
    return networkPrefsDataStores.getOrPut(key) {
        PreferenceDataStoreFactory.create(produceFile = { file })
    }
}

class NetworkMediaStore(context: Context) {

    private val dataStore: DataStore<Preferences> = getNetworkPrefsDataStore(context)

    private object Keys {
        val RECENT_NETWORK_LINKS = stringPreferencesKey("recent_network_links_json")
    }

    val recentLinksFlow: Flow<List<RecentNetworkLink>> = dataStore.data.map { prefs ->
        decodeLinks(prefs[Keys.RECENT_NETWORK_LINKS])
    }

    suspend fun saveRecentLink(link: RecentNetworkLink) {
        val cleanUrl = link.url.trim()
        if (cleanUrl.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeLinks(prefs[Keys.RECENT_NETWORK_LINKS])
                .filterNot { it.url.equals(cleanUrl, ignoreCase = true) }
            val updated = (listOf(link.copy(url = cleanUrl)) + current).take(MAX_RECENT_LINKS)
            prefs[Keys.RECENT_NETWORK_LINKS] = encodeLinks(updated)
        }
    }

    suspend fun removeRecentLink(url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        dataStore.edit { prefs ->
            val current = decodeLinks(prefs[Keys.RECENT_NETWORK_LINKS])
                .filterNot { it.url.equals(cleanUrl, ignoreCase = true) }
            prefs[Keys.RECENT_NETWORK_LINKS] = encodeLinks(current)
        }
    }

    suspend fun clearRecentLinks() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.RECENT_NETWORK_LINKS)
        }
    }

    private fun encodeLinks(links: List<RecentNetworkLink>): String {
        val array = JSONArray()
        links.forEach { link ->
            val obj = JSONObject()
            obj.put("url", link.url)
            obj.put("title", link.title)
            obj.put("protocol", link.protocol.name)
            obj.put("mediaKind", link.mediaKind.name)
            obj.put("lastPlayedAtMs", link.lastPlayedAtMs)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeLinks(raw: String?): List<RecentNetworkLink> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url", "").trim().takeIf { it.isNotEmpty() } ?: continue
                    val protocol = runCatching {
                        NetworkProtocol.valueOf(obj.optString("protocol", NetworkProtocol.HTTPS.name))
                    }.getOrDefault(NetworkProtocol.HTTPS)
                    val kind = runCatching {
                        NetworkMediaKind.valueOf(obj.optString("mediaKind", NetworkMediaKind.VIDEO.name))
                    }.getOrDefault(NetworkMediaKind.VIDEO)
                    add(
                        RecentNetworkLink(
                            url = url,
                            title = obj.optString("title", url),
                            protocol = protocol,
                            mediaKind = kind,
                            lastPlayedAtMs = obj.optLong("lastPlayedAtMs", 0L),
                        )
                    )
                }
            }.sortedByDescending { it.lastPlayedAtMs }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val MAX_RECENT_LINKS = 25
    }
}
