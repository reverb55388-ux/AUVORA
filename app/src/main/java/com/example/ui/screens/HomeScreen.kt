package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Album
import com.example.model.Artist
import com.example.model.ArtworkFallbackType
import com.example.model.AudioPermissionStatus
import com.example.model.LocalVideo
import com.example.model.PodcastEpisode
import com.example.model.VideoPermissionStatus
import com.example.model.formatVideoDuration
import com.example.state.SonoraUiState
import com.example.ui.components.AuvoraFallbackArtworkImage
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraMoreMenuCallbacks
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.auvoraString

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
    onOpenPermissionSettings: () -> Unit = {},
    moreMenuCallbacks: SonoraMoreMenuCallbacks? = null,
    pinnedVideos: List<LocalVideo> = emptyList(),
    continueWatchingVideos: List<LocalVideo> = emptyList(),
    recentVideos: List<LocalVideo> = emptyList(),
    favoriteVideos: List<LocalVideo> = emptyList(),
    videoPositionsMs: Map<String, Long> = emptyMap(),
    loadVideoThumbnail: (suspend (LocalVideo) -> Bitmap?)? = null,
    onPlayVideo: (LocalVideo, List<LocalVideo>) -> Unit = { _, _ -> },
    onUnpinVideo: (LocalVideo) -> Unit = {},
    onNetworkPlayClick: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.22f, alpha = 0.24f)
            .testTag("home_screen"),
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
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, cs.outline.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                        .testTag("home_device_overview_card"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        cs.primaryContainer.copy(alpha = 0.6f),
                                        cs.surfaceVariant,
                                        cs.surface.copy(alpha = 0.92f),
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
                                        text = auvoraString(R.string.home_device_library),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            color = cs.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = auvoraString(R.string.home_offline_subtitle),
                                        style = MaterialTheme.typography.bodySmall.copy(color = cs.primary),
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshMedia,
                                    modifier = Modifier.testTag("home_refresh_media_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh media library",
                                        tint = cs.primary,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                DeviceStatItem(value = "${state.localTracks.size}", label = auvoraString(R.string.home_songs))
                                DeviceStatItem(value = "${state.albums.size}", label = auvoraString(R.string.home_albums))
                                DeviceStatItem(value = "${state.artists.size}", label = auvoraString(R.string.home_artists))
                                DeviceStatItem(value = "$localVideoCount", label = auvoraString(R.string.home_videos))
                            }
                        }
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
                    label = auvoraString(R.string.nav_music),
                    onClick = onMusicClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_music"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.VideoLibrary,
                    label = auvoraString(R.string.home_videos),
                    onClick = onLocalVideosClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_videos"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Album,
                    label = auvoraString(R.string.home_albums),
                    onClick = onSeeAllAlbumsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_albums"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Person,
                    label = auvoraString(R.string.home_artists),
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
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.75.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                            .background(cs.primary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local Video Library", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                        Text(
                            text = when {
                                videoPermissionStatus == VideoPermissionStatus.DENIED ->
                                    "Video permission is turned off"
                                videoPermissionStatus == VideoPermissionStatus.PARTIAL ->
                                    if (localVideoCount > 0) "$localVideoCount selected video${if (localVideoCount == 1) "" else "s"} • Partial access"
                                    else "No selected videos • Partial access"
                                localVideoCount > 0 ->
                                    "$localVideoCount video${if (localVideoCount == 1) "" else "s"} found on device"
                                else -> "No video files found"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.primary)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = onNetworkPlayClick,
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .testTag("home_network_stream_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = cs.primary, modifier = Modifier.size(21.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Network Play", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                        Text(
                            text = "Open http/https URL or SMB, FTP & DLNA share",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.primary)
                }
            }
        }

        // Pinned Videos on Home (removable via X without deleting original file)
        if (pinnedVideos.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(
                    title = "Pinned Videos",
                    actionLabel = "Videos",
                    onActionClick = onLocalVideosClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("home_pinned_videos_row"),
                ) {
                    items(pinnedVideos, key = { "home_pin_${it.uriString}" }) { video ->
                        HomeVideoCard(
                            video = video,
                            progressFraction = null,
                            showPinBadge = true,
                            loadThumbnail = loadVideoThumbnail,
                            onClick = { onPlayVideo(video, pinnedVideos) },
                            onUnpin = { onUnpinVideo(video) },
                        )
                    }
                }
            }
        }

        // Continue Watching Videos
        if (continueWatchingVideos.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(
                    title = auvoraString(R.string.home_continue_watching),
                    actionLabel = auvoraString(R.string.action_see_all),
                    onActionClick = onLocalVideosClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("home_continue_watching_row"),
                ) {
                    items(continueWatchingVideos.take(8), key = { "home_cw_${it.uriString}" }) { video ->
                        val pos = videoPositionsMs[video.uriString] ?: 0L
                        val frac = if (video.durationMs > 0L) (pos.toFloat() / video.durationMs.toFloat()).coerceIn(0f, 1f) else null
                        HomeVideoCard(
                            video = video,
                            progressFraction = frac,
                            resumedPositionMs = pos.takeIf { it > 0L },
                            showPinBadge = false,
                            loadThumbnail = loadVideoThumbnail,
                            onClick = { onPlayVideo(video, continueWatchingVideos) },
                            onUnpin = null,
                        )
                    }
                }
            }
        }

        // Recently Added Videos
        if (recentVideos.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(
                    title = auvoraString(R.string.home_recently_added_videos),
                    actionLabel = auvoraString(R.string.action_see_all),
                    onActionClick = onLocalVideosClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("home_recent_videos_row"),
                ) {
                    items(recentVideos.take(8), key = { "home_rv_${it.uriString}" }) { video ->
                        HomeVideoCard(
                            video = video,
                            progressFraction = null,
                            showPinBadge = false,
                            loadThumbnail = loadVideoThumbnail,
                            onClick = { onPlayVideo(video, recentVideos) },
                            onUnpin = null,
                        )
                    }
                }
            }
        }

        // Favorite Videos
        if (favoriteVideos.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(
                    title = auvoraString(R.string.home_favorite_videos),
                    actionLabel = auvoraString(R.string.action_see_all),
                    onActionClick = onLocalVideosClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.testTag("home_favorite_videos_row"),
                ) {
                    items(favoriteVideos.take(8), key = { "home_fv_${it.uriString}" }) { video ->
                        HomeVideoCard(
                            video = video,
                            progressFraction = null,
                            showPinBadge = false,
                            loadThumbnail = loadVideoThumbnail,
                            onClick = { onPlayVideo(video, favoriteVideos) },
                            onUnpin = null,
                        )
                    }
                }
            }
        }

        // Recently Played section from real listening history
        val recentTracks = state.history.mapNotNull { entry ->
            state.tracks.firstOrNull { it.id == entry.trackId }
        }.distinctBy { it.id }.take(5)
        if (recentTracks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(
                    title = "Recently Played",
                    actionLabel = "See All",
                    onActionClick = { moreMenuCallbacks?.onRecentlyPlayed?.invoke() ?: onMusicClick() },
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recentTracks, key = { "home_recent_${it.id}" }) { track ->
                        Column(
                            modifier = Modifier
                                .width(116.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onTrackClick(track.id) },
                        ) {
                            SonoraArtwork(
                                artwork = track.artwork,
                                contentDescription = track.title,
                                cornerRadius = 14.dp,
                                modifier = Modifier.size(116.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(track.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artistName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Empty state when no local audio tracks exist
        if (state.tracks.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                val audioDenied = state.audioPermissionStatus == AudioPermissionStatus.DENIED
                SonoraEmptyState(
                    icon = Icons.Filled.MusicNote,
                    title = if (audioDenied) "Audio Access Turned Off" else "No music files found",
                    subtitle = if (audioDenied) {
                        "Open Android Settings to allow audio access so AUVORA can load music stored on your phone."
                    } else {
                        "Add music files to your phone and tap Refresh to scan your library."
                    },
                    actionLabel = if (audioDenied) "Open Settings" else "Refresh Library",
                    onActionClick = {
                        if (audioDenied) onOpenPermissionSettings() else onRefreshMedia()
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
                        .background(cs.surfaceVariant)
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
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
                        Text(track.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artistName} • ${track.albumTitle}", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(cs.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = cs.onSecondaryContainer, modifier = Modifier.size(18.dp))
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
    val cs = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = cs.onSurface),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant),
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceVariant,
        modifier = modifier
            .height(86.dp)
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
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
                            listOf(cs.primary.copy(alpha = 0.22f), cs.primaryContainer.copy(alpha = 0.14f))
                        )
                    )
                    .border(0.75.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurface),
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
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge.copy(color = cs.onBackground))
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(color = cs.primary),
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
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
                fallbackTypeOverride = ArtworkFallbackType.ALBUM,
                modifier = Modifier.size(58.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${album.artistName} • ${album.trackCount} track${if (album.trackCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(cs.secondaryContainer)
                    .border(0.75.dp, cs.outline, CircleShape)
                    .clickable(onClick = onPlayClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play ${album.title}",
                    tint = cs.onSecondaryContainer,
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
    val cs = MaterialTheme.colorScheme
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
            fallbackTypeOverride = ArtworkFallbackType.ARTIST,
            modifier = Modifier.size(88.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall.copy(color = cs.onBackground),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = artist.genre.substringBefore(" •"),
            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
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
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .width(220.dp)
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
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
                        .background(cs.primary)
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = cs.onPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = episode.title,
                style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${episode.showTitle} • ${episode.durationMinutes} min",
                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeVideoCard(
    video: LocalVideo,
    progressFraction: Float?,
    showPinBadge: Boolean,
    loadThumbnail: (suspend (LocalVideo) -> Bitmap?)?,
    onClick: () -> Unit,
    onUnpin: (() -> Unit)?,
    resumedPositionMs: Long? = null,
) {
    val cs = MaterialTheme.colorScheme
    val thumb by produceState<Bitmap?>(initialValue = null, video.uriString, video.customThumbnailUriString) {
        value = loadThumbnail?.invoke(video)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .width(168.dp)
            .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .testTag("home_video_card_${video.uriString.hashCode()}"),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.Black),
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AuvoraFallbackArtworkImage(
                        drawableRes = R.drawable.img_fallback_video,
                        contentDescription = video.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (showPinBadge) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = cs.primary, modifier = Modifier.size(13.dp))
                    }
                } else if (resumedPositionMs != null && resumedPositionMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = cs.primary.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    ) {
                        Text(
                            text = formatVideoDuration(resumedPositionMs),
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                if (onUnpin != null) {
                    IconButton(
                        onClick = onUnpin,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("home_unpin_video_${video.uriString.hashCode()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove from Home", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = formatVideoDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                if (progressFraction != null) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = cs.primary,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = video.title,
                style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${video.resolutionLabel} • ${video.folderName}",
                style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

