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
import com.example.model.DiscoveredSourceRecord
import com.example.model.MediaSourceType
import com.example.model.SourceIdentificationConfidence
import com.example.model.SubtitleColorOption
import com.example.model.SubtitlePositionOption
import com.example.model.SubtitleSizeOption
import com.example.model.VideoHistoryEntry
import com.example.model.VideoPlayerSettings
import com.example.model.VideoResizeMode
import com.example.model.VideoSourceAttribution
import com.example.model.VideoSubtitleConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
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
    val playerSettings: VideoPlayerSettings = VideoPlayerSettings(),
    val sourceAttributions: Map<String, VideoSourceAttribution> = emptyMap(),
    val discoveredSources: List<DiscoveredSourceRecord> = emptyList(),
    val hasSeenPlayerTutorial: Boolean = false,
    val subtitleConfigsByVideo: Map<String, VideoSubtitleConfig> = emptyMap(),
    val privateVideoUris: Set<String> = emptySet(),
    val privatePinHash: String? = null,
    val playCounts: Map<String, Int> = emptyMap(),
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
        val SOURCE_ATTRIBUTIONS = stringPreferencesKey("video_source_attributions_json")
        val DISCOVERED_SOURCES = stringPreferencesKey("discovered_video_sources_json")

        // Advanced Video Player Settings
        val DEFAULT_ASPECT = stringPreferencesKey("video_default_aspect")
        val GESTURES_ENABLED = booleanPreferencesKey("video_gestures_enabled")
        val DOUBLE_TAP_SEEK = booleanPreferencesKey("video_double_tap_seek")
        val SEEK_DURATION_SEC = intPreferencesKey("video_seek_duration_sec")
        val BRIGHTNESS_GESTURE = booleanPreferencesKey("video_brightness_gesture")
        val VOLUME_GESTURE = booleanPreferencesKey("video_volume_gesture")
        val AUTO_ROTATION = booleanPreferencesKey("video_auto_rotation")
        val KEEP_SCREEN_ON = booleanPreferencesKey("video_keep_screen_on")
        val RESUME_PLAYBACK = booleanPreferencesKey("video_resume_playback")
        val SUBTITLE_SIZE = stringPreferencesKey("video_subtitle_size")
        val SUBTITLE_COLOR = stringPreferencesKey("video_subtitle_color")
        val SUBTITLE_POSITION = stringPreferencesKey("video_subtitle_position")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("video_background_playback")
        val PIP_ENABLED = booleanPreferencesKey("video_pip_enabled")
        val HAS_SEEN_PLAYER_TUTORIAL = booleanPreferencesKey("has_seen_video_player_tutorial")
        val SUBTITLE_CONFIGS_JSON = stringPreferencesKey("video_subtitle_configs_json")
        val PRIVATE_VIDEO_URIS = stringSetPreferencesKey("private_folder_video_uris")
        val PRIVATE_PIN_HASH = stringPreferencesKey("private_folder_pin_hash")
        val VIDEO_PLAY_COUNTS = stringSetPreferencesKey("video_play_counts")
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

        val speed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f
        val aspect = runCatching {
            VideoResizeMode.valueOf(prefs[Keys.DEFAULT_ASPECT] ?: VideoResizeMode.FIT.name)
        }.getOrDefault(VideoResizeMode.FIT)
        val subSize = runCatching {
            SubtitleSizeOption.valueOf(prefs[Keys.SUBTITLE_SIZE] ?: SubtitleSizeOption.MEDIUM.name)
        }.getOrDefault(SubtitleSizeOption.MEDIUM)
        val subColor = runCatching {
            SubtitleColorOption.valueOf(prefs[Keys.SUBTITLE_COLOR] ?: SubtitleColorOption.WHITE.name)
        }.getOrDefault(SubtitleColorOption.WHITE)
        val subPos = runCatching {
            SubtitlePositionOption.valueOf(prefs[Keys.SUBTITLE_POSITION] ?: SubtitlePositionOption.BOTTOM.name)
        }.getOrDefault(SubtitlePositionOption.BOTTOM)

        val settings = VideoPlayerSettings(
            defaultSpeed = speed,
            defaultAspectRatio = aspect,
            gesturesEnabled = prefs[Keys.GESTURES_ENABLED] ?: true,
            doubleTapSeekEnabled = prefs[Keys.DOUBLE_TAP_SEEK] ?: true,
            seekDurationSeconds = (prefs[Keys.SEEK_DURATION_SEC] ?: 10).coerceIn(5, 30),
            brightnessGestureEnabled = prefs[Keys.BRIGHTNESS_GESTURE] ?: true,
            volumeGestureEnabled = prefs[Keys.VOLUME_GESTURE] ?: true,
            autoRotationEnabled = prefs[Keys.AUTO_ROTATION] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            resumePlaybackEnabled = prefs[Keys.RESUME_PLAYBACK] ?: true,
            subtitleSize = subSize,
            subtitleColor = subColor,
            subtitlePosition = subPos,
            backgroundPlaybackEnabled = prefs[Keys.BACKGROUND_PLAYBACK] ?: true,
            pipEnabled = prefs[Keys.PIP_ENABLED] ?: true,
        )

        val playCountMap = (prefs[Keys.VIDEO_PLAY_COUNTS] ?: emptySet())
            .mapNotNull { entry ->
                val idx = entry.lastIndexOf('|')
                if (idx <= 0) null
                else {
                    val uri = entry.substring(0, idx)
                    val count = entry.substring(idx + 1).toIntOrNull()
                    if (count != null && count > 0) uri to count else null
                }
            }
            .toMap()

        PersistedVideoPrefs(
            favoriteUris = prefs[Keys.FAVORITES] ?: emptySet(),
            hiddenUris = prefs[Keys.HIDDEN] ?: emptySet(),
            pickedUris = prefs[Keys.PICKED] ?: emptySet(),
            pinnedUris = prefs[Keys.PINNED] ?: emptySet(),
            positionsMs = posMap,
            history = historyList,
            playbackSpeed = speed,
            playerSettings = settings,
            sourceAttributions = decodeAttributions(prefs[Keys.SOURCE_ATTRIBUTIONS]),
            discoveredSources = decodeDiscoveredSources(prefs[Keys.DISCOVERED_SOURCES]),
            hasSeenPlayerTutorial = prefs[Keys.HAS_SEEN_PLAYER_TUTORIAL] ?: false,
            subtitleConfigsByVideo = decodeSubtitleConfigs(prefs[Keys.SUBTITLE_CONFIGS_JSON]),
            privateVideoUris = prefs[Keys.PRIVATE_VIDEO_URIS] ?: emptySet(),
            privatePinHash = prefs[Keys.PRIVATE_PIN_HASH]?.takeIf { it.isNotBlank() },
            playCounts = playCountMap,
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

    suspend fun incrementPlayCount(uriString: String) {
        if (uriString.isBlank()) return
        dataStore.edit { prefs ->
            val current = (prefs[Keys.VIDEO_PLAY_COUNTS] ?: emptySet()).toMutableSet()
            val existingEntry = current.firstOrNull { it.startsWith("$uriString|") }
            val nextCount = ((existingEntry?.substringAfterLast('|')?.toIntOrNull()) ?: 0) + 1
            if (existingEntry != null) current.remove(existingEntry)
            current.add("$uriString|$nextCount")
            prefs[Keys.VIDEO_PLAY_COUNTS] = current
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed
        }
    }

    suspend fun savePlayerSettings(settings: VideoPlayerSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = settings.defaultSpeed
            prefs[Keys.DEFAULT_ASPECT] = settings.defaultAspectRatio.name
            prefs[Keys.GESTURES_ENABLED] = settings.gesturesEnabled
            prefs[Keys.DOUBLE_TAP_SEEK] = settings.doubleTapSeekEnabled
            prefs[Keys.SEEK_DURATION_SEC] = settings.seekDurationSeconds
            prefs[Keys.BRIGHTNESS_GESTURE] = settings.brightnessGestureEnabled
            prefs[Keys.VOLUME_GESTURE] = settings.volumeGestureEnabled
            prefs[Keys.AUTO_ROTATION] = settings.autoRotationEnabled
            prefs[Keys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[Keys.RESUME_PLAYBACK] = settings.resumePlaybackEnabled
            prefs[Keys.SUBTITLE_SIZE] = settings.subtitleSize.name
            prefs[Keys.SUBTITLE_COLOR] = settings.subtitleColor.name
            prefs[Keys.SUBTITLE_POSITION] = settings.subtitlePosition.name
            prefs[Keys.BACKGROUND_PLAYBACK] = settings.backgroundPlaybackEnabled
            prefs[Keys.PIP_ENABLED] = settings.pipEnabled
        }
    }

    suspend fun setPlayerTutorialSeen(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_PLAYER_TUTORIAL] = seen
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

    suspend fun saveSourceAttribution(attribution: VideoSourceAttribution) {
        if (attribution.videoUriString.isBlank()) return
        dataStore.edit { prefs ->
            val existing = decodeAttributions(prefs[Keys.SOURCE_ATTRIBUTIONS]).toMutableMap()
            existing[attribution.videoUriString] = attribution
            prefs[Keys.SOURCE_ATTRIBUTIONS] = encodeAttributions(existing)
        }
    }

    suspend fun recordDiscoveredSources(records: List<DiscoveredSourceRecord>) {
        if (records.isEmpty()) return
        dataStore.edit { prefs ->
            val existing = decodeDiscoveredSources(prefs[Keys.DISCOVERED_SOURCES])
                .associateBy { it.sourceKey }
                .toMutableMap()
            var changed = false
            records.forEach { rec ->
                if (rec.sourceKey.isNotBlank() && !existing.containsKey(rec.sourceKey)) {
                    existing[rec.sourceKey] = rec
                    changed = true
                }
            }
            if (changed) {
                prefs[Keys.DISCOVERED_SOURCES] = encodeDiscoveredSources(existing.values.toList())
            }
        }
    }

    private fun encodeAttributions(map: Map<String, VideoSourceAttribution>): String {
        val array = JSONArray()
        map.values.forEach { attr ->
            val obj = JSONObject()
            obj.put("videoUriString", attr.videoUriString)
            attr.sourceUrl?.let { obj.put("source_url", it) }
            attr.sourceDomain?.let { obj.put("source_domain", it) }
            attr.sourceWebsite?.let { obj.put("source_website", it.name) }
            attr.downloadedByApp?.let { obj.put("downloaded_by_app", it.name) }
            obj.put("matched_logo_id", attr.matchedLogoId)
            obj.put("confidence", attr.confidence.name)
            attr.discoveredUnverifiedSourceKey?.let { obj.put("unverified_key", it) }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeAttributions(raw: String?): Map<String, VideoSourceAttribution> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            val result = LinkedHashMap<String, VideoSourceAttribution>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val uri = obj.optString("videoUriString", "").takeIf { it.isNotBlank() } ?: continue
                val website = obj.optString("source_website", "")
                    .takeIf { it.isNotBlank() }
                    ?.let { runCatching { MediaSourceType.valueOf(it) }.getOrNull() }
                val downloader = obj.optString("downloaded_by_app", "")
                    .takeIf { it.isNotBlank() }
                    ?.let { runCatching { MediaSourceType.valueOf(it) }.getOrNull() }
                val confidence = obj.optString("confidence", "")
                    .takeIf { it.isNotBlank() }
                    ?.let { runCatching { SourceIdentificationConfidence.valueOf(it) }.getOrNull() }
                    ?: SourceIdentificationConfidence.UNKNOWN
                result[uri] = VideoSourceAttribution(
                    videoUriString = uri,
                    sourceUrl = obj.optString("source_url", "").takeIf { it.isNotBlank() },
                    sourceDomain = obj.optString("source_domain", "").takeIf { it.isNotBlank() },
                    sourceWebsite = website,
                    downloadedByApp = downloader,
                    matchedLogoId = obj.optString("matched_logo_id", SourceLogoLibrary.UNKNOWN_LOGO_ID),
                    confidence = confidence,
                    discoveredUnverifiedSourceKey = obj.optString("unverified_key", "").takeIf { it.isNotBlank() },
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeDiscoveredSources(list: List<DiscoveredSourceRecord>): String {
        val array = JSONArray()
        list.takeLast(100).forEach { rec ->
            val obj = JSONObject()
            obj.put("sourceKey", rec.sourceKey)
            obj.put("displayHint", rec.displayHint)
            obj.put("evidenceType", rec.evidenceType)
            obj.put("detectedAtMs", rec.detectedAtMs)
            rec.matchedLogoId?.let { obj.put("matchedLogoId", it) }
            obj.put("status", rec.status)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeDiscoveredSources(raw: String?): List<DiscoveredSourceRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val key = obj.optString("sourceKey", "").takeIf { it.isNotBlank() } ?: continue
                    add(
                        DiscoveredSourceRecord(
                            sourceKey = key,
                            displayHint = obj.optString("displayHint", key),
                            evidenceType = obj.optString("evidenceType", "UNKNOWN"),
                            detectedAtMs = obj.optLong("detectedAtMs", 0L),
                            matchedLogoId = obj.optString("matchedLogoId", "").takeIf { it.isNotBlank() },
                            status = obj.optString("status", "UNREGISTERED_NEEDS_OFFICIAL_ASSET"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveSubtitleConfig(config: VideoSubtitleConfig) {
        if (config.videoUriString.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodeSubtitleConfigs(prefs[Keys.SUBTITLE_CONFIGS_JSON]).toMutableMap()
            current[config.videoUriString] = config
            prefs[Keys.SUBTITLE_CONFIGS_JSON] = encodeSubtitleConfigs(current)
        }
    }

    private fun encodeSubtitleConfigs(map: Map<String, VideoSubtitleConfig>): String {
        val array = JSONArray()
        map.values.forEach { cfg ->
            val obj = JSONObject()
            obj.put("videoUriString", cfg.videoUriString)
            cfg.externalSubtitleUriString?.let { obj.put("extUri", it) }
            cfg.externalSubtitleName?.let { obj.put("extName", it) }
            obj.put("enabled", cfg.enabled)
            obj.put("timingOffsetMs", cfg.timingOffsetMs)
            cfg.sizeOption?.let { obj.put("size", it.name) }
            cfg.colorOption?.let { obj.put("color", it.name) }
            cfg.positionOption?.let { obj.put("pos", it.name) }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeSubtitleConfigs(raw: String?): Map<String, VideoSubtitleConfig> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(raw)
            val result = LinkedHashMap<String, VideoSubtitleConfig>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val uri = obj.optString("videoUriString", "").takeIf { it.isNotBlank() } ?: continue
                val sizeOpt = obj.optString("size", "").takeIf { it.isNotBlank() }
                    ?.let { runCatching { SubtitleSizeOption.valueOf(it) }.getOrNull() }
                val colorOpt = obj.optString("color", "").takeIf { it.isNotBlank() }
                    ?.let { runCatching { SubtitleColorOption.valueOf(it) }.getOrNull() }
                val posOpt = obj.optString("pos", "").takeIf { it.isNotBlank() }
                    ?.let { runCatching { SubtitlePositionOption.valueOf(it) }.getOrNull() }
                result[uri] = VideoSubtitleConfig(
                    videoUriString = uri,
                    externalSubtitleUriString = obj.optString("extUri", "").takeIf { it.isNotBlank() },
                    externalSubtitleName = obj.optString("extName", "").takeIf { it.isNotBlank() },
                    enabled = obj.optBoolean("enabled", true),
                    timingOffsetMs = obj.optLong("timingOffsetMs", 0L),
                    sizeOption = sizeOpt,
                    colorOption = colorOpt,
                    positionOption = posOpt,
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    suspend fun setPrivatePin(pin: String) {
        val clean = pin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) return
        val hashed = hashPrivatePin(clean)
        dataStore.edit { prefs ->
            prefs[Keys.PRIVATE_PIN_HASH] = hashed
        }
    }

    suspend fun addVideoToPrivateFolder(uriString: String) {
        if (uriString.isBlank()) return
        dataStore.edit { prefs ->
            val existing = prefs[Keys.PRIVATE_VIDEO_URIS] ?: emptySet()
            prefs[Keys.PRIVATE_VIDEO_URIS] = existing + uriString
            val pinned = prefs[Keys.PINNED] ?: emptySet()
            if (uriString in pinned) {
                prefs[Keys.PINNED] = pinned - uriString
            }
            val hidden = prefs[Keys.HIDDEN] ?: emptySet()
            if (uriString in hidden) {
                prefs[Keys.HIDDEN] = hidden - uriString
            }
        }
    }

    suspend fun removeVideoFromPrivateFolder(uriString: String) {
        if (uriString.isBlank()) return
        dataStore.edit { prefs ->
            val existing = prefs[Keys.PRIVATE_VIDEO_URIS] ?: emptySet()
            prefs[Keys.PRIVATE_VIDEO_URIS] = existing - uriString
        }
    }

    suspend fun removeVideosFromPrivateFolder(uris: Collection<String>) {
        if (uris.isEmpty()) return
        dataStore.edit { prefs ->
            val existing = prefs[Keys.PRIVATE_VIDEO_URIS] ?: emptySet()
            prefs[Keys.PRIVATE_VIDEO_URIS] = existing - uris.toSet()
        }
    }

    suspend fun restoreFromBackup(
        favoriteUris: Set<String>,
        hiddenUris: Set<String>,
        pinnedUris: Set<String>,
        positionsMs: Map<String, Long>,
        history: List<VideoHistoryEntry>,
        playCounts: Map<String, Int>,
        playbackSpeed: Float,
        playerSettings: VideoPlayerSettings,
        hasSeenPlayerTutorial: Boolean,
        subtitleConfigsByVideo: Map<String, VideoSubtitleConfig>,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.FAVORITES] = (prefs[Keys.FAVORITES] ?: emptySet()) + favoriteUris
            prefs[Keys.HIDDEN] = (prefs[Keys.HIDDEN] ?: emptySet()) + hiddenUris
            prefs[Keys.PINNED] = (prefs[Keys.PINNED] ?: emptySet()) + pinnedUris

            val existingPos = (prefs[Keys.POSITIONS] ?: emptySet())
                .mapNotNull { entry ->
                    val idx = entry.lastIndexOf('|')
                    if (idx <= 0) null else entry.substring(0, idx) to (entry.substring(idx + 1).toLongOrNull() ?: 0L)
                }.toMap().toMutableMap()
            positionsMs.forEach { (u, pos) -> if (pos > 0L) existingPos[u] = pos }
            prefs[Keys.POSITIONS] = existingPos.entries.map { "${it.key}|${it.value}" }.toSet()

            val existingHist = (prefs[Keys.HISTORY] ?: emptySet())
                .mapNotNull { entry ->
                    val idx = entry.lastIndexOf('|')
                    if (idx <= 0) null else entry.substring(0, idx) to (entry.substring(idx + 1).toLongOrNull() ?: 0L)
                }.toMap().toMutableMap()
            history.forEach { h ->
                val cur = existingHist[h.videoUriString] ?: 0L
                if (h.playedAtEpochMs > cur) existingHist[h.videoUriString] = h.playedAtEpochMs
            }
            prefs[Keys.HISTORY] = existingHist.entries
                .sortedByDescending { it.value }
                .take(40)
                .map { "${it.key}|${it.value}" }
                .toSet()

            val existingCounts = (prefs[Keys.VIDEO_PLAY_COUNTS] ?: emptySet())
                .mapNotNull { entry ->
                    val idx = entry.lastIndexOf('|')
                    if (idx <= 0) null else entry.substring(0, idx) to (entry.substring(idx + 1).toIntOrNull() ?: 0)
                }.toMap().toMutableMap()
            playCounts.forEach { (u, c) -> existingCounts[u] = maxOf(existingCounts[u] ?: 0, c) }
            prefs[Keys.VIDEO_PLAY_COUNTS] = existingCounts.entries.map { "${it.key}|${it.value}" }.toSet()

            prefs[Keys.PLAYBACK_SPEED] = playbackSpeed
            prefs[Keys.DEFAULT_ASPECT] = playerSettings.defaultAspectRatio.name
            prefs[Keys.GESTURES_ENABLED] = playerSettings.gesturesEnabled
            prefs[Keys.DOUBLE_TAP_SEEK] = playerSettings.doubleTapSeekEnabled
            prefs[Keys.SEEK_DURATION_SEC] = playerSettings.seekDurationSeconds.coerceIn(5, 30)
            prefs[Keys.BRIGHTNESS_GESTURE] = playerSettings.brightnessGestureEnabled
            prefs[Keys.VOLUME_GESTURE] = playerSettings.volumeGestureEnabled
            prefs[Keys.AUTO_ROTATION] = playerSettings.autoRotationEnabled
            prefs[Keys.KEEP_SCREEN_ON] = playerSettings.keepScreenOn
            prefs[Keys.RESUME_PLAYBACK] = playerSettings.resumePlaybackEnabled
            prefs[Keys.SUBTITLE_SIZE] = playerSettings.subtitleSize.name
            prefs[Keys.SUBTITLE_COLOR] = playerSettings.subtitleColor.name
            prefs[Keys.SUBTITLE_POSITION] = playerSettings.subtitlePosition.name
            prefs[Keys.BACKGROUND_PLAYBACK] = playerSettings.backgroundPlaybackEnabled
            prefs[Keys.PIP_ENABLED] = playerSettings.pipEnabled
            if (hasSeenPlayerTutorial) {
                prefs[Keys.HAS_SEEN_PLAYER_TUTORIAL] = true
            }
            val mergedSub = decodeSubtitleConfigs(prefs[Keys.SUBTITLE_CONFIGS_JSON]).toMutableMap().apply {
                putAll(subtitleConfigsByVideo)
            }
            prefs[Keys.SUBTITLE_CONFIGS_JSON] = encodeSubtitleConfigs(mergedSub)
        }
    }

    companion object {
        fun hashPrivatePin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest("auvora_private_v1:${pin.trim()}".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPrivatePin(pin: String, storedHash: String?): Boolean {
            if (storedHash.isNullOrBlank()) return false
            val clean = pin.trim()
            if (clean.length != 4 || !clean.all { it.isDigit() }) return false
            return hashPrivatePin(clean) == storedHash
        }
    }
}
