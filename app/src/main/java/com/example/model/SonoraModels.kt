package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

enum class ArtworkPreset {
    VELVET_PETALS,
    DAWN_RINGS,
    SOUND_TABLE_MIC,
    HERO_HEADPHONES,
    WAVE_FLOW,
    CRYSTAL_PRISM,
    PODCAST_ORBIT,
    NEON_LOTUS,
    GLASS_ORB,
    AURORA_WAVE,
    MIDNIGHT_SYNTH,
    STUDIO_STAGE,
}

enum class ArtworkFallbackType {
    MUSIC,
    ALBUM,
    ARTIST,
    VIDEO,
}

@Immutable
data class ArtworkRef(
    @DrawableRes val drawableRes: Int? = null,
    val preset: ArtworkPreset = ArtworkPreset.VELVET_PETALS,
    val accentHex: Long = 0xFF8B35FF,
    val artworkUriString: String? = null,
    val fallbackType: ArtworkFallbackType = ArtworkFallbackType.MUSIC,
)

enum class MediaKind {
    TRACK,
    PODCAST_EPISODE,
    LIVE_STREAM,
}

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val trackNumber: Int,
    val durationSeconds: Int,
    val artwork: ArtworkRef,
    val genre: String,
    val bitrateLabel: String = "24-bit / 96kHz Hi-Fi",
    val kind: MediaKind = MediaKind.TRACK,
    val bpm: Int = 112,
    val lyricsSnippet: String = "",
    val mediaUriString: String? = null,
    val isLocalFile: Boolean = false,
    val displayName: String = "",
    val relativePath: String = "",
    val sizeBytes: Long = 0L,
    val dateAddedSeconds: Long = 0L,
)

@Immutable
data class Album(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val year: Int,
    val genre: String,
    val trackCount: Int,
    val totalMinutes: Int,
    val artwork: ArtworkRef,
    val description: String,
    val isHiRes: Boolean = true,
)

@Immutable
data class Artist(
    val id: String,
    val name: String,
    val genre: String,
    val monthlyListeners: String,
    val bio: String,
    val artwork: ArtworkRef,
    val isVerified: Boolean = true,
)

@Immutable
data class HiddenArtist(
    val id: String,
    val name: String,
    val hiddenAtMs: Long = 0L,
)

@Immutable
data class PodcastChapter(
    val id: String,
    val title: String,
    val startSeconds: Int,
    val durationLabel: String,
)

@Immutable
data class PodcastEpisode(
    val id: String,
    val showId: String,
    val showTitle: String,
    val episodeNumber: Int,
    val title: String,
    val description: String,
    val durationMinutes: Int,
    val durationSeconds: Int,
    val publishedLabel: String,
    val artwork: ArtworkRef,
    val chapters: List<PodcastChapter>,
    val mediaUriString: String? = null,
    val isLocalFile: Boolean = false,
)

@Immutable
data class PodcastShow(
    val id: String,
    val title: String,
    val subtitle: String,
    val host: String,
    val category: String,
    val episodeCount: Int,
    val artwork: ArtworkRef,
    val description: String,
)

@Immutable
data class Playlist(
    val id: String,
    val title: String,
    val description: String,
    val trackIds: List<String>,
    val totalDurationLabel: String,
    val artwork: ArtworkRef,
    val isCurated: Boolean = true,
    val isUserCreated: Boolean = false,
    val isSmartPlaylist: Boolean = false,
)

@Immutable
data class LiveStation(
    val id: String,
    val title: String,
    val hostOrDj: String,
    val genre: String,
    val listenerCount: String,
    val isLiveNow: Boolean,
    val scheduleLabel: String,
    val artwork: ArtworkRef,
    val audioQuality: String = "Lossless Live Stream",
)

@Immutable
data class MusicCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val trackCountLabel: String,
    val artwork: ArtworkRef,
    val primaryHex: Long,
    val secondaryHex: Long,
)

@Immutable
data class HeroBanner(
    val id: String,
    val headline: String,
    val ctaLabel: String,
    val targetAlbumId: String? = null,
    val targetPodcastId: String? = null,
    val targetPlaylistId: String? = null,
    val artwork: ArtworkRef,
)

@Immutable
data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timeAgo: String,
    val isUnread: Boolean,
    val targetRoute: String,
)

