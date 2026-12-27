package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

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
    onAudioPermissionStatusUpdated: (AudioPermissionStatus) -> Unit = {},
    onRefreshAudioLibrary: () -> Unit = {},
    onImportPickedAudio: (List<Uri>) -> Unit = {},
) {
    val context = LocalContext.current
    val requiredAudioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    LaunchedEffect(state.selectedLibraryTab) {
        if (state.selectedLibraryTab == LibraryTab.MUSIC) {
            val granted = ContextCompat.checkSelfPermission(context, requiredAudioPermission) == PackageManager.PERMISSION_GRANTED
            onAudioPermissionStatusUpdated(
                if (granted) AudioPermissionStatus.GRANTED else AudioPermissionStatus.DENIED,
            )
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[requiredAudioPermission] == true ||
            ContextCompat.checkSelfPermission(context, requiredAudioPermission) == PackageManager.PERMISSION_GRANTED
        onAudioPermissionStatusUpdated(
            if (granted) AudioPermissionStatus.GRANTED else AudioPermissionStatus.DENIED,
        )
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) onImportPickedAudio(uris)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.2f)
            .testTag("library_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
    ) {
        item {
            SonoraBrandTopBar(
                unreadNotifications = state.unreadNotificationCount,
                onSearchClick = onSearchClick,
                onNotificationsClick = onNotificationsClick,
            )
        }

        // Filter Chips matching Screen 5: Playlists | Music | Albums | Podcasts | Downloads | Videos | Favorites | History
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryTab.entries) { tab ->
                    SonoraFilterPill(
                        label = tab.label,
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
                        color = SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(48.dp)
                            .border(0.75.dp, GlassStroke, RoundedCornerShape(50))
                            .testTag("new_playlist_button"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("New Playlist", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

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

            LibraryTab.MUSIC -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .border(0.75.dp, GlassStroke, RoundedCornerShape(20.dp))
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
                                        tint = LavenderAccent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Local Device Music", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = when {
                                                state.audioPermissionStatus == AudioPermissionStatus.GRANTED && state.localAudioCount > 0 ->
                                                    "${state.localAudioCount} audio file${if (state.localAudioCount == 1) "" else "s"} ready offline"
                                                state.audioPermissionStatus == AudioPermissionStatus.GRANTED ->
                                                    "No local audio files found in MediaStore yet"
                                                else ->
                                                    "Allow audio permission or pick files from storage"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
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
                                        tint = LavenderAccent,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (state.audioPermissionStatus != AudioPermissionStatus.GRANTED) {
                                    Button(
                                        onClick = {
                                            val toRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                arrayOf(
                                                    Manifest.permission.READ_MEDIA_AUDIO,
                                                    Manifest.permission.POST_NOTIFICATIONS,
                                                )
                                            } else {
                                                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                                            }
                                            audioPermissionLauncher.launch(toRequest)
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("library_music_permission_button"),
                                    ) {
                                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Scan Device", maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("library_music_pick_button"),
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pick Audio", color = TextPrimary, maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (state.localTracks.isNotEmpty()) {
                    item {
                        Text(
                            text = "On Your Device (${state.localTracks.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                    items(state.localTracks, key = { "local_${it.id}" }) { track ->
                        LibraryMediaRow(
                            artwork = track.artwork,
                            title = track.title,
                            subtitle = "${track.artistName} • ${formatDuration(track.durationSeconds)} • On Device",
                            badgeIcon = Icons.Filled.AudioFile,
                            onClick = { onTrackClick(track) },
                            onMoreClick = { onTrackOptionsClick(track) },
                        )
                    }
                }

                item {
                    Text(
                        text = "All Tracks",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                items(state.tracks, key = { "all_music_${it.id}" }) { track ->
                    LibraryMediaRow(
                        artwork = track.artwork,
                        title = track.title,
                        subtitle = "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                        onClick = { onTrackClick(track) },
                        onMoreClick = { onTrackOptionsClick(track) },
                    )
                }
            }

            LibraryTab.ALBUMS -> {
                items(state.albums, key = { it.id }) { album ->
                    LibraryMediaRow(
                        artwork = album.artwork,
                        title = album.title,
                        subtitle = "${album.artistName} • ${album.trackCount} tracks",
                        onClick = { onAlbumClick(album.id) },
                        onMoreClick = { onAlbumClick(album.id) },
                    )
                }
            }

            LibraryTab.PODCASTS -> {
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
                            title = "No Offline Downloads Yet",
                            subtitle = "Tap the download icon on any album or episode to listen offline.",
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
                        subtitle = "${videoState.videos.size} videos • ${videoState.folders.size} folders",
                        actionText = "Open Video Hub",
                        onClick = onOpenFullVideos,
                    )
                }
                if (videoState.videos.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            icon = Icons.Filled.VideoLibrary,
                            title = "No Device Videos Loaded",
                            subtitle = "Open the Video Hub to grant media access or pick local video files.",
                            actionLabel = "Open Video Hub",
                            onActionClick = onOpenFullVideos,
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
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = LavenderAccent)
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
                        title = "Recently Streamed",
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
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badgeIcon != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = if (badgeIcon == Icons.Filled.Favorite) VioletBright else SuccessMint,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Filled.MoreHoriz,
                contentDescription = stringResource(R.string.cd_more_options),
                tint = TextSecondary,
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .border(0.75.dp, GlassStroke, RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelMedium.copy(color = LavenderAccent, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
