package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.model.LocalVideo
import com.example.model.VideoFolder
import com.example.model.VideoLibraryFilter
import com.example.model.VideoPermissionStatus
import com.example.model.VideoPlaylist
import com.example.model.VideoSortOption
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.VideoLibraryUiState
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfacePill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary

fun requiredVideoPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
    )
    else -> arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
    )
}

fun evaluateVideoPermissionStatus(context: Context): VideoPermissionStatus {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
            val fullGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO,
            ) == PackageManager.PERMISSION_GRANTED
            val partialGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
            when {
                fullGranted -> VideoPermissionStatus.GRANTED
                partialGranted -> VideoPermissionStatus.PARTIAL
                else -> VideoPermissionStatus.DENIED
            }
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED) {
                VideoPermissionStatus.GRANTED
            } else {
                VideoPermissionStatus.DENIED
            }
        }
        else -> {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                VideoPermissionStatus.GRANTED
            } else {
                VideoPermissionStatus.DENIED
            }
        }
    }
}

@Composable
fun VideoLibraryScreen(
    state: VideoLibraryUiState,
    ambientGlowEnabled: Boolean,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onPermissionStatusUpdated: (VideoPermissionStatus) -> Unit,
    onRefreshClick: () -> Unit,
    onImportVideos: (List<android.net.Uri>) -> Unit,
    onSelectFilter: (VideoLibraryFilter) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onSelectSort: (VideoSortOption) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayVideo: (LocalVideo, List<LocalVideo>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenOptions: (LocalVideo) -> Unit,
    onDismissOptions: () -> Unit,
    onOpenInfoDialog: (LocalVideo) -> Unit,
    onDismissInfoDialog: () -> Unit,
    onOpenOriginalLocation: (LocalVideo) -> Unit,
    onRemoveFromLibraryOnly: (LocalVideo) -> Unit,
    onRestoreHidden: () -> Unit,
    onClearHistory: () -> Unit,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onSelectPlaylist: (String?) -> Unit = {},
    onNewPlaylistClick: () -> Unit = {},
    onDismissNewPlaylistDialog: () -> Unit = {},
    onCreatePlaylist: (String, String) -> Unit = { _, _ -> },
    onAddToPlaylistClick: (LocalVideo) -> Unit = {},
    onDismissAddToPlaylist: () -> Unit = {},
    onAddVideoToPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveVideoFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var showSearchBar by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onPermissionStatusUpdated(evaluateVideoPermissionStatus(context))
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) onImportVideos(uris)
    }

    LaunchedEffect(Unit) {
        onPermissionStatusUpdated(evaluateVideoPermissionStatus(context))
    }

    val activeFolder = state.folders.firstOrNull { it.id == state.selectedFolderId }
    val activePlaylist = state.activePlaylist

    BackHandler(enabled = activePlaylist != null || activeFolder != null) {
        when {
            activePlaylist != null -> onSelectPlaylist(null)
            activeFolder != null -> onSelectFolder(null)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = ambientGlowEnabled, centerFractionY = 0.16f, alpha = 0.28f)
            .testTag("video_library_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
    ) {
        // Header bar
        item {
            SonoraSubTopBar(
                title = activePlaylist?.title ?: activeFolder?.name ?: "Local Videos",
                onBackClick = {
                    when {
                        activePlaylist != null -> onSelectPlaylist(null)
                        activeFolder != null -> onSelectFolder(null)
                        else -> onBackClick()
                    }
                },
            )
        }

        // Toolbar Actions: Subtitle count + Search + Sort + Refresh + Import
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            activePlaylist != null -> "${activePlaylist.videoUris.size} video${if (activePlaylist.videoUris.size == 1) "" else "s"} • ${activePlaylist.description}"
                            activeFolder != null -> "${activeFolder.videoCount} videos • ${formatFileSize(activeFolder.totalSizeBytes)}"
                            else -> "${state.videos.size} device videos"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("video_search_toggle"),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search videos", tint = if (showSearchBar) VioletBright else TextPrimary)
                    }
                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier.testTag("video_sort_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort videos", tint = TextPrimary)
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = SurfaceCard,
                        ) {
                            VideoSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            color = if (option == state.sortOption) VioletBright else TextPrimary,
                                            fontWeight = if (option == state.sortOption) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        onSelectSort(option)
                                        showSortMenu = false
                                    },
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier.testTag("video_refresh_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh library", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = { documentPickerLauncher.launch(arrayOf("video/*")) },
                        modifier = Modifier.testTag("video_pick_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add local videos", tint = LavenderAccent)
                    }
                }
            }
        }

        // Expandable Search Bar
        if (showSearchBar) {
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Filter videos by title, folder, resolution...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = LavenderAccent) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard,
                        focusedBorderColor = VioletBright,
                        unfocusedBorderColor = GlassStroke,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("video_search_input"),
                )
            }
        }

        // Permission Card if DENIED or PARTIAL
        if (state.permissionStatus == VideoPermissionStatus.DENIED || state.permissionStatus == VideoPermissionStatus.PARTIAL) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .border(0.85.dp, VioletBright.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (state.permissionStatus == VideoPermissionStatus.PARTIAL) {
                                "Partial Video Access Active"
                            } else {
                                "Allow Device Video Access"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant AUVORA permission to scan your device MediaStore videos locally. Original files stay strictly on your phone.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SonoraPrimaryPillButton(
                                text = "Allow Access",
                                onClick = { permissionLauncher.launch(requiredVideoPermissions()) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("grant_video_permission_button"),
                            )
                            Surface(
                                onClick = { documentPickerLauncher.launch(arrayOf("video/*")) },
                                shape = RoundedCornerShape(50),
                                color = SurfaceElevated,
                                modifier = Modifier
                                    .height(42.dp)
                                    .border(0.75.dp, GlassStroke, RoundedCornerShape(50)),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Pick Files", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Filter Chips
        if (activeFolder == null && activePlaylist == null) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(VideoLibraryFilter.entries) { filter ->
                        SonoraFilterPill(
                            label = filter.label,
                            selected = state.selectedFilter == filter,
                            onClick = { onSelectFilter(filter) },
                            modifier = Modifier.testTag("video_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Recently Played (Continue Watching) & Recently Added when on ALL_VIDEOS with no active search/folder
        if (activeFolder == null && activePlaylist == null && state.selectedFilter == VideoLibraryFilter.ALL_VIDEOS && state.searchQuery.isBlank()) {
            if (state.recentlyPlayed.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Continue Watching",
                        actionLabel = "History",
                        onActionClick = { onSelectFilter(VideoLibraryFilter.HISTORY) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.recentlyPlayed.take(6), key = { "vp_recent_${it.uriString}" }) { video ->
                            VideoHighlightCard(
                                video = video,
                                savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
                                loadThumbnail = loadThumbnail,
                                onClick = { onPlayVideo(video, state.recentlyPlayed) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }

            if (state.recentlyAdded.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recently Added",
                        actionLabel = "Recent",
                        onActionClick = { onSelectFilter(VideoLibraryFilter.RECENT) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.recentlyAdded.take(6), key = { "va_recent_${it.uriString}" }) { video ->
                            VideoHighlightCard(
                                video = video,
                                savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
                                loadThumbnail = loadThumbnail,
                                onClick = { onPlayVideo(video, state.recentlyAdded) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                }
            }
        }

        // Hidden videos restore banner
        if (state.hiddenUris.isNotEmpty()) {
            item {
                Surface(
                    onClick = onRestoreHidden,
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .border(0.75.dp, GlassStroke, RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${state.hiddenUris.size} hidden video(s) excluded from library",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", style = MaterialTheme.typography.labelMedium.copy(color = LavenderAccent))
                        }
                    }
                }
            }
        }

        // Folders Tab View
        if (state.selectedFilter == VideoLibraryFilter.FOLDERS && activeFolder == null && activePlaylist == null) {
            if (state.folders.isEmpty()) {
                item {
                    SonoraEmptyState(
                        icon = Icons.Filled.Folder,
                        title = "No Video Folders Found",
                        subtitle = "Grant media access or pick local video files from your device.",
                        actionLabel = "Pick Local Videos",
                        onActionClick = { documentPickerLauncher.launch(arrayOf("video/*")) },
                    )
                }
            } else {
                items(state.folders, key = { it.id }) { folder ->
                    VideoFolderRow(
                        folder = folder,
                        onClick = { onSelectFolder(folder.id) },
                    )
                }
            }
        } else if (state.selectedFilter == VideoLibraryFilter.PLAYLISTS && activePlaylist == null && activeFolder == null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Video Playlists",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Surface(
                        onClick = onNewPlaylistClick,
                        shape = RoundedCornerShape(50),
                        color = VioletPrimary.copy(alpha = 0.22f),
                        modifier = Modifier
                            .border(0.85.dp, VioletBright.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .testTag("new_video_playlist_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Playlist", style = MaterialTheme.typography.labelLarge.copy(color = TextPrimary))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (state.videoPlaylists.isEmpty()) {
                item {
                    SonoraEmptyState(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        title = "No Video Playlists Yet",
                        subtitle = "Create offline video playlists to organize your clips, concerts, or saved videos.",
                        actionLabel = "Create Video Playlist",
                        onActionClick = onNewPlaylistClick,
                    )
                }
            } else {
                items(state.videoPlaylists, key = { it.id }) { playlist ->
                    val playlistVideos = playlist.videoUris.mapNotNull { uri ->
                        state.videos.firstOrNull { it.uriString == uri }
                    }
                    val coverVideo = playlistVideos.firstOrNull()
                    VideoPlaylistRowCard(
                        playlist = playlist,
                        coverVideo = coverVideo,
                        loadThumbnail = loadThumbnail,
                        onOpenClick = { onSelectPlaylist(playlist.id) },
                        onPlayAllClick = {
                            if (playlistVideos.isNotEmpty()) {
                                onPlayVideo(playlistVideos.first(), playlistVideos)
                            } else {
                                onSelectPlaylist(playlist.id)
                            }
                        },
                        onDeleteClick = { onDeletePlaylist(playlist.id) },
                    )
                }
            }
        } else {
            val listVideos = state.filteredVideos
            // Section Title for list
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            activePlaylist != null -> "Playlist Videos"
                            activeFolder != null -> "${activeFolder.name} Videos"
                            state.selectedFilter == VideoLibraryFilter.ALL_VIDEOS -> "All Videos"
                            else -> state.selectedFilter.label
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    when {
                        activePlaylist != null && listVideos.isNotEmpty() -> {
                            Surface(
                                onClick = { onPlayVideo(listVideos.first(), listVideos) },
                                shape = RoundedCornerShape(50),
                                color = VioletPrimary,
                                modifier = Modifier.testTag("play_video_playlist_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Play All", style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary, fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                        state.selectedFilter == VideoLibraryFilter.HISTORY && state.history.isNotEmpty() -> {
                            TextButton(onClick = onClearHistory) {
                                Text("Clear", color = LavenderAccent)
                            }
                        }
                    }
                }
            }

            if (listVideos.isEmpty()) {
                item {
                    SonoraEmptyState(
                        icon = when {
                            activePlaylist != null -> Icons.AutoMirrored.Rounded.PlaylistPlay
                            state.selectedFilter == VideoLibraryFilter.FAVORITES -> Icons.Filled.Favorite
                            state.selectedFilter == VideoLibraryFilter.HISTORY -> Icons.Filled.History
                            else -> Icons.Filled.VideoLibrary
                        },
                        title = when {
                            activePlaylist != null -> "This Playlist Is Empty"
                            state.searchQuery.isNotBlank() -> "No Matching Videos"
                            state.selectedFilter == VideoLibraryFilter.FAVORITES -> "No Favorite Videos Yet"
                            state.selectedFilter == VideoLibraryFilter.HISTORY -> "No Video History Yet"
                            else -> "No Device Videos Discovered"
                        },
                        subtitle = when {
                            activePlaylist != null -> "Open any local video's ••• menu and tap \"Add to Video Playlist\"."
                            state.videos.isEmpty() -> "Allow video permission to automatically scan your phone, or pick video files directly."
                            else -> "Try another filter or clear your search query."
                        },
                        actionLabel = if (activePlaylist == null && state.videos.isEmpty()) "Pick Local Videos" else null,
                        onActionClick = if (activePlaylist == null && state.videos.isEmpty()) {
                            { documentPickerLauncher.launch(arrayOf("video/*")) }
                        } else null,
                    )
                }
            } else {
                items(listVideos, key = { it.uriString }) { video ->
                    VideoListCard(
                        video = video,
                        isFavorite = video.uriString in state.favoriteUris,
                        savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
                        loadThumbnail = loadThumbnail,
                        onClick = { onPlayVideo(video, listVideos) },
                        onToggleFavorite = { onToggleFavorite(video.uriString) },
                        onMoreClick = { onOpenOptions(video) },
                    )
                }
            }
        }
    }

    // Video Options Sheet
    state.videoForOptionsSheet?.let { video ->
        VideoOptionsSheet(
            video = video,
            isFavorite = video.uriString in state.favoriteUris,
            savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
            activePlaylistTitle = activePlaylist?.title,
            onDismiss = onDismissOptions,
            onPlayResume = {
                onDismissOptions()
                onPlayVideo(video, state.filteredVideos.ifEmpty { state.videos })
            },
            onAddToPlaylist = { onAddToPlaylistClick(video) },
            onRemoveFromCurrentPlaylist = if (activePlaylist != null) {
                {
                    onRemoveVideoFromPlaylist(video.uriString, activePlaylist.id)
                    onDismissOptions()
                }
            } else null,
            onToggleFavorite = { onToggleFavorite(video.uriString) },
            onShowInfo = { onOpenInfoDialog(video) },
            onOpenLocation = {
                onDismissOptions()
                onOpenOriginalLocation(video)
            },
            onRemoveFromLibrary = { onRemoveFromLibraryOnly(video) },
        )
    }

    // Add Video to Playlist Sheet
    state.videoForAddToPlaylist?.let { video ->
        AddToVideoPlaylistSheet(
            video = video,
            playlists = state.videoPlaylists,
            onDismiss = onDismissAddToPlaylist,
            onSelectPlaylist = { playlist -> onAddVideoToPlaylist(video.uriString, playlist.id) },
            onCreateNewPlaylist = {
                onDismissAddToPlaylist()
                onNewPlaylistClick()
            },
        )
    }

    // New Video Playlist Dialog
    if (state.showNewPlaylistDialog) {
        NewVideoPlaylistDialog(
            onDismiss = onDismissNewPlaylistDialog,
            onCreate = onCreatePlaylist,
        )
    }

    // Video File Details Dialog
    state.videoForInfoDialog?.let { video ->
        VideoInfoDialog(
            video = video,
            onDismiss = onDismissInfoDialog,
        )
    }
}

@Composable
fun VideoThumbnailBox(
    video: LocalVideo,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = video.uriString) {
        value = loadThumbnail(video)
    }

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(VioletDeep.copy(alpha = 0.45f), SurfaceCard, ObsidianBlack)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Movie,
                contentDescription = null,
                tint = LavenderAccent.copy(alpha = 0.7f),
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun VideoHighlightCard(
    video: LocalVideo,
    savedPositionMs: Long,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onClick: () -> Unit,
) {
    val progress = if (video.durationMs > 0L && savedPositionMs > 0L) {
        (savedPositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .width(214.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
            ) {
                VideoThumbnailBox(
                    video = video,
                    loadThumbnail = loadThumbnail,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBlack.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = video.formatBadge,
                        style = MaterialTheme.typography.labelSmall.copy(color = LavenderAccent, fontWeight = FontWeight.Bold),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBlack.copy(alpha = 0.8f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = formatVideoDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
                    )
                }
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = VioletBright,
                    trackColor = SurfacePill,
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${video.folderName} • ${formatFileSize(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun VideoFolderRow(
    folder: VideoFolder,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VioletPrimary.copy(alpha = 0.2f))
                    .border(0.75.dp, LavenderAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Folder, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(26.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(folder.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${folder.videoCount} video${if (folder.videoCount == 1) "" else "s"} • ${formatFileSize(folder.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun VideoListCard(
    video: LocalVideo,
    isFavorite: Boolean,
    savedPositionMs: Long,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val progress = if (video.durationMs > 0L && savedPositionMs > 0L) {
        (savedPositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(118.dp)
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                VideoThumbnailBox(
                    video = video,
                    loadThumbnail = loadThumbnail,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.68f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ObsidianBlack.copy(alpha = 0.82f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = formatVideoDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = TextPrimary),
                    )
                }
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = VioletBright,
                        trackColor = SurfacePill,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${video.resolutionLabel} • ${formatFileSize(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (savedPositionMs > 1500L) "Resume ${formatVideoDuration(savedPositionMs)} • ${video.folderName}" else video.folderName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (savedPositionMs > 1500L) LavenderAccent else TextMuted,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite video",
                    tint = if (isFavorite) VioletBright else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Filled.MoreHoriz, contentDescription = "Video options", tint = TextSecondary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoOptionsSheet(
    video: LocalVideo,
    isFavorite: Boolean,
    savedPositionMs: Long,
    activePlaylistTitle: String?,
    onDismiss: () -> Unit,
    onPlayResume: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromCurrentPlaylist: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onShowInfo: () -> Unit,
    onOpenLocation: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(video.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${video.resolutionLabel} • ${formatVideoDuration(video.durationMs)} • ${formatFileSize(video.sizeBytes)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = GlassStroke.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(6.dp))

            VideoSheetRow(
                icon = Icons.Filled.PlayArrow,
                label = if (savedPositionMs > 1500L) "Resume (${formatVideoDuration(savedPositionMs)})" else "Play Video",
                onClick = onPlayResume,
            )
            VideoSheetRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                iconTint = LavenderAccent,
                label = "Add to Video Playlist",
                onClick = onAddToPlaylist,
            )
            if (activePlaylistTitle != null && onRemoveFromCurrentPlaylist != null) {
                VideoSheetRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Remove from \"$activePlaylistTitle\"",
                    onClick = onRemoveFromCurrentPlaylist,
                )
            }
            VideoSheetRow(
                icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                iconTint = if (isFavorite) VioletBright else TextPrimary,
                label = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                onClick = { onToggleFavorite(); onDismiss() },
            )
            VideoSheetRow(
                icon = Icons.Filled.Info,
                label = "File Information",
                onClick = onShowInfo,
            )
            VideoSheetRow(
                icon = Icons.Filled.FolderOpen,
                label = "Open Original Location",
                onClick = onOpenLocation,
            )
            VideoSheetRow(
                icon = Icons.Filled.DeleteSweep,
                label = "Remove from AUVORA Library (keeps file)",
                onClick = onRemoveFromLibrary,
            )
        }
    }
}

@Composable
private fun VideoPlaylistRowCard(
    playlist: VideoPlaylist,
    coverVideo: LocalVideo?,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onOpenClick: () -> Unit,
    onPlayAllClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Surface(
        onClick = onOpenClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .testTag("video_playlist_${playlist.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(90.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VioletPrimary.copy(alpha = 0.22f))
                    .border(0.75.dp, LavenderAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (coverVideo != null) {
                    VideoThumbnailBox(
                        video = coverVideo,
                        loadThumbnail = loadThumbnail,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = LavenderAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${playlist.videoUris.size} video${if (playlist.videoUris.size == 1) "" else "s"} • ${playlist.description}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onPlayAllClick) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play video playlist", tint = LavenderAccent)
            }
            IconButton(onClick = onDeleteClick) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete video playlist", tint = TextSecondary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToVideoPlaylistSheet(
    video: LocalVideo,
    playlists: List<VideoPlaylist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (VideoPlaylist) -> Unit,
    onCreateNewPlaylist: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Add to Video Playlist", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(video.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                onClick = onCreateNewPlaylist,
                shape = RoundedCornerShape(14.dp),
                color = VioletPrimary.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, VioletBright.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = LavenderAccent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Create New Video Playlist", style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = "No playlists yet. Create one above to organize this video.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                playlists.forEach { pl ->
                    Surface(
                        onClick = { onSelectPlaylist(pl) },
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(0.75.dp, GlassStroke.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = LavenderAccent)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleSmall)
                                Text("${pl.videoUris.size} video${if (pl.videoUris.size == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewVideoPlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(22.dp),
        title = { Text("New Video Playlist", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist Name") },
                    placeholder = { Text("e.g. Live Concerts, Travel Clips") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_video_playlist_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onCreate(title, description) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("create_video_playlist_confirm"),
            ) {
                Text("Create", color = VioletBright, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun VideoSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: androidx.compose.ui.graphics.Color = TextPrimary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun VideoInfoDialog(
    video: LocalVideo,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Video File Details", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoPair("File Name", video.displayName)
                InfoPair("Location", video.relativePath)
                InfoPair("Resolution", video.resolutionLabel)
                InfoPair("Duration", formatVideoDuration(video.durationMs))
                InfoPair("File Size", formatFileSize(video.sizeBytes))
                InfoPair("Format", video.mimeType)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LavenderAccent, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
private fun InfoPair(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextMuted))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
    }
}