@Immutable
data class ListeningHistoryEntry(
    val id: String,
    val trackId: String,
    val playedAtLabel: String,
    val groupLabel: String,
)

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class AudioQuality(val label: String, val badge: String, val detail: String) {
    HIFI_LOSSLESS("Hi-Fi Lossless", "Hi-Fi", "FLAC 24-bit / 96kHz • Studio Master"),
    HIGH("High Quality", "HQ 320", "AAC 320 kbps • Crisp wireless playback"),
    BALANCED("Balanced", "160 kbps", "Data saver • Smooth mobile streaming"),
}

enum class EqPreset(
    val label: String,
    val bands: List<Float>,
    val defaultBassBoost: Float,
) {
    NORMAL("Normal", listOf(0.50f, 0.50f, 0.50f, 0.50f, 0.50f), 0.0f),
    BASS("Bass", listOf(0.88f, 0.74f, 0.48f, 0.52f, 0.58f), 0.72f),
    VOCAL("Vocal", listOf(0.38f, 0.52f, 0.80f, 0.74f, 0.56f), 0.12f),
    MOVIE("Movie", listOf(0.76f, 0.62f, 0.66f, 0.58f, 0.70f), 0.52f),
    MUSIC("Music", listOf(0.64f, 0.56f, 0.52f, 0.62f, 0.72f), 0.35f),
}

@Immutable
data class AudioEqualizerSettings(
    val enabled: Boolean = true,
    val preset: EqPreset = EqPreset.NORMAL,
    val bands: List<Float> = EqPreset.NORMAL.bands,
    val bassBoost: Float = EqPreset.NORMAL.defaultBassBoost,
)

@Immutable
data class OutputDevice(
    val id: String,
    val name: String,
    val subtitle: String,
    val isSpatialSupported: Boolean,
)

enum class SleepTimerOption(val label: String, val minutes: Int?) {
    OFF("Off", null),
    FIFTEEN("15 minutes", 15),
    THIRTY("30 minutes", 30),
    FORTY_FIVE("45 minutes", 45),
    SIXTY("60 minutes", 60),
    END_OF_TRACK("End of current track", 0),
}

enum class AudioPermissionStatus {
    UNKNOWN,
    GRANTED,
    DENIED,
}

