package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioPermissionStatus
import com.example.model.LibraryTab
import com.example.model.LocalVideo
import com.example.model.Track
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.SonoraUiState
import com.example.state.VideoLibraryUiState
import com.example.state.formatDuration
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraMoreMenuCallbacks
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.auvoraString

@Composable
fun LibraryScreen(
    state: SonoraUiState,
    videoState: VideoLibraryUiState,
    bottomPadding: Dp,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSelectTab: (LibraryTab) -> Unit,
    onNewPlaylistClick: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit,
    onPodcastClick: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackOptionsClick: (Track) -> Unit,
    onOpenFullDownloads: () -> Unit,
    onOpenFullFavorites: () -> Unit,
    onOpenFullHistory: () -> Unit,
    onOpenFullVideos: () -> Unit,
    onPlayLocalVideo: (LocalVideo, List<LocalVideo>) -> Unit,
    loadVideoThumbnail: suspend (LocalVideo) -> Bitmap?,
    onOpenPermissionSettings: () -> Unit = {},
    onRefreshAudioLibrary: () -> Unit = {},
    onOpenAlbums: () -> Unit = {},
    onOpenArtists: () -> Unit = {},
    moreMenuCallbacks: SonoraMoreMenuCallbacks? = null,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.2f)
            .testTag("library_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
    ) {
        item {
            SonoraBrandTopBar(
                unreadNotifications = state.unreadNotificationCount,
                onSearchClick = onSearchClick,
                onNotificationsClick = onNotificationsClick,
                moreMenuCallbacks = moreMenuCallbacks,
            )
        }

        // Quick Collection Shortcuts: Albums, Artists, Playlists, Favorites, Recently Played
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                item {
                    SonoraFilterPill(
                        label = "Albums (${state.albums.size})",
                        selected = false,
                        onClick = onOpenAlbums,
                        modifier = Modifier.testTag("library_shortcut_albums"),
                    )
                }
                item {
                    SonoraFilterPill(
                        label = "Artists (${state.artists.size})",
                        selected = false,
                        onClick = onOpenArtists,
                        modifier = Modifier.testTag("library_shortcut_artists"),
                    )
                }
                item {
                    SonoraFilterPill(
                        label = "Playlists (${state.playlists.size})",
                        selected = false,
                        onClick = { onSelectTab(LibraryTab.PLAYLISTS) },
                        modifier = Modifier.testTag("library_shortcut_playlists"),
                    )
                }
                item {
                    SonoraFilterPill(
                        label = "Favorites (${state.favoriteTrackIds.size})",
                        selected = false,
                        onClick = onOpenFullFavorites,
                        modifier = Modifier.testTag("library_shortcut_favorites"),
                    )
                }
                item {
                    SonoraFilterPill(
                        label = "Recently Played",
                        selected = false,
                        onClick = onOpenFullHistory,
                        modifier = Modifier.testTag("library_shortcut_history"),
                    )
                }
            }
        }

                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(LibraryTab.entries) { tab ->
                            val tabLabel = when (tab) {
                                LibraryTab.PLAYLISTS -> auvoraString(R.string.search_section_playlists)
                                LibraryTab.MUSIC -> auvoraString(R.string.nav_music)
                                LibraryTab.ALBUMS -> auvoraString(R.string.home_albums)
                                LibraryTab.PODCASTS -> auvoraString(R.string.search_section_podcasts)
                                LibraryTab.DOWNLOADS -> auvoraString(R.string.profile_downloads)
                                LibraryTab.VIDEOS -> auvoraString(R.string.home_videos)
                                LibraryTab.FAVORITES -> auvoraString(R.string.menu_favorites)
                                LibraryTab.HISTORY -> auvoraString(R.string.profile_history)
                            }
                            SonoraFilterPill(
                                label = tabLabel,
                                selected = state.selectedLibraryTab == tab,
                                onClick = { onSelectTab(tab) },
                                modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

        when (state.selectedLibraryTab) {
            LibraryTab.PLAYLISTS -> {
                item {
                    Surface(
                        onClick = onNewPlaylistClick,
                        shape = RoundedCornerShape(50),
                        color = cs.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(48.dp)
                            .border(0.75.dp, cs.outline, RoundedCornerShape(50))
                            .testTag("new_playlist_button"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(auvoraString(R.string.action_new_playlist), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSecondaryContainer))
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                item {
                    Text(
                        text = auvoraString(R.string.smart_playlists_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                            .testTag("smart_audio_playlists_section"),
                    )
                }
                items(state.smartPlaylists, key = { it.id }) { playlist ->
                    val localizedTitle = when (playlist.id) {
                        "smart_audio_recently_added" -> auvoraString(R.string.smart_recently_added)
                        "smart_audio_most_played" -> auvoraString(R.string.smart_most_played)
                        "smart_audio_favorites" -> auvoraString(R.string.smart_favorites)
                        "smart_audio_never_played" -> auvoraString(R.string.smart_never_played)
                        else -> playlist.title
                    }
                    LibraryMediaRow(
                        artwork = playlist.artwork,
                        title = localizedTitle,
                        subtitle = playlist.description,
                        onClick = { onPlaylistClick(playlist.id) },
                        onMoreClick = { onPlaylistClick(playlist.id) },
                        modifier = Modifier.testTag("smart_audio_playlist_${playlist.id}"),
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = auvoraString(R.string.your_playlists_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }

                if (state.playlists.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            title = "No Playlists Yet",
                            subtitle = "Create a playlist to organize music files stored on your phone.",
                            actionLabel = "Create Playlist",
                            onActionClick = onNewPlaylistClick,
                        )
                    }
                } else {
                    items(state.playlists, key = { it.id }) { playlist ->
                        LibraryMediaRow(
                            artwork = playlist.artwork,
                            title = playlist.title,
                            subtitle = playlist.totalDurationLabel,
                            onClick = { onPlaylistClick(playlist.id) },
                            onMoreClick = {
                                val firstTrack = playlist.trackIds.firstOrNull()?.let { id ->
                                    state.tracks.firstOrNull { it.id == id }
                                }
                                if (firstTrack != null) onTrackOptionsClick(firstTrack)
                                else onPlaylistClick(playlist.id)
                            },
                            modifier = Modifier.testTag("library_playlist_${playlist.id}"),
                        )
                    }
                }
            }

            LibraryTab.MUSIC -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .border(0.75.dp, cs.outline, RoundedCornerShape(20.dp))
                            .testTag("library_music_device_card"),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Local Device Music", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                                        Text(
                                            text = when {
                                                state.audioPermissionStatus == AudioPermissionStatus.GRANTED && state.localAudioCount > 0 ->
                                                    "${state.localAudioCount} audio file${if (state.localAudioCount == 1) "" else "s"} ready offline"
                                                state.audioPermissionStatus == AudioPermissionStatus.GRANTED ->
                                                    "No music files found"
                                                else ->
                                                    "Audio permission is turned off"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onRefreshAudioLibrary,
                                    modifier = Modifier.testTag("library_music_refresh_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh local audio",
                                        tint = cs.primary,
                                    )
                                }
                            }
                            if (state.audioPermissionStatus == AudioPermissionStatus.DENIED) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = onOpenPermissionSettings,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("library_music_open_settings_button"),
                                ) {
                                    Text("Open Settings", maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (state.tracks.isEmpty()) {
                    item {
                        val audioDenied = state.audioPermissionStatus == AudioPermissionStatus.DENIED
                        SonoraEmptyState(
                            icon = Icons.Filled.MusicNote,
                            title = if (audioDenied) "Audio Access Turned Off" else "No music files found",
                            subtitle = if (audioDenied) {
                                "Open Android Settings to allow audio access and load your music automatically."
                            } else {
                                "Add music files to your phone and tap Refresh to scan your library."
                            },
                            actionLabel = if (audioDenied) "Open Settings" else "Refresh Library",
                            onActionClick = {
                                if (audioDenied) onOpenPermissionSettings() else onRefreshAudioLibrary()
                            },
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "All Tracks (${state.tracks.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                    items(state.tracks, key = { "all_music_${it.id}" }) { track ->
                        LibraryMediaRow(
                            artwork = track.artwork,
                            title = track.title,
                            subtitle = "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                            badgeIcon = Icons.Filled.AudioFile,
                            onClick = { onTrackClick(track) },
                            onMoreClick = { onTrackOptionsClick(track) },
                        )
                    }
                }
            }

            LibraryTab.ALBUMS -> {
                if (state.albums.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.Filled.Album,
                            title = "No music files found.",
                            subtitle = "Add music files to your phone and tap Refresh to scan your library.",
                            actionLabel = "Refresh Library",
                            onActionClick = onRefreshAudioLibrary,
                        )
                    }
                } else {
                    items(state.albums, key = { it.id }) { album ->
                        LibraryMediaRow(
                            artwork = album.artwork,
                            title = album.title,
                            subtitle = "${album.artistName} • ${album.trackCount} track${if (album.trackCount == 1) "" else "s"}",
                            onClick = { onAlbumClick(album.id) },
                            onMoreClick = { onAlbumClick(album.id) },
                        )
                    }
                }
            }

            LibraryTab.PODCASTS -> {
                if (state.podcastEpisodes.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.Filled.Podcasts,
                            title = "No music files found.",
                            subtitle = "Local podcast audio files stored on your phone will appear here after scanning.",
                            actionLabel = "Refresh Library",
                            onActionClick = onRefreshAudioLibrary,
                        )
                    }
                } else {
                    items(state.podcastEpisodes, key = { it.id }) { ep ->
                        LibraryMediaRow(
                            artwork = ep.artwork,
                            title = ep.title,
                            subtitle = "${ep.showTitle} • ${ep.durationMinutes} min",
                            onClick = { onPodcastClick(ep.id) },
                            onMoreClick = { onPodcastClick(ep.id) },
                        )
                    }
                }
            }

            LibraryTab.DOWNLOADS -> {
                item {
                    LibrarySectionShortcut(
                        title = "Manage Offline Storage",
                        subtitle = "${state.downloadedTrackIds.size} tracks • ${state.downloadedEpisodeIds.size} episodes saved",
                        actionText = "Open Downloads",
                        onClick = onOpenFullDownloads,
                    )
                }
                val downloaded = state.tracks.filter { it.id in state.downloadedTrackIds }
                if (downloaded.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.Filled.DownloadDone,
                            title = "No Offline Items Marked",
                            subtitle = "All scanned audio files on your phone already play offline.",
                        )
                    }
                } else {
                    items(downloaded, key = { "dl_${it.id}" }) { track ->
                        LibraryMediaRow(
                            artwork = track.artwork,
                            title = track.title,
                            subtitle = "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                            badgeIcon = Icons.Filled.DownloadDone,
                            onClick = { onTrackClick(track) },
                            onMoreClick = { onTrackOptionsClick(track) },
                        )
                    }
                }
            }

            LibraryTab.VIDEOS -> {
                item {
                    LibrarySectionShortcut(
                        title = "Device Video Library",
                        subtitle = when (videoState.permissionStatus) {
                            com.example.model.VideoPermissionStatus.DENIED -> "Video permission is turned off"
                            com.example.model.VideoPermissionStatus.PARTIAL ->
                                "${videoState.videos.size} selected video${if (videoState.videos.size == 1) "" else "s"} • Partial access"
                            else -> "${videoState.videos.size} videos • ${videoState.folders.size} folders"
                        },
                        actionText = "Open Video Hub",
                        onClick = onOpenFullVideos,
                    )
                }
                if (videoState.videos.isEmpty()) {
                    item {
                        val videoDenied = videoState.permissionStatus == com.example.model.VideoPermissionStatus.DENIED
                        SonoraEmptyState(
                            icon = Icons.Filled.VideoLibrary,
                            title = if (videoDenied) "Video Access Turned Off" else "No video files found",
                            subtitle = if (videoDenied) {
                                "Open Android Settings to allow video access and load videos from your phone."
                            } else {
                                "Add video files to your phone and tap Refresh to scan your library."
                            },
                            actionLabel = if (videoDenied) "Open Settings" else "Open Video Hub",
                            onActionClick = if (videoDenied) onOpenPermissionSettings else onOpenFullVideos,
                        )
                    }
                } else {
                    items(videoState.videos, key = { "lib_vid_${it.uriString}" }) { video ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPlayLocalVideo(video, videoState.videos) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VideoThumbnailBox(
                                video = video,
                                loadThumbnail = loadVideoThumbnail,
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${formatVideoDuration(video.durationMs)} • ${video.resolutionLabel} • ${formatFileSize(video.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                )
                            }
                            IconButton(onClick = { onPlayLocalVideo(video, videoState.videos) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = cs.primary)
                            }
                        }
                    }
                }
            }

            LibraryTab.FAVORITES -> {
                item {
                    LibrarySectionShortcut(
                        title = "Liked Songs & Collections",
                        subtitle = "${state.favoriteTrackIds.size} tracks • ${state.favoriteAlbumIds.size} albums",
                        actionText = "Open Favorites",
                        onClick = onOpenFullFavorites,
                    )
                }
                val favs = state.tracks.filter { it.id in state.favoriteTrackIds }
                if (favs.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.Filled.Favorite,
                            title = "No Favorites Yet",
                            subtitle = "Tap the heart icon on tracks and albums you love.",
                        )
                    }
                } else {
                    items(favs, key = { "fav_${it.id}" }) { track ->
                        LibraryMediaRow(
                            artwork = track.artwork,
                            title = track.title,
                            subtitle = "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                            badgeIcon = Icons.Filled.Favorite,
                            onClick = { onTrackClick(track) },
                            onMoreClick = { onTrackOptionsClick(track) },
                        )
                    }
                }
            }

            LibraryTab.HISTORY -> {
                item {
                    LibrarySectionShortcut(
                        title = "Recently Played",
                        subtitle = "${state.history.size} recent listens",
                        actionText = "Full History",
                        onClick = onOpenFullHistory,
                    )
                }
                if (state.history.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.Filled.History,
                            title = "Listening History Empty",
                            subtitle = "Tracks you play will appear here.",
                        )
                    }
                } else {
                    items(state.history, key = { it.id }) { entry ->
                        val track = state.tracks.firstOrNull { it.id == entry.trackId }
                        if (track != null) {
                            LibraryMediaRow(
                                artwork = track.artwork,
                                title = track.title,
                                subtitle = "${track.artistName} • ${entry.playedAtLabel}",
                                onClick = { onTrackClick(track) },
                                onMoreClick = { onTrackOptionsClick(track) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryMediaRow(
    artwork: com.example.model.ArtworkRef,
    title: String,
    subtitle: String,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SonoraArtwork(
            artwork = artwork,
            contentDescription = title,
            cornerRadius = 14.dp,
            modifier = Modifier.size(60.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badgeIcon != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = if (badgeIcon == Icons.Filled.Favorite) cs.primary else SuccessMint,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Filled.MoreHoriz,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LibrarySectionShortcut(
    title: String,
    subtitle: String,
    actionText: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .border(0.75.dp, cs.outline, RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
            }
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium.copy(color = cs.primary, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
