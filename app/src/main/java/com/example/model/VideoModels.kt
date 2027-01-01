package com.example.model

import androidx.compose.runtime.Immutable
import java.util.Locale

enum class MediaSourceType(
    val folderLabel: String,
    val videoBadgeLabel: String,
    val shortLabel: String,
) {
    // Downloader applications
    VIDMATE("VidMate", "VidMate Video", "VidMate"),
    SNAPTUBE("SnapTube", "SnapTube Video", "SnapTube"),
    TUBEMATE("TubeMate", "TubeMate Video", "TubeMate"),
    ONE_DM("1DM", "1DM Video", "1DM"),
    ADM("ADM", "ADM Video", "ADM"),
    // Social & communication applications
    WHATSAPP("WhatsApp", "WhatsApp Video", "WhatsApp"),
    TELEGRAM("Telegram", "Telegram Video", "Telegram"),
    IMO("IMO", "IMO Video", "IMO"),
    SNAPCHAT("Snapchat", "Snapchat Video", "Snapchat"),
    MESSENGER("Messenger", "Messenger Video", "Messenger"),
    // Websites & platforms
    YOUTUBE("YouTube", "YouTube Video", "YouTube"),
    FACEBOOK("Facebook", "Facebook Video", "Facebook"),
    INSTAGRAM("Instagram", "Instagram Video", "Instagram"),
    TIKTOK("TikTok", "TikTok Video", "TikTok"),
    TWITTER_X("X / Twitter", "X / Twitter Video", "X"),
    // Device folders & honest fallback
    SCREEN_RECORDING("Screen Recordings", "Screen Recording", "Screen Rec"),
    CAMERA("DCIM / Camera", "Camera Video", "Camera"),
    DOWNLOAD("Download", "Downloaded Video", "Downloaded"),
    MOVIES("Movies", "Movies Video", "Movies"),
    INTERNAL_STORAGE("Internal Storage", "Internal Storage", "Internal"),
    OTHER("Other Folders", "Unknown Source", "Other"),
}

enum class SourceCategory {
    DOWNLOADER_APP,
    SOCIAL_APP,
    WEBSITE_PLATFORM,
    SYSTEM_DIRECTORY,
    UNKNOWN,
}

enum class SourceIdentificationConfidence(val label: String) {
    HIGH_DOWNLOAD_RECORD("Verified Download Record"),
    HIGH_APP_DIRECTORY("Verified App Directory"),
    HIGH_MEDIASTORE_PACKAGE("Verified MediaStore Package"),
    HIGH_METADATA_URL("Verified Source URL Metadata"),
    SYSTEM_DIRECTORY("Device Directory"),
    UNKNOWN("Unverified / Unknown Source"),
}

@Immutable
data class VideoSourceAttribution(
    val videoUriString: String = "",
    val sourceUrl: String? = null,
    val sourceDomain: String? = null,
    val sourceWebsite: MediaSourceType? = null,
    val downloadedByApp: MediaSourceType? = null,
    val matchedLogoId: String = "logo_unknown",
    val confidence: SourceIdentificationConfidence = SourceIdentificationConfidence.UNKNOWN,
    val discoveredUnverifiedSourceKey: String? = null,
) {
    val effectivePrimarySource: MediaSourceType
        get() = sourceWebsite ?: downloadedByApp ?: MediaSourceType.OTHER
}

@Immutable
data class DiscoveredSourceRecord(
    val sourceKey: String,
    val displayHint: String,
    val evidenceType: String,
    val detectedAtMs: Long = System.currentTimeMillis(),
    val matchedLogoId: String? = null,
    val status: String = "UNREGISTERED_NEEDS_OFFICIAL_ASSET",
)

enum class MediaSourceFilter(
    val label: String,
    val sourceType: MediaSourceType?,
) {
    ALL("All", null),
    WHATSAPP("WhatsApp", MediaSourceType.WHATSAPP),
    TELEGRAM("Telegram", MediaSourceType.TELEGRAM),
    IMO("IMO", MediaSourceType.IMO),
    CAMERA("Camera", MediaSourceType.CAMERA),
    DOWNLOAD("Downloaded", MediaSourceType.DOWNLOAD),
    SCREEN_RECORDING("Screen Recordings", MediaSourceType.SCREEN_RECORDING),
    SNAPCHAT("Snapchat", MediaSourceType.SNAPCHAT),
    MESSENGER("Messenger", MediaSourceType.MESSENGER),
    INSTAGRAM("Instagram", MediaSourceType.INSTAGRAM),
    TIKTOK("TikTok", MediaSourceType.TIKTOK),
    MOVIES("Movies", MediaSourceType.MOVIES),
    INTERNAL_STORAGE("Internal Storage", MediaSourceType.INTERNAL_STORAGE),
    OTHER("Other", MediaSourceType.OTHER);

    fun matches(type: MediaSourceType): Boolean = sourceType == null || sourceType == type

    companion object {
        val coreFilters: List<MediaSourceFilter> = listOf(
            ALL,
            WHATSAPP,
            TELEGRAM,
            IMO,
            CAMERA,
            DOWNLOAD,
            SCREEN_RECORDING,
            OTHER,
        )
    }
}

