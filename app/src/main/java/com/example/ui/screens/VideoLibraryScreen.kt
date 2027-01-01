package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LocalVideo
import com.example.model.MediaSourceFilter
import com.example.model.MediaSourceType
import com.example.model.MediaViewStyle
import com.example.model.VideoFolder
import com.example.model.VideoLibraryFilter
import com.example.model.VideoPermissionStatus
import com.example.model.VideoPlaylist
import com.example.model.VideoSortOption
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.VideoLibraryUiState
import com.example.ui.components.AuvoraFallbackArtworkImage
import com.example.ui.components.BulkActionsBar
import com.example.ui.components.DeleteMediaConfirmDialog
import com.example.ui.components.DeleteSingleMediaConfirmDialog
import com.example.ui.components.MediaSourceFolderArt
import com.example.ui.components.MediaSourceIconDot
import com.example.ui.components.MediaSourcePill
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraMoreMenuCallbacks
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.mediaSourceVisual
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.auvoraString

@Composable
fun VideoLibraryScreen(
    state: VideoLibraryUiState,
    ambientGlowEnabled: Boolean,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onOpenPermissionSettings: () -> Unit = {},
    onRefreshClick: () -> Unit,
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
    isTopLevelTab: Boolean = false,
    unreadNotifications: Int = 0,
    onSearchClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    moreMenuCallbacks: SonoraMoreMenuCallbacks? = null,
    onToggleVideoSelection: (String) -> Unit = {},
    onSelectAllVideos: () -> Unit = {},
    onDeselectAllVideos: () -> Unit = {},
    onClearVideoSelection: () -> Unit = {},
    onAddSelectedVideosToPlaylist: () -> Unit = {},
    onShareSelectedVideos: () -> Unit = {},
    onHideSelectedVideos: () -> Unit = {},
    onDeleteSelectedVideos: () -> Unit = {},
    onShareVideo: (LocalVideo) -> Unit = {},
    onEditVideoTags: (LocalVideo) -> Unit = {},
    onEditVideo: (LocalVideo) -> Unit = {},
    onVideoToAudio: (LocalVideo) -> Unit = {},
    onPlayVideoAsAudio: (LocalVideo) -> Unit = {},
    onTogglePinToHome: (LocalVideo) -> Unit = {},
    onDeleteVideo: (LocalVideo) -> Unit = {},
    mediaViewStyle: MediaViewStyle = MediaViewStyle.LIST,
    onSelectSourceFilter: (MediaSourceFilter) -> Unit = {},
    onOpenPrivateFolder: () -> Unit = {},
    onDismissPrivateFolder: () -> Unit = {},
    onSetupPrivatePin: (String, String) -> Unit = { _, _ -> },
    onUnlockPrivateFolder: (String) -> Unit = {},
    onLockPrivateFolder: () -> Unit = {},
    onMoveToPrivateFolder: (LocalVideo) -> Unit = {},
    onRemoveFromPrivateFolder: (String) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddVideosToCurrentPlaylist by remember { mutableStateOf(false) }

    val activeFolder = state.folders.firstOrNull { it.id == state.selectedFolderId }
    val activePlaylist = state.activePlaylist
    val isPlaylistTab = state.selectedFilter == VideoLibraryFilter.PLAYLISTS &&
        activePlaylist == null &&
        activeFolder == null
    val allVisibleSelected = state.filteredVideos.isNotEmpty() &&
        state.filteredVideos.all { it.uriString in state.selectedVideoUris }

    BackHandler(enabled = state.isMultiSelectMode || activePlaylist != null || activeFolder != null) {
        when {
            state.isMultiSelectMode -> onClearVideoSelection()
            activePlaylist != null -> onSelectPlaylist(null)
            activeFolder != null -> onSelectFolder(null)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .sonoraRadialGlow(enabled = ambientGlowEnabled, centerFractionY = 0.16f, alpha = 0.28f)
            .testTag("video_library_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
    ) {
        // Header bar
        item {
            if (isTopLevelTab && activePlaylist == null && activeFolder == null) {
                SonoraBrandTopBar(
                    unreadNotifications = unreadNotifications,
                    onSearchClick = onSearchClick,
                    onNotificationsClick = onNotificationsClick,
                    moreMenuCallbacks = moreMenuCallbacks,
                )
            } else {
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
                            activeFolder != null -> "${activeFolder.videoCount} video${if (activeFolder.videoCount == 1) "" else "s"} • ${formatFileSize(activeFolder.totalSizeBytes)}"
                            state.permissionStatus == VideoPermissionStatus.DENIED -> "Video access denied"
                            state.permissionStatus == VideoPermissionStatus.PARTIAL ->
                                "${state.videos.size} selected video${if (state.videos.size == 1) "" else "s"} • Partial access"
                            else -> "${state.videos.size} device video${if (state.videos.size == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.permissionStatus == VideoPermissionStatus.PARTIAL && activePlaylist == null && activeFolder == null) {
                        Text(
                            text = "Update Access",
                            style = MaterialTheme.typography.labelSmall.copy(color = cs.primary),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenPermissionSettings)
                                .padding(top = 2.dp, end = 6.dp, bottom = 2.dp)
                                .testTag("video_update_access_action"),
                        )
                    }
                }
            }
        }

        // Multi-Select Bulk Actions Bar
        if (state.isMultiSelectMode) {
            item {
                BulkActionsBar(
                    selectedCount = state.selectedVideoUris.size,
                    allSelected = allVisibleSelected,
                    showPlayNext = false,
                    onSelectAllToggle = {
                        if (allVisibleSelected) onDeselectAllVideos() else onSelectAllVideos()
                    },
                    onAddToPlaylist = onAddSelectedVideosToPlaylist,
                    onShare = onShareSelectedVideos,
                    onHide = onHideSelectedVideos,
                    onDelete = { if (state.selectedVideoUris.isNotEmpty()) showDeleteConfirm = true },
                    onCancel = onClearVideoSelection,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    testTagPrefix = "video_bulk",
                )
            }
        }

        // Video Category Tabs — Exactly Three (Video, Folder, Playlist) + Playlist '+' action
        if (activeFolder == null && activePlaylist == null) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = if (isPlaylistTab) 15.dp else 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_category_tabs_row"),
                    ) {
                        items(VideoLibraryFilter.mainTabs) { filter ->
                            val tabLabel = when (filter) {
                                VideoLibraryFilter.ALL_VIDEOS -> auvoraString(R.string.video_tab_video)
                                VideoLibraryFilter.FOLDERS -> auvoraString(R.string.video_tab_folder)
                                VideoLibraryFilter.PLAYLISTS -> auvoraString(R.string.video_tab_playlist)
                                else -> filter.label
                            }
                            SonoraFilterPill(
                                label = tabLabel,
                                selected = state.selectedFilter == filter,
                                onClick = { onSelectFilter(filter) },
                                modifier = Modifier.testTag("video_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }
                    if (isPlaylistTab) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onNewPlaylistClick, role = Role.Button)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(cs.primary.copy(alpha = 0.22f))
                                .border(0.85.dp, cs.primary.copy(alpha = 0.7f), CircleShape)
                                .testTag("new_video_playlist_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Create New Playlist",
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Recently Played (Continue Watching) & Recently Added when on ALL_VIDEOS with no active search/folder
        if (activeFolder == null && activePlaylist == null && state.selectedFilter == VideoLibraryFilter.ALL_VIDEOS && state.searchQuery.isBlank()) {
            if (state.recentlyPlayed.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = auvoraString(R.string.home_continue_watching),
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
                        title = auvoraString(R.string.smart_recently_added),
                        actionLabel = null,
                        onActionClick = null,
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
                    color = cs.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .border(0.75.dp, cs.outline.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${state.hiddenUris.size} hidden video(s) excluded from library",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore", style = MaterialTheme.typography.labelMedium.copy(color = cs.primary))
                        }
                    }
                }
            }
        }

        // Folders Tab View
        if (state.selectedFilter == VideoLibraryFilter.FOLDERS && activeFolder == null && activePlaylist == null) {
            item {
                PrivateFolderEntryCard(
                    hasPin = state.hasPrivatePin,
                    isUnlocked = state.isPrivateFolderUnlocked,
                    privateCount = state.privateVideos.size,
                    onClick = onOpenPrivateFolder,
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            val visibleFolders = state.filteredFolders
            if (visibleFolders.isEmpty()) {
                item {
                    val isDenied = state.permissionStatus == VideoPermissionStatus.DENIED
                    SonoraEmptyState(
                        icon = Icons.Filled.Folder,
                        title = when {
                            isDenied -> "Video Access Turned Off"
                            state.folders.isNotEmpty() -> "No Matching Folders"
                            else -> "No video files found"
                        },
                        subtitle = when {
                            isDenied -> "Video permission is turned off. Open Android Settings to allow access to your videos."
                            state.folders.isNotEmpty() -> "Try another source filter or clear your search query."
                            else -> "Add video files to your phone and tap Refresh to scan your library."
                        },
                        actionLabel = when {
                            isDenied -> "Open Settings"
                            state.folders.isEmpty() -> "Refresh Library"
                            else -> null
                        },
                        onActionClick = when {
                            isDenied -> onOpenPermissionSettings
                            state.folders.isEmpty() -> onRefreshClick
                            else -> null
                        },
                        actionModifier = if (isDenied) Modifier.testTag("video_open_settings_button") else Modifier,
                    )
                }
            } else {
                items(visibleFolders.chunked(2), key = { pair -> "fgrid_${pair.joinToString("_") { it.id }}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { folder ->
                            VideoFolderSourceCard(
                                folder = folder,
                                onClick = { onSelectFolder(folder.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (isPlaylistTab) {
            item {
                Text(
                    text = auvoraString(R.string.smart_playlists_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("smart_video_playlists_section"),
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            items(state.smartVideoPlaylists, key = { it.id }) { playlist ->
                val playlistVideos = playlist.videoUris.mapNotNull { uri ->
                    state.videos.firstOrNull { it.uriString == uri }
                }
                val coverVideo = playlistVideos.firstOrNull()
                val localizedTitle = when (playlist.id) {
                    "smart_video_recently_added" -> auvoraString(R.string.smart_recently_added)
                    "smart_video_most_played" -> auvoraString(R.string.smart_most_played)
                    "smart_video_favorites" -> auvoraString(R.string.smart_favorites)
                    "smart_video_never_played" -> auvoraString(R.string.smart_never_played)
                    "smart_video_long_videos" -> auvoraString(R.string.smart_long_videos)
                    else -> playlist.title
                }
                VideoPlaylistRowCard(
                    playlist = playlist.copy(title = localizedTitle),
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
                    onDeleteClick = {},
                )
            }

            item {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = auvoraString(R.string.video_playlists_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (state.videoPlaylists.isEmpty()) {
                item {
                    SonoraEmptyState(
                        icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        title = "No Video Playlists Yet",
                        subtitle = "Create offline video playlists to organize your clips, concerts, or saved videos.",
                        actionLabel = "Create New Playlist",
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
                            state.selectedFilter == VideoLibraryFilter.ALL_VIDEOS -> auvoraString(R.string.video_all_videos)
                            else -> state.selectedFilter.label
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    when {
                        activePlaylist != null -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!activePlaylist.isSmartPlaylist) {
                                    Surface(
                                        onClick = { showAddVideosToCurrentPlaylist = true },
                                        shape = RoundedCornerShape(50),
                                        color = cs.primary.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .border(0.75.dp, cs.primary.copy(alpha = 0.65f), RoundedCornerShape(50))
                                            .testTag("playlist_add_videos_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add", style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurface, fontWeight = FontWeight.SemiBold))
                                        }
                                    }
                                }
                                if (listVideos.isNotEmpty()) {
                                    Surface(
                                        onClick = { onPlayVideo(listVideos.first(), listVideos) },
                                        shape = RoundedCornerShape(50),
                                        color = cs.primary,
                                        modifier = Modifier.testTag("play_video_playlist_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Play All", style = MaterialTheme.typography.labelMedium.copy(color = cs.onPrimary, fontWeight = FontWeight.SemiBold))
                                        }
                                    }
                                }
                            }
                        }
                        state.selectedFilter == VideoLibraryFilter.HISTORY && state.history.isNotEmpty() -> {
                            TextButton(onClick = onClearHistory) {
                                Text("Clear", color = cs.primary)
                            }
                        }
                    }
                }
            }

            if (listVideos.isEmpty()) {
                item {
                    val isDenied = state.permissionStatus == VideoPermissionStatus.DENIED && activePlaylist == null
                    val isPartialEmpty = state.permissionStatus == VideoPermissionStatus.PARTIAL && state.videos.isEmpty() && activePlaylist == null
                    val isSmartActive = activePlaylist?.isSmartPlaylist == true
                    SonoraEmptyState(
                        icon = when {
                            activePlaylist != null -> Icons.AutoMirrored.Rounded.PlaylistPlay
                            state.selectedFilter == VideoLibraryFilter.FAVORITES -> Icons.Filled.Favorite
                            state.selectedFilter == VideoLibraryFilter.HISTORY -> Icons.Filled.History
                            else -> Icons.Filled.VideoLibrary
                        },
                        title = when {
                            isSmartActive -> "No Videos in ${activePlaylist.title}"
                            activePlaylist != null -> "This Playlist Is Empty"
                            isDenied -> "Video Access Turned Off"
                            state.searchQuery.isNotBlank() -> "No Matching Videos"
                            state.selectedFilter == VideoLibraryFilter.FAVORITES -> "No Favorite Videos Yet"
                            state.selectedFilter == VideoLibraryFilter.HISTORY -> "No Video History Yet"
                            else -> "No video files found"
                        },
                        subtitle = when {
                            isSmartActive -> "This smart playlist updates automatically from your video library."
                            activePlaylist != null -> "Tap Add Videos to include videos from your library, or use a video's ••• menu."
                            isDenied -> "Video permission is turned off. Open Android Settings to allow access to your videos."
                            isPartialEmpty -> "No videos are currently selected under partial access. Update access in Android Settings to include more."
                            state.videos.isEmpty() -> "Add video files to your phone and tap Refresh to scan your library."
                            else -> "Try another filter or clear your search query."
                        },
                        actionLabel = when {
                            isSmartActive -> null
                            activePlaylist != null -> "Add Videos"
                            isDenied -> "Open Settings"
                            state.videos.isEmpty() -> "Refresh Library"
                            else -> null
                        },
                        onActionClick = when {
                            isSmartActive -> null
                            activePlaylist != null -> { { showAddVideosToCurrentPlaylist = true } }
                            isDenied -> onOpenPermissionSettings
                            state.videos.isEmpty() -> onRefreshClick
                            else -> null
                        },
                        actionModifier = when {
                            activePlaylist != null && !isSmartActive -> Modifier.testTag("empty_playlist_add_videos_button")
                            isDenied -> Modifier.testTag("video_open_settings_button")
                            else -> Modifier
                        },
                    )
                }
            } else if (mediaViewStyle == MediaViewStyle.GRID) {
                items(listVideos.chunked(2), key = { pair -> "vgrid_${pair.joinToString("_") { it.uriString }}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { video ->
                            VideoGridCard(
                                video = video,
                                isFavorite = video.uriString in state.favoriteUris,
                                savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
                                isMultiSelectMode = state.isMultiSelectMode,
                                isSelected = video.uriString in state.selectedVideoUris,
                                loadThumbnail = loadThumbnail,
                                onClick = {
                                    if (state.isMultiSelectMode) onToggleVideoSelection(video.uriString)
                                    else onPlayVideo(video, listVideos)
                                },
                                onLongClick = { onToggleVideoSelection(video.uriString) },
                                onMoreClick = { onOpenOptions(video) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                val isCompact = mediaViewStyle == MediaViewStyle.SMALL
                items(listVideos, key = { it.uriString }) { video ->
                    VideoListCard(
                        video = video,
                        isFavorite = video.uriString in state.favoriteUris,
                        savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
                        isMultiSelectMode = state.isMultiSelectMode,
                        isSelected = video.uriString in state.selectedVideoUris,
                        compact = isCompact,
                        loadThumbnail = loadThumbnail,
                        onClick = {
                            if (state.isMultiSelectMode) onToggleVideoSelection(video.uriString)
                            else onPlayVideo(video, listVideos)
                        },
                        onLongClick = { onToggleVideoSelection(video.uriString) },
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
            isPinnedToHome = video.uriString in state.pinnedUris,
            savedPositionMs = state.playbackPositionsMs[video.uriString] ?: 0L,
            activePlaylistTitle = activePlaylist?.takeUnless { it.isSmartPlaylist }?.title,
            onDismiss = onDismissOptions,
            onPlayResume = {
                onDismissOptions()
                onPlayVideo(video, state.filteredVideos.ifEmpty { state.videos })
            },
            onAddToPlaylist = { onAddToPlaylistClick(video) },
            onRemoveFromCurrentPlaylist = if (activePlaylist != null && !activePlaylist.isSmartPlaylist) {
                {
                    onRemoveVideoFromPlaylist(video.uriString, activePlaylist.id)
                    onDismissOptions()
                }
            } else null,
            onToggleFavorite = { onToggleFavorite(video.uriString) },
            onEditVideo = {
                onDismissOptions()
                onEditVideo(video)
            },
            onEditTitle = {
                onDismissOptions()
                onEditVideoTags(video)
            },
            onVideoToAudio = {
                onDismissOptions()
                onVideoToAudio(video)
            },
            onPlayAsAudio = {
                onDismissOptions()
                onPlayVideoAsAudio(video)
            },
            onTogglePinToHome = {
                onDismissOptions()
                onTogglePinToHome(video)
            },
            onShowInfo = { onOpenInfoDialog(video) },
            onShare = {
                onDismissOptions()
                onShareVideo(video)
            },
            onOpenLocation = {
                onDismissOptions()
                onOpenOriginalLocation(video)
            },
            onMoveToPrivateFolder = { onMoveToPrivateFolder(video) },
            onRemoveFromLibrary = { onRemoveFromLibraryOnly(video) },
            onDeleteVideo = {
                onDismissOptions()
                onDeleteVideo(video)
            },
        )
    }

    if (state.showPrivateFolderSheet) {
        PrivateFolderSheet(
            state = state,
            loadThumbnail = loadThumbnail,
            onDismiss = onDismissPrivateFolder,
            onSetupPin = onSetupPrivatePin,
            onUnlock = onUnlockPrivateFolder,
            onLock = onLockPrivateFolder,
            onPlayPrivateVideo = { video ->
                onPlayVideo(video, state.privateVideos)
            },
            onRemoveFromPrivateFolder = onRemoveFromPrivateFolder,
            onDeleteVideo = onDeleteVideo,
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
            existingPlaylistNames = state.videoPlaylists.map { it.title },
            onDismiss = onDismissNewPlaylistDialog,
            onCreate = onCreatePlaylist,
        )
    }

    // Add / Remove Videos inside an open Playlist
    if (showAddVideosToCurrentPlaylist && activePlaylist != null) {
        AddVideosToCurrentPlaylistSheet(
            playlist = activePlaylist,
            availableVideos = state.videos,
            loadThumbnail = loadThumbnail,
            onToggleVideo = { video ->
                if (video.uriString in activePlaylist.videoUris) {
                    onRemoveVideoFromPlaylist(video.uriString, activePlaylist.id)
                } else {
                    onAddVideoToPlaylist(video.uriString, activePlaylist.id)
                }
            },
            onDismiss = { showAddVideosToCurrentPlaylist = false },
        )
    }

    // Video File Details Dialog
    state.videoForInfoDialog?.let { video ->
        VideoInfoDialog(
            video = video,
            onDismiss = onDismissInfoDialog,
        )
    }

    if (showDeleteConfirm) {
        DeleteMediaConfirmDialog(
            count = state.selectedVideoUris.size,
            mediaTypeLabel = "video",
            onConfirm = {
                showDeleteConfirm = false
                onDeleteSelectedVideos()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
fun VideoThumbnailBox(
    video: LocalVideo,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    modifier: Modifier = Modifier,
    showPlayOverlayOnRealThumbnail: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = video.uriString,
        key2 = video.customThumbnailUriString,
    ) {
        value = loadThumbnail(video)
    }

    Box(
        modifier = modifier.background(cs.surfaceContainerLowest),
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
            if (showPlayOverlayOnRealThumbnail) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else {
            AuvoraFallbackArtworkImage(
                drawableRes = R.drawable.img_fallback_video,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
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
    val cs = MaterialTheme.colorScheme
    val progress = if (video.durationMs > 0L && savedPositionMs > 0L) {
        (savedPositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .width(214.dp)
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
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
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = video.formatBadge,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = formatVideoDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                    )
                }
            }
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = cs.primary,
                    trackColor = cs.outlineVariant,
                )
            }
            Column(modifier = Modifier.padding(12.dp)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                MediaSourcePill(
                    sourceType = video.sourceType,
                    compact = true,
                    sourceAttribution = video.sourceAttribution,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${video.folderName} • ${formatFileSize(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


@Composable
private fun VideoFolderSourceCard(
    folder: VideoFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val visual = mediaSourceVisual(folder.sourceType)
    val showSourceSubLabel = folder.sourceType != MediaSourceType.OTHER &&
        !folder.name.equals(folder.sourceType.folderLabel, ignoreCase = true)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = modifier
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
            .testTag("video_folder_${folder.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
            ) {
                MediaSourceFolderArt(
                    sourceType = folder.sourceType,
                    modifier = Modifier.align(Alignment.Center),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(cs.primary, visual.accentColor.copy(alpha = 0.9f))
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${folder.videoCount}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = cs.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (showSourceSubLabel) {
                        Text(
                            text = folder.sourceType.folderLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = visual.accentColor,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${folder.videoCount} Video${if (folder.videoCount == 1) "" else "s"} • ${formatFileSize(folder.totalSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open ${folder.name}",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoGridCard(
    video: LocalVideo,
    isFavorite: Boolean,
    savedPositionMs: Long,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val progress = if (video.durationMs > 0L && savedPositionMs > 0L) {
        (savedPositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (isSelected) 1.25.dp else 0.75.dp,
                color = if (isSelected) cs.primary else cs.outline.copy(alpha = 0.65f),
                shape = RoundedCornerShape(18.dp),
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("video_grid_item_${video.uriString.hashCode()}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f),
            ) {
                VideoThumbnailBox(
                    video = video,
                    loadThumbnail = loadThumbnail,
                    showPlayOverlayOnRealThumbnail = !isMultiSelectMode,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = video.formatBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold),
                    )
                }
                if (isMultiSelectMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) cs.primary else Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp),
                    )
                } else {
                    MediaSourceIconDot(
                        sourceType = video.sourceType,
                        containerSize = 20.dp,
                        iconSize = 11.dp,
                        sourceAttribution = video.sourceAttribution,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = formatVideoDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color.White),
                    )
                }
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = cs.primary,
                        trackColor = cs.outlineVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${video.resolutionLabel} • ${formatFileSize(video.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MediaSourcePill(
                        sourceType = video.sourceType,
                        compact = true,
                        sourceAttribution = video.sourceAttribution,
                    )
                }
                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                IconButton(onClick = onMoreClick) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = "Video options", tint = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoListCard(
    video: LocalVideo,
    isFavorite: Boolean,
    savedPositionMs: Long,
    isMultiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    compact: Boolean = false,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val progress = if (video.durationMs > 0L && savedPositionMs > 0L) {
        (savedPositionMs.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = if (isSelected) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = if (compact) 3.dp else 5.dp)
            .clip(RoundedCornerShape(if (compact) 14.dp else 18.dp))
            .border(
                width = if (isSelected) 1.25.dp else 0.75.dp,
                color = if (isSelected) cs.primary else cs.outline.copy(alpha = 0.65f),
                shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("video_item_${video.uriString.hashCode()}"),
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isMultiSelectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .width(if (compact) 84.dp else 118.dp)
                    .height(if (compact) 50.dp else 68.dp)
                    .clip(RoundedCornerShape(if (compact) 10.dp else 12.dp)),
            ) {
                VideoThumbnailBox(
                    video = video,
                    loadThumbnail = loadThumbnail,
                    showPlayOverlayOnRealThumbnail = true,
                    modifier = Modifier.fillMaxSize(),
                )
                MediaSourceIconDot(
                    sourceType = video.sourceType,
                    containerSize = if (compact) 18.dp else 20.dp,
                    iconSize = if (compact) 10.dp else 11.dp,
                    sourceAttribution = video.sourceAttribution,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = formatVideoDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, color = Color.White),
                    )
                }
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = cs.primary,
                        trackColor = cs.outlineVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(if (compact) 2.dp else 3.dp))
                Text(
                    text = "${video.resolutionLabel} • ${formatFileSize(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MediaSourcePill(
                        sourceType = video.sourceType,
                        compact = true,
                        sourceAttribution = video.sourceAttribution,
                    )
                    if (!compact && savedPositionMs > 1500L) {
                        Text(
                            text = "Resume ${formatVideoDuration(savedPositionMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = cs.primary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!compact) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite video",
                        tint = if (isFavorite) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Filled.MoreHoriz, contentDescription = "Video options", tint = cs.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoOptionsSheet(
    video: LocalVideo,
    isFavorite: Boolean,
    isPinnedToHome: Boolean = false,
    savedPositionMs: Long,
    activePlaylistTitle: String?,
    onDismiss: () -> Unit,
    onPlayResume: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromCurrentPlaylist: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onEditVideo: () -> Unit = {},
    onEditTitle: () -> Unit = {},
    onVideoToAudio: () -> Unit = {},
    onPlayAsAudio: () -> Unit = {},
    onTogglePinToHome: () -> Unit = {},
    onShowInfo: () -> Unit,
    onShare: () -> Unit = {},
    onOpenLocation: () -> Unit,
    onMoveToPrivateFolder: () -> Unit = {},
    onRemoveFromLibrary: () -> Unit,
    onDeleteVideo: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                video.title,
                style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${video.resolutionLabel} • ${video.formatBadge} • ${formatFileSize(video.sizeBytes)} • ${formatVideoDuration(video.durationMs)}",
                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = cs.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(6.dp))

            VideoSheetRow(
                icon = Icons.Filled.PlayArrow,
                iconTint = cs.primary,
                label = if (savedPositionMs > 1500L) "Resume (${formatVideoDuration(savedPositionMs)})" else "Play Video",
                onClick = onPlayResume,
            )
            VideoSheetRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                iconTint = cs.primary,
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
                iconTint = if (isFavorite) cs.primary else cs.onSurface,
                label = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                onClick = { onToggleFavorite(); onDismiss() },
            )
            VideoSheetRow(
                icon = Icons.Filled.Edit,
                iconTint = cs.primary,
                label = "Edit Video",
                onClick = onEditVideo,
                modifier = Modifier.testTag("video_options_edit_video"),
            )
            VideoSheetRow(
                icon = Icons.Filled.Audiotrack,
                iconTint = cs.secondary,
                label = "Video to Audio",
                onClick = onVideoToAudio,
                modifier = Modifier.testTag("video_options_to_audio"),
            )
            VideoSheetRow(
                icon = Icons.Filled.Headphones,
                label = "Play as Audio",
                onClick = onPlayAsAudio,
                modifier = Modifier.testTag("video_options_play_as_audio"),
            )
            VideoSheetRow(
                icon = Icons.Filled.Home,
                iconTint = if (isPinnedToHome) cs.primary else cs.onSurface,
                label = if (isPinnedToHome) "Remove from Home" else "Add to Home",
                onClick = onTogglePinToHome,
                modifier = Modifier.testTag("video_options_add_to_home"),
            )
            VideoSheetRow(
                icon = Icons.Filled.Edit,
                label = "Edit Title",
                onClick = onEditTitle,
            )
            VideoSheetRow(
                icon = Icons.Filled.Share,
                label = "Share Video",
                onClick = onShare,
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
                icon = Icons.Filled.Lock,
                iconTint = cs.primary,
                label = "Move to Private Folder",
                onClick = onMoveToPrivateFolder,
                modifier = Modifier.testTag("video_options_private_folder"),
            )
            VideoSheetRow(
                icon = Icons.Filled.VisibilityOff,
                iconTint = cs.secondary,
                label = "Hide in AUVORA (keeps file)",
                onClick = onRemoveFromLibrary,
            )

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                onClick = { showDeleteConfirm = true },
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFDC2626).copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .testTag("video_options_delete_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete Video",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Delete Video",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .testTag("video_options_cancel_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = cs.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        DeleteSingleMediaConfirmDialog(
            title = video.title,
            fileInfo = "${video.resolutionLabel} • ${formatVideoDuration(video.durationMs)} • ${formatFileSize(video.sizeBytes)}",
            mediaTypeLabel = "Video",
            onConfirm = {
                showDeleteConfirm = false
                onDeleteVideo()
            },
            onDismiss = { showDeleteConfirm = false },
        )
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onOpenClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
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
                    .background(cs.primary.copy(alpha = 0.16f))
                    .border(0.75.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (coverVideo != null) {
                    VideoThumbnailBox(
                        video = coverVideo,
                        loadThumbnail = loadThumbnail,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AuvoraFallbackArtworkImage(
                        drawableRes = R.drawable.img_fallback_video,
                        contentDescription = playlist.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${playlist.videoUris.size} video${if (playlist.videoUris.size == 1) "" else "s"} • ${playlist.description}",
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onPlayAllClick) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play video playlist", tint = cs.primary)
            }
            if (!playlist.isSmartPlaylist) {
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete video playlist", tint = cs.onSurfaceVariant)
                }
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
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Add to Video Playlist", style = MaterialTheme.typography.titleLarge.copy(color = cs.onSurface))
            Spacer(modifier = Modifier.height(4.dp))
            Text(video.title, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                onClick = onCreateNewPlaylist,
                shape = RoundedCornerShape(14.dp),
                color = cs.primary.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, cs.primary.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = cs.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Create New Video Playlist", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (playlists.isEmpty()) {
                Text(
                    text = "No playlists yet. Create one above to organize this video.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            } else {
                playlists.forEach { pl ->
                    Surface(
                        onClick = { onSelectPlaylist(pl) },
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = cs.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                                Text("${pl.videoUris.size} video${if (pl.videoUris.size == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddVideosToCurrentPlaylistSheet(
    playlist: VideoPlaylist,
    availableVideos: List<LocalVideo>,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onToggleVideo: (LocalVideo) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surface,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage Videos",
                        style = MaterialTheme.typography.titleLarge.copy(color = cs.onSurface),
                    )
                    Text(
                        text = "${playlist.title} • ${playlist.videoUris.size} selected",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = cs.primary, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (availableVideos.isEmpty()) {
                Text(
                    text = "No videos found in your device library.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(availableVideos, key = { "plpick_${it.uriString}" }) { video ->
                        val included = video.uriString in playlist.videoUris
                        Surface(
                            onClick = { onToggleVideo(video) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (included) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    0.75.dp,
                                    if (included) cs.primary.copy(alpha = 0.6f) else cs.outline.copy(alpha = 0.4f),
                                    RoundedCornerShape(14.dp),
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VideoThumbnailBox(
                                    video = video,
                                    loadThumbnail = loadThumbnail,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.title,
                                        style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${video.resolutionLabel} • ${formatVideoDuration(video.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                    )
                                }
                                Icon(
                                    imageVector = if (included) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                    contentDescription = if (included) "In playlist" else "Add to playlist",
                                    tint = if (included) cs.primary else cs.onSurfaceVariant,
                                )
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
    existingPlaylistNames: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var title by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = "Create New Playlist",
                    style = MaterialTheme.typography.titleLarge.copy(color = cs.onSurface),
                    modifier = Modifier.testTag("new_video_playlist_dialog_title"),
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text("Playlist Name") },
                    placeholder = { Text("e.g. Live Concerts, Travel Clips") },
                    isError = errorMessage != null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_video_playlist_title_input"),
                )
                errorMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.error),
                        modifier = Modifier.testTag("new_video_playlist_error"),
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("create_video_playlist_cancel"),
                    ) {
                        Text("Cancel", color = cs.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val trimmed = title.trim()
                            when {
                                trimmed.isEmpty() -> errorMessage = "Please enter a playlist name"
                                existingPlaylistNames.any { it.equals(trimmed, ignoreCase = true) } ->
                                    errorMessage = "A playlist named \"$trimmed\" already exists"
                                else -> onCreate(trimmed, "")
                            }
                        },
                        modifier = Modifier.testTag("create_video_playlist_confirm"),
                    ) {
                        Text("Commit", color = cs.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface))
    }
}

@Composable
private fun VideoInfoDialog(
    video: LocalVideo,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val attr = video.sourceAttribution
    val websiteLabel = attr?.sourceWebsite?.shortLabel
        ?: if (video.sourceType != MediaSourceType.OTHER) video.sourceType.shortLabel else "Unknown Source"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Video File Details", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoPair("File Name", video.displayName)
                InfoPair("Source Website / Location", websiteLabel)
                InfoPair("Downloaded By App", attr?.downloadedByApp?.shortLabel ?: "Not detected")
                attr?.sourceDomain?.let { InfoPair("Source Domain", it) }
                InfoPair("Identification Status", attr?.confidence?.label ?: "Unverified / Unknown Source")
                InfoPair("Location", video.relativePath)
                InfoPair("Resolution", video.resolutionLabel)
                InfoPair("Duration", formatVideoDuration(video.durationMs))
                InfoPair("File Size", formatFileSize(video.sizeBytes))
                InfoPair("Format", video.mimeType)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = cs.primary, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
private fun InfoPair(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface))
    }
}

@Composable
private fun PrivateFolderEntryCard(
    hasPin: Boolean,
    isUnlocked: Boolean,
    privateCount: Int,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.primary.copy(alpha = 0.14f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .testTag("private_folder_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.primary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    contentDescription = "Private Folder",
                    tint = cs.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Private Folder",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        !hasPin -> "Tap to set a 4-digit PIN & lock private videos"
                        isUnlocked -> "$privateCount private video${if (privateCount == 1) "" else "s"} • Unlocked"
                        else -> "Protected by 4-digit PIN • Tap to unlock"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = cs.primary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivateFolderSheet(
    state: VideoLibraryUiState,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onDismiss: () -> Unit,
    onSetupPin: (String, String) -> Unit,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onPlayPrivateVideo: (LocalVideo) -> Unit,
    onRemoveFromPrivateFolder: (String) -> Unit,
    onDeleteVideo: (LocalVideo) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var videoPendingDelete by remember { mutableStateOf<LocalVideo?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                !state.hasPrivatePin -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_pin_setup_view"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = cs.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Set 4-Digit Private PIN",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        state.pendingPrivateVideoToMove?.let { pending ->
                            Text(
                                "Create a 4-digit PIN to move \"${pending.title}\" to Private Folder. Original file stays safe on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        } ?: Text(
                            "Create a 4-digit PIN to protect videos inside your Private Folder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                pinInput = raw.filter { it.isDigit() }.take(4)
                            },
                            label = { Text("Enter 4-digit PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = cs.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_pin_setup_input"),
                        )
                        OutlinedTextField(
                            value = confirmPinInput,
                            onValueChange = { raw ->
                                confirmPinInput = raw.filter { it.isDigit() }.take(4)
                            },
                            label = { Text("Confirm 4-digit PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = cs.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_pin_confirm_input"),
                        )
                        state.privatePinError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFFF87171),
                                modifier = Modifier.testTag("private_pin_error_text"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel", color = cs.onSurfaceVariant)
                            }
                            Button(
                                onClick = { onSetupPin(pinInput, confirmPinInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("private_pin_save_button"),
                            ) {
                                Text("Save PIN", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                !state.isPrivateFolderUnlocked -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_pin_unlock_view"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = cs.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Unlock Private Folder",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            "Enter your 4-digit PIN to view your private videos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                pinInput = raw.filter { it.isDigit() }.take(4)
                            },
                            label = { Text("4-digit PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = cs.primary,
                                unfocusedBorderColor = cs.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("private_pin_unlock_input"),
                        )
                        state.privatePinError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFFF87171),
                                modifier = Modifier.testTag("private_pin_error_text"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Cancel", color = cs.onSurfaceVariant)
                            }
                            Button(
                                onClick = { onUnlock(pinInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("private_pin_unlock_button"),
                            ) {
                                Text("Unlock", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("private_folder_unlocked_view"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = null, tint = cs.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Private Folder",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    "${state.privateVideos.size} private video${if (state.privateVideos.size == 1) "" else "s"} • Original files kept safe",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = onLock,
                                modifier = Modifier.testTag("private_lock_button"),
                            ) {
                                Text("Lock", color = cs.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (state.privateVideos.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "No videos in Private Folder yet. Open any video's 3-dot menu and choose \"Move to Private Folder\".",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            state.privateVideos.forEach { video ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("private_video_item_${video.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onDismiss()
                                                onPlayPrivateVideo(video)
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        VideoThumbnailBox(
                                            video = video,
                                            loadThumbnail = loadThumbnail,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .aspectRatio(16f / 9f)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = video.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${formatVideoDuration(video.durationMs)} • ${formatFileSize(video.sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveFromPrivateFolder(video.uriString) },
                                            modifier = Modifier.testTag("private_restore_btn_${video.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Restore,
                                                contentDescription = "Restore to library",
                                                tint = cs.primary,
                                            )
                                        }
                                        IconButton(
                                            onClick = { videoPendingDelete = video },
                                            modifier = Modifier.testTag("private_delete_btn_${video.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete video",
                                                tint = Color(0xFFF87171),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    videoPendingDelete?.let { victim ->
        DeleteSingleMediaConfirmDialog(
            title = victim.title,
            fileInfo = "${victim.resolutionLabel} • ${formatVideoDuration(victim.durationMs)} • ${formatFileSize(victim.sizeBytes)}",
            mediaTypeLabel = "Video",
            onConfirm = {
                videoPendingDelete = null
                onDeleteVideo(victim)
            },
            onDismiss = { videoPendingDelete = null },
        )
    }
}