enum class LibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    MUSIC("Music"),
    ALBUMS("Albums"),
    PODCASTS("Podcasts"),
    DOWNLOADS("Downloads"),
    VIDEOS("Videos"),
    FAVORITES("Favorites"),
    HISTORY("History"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    TRACKS("Tracks"),
    VIDEOS("Videos"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PODCASTS("Podcasts"),
    PLAYLISTS("Playlists"),
}

enum class AudioSortOption(val label: String) {
    RECENT("Recently Added"),
    TITLE_ASC("Title A–Z"),
    ARTIST_ASC("Artist A–Z"),
    ALBUM_ASC("Album A–Z"),
    DURATION_DESC("Longest Duration"),
}

enum class AudioFilterOption(val label: String) {
    ALL("All Audio"),
    WITH_ARTWORK("With Artwork"),
    FAVORITES("Favorites"),
    RECENTLY_PLAYED("Recently Played"),
}

enum class AppearanceMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class MediaViewStyle(val label: String) {
    SMALL("Small"),
    LIST("List"),
    GRID("Grid"),
}

enum class AccentPalette(
    val label: String,
    val primaryHex: Long,
    val brightHex: Long,
    val deepHex: Long,
    val softAccentHex: Long,
) {
    VIOLET("Violet", 0xFF8B35FF, 0xFFB45CFF, 0xFF5A1CB8, 0xFFD29EFF),
    BLUE("Blue", 0xFF2E7CF6, 0xFF60A5FA, 0xFF1D4ED8, 0xFFBFDBFE),
    GREEN("Green", 0xFF10B981, 0xFF34D399, 0xFF047857, 0xFFA7F3D0),
    PINK("Pink", 0xFFEC4899, 0xFFF472B6, 0xFFBE185D, 0xFFFBCFE8),
    ORANGE("Orange", 0xFFF97316, 0xFFFB923C, 0xFFC2410C, 0xFFFED7AA),
    RED("Red", 0xFFEF4444, 0xFFF87171, 0xFFB91C1C, 0xFFFECACA),
    CYAN("Cyan", 0xFF06B6D4, 0xFF22D3EE, 0xFF0E7490, 0xFFA5F3FC),
    LIME("Lime", 0xFF84CC16, 0xFFA3E635, 0xFF4D7C0F, 0xFFD9F99D),
    INDIGO("Indigo", 0xFF6366F1, 0xFF818CF8, 0xFF4338CA, 0xFFC7D2FE),
}

@Immutable
data class AppLanguage(
    val tag: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean = false,
    val isFullTranslation: Boolean = false,
) {
    companion object {
        val ALL: List<AppLanguage> = listOf(
            AppLanguage(tag = "ar", nativeName = "العربية", englishName = "Arabic", isRtl = true, isFullTranslation = true),
            AppLanguage(tag = "in", nativeName = "Bahasa Indonesia", englishName = "Indonesian", isFullTranslation = true),
            AppLanguage(tag = "bn", nativeName = "বাংলা", englishName = "Bengali", isFullTranslation = true),
            AppLanguage(tag = "de", nativeName = "Deutsch", englishName = "German", isFullTranslation = true),
            AppLanguage(tag = "en", nativeName = "English", englishName = "English", isFullTranslation = true),
            AppLanguage(tag = "es", nativeName = "Español", englishName = "Spanish", isFullTranslation = true),
            AppLanguage(tag = "fr", nativeName = "Français", englishName = "French", isFullTranslation = true),
            AppLanguage(tag = "hi", nativeName = "हिन्दी", englishName = "Hindi", isFullTranslation = true),
            AppLanguage(tag = "it", nativeName = "Italiano", englishName = "Italian", isFullTranslation = true),
            AppLanguage(tag = "pt", nativeName = "Português", englishName = "Portuguese", isFullTranslation = true),
            AppLanguage(tag = "tr", nativeName = "Türkçe", englishName = "Turkish", isFullTranslation = true),
            AppLanguage(tag = "ur", nativeName = "اردو", englishName = "Urdu", isRtl = true, isFullTranslation = true),
        ).sortedBy { it.englishName.lowercase() }

        fun fromTag(tag: String): AppLanguage {
            val normalized = when (tag.lowercase()) {
                "id" -> "in"
                else -> tag.lowercase()
            }
            return ALL.firstOrNull { it.tag.equals(normalized, ignoreCase = true) }
                ?: ALL.first { it.tag == "en" }
        }
    }
}

enum class HiddenMediaTab(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video"),
}

enum class HiddenAudioCategory(val label: String) {
    ALL("All"),
    VOICE_MESSAGES("Voice Messages"),
    RECORDINGS("Recordings"),
    OTHERS("Others"),
}

enum class HiddenSortOption(val label: String) {
    NAME("Name"),
    DATE("Date"),
    SIZE("Size"),
}

fun Track.hiddenAudioCategory(): HiddenAudioCategory {
    val path = "$relativePath $displayName $title $albumTitle".lowercase()
    return when {
        path.contains("voice") ||
            path.contains("whatsapp audio") ||
            path.contains("ptt") ||
            path.contains("voicenote") ||
            path.contains("telegram") -> HiddenAudioCategory.VOICE_MESSAGES
        path.contains("record") ||
            path.contains("call") ||
            path.contains("dictaphone") ||
            path.contains("mic") -> HiddenAudioCategory.RECORDINGS
        else -> HiddenAudioCategory.OTHERS
    }
}

@Immutable
data class UserSettings(
    val audioQuality: AudioQuality = AudioQuality.HIFI_LOSSLESS,
    val crossfadeSeconds: Int = 4,
    val gaplessPlayback: Boolean = true,
    val normalizeVolume: Boolean = true,
    val wifiOnlyDownloads: Boolean = true,
    val spatialAudio: Boolean = true,
    val ambientGlowEnabled: Boolean = true,
    val releaseNotifications: Boolean = true,
    val liveSessionAlerts: Boolean = true,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val mediaViewStyle: MediaViewStyle = MediaViewStyle.LIST,
    val accentPalette: AccentPalette = AccentPalette.VIOLET,
    val languageTag: String = "en",
)
