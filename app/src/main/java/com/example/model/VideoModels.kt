package com.example.model

import androidx.compose.runtime.Immutable
import java.util.Locale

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
)

enum class VideoSortOption(val label: String) {
    DATE_ADDED_DESC("Newest First"),
    TITLE_ASC("Title A–Z"),
    DURATION_DESC("Longest First"),
    SIZE_DESC("Largest Size"),
    RESOLUTION_DESC("Highest Resolution"),
}

enum class VideoLibraryFilter(val label: String) {
    ALL_VIDEOS("All Videos"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders"),
    RECENT("Recent"),
    FAVORITES("Favorites"),
    HISTORY("History"),
}

enum class VideoResizeMode(val label: String) {
    FIT("Fit"),
    ZOOM("Crop"),
    FILL("Stretch"),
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
