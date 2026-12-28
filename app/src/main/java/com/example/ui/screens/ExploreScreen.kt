package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Artist
import com.example.model.ArtworkFallbackType
import com.example.state.SonoraUiState
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

@Composable
fun ExploreScreen(
    state: SonoraUiState,
    localVideoCount: Int,
    bottomPadding: Dp,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCategoriesClick: (String?) -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onArtistsDirectoryClick: () -> Unit,
    onAlbumsCatalogClick: () -> Unit,
    onPodcastsClick: () -> Unit,
    onPodcastEpisodeClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onLocalVideosClick: () -> Unit,
    onRefreshMedia: () -> Unit,
    onToggleFollowArtist: (String) -> Unit = {},
    onHideArtist: (Artist) -> Unit = {},
) {
    var artistPendingRemoval by remember { mutableStateOf<Artist?>(null) }
    val hasAnyAudioDiscovery = state.categories.isNotEmpty() ||
        state.albums.isNotEmpty() ||
        state.playlists.isNotEmpty() ||
        state.artists.isNotEmpty() ||
        state.podcastEpisodes.isNotEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.16f, alpha = 0.25f)
            .testTag("explore_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
    ) {
        item {
            SonoraBrandTopBar(
                unreadNotifications = state.unreadNotificationCount,
                onSearchClick = onSearchClick,
                onNotificationsClick = onNotificationsClick,
            )
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text("Explore", style = MaterialTheme.typography.headlineLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Browse local music formats, albums, artists & videos",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = onLocalVideosClick,
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, GlassStroke, RoundedCornerShape(18.dp))
                        .testTag("explore_local_videos_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(VioletPrimary.copy(alpha = 0.24f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = LavenderAccent)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local Video Library", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (localVideoCount > 0) "$localVideoCount videos discovered on device"
                                else "No video files found.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        if (!hasAnyAudioDiscovery) {
            item {
                SonoraEmptyState(
                    icon = Icons.Filled.MusicNote,
                    title = "No music files found.",
                    subtitle = "Add music files to your phone and tap Refresh to scan your library.",
                    actionLabel = "Refresh Library",
                    onActionClick = onRefreshMedia,
                )
            }
        }

        // Real Music Categories derived from device audio
        if (state.categories.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                SectionHeader(
                    title = "Audio Categories",
                    actionLabel = "See All",
                    onActionClick = { onCategoriesClick(null) },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.categories.take(4).chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { cat ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(cat.primaryHex).copy(alpha = 0.55f), Color(cat.secondaryHex))
                                            )
                                        )
                                        .border(0.75.dp, LavenderAccent.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                                        .clickable { onCategoriesClick(cat.id) }
                                        .padding(14.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.align(Alignment.BottomStart),
                                    ) {
                                        Text(cat.title, style = MaterialTheme.typography.titleMedium)
                                        Text(cat.trackCountLabel, style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary.copy(alpha = 0.78f)))
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Real Device Albums
        if (state.albums.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = "Device Albums",
                    actionLabel = "Albums",
                    onActionClick = onAlbumsCatalogClick,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(state.albums, key = { "exp_alb_${it.id}" }) { album ->
                        Column(
                            modifier = Modifier
                                .width(152.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onAlbumClick(album.id) },
                        ) {
                            SonoraArtwork(
                                artwork = album.artwork,
                                contentDescription = album.title,
                                cornerRadius = 18.dp,
                                fallbackTypeOverride = ArtworkFallbackType.ALBUM,
                                modifier = Modifier.size(152.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${album.artistName} • ${album.year}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // User Music Playlists
        if (state.playlists.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = "Your Playlists",
                    actionLabel = null,
                    onActionClick = null,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(state.playlists, key = { "exp_pl_${it.id}" }) { playlist ->
                        Surface(
                            onClick = { onPlaylistClick(playlist.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            modifier = Modifier
                                .width(164.dp)
                                .border(0.75.dp, GlassStroke.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                SonoraArtwork(
                                    artwork = playlist.artwork,
                                    contentDescription = playlist.title,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp),
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(playlist.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(playlist.totalDurationLabel, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Artists Directory Preview
        if (state.artists.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeader(
                    title = "Local Artists",
                    actionLabel = "See All",
                    onActionClick = onArtistsDirectoryClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            items(state.artists.take(3), key = { "exp_art_${it.id}" }) { artist ->
                val following = artist.id in state.followedArtistIds
                Surface(
                    onClick = { onArtistClick(artist.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                        .border(0.75.dp, GlassStroke.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("explore_artist_card_${artist.id}"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, top = 12.dp, bottom = 10.dp, end = 44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SonoraArtwork(
                                artwork = artist.artwork,
                                contentDescription = artist.name,
                                cornerRadius = 26.dp,
                                fallbackTypeOverride = ArtworkFallbackType.ARTIST,
                                modifier = Modifier.size(52.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(artist.monthlyListeners, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            SonoraFilterPill(
                                label = if (following) "Following" else "Follow",
                                selected = following,
                                onClick = { onToggleFollowArtist(artist.id) },
                            )
                        }
                        IconButton(
                            onClick = { artistPendingRemoval = artist },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .testTag("explore_artist_remove_button_${artist.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(VioletPrimary.copy(alpha = 0.22f))
                                    .border(0.75.dp, VioletBright.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove ${artist.name}",
                                    tint = LavenderAccent,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Local Podcasts (only if discovered on device)
        if (state.podcastEpisodes.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader(
                    title = "Local Podcasts",
                    actionLabel = "See All",
                    onActionClick = onPodcastsClick,
                )
                Spacer(modifier = Modifier.height(10.dp))
                state.podcastEpisodes.take(2).forEach { ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceCard)
                            .border(0.75.dp, GlassStroke.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .clickable { onPodcastEpisodeClick(ep.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SonoraArtwork(
                            artwork = ep.artwork,
                            contentDescription = ep.title,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(54.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ep.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ep.showTitle} • ${ep.durationMinutes} min", style = MaterialTheme.typography.bodySmall)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(VioletPrimary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Open", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    artistPendingRemoval?.let { target ->
        RemoveArtistConfirmDialog(
            onDismiss = { artistPendingRemoval = null },
            onConfirmRemove = {
                onHideArtist(target)
                artistPendingRemoval = null
            },
        )
    }
}
