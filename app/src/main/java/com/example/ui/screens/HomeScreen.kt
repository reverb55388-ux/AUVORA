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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Sensors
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Album
import com.example.model.Artist
import com.example.model.HeroBanner
import com.example.model.PodcastEpisode
import com.example.state.SonoraUiState
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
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

import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight

@Composable
fun HomeScreen(
    state: SonoraUiState,
    localVideoCount: Int,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onHeroAction: (HeroBanner) -> Unit,
    onCategoriesClick: () -> Unit,
    onPodcastsClick: () -> Unit,
    onLiveMusicClick: () -> Unit,
    onCuratedClick: () -> Unit,
    onLocalVideosClick: () -> Unit,
    onSeeAllAlbumsClick: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlayAlbum: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPodcastEpisodeClick: (String) -> Unit,
    onPlayPodcastEpisode: (PodcastEpisode) -> Unit,
    onTrackClick: (String) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { state.heroBanners.size })

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.22f, alpha = 0.24f),
        contentPadding = PaddingValues(bottom = bottomPadding + 16.dp),
    ) {
        item {
            SonoraBrandTopBar(
                unreadNotifications = state.unreadNotificationCount,
                onSearchClick = onSearchClick,
                onNotificationsClick = onNotificationsClick,
            )
        }

        // Hero Carousel Banner matching Screen 1
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp),
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val banner = state.heroBanners[page]
                    HeroBannerCard(
                        banner = banner,
                        onActionClick = { onHeroAction(banner) },
                        modifier = Modifier.testTag("hero_banner_$page"),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(state.heroBanners.size) { idx ->
                        val selected = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (selected) 20.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (selected) VioletBright else TextMuted.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }

        // 4 Quick Hub Shortcut Tiles: Music | Podcasts | Live | Curated
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HomeQuickTile(
                    icon = Icons.Outlined.MusicNote,
                    label = "Music",
                    onClick = onCategoriesClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_music"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Podcasts,
                    label = "Podcasts",
                    onClick = onPodcastsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_podcasts"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.Sensors,
                    label = "Live",
                    onClick = onLiveMusicClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_live"),
                )
                HomeQuickTile(
                    icon = Icons.Outlined.AutoAwesome,
                    label = "Curated",
                    onClick = onCuratedClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_curated"),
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
                            text = if (localVideoCount > 0) "$localVideoCount videos on device • Watch in Hi-Res"
                            else "Scan & play videos stored on your phone",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = LavenderAccent)
                }
            }
        }

        // Trending This Week Header + See All
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Trending This Week",
                actionLabel = "See All",
                onActionClick = onSeeAllAlbumsClick,
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Trending Albums Cards (Velvet Horizon featured first)
        items(state.albums.take(3), key = { it.id }) { album ->
            TrendingAlbumRowCard(
                album = album,
                onClick = { onAlbumClick(album.id) },
                onPlayClick = { onPlayAlbum(album.id) },
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .testTag("trending_album_${album.id}"),
            )
        }

        // Featured Artists Carousel
        item {
            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(
                title = "Featured Artists",
                actionLabel = "See All",
                onActionClick = onCuratedClick,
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

        // Popular Podcasts
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Top Podcasts",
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

        // Quick Picks Tracks
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeader(
                title = "Jump Back In",
                actionLabel = null,
                onActionClick = null,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        items(state.tracks.take(4), key = { "quick_${it.id}" }) { track ->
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

@Composable
private fun HeroBannerCard(
    banner: HeroBanner,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceCard)
            .border(0.8.dp, GlassStroke.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
            .clickable(onClick = onActionClick),
    ) {
        SonoraArtwork(
            artwork = banner.artwork,
            contentDescription = banner.headline,
            cornerRadius = 24.dp,
            showBorder = false,
            modifier = Modifier.fillMaxSize(),
        )
        // Left dark gradient scrim so typography pops crisply over the right-aligned artwork
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBlack.copy(alpha = 0.88f),
                        0.52f to ObsidianBlack.copy(alpha = 0.62f),
                        1.0f to Color.Transparent,
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = banner.headline,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 23.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            SonoraPrimaryPillButton(
                text = banner.ctaLabel,
                icon = Icons.Filled.PlayArrow,
                onClick = onActionClick,
                modifier = Modifier.height(42.dp),
            )
        }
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
                    text = "Album • ${album.trackCount} tracks",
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
