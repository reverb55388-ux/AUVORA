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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.state.SonoraUiState
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary

import androidx.compose.material.icons.Icons as ExploreIcons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.VideoLibrary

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
    onLiveMusicClick: () -> Unit,
    onPlayLiveStation: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onLocalVideosClick: () -> Unit,
) {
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
                    "Spatial releases, genres, live radio & local videos",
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
                            Icon(ExploreIcons.Filled.VideoLibrary, contentDescription = null, tint = LavenderAccent)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local Video Library", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (localVideoCount > 0) "$localVideoCount videos discovered on device"
                                else "Browse folders, thumbnails & play local videos",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Icon(ExploreIcons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Live Radio Highlight Strip
        item {
            SectionHeader(
                title = "Live Music & Radio",
                actionLabel = "See All",
                onActionClick = onLiveMusicClick,
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.liveStations.filter { it.isLiveNow }, key = { it.id }) { station ->
                    Surface(
                        onClick = { onPlayLiveStation(station.id) },
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .width(248.dp)
                            .border(0.75.dp, GlassStroke, RoundedCornerShape(20.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(LiveCrimson.copy(alpha = 0.18f))
                                        .border(0.75.dp, LiveCrimson.copy(alpha = 0.6f), RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Icon(Icons.Filled.Sensors, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("LIVE", style = MaterialTheme.typography.labelSmall.copy(color = LiveCrimson, fontWeight = FontWeight.Bold))
                                }
                                Text(station.listenerCount, style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(station.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${station.hostOrDj} • ${station.genre}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Browse Music Categories 2-column cards
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Music Categories",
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
                    }
                }
            }
        }

        // New Albums
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "New Spatial Releases",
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
                            modifier = Modifier.size(152.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${album.artistName} • ${album.year}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Curated Playlists
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Curated Moods",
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

        // Artists Directory Preview
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Artists to Follow",
                actionLabel = "See All",
                onActionClick = onArtistsDirectoryClick,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        items(state.artists.take(3), key = { "exp_art_${it.id}" }) { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceCard)
                    .border(0.75.dp, GlassStroke.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable { onArtistClick(artist.id) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SonoraArtwork(
                    artwork = artist.artwork,
                    contentDescription = artist.name,
                    cornerRadius = 26.dp,
                    modifier = Modifier.size(52.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(artist.name, style = MaterialTheme.typography.titleSmall)
                    Text(artist.monthlyListeners, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = if (artist.id in state.followedArtistIds) "Following" else "Follow",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (artist.id in state.followedArtistIds) TextSecondary else LavenderAccent,
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceElevated)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        // Podcasts Spotlight
        item {
            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(
                title = "Podcasts Spotlight",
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
