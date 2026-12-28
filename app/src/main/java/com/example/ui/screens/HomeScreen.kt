package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Album
import com.example.model.Artist
import com.example.model.AudioPermissionStatus
import com.example.model.PodcastEpisode
import com.example.model.VideoPermissionStatus
import com.example.state.SonoraUiState
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraPrimaryPillButton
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
import com.example.util.MediaPermissions

@Composable
fun HomeScreen(
    state: SonoraUiState,
    localVideoCount: Int,
    videoPermissionStatus: VideoPermissionStatus,
    bottomPadding: Dp,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMusicClick: () -> Unit,
    onLocalVideosClick: () -> Unit,
    onSeeAllAlbumsClick: () -> Unit,
    onArtistsClick: () -> Unit,
    onPodcastsClick: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlayAlbum: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPodcastEpisodeClick: (String) -> Unit,
    onPlayPodcastEpisode: (PodcastEpisode) -> Unit,
    onTrackClick: (String) -> Unit,
    onRefreshMedia: () -> Unit,
    onPermissionsResolved: (AudioPermissionStatus, VideoPermissionStatus) -> Unit,
) {
    val context = LocalContext.current
    val needsPermission = state.audioPermissionStatus != AudioPermissionStatus.GRANTED ||
        videoPermissionStatus == VideoPermissionStatus.DENIED

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onPermissionsResolved(
            MediaPermissions.evaluateAudioStatus(context),
            MediaPermissions.evaluateVideoStatus(context),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.22f, alpha = 0.24f)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
    ) {
        item {
            SonoraBrandTopBar(
                unreadNotifications = state.unreadNotificationCount,
                onSearchClick = onSearchClick,
                onNotificationsClick = onNotificationsClick,
            )
        }

        // Real Device Media Overview Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, GlassStroke.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                        .testTag("home_device_overview_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        VioletDeep.copy(alpha = 0.55f),
                                        SurfaceCard,
                                        ObsidianBlack.copy(alpha = 0.9f),
                                    )
                                )
                            )
                            .padding(20.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Your Device Library",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "100% offline • Real MediaStore files only",
                                        style = MaterialTheme.typography.bodySmall.copy(color = LavenderAccent),
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshMedia,
                                    modifier = Modifier.testTag("home_refresh_media_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh media library",
                                        tint = LavenderAccent,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                DeviceStatItem(value = "${state.localTracks.size}", label = "Songs")
                                DeviceStatItem(value = "${state.albums.size}", label = "Albums")
                                DeviceStatItem(value = "${state.artists.size}", label = "Artists")
                                DeviceStatItem(value = "$localVideoCount", label = "Videos")
                            }
                        }
                    }
                }
            }
        }

        // System Permission Banner when Audio or Video access is missing
        if (needsPermission) {
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(0.85.dp, VioletBright.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .testTag("home_permission_banner"),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = VioletBright,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Media Access Needed",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Allow Android audio and video permissions so AUVORA can automatically scan real files stored on your phone.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SonoraPrimaryPillButton(
                            text = "Allow Device Media",
                            onClick = { permissionLauncher.launch(MediaPermissions.allLaunchPermissions()) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("home_request_permissions_button"),
                        )
                    }
                }
            }
        }

        // 4 Quick Hub Shortcut Tiles: Music | Videos | Albums | Artists
        item {
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeQuickTile(
                    icon = Icons.Outlined.MusicNote,
                    label = "Music",
                    onClick = onMusicClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_music"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.VideoLibrary,
                    label = "Videos",
                    onClick = onLocalVideosClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_videos"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Album,
                    label = "Albums",
                    onClick = onSeeAllAlbumsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_albums"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Person,
                    label = "Artists",
                    onClick = onArtistsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_artists"),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                onClick = onLocalVideosClick,
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.75.dp, VioletBright.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .testTag("home_local_videos_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(VioletPrimary.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local Video Library", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (localVideoCount > 0) "$localVideoCount videos found on device"
                            else "No video files found.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = LavenderAccent)
                }
            }
        }

        // Empty state when no local audio tracks exist
        if (state.tracks.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SonoraEmptyState(
                    icon = Icons.Filled.MusicNote,
                    title = "No music files found.",
                    subtitle = "Add music files to your phone and tap Refresh to scan your library.",
                    actionLabel = if (state.audioPermissionStatus != AudioPermissionStatus.GRANTED) "Allow Audio Access" else "Refresh Library",
                    onActionClick = {
                        if (state.audioPermissionStatus != AudioPermissionStatus.GRANTED) {
                            permissionLauncher.launch(MediaPermissions.allLaunchPermissions())
                        } else {
                            onRefreshMedia()
                        }
                    },
                )
            }
        } else {
            // Device Albums
            if (state.albums.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    SectionHeader(
                        title = "Your Albums",
                        actionLabel = "See All",
                        onActionClick = onSeeAllAlbumsClick,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                items(state.albums.take(4), key = { it.id }) { album ->
                    TrendingAlbumRowCard(
                        album = album,
                        onClick = { onAlbumClick(album.id) },
                        onPlayClick = { onPlayAlbum(album.id) },
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .testTag("home_album_${album.id}"),
                    )
                }
            }

            // Device Artists
            if (state.artists.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    SectionHeader(
                        title = "Your Artists",
                        actionLabel = "See All",
                        onActionClick = onArtistsClick,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(state.artists, key = { it.id }) { artist ->
                            ArtistChipCard(
                                artist = artist,
                                onClick = { onArtistClick(artist.id) },
                            )
                        }
                    }
                }
            }

            // Device Podcasts (only if discovered locally)
            if (state.podcastEpisodes.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    SectionHeader(
                        title = "Local Podcasts",
                        actionLabel = "See All",
                        onActionClick = onPodcastsClick,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(state.podcastEpisodes.take(4), key = { it.id }) { episode ->
                            PodcastHomeCard(
                                episode = episode,
                                onClick = { onPodcastEpisodeClick(episode.id) },
                                onPlayClick = { onPlayPodcastEpisode(episode) },
                            )
                        }
                    }
                }
            }

            // Recent / Quick Play Tracks
            item {
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader(
                    title = "Local Songs",
                    actionLabel = "See All",
                    onActionClick = onMusicClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            items(state.tracks.take(6), key = { "quick_${it.id}" }) { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceCard)
                        .border(0.75.dp, GlassStroke.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable { onTrackClick(track.id) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraArtwork(
                        artwork = track.artwork,
                        contentDescription = track.title,
                        cornerRadius = 12.dp,
                        modifier = Modifier.size(50.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artistName} • ${track.albumTitle}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceStatItem(
    value: String,
    label: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = TextPrimary),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = TextSecondary),
        )
    }
}

@Composable
private fun HomeQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        modifier = modifier
            .height(86.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(VioletPrimary.copy(alpha = 0.28f), VioletDeep.copy(alpha = 0.16f))
                        )
                    )
                    .border(0.75.dp, LavenderAccent.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = LavenderAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = TextPrimary),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String?,
    onActionClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(color = LavenderAccent),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun TrendingAlbumRowCard(
    album: Album,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SonoraArtwork(
                artwork = album.artwork,
                contentDescription = album.title,
                cornerRadius = 13.dp,
                modifier = Modifier.size(58.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${album.artistName} • ${album.trackCount} track${if (album.trackCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfacePill)
                    .border(0.75.dp, GlassStroke, CircleShape)
                    .clickable(onClick = onPlayClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play ${album.title}",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ArtistChipCard(
    artist: Artist,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SonoraArtwork(
            artwork = artist.artwork,
            contentDescription = artist.name,
            cornerRadius = 48.dp,
            modifier = Modifier.size(88.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = artist.genre.substringBefore(" •"),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun PodcastHomeCard(
    episode: PodcastEpisode,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        modifier = Modifier
            .width(220.dp)
            .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box {
                SonoraArtwork(
                    artwork = episode.artwork,
                    contentDescription = episode.title,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(VioletPrimary)
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${episode.showTitle} • ${episode.durationMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