@Immutable
data class LocalVideo(
    val id: Long,
    val uriString: String,
    val title: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val resolutionLabel: String,
    val dateAddedSeconds: Long,
    val mimeType: String,
    val folderId: String,
    val folderName: String,
    val relativePath: String,
    val isPickedExternally: Boolean = false,
    val customThumbnailUriString: String? = null,
    val description: String = "",
    val sourceType: MediaSourceType = MediaSourceType.OTHER,
    val volumeName: String = "",
    val sourceAttribution: VideoSourceAttribution? = null,
) {
    val formatBadge: String
        get() = when {
            width >= 3840 || height >= 2160 -> "4K"
            width >= 1920 || height >= 1080 -> "1080p"
            width >= 1280 || height >= 720 -> "720p"
            height > 0 -> "${height}p"
            else -> mimeType.substringAfter("/", "VIDEO").uppercase(Locale.US)
        }
}

@Immutable
data class VideoFolder(
    val id: String,
    val name: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val coverVideoUri: String,
    val sourceType: MediaSourceType = MediaSourceType.OTHER,
    val relativePath: String = "",
)

@Immutable
data class VideoHistoryEntry(
    val uriString: String,
    val playedAtEpochMs: Long,
)

@Immutable
data class VideoPlaylist(
    val id: String,
    val title: String,
    val description: String,
    val videoUris: List<String>,
    val createdAtMs: Long = 0L,
    val isSmartPlaylist: Boolean = false,
)

enum class VideoSortOption(val label: String) {
    DATE_ADDED_DESC("Newest First"),
    TITLE_ASC("Title A–Z"),
    DURATION_DESC("Longest First"),
    SIZE_DESC("Largest Size"),
    RESOLUTION_DESC("Highest Resolution"),
}

enum class VideoLibraryFilter(val label: String) {
    ALL_VIDEOS("Video"),
    FOLDERS("Folder"),
    PLAYLISTS("Playlist"),
    FAVORITES("Favorites"),
    HISTORY("History");

    companion object {
        val mainTabs: List<VideoLibraryFilter> = listOf(
            ALL_VIDEOS,
            FOLDERS,
            PLAYLISTS,
        )
    }
}

enum class VideoResizeMode(val label: String, val targetAspectRatio: Float? = null) {
    FIT("Fit"),
    FILL("Fill"),
    CROP("Crop"),
    ORIGINAL("Original"),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_21_9("21:9", 21f / 9f),
}

enum class VideoLoopMode(val label: String) {
    OFF("Off"),
    LOOP_ONE("Loop One"),
    REPEAT_ALL("Repeat All"),
}

enum class VideoBrightnessMode(val label: String) {
    AUTO("Auto"),
    MANUAL("Manual"),
    FULL("Full"),
}

enum class VideoOrientationMode(val label: String) {
    AUTO("Auto Rotate"),
    PORTRAIT_LOCK("Portrait Lock"),
    LANDSCAPE_LOCK("Landscape Lock"),
}

enum class SubtitleSizeOption(val label: String, val fractionalSize: Float) {
    SMALL("Small", 0.040f),
    MEDIUM("Medium", 0.0533f),
    LARGE("Large", 0.068f),
    EXTRA_LARGE("XL", 0.084f),
}

enum class SubtitleColorOption(val label: String, val argb: Int) {
    WHITE("White", 0xFFFFFFFF.toInt()),
    YELLOW("Yellow", 0xFFFFEA00.toInt()),
    CYAN("Cyan", 0xFF00E5FF.toInt()),
    GREEN("Green", 0xFF69F0AE.toInt()),
}

enum class SubtitlePositionOption(val label: String, val bottomPaddingFraction: Float) {
    BOTTOM("Bottom", 0.08f),
    MIDDLE("Middle", 0.35f),
    TOP("Top", 0.68f),
}

enum class VideoAudioQuality(val label: String, val bitrateBps: Int) {
    STANDARD_128("128 kbps", 128_000),
    HIGH_192("192 kbps", 192_000),
    STUDIO_256("256 kbps", 256_000),
    ULTRA_320("320 kbps", 320_000),
}

@Immutable
data class VideoPlayerSettings(
    val defaultSpeed: Float = 1.0f,
    val defaultAspectRatio: VideoResizeMode = VideoResizeMode.FIT,
    val gesturesEnabled: Boolean = true,
    val doubleTapSeekEnabled: Boolean = true,
    val seekDurationSeconds: Int = 10,
    val brightnessGestureEnabled: Boolean = true,
    val volumeGestureEnabled: Boolean = true,
    val autoRotationEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val resumePlaybackEnabled: Boolean = true,
    val subtitleSize: SubtitleSizeOption = SubtitleSizeOption.MEDIUM,
    val subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    val subtitlePosition: SubtitlePositionOption = SubtitlePositionOption.BOTTOM,
    val backgroundPlaybackEnabled: Boolean = true,
    val pipEnabled: Boolean = true,
)

enum class VideoPermissionStatus {
    UNKNOWN,
    GRANTED,
    PARTIAL,
    DENIED,
}

@Immutable
data class VideoTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean,
    val isSupported: Boolean,
)

@Immutable
data class VideoSubtitleConfig(
    val videoUriString: String,
    val externalSubtitleUriString: String? = null,
    val externalSubtitleName: String? = null,
    val enabled: Boolean = true,
    val timingOffsetMs: Long = 0L,
    val sizeOption: SubtitleSizeOption? = null,
    val colorOption: SubtitleColorOption? = null,
    val positionOption: SubtitlePositionOption? = null,
)

val SUPPORTED_VIDEO_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 3.0f, 4.0f)
val SUPPORTED_SEEK_DURATIONS_SEC = listOf(5, 10, 15, 30)

fun formatVideoDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val mins = (totalSeconds % 3600L) / 60L
    val secs = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}
