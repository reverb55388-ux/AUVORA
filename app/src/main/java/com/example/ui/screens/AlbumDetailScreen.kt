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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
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
import com.example.model.Track
import com.example.state.SonoraUiState
import com.example.state.formatDuration
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.GlassStroke
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright

@Composable
fun AlbumDetailScreen(
    albumId: String,
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onArtistClick: (String) -> Unit,
    onPlayAlbum: () -> Unit,
    onShuffleAlbum: () -> Unit,
    onToggleFavoriteAlbum: () -> Unit,
    onToggleDownloadAlbum: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
) {
    val album = state.albums.firstOrNull { it.id == albumId }
    if (album == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .testTag("album_detail_screen"),
        ) {
            SonoraSubTopBar(title = "Album", onBackClick = onBackClick)
            com.example.ui.components.SonoraEmptyState(
                icon = Icons.Filled.PlayArrow,
                title = "No music files found.",
                subtitle = "Add music files to your phone and tap Refresh to scan your library.",
            )
        }
        return
    }
    val albumTracks = state.tracks.filter { it.albumId == album.id }
    val isFav = album.id in state.favoriteAlbumIds
    val isDownloaded = album.id in state.downloadedAlbumIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.24f, alpha = 0.36f)
            .testTag("album_detail_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(
                onBackClick = onBackClick,
                isFavorite = isFav,
                onFavoriteClick = onToggleFavoriteAlbum,
                onMoreClick = { albumTracks.firstOrNull()?.let(onTrackMoreClick) },
            )
        }

        // Centered Glowing Square Artwork matching Screen 2
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 26.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SonoraArtwork(
                        artwork = album.artwork,
                        contentDescription = album.title,
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.headlineLarge,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = album.artistName,
                    style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onArtistClick(album.artistId) }
                        .padding(vertical = 2.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Album • ${album.trackCount} tracks • ${album.totalMinutes} min",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Action Row: ▶ Play (wide purple pill) + Shuffle circle + Download circle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraPrimaryPillButton(
                        text = "Play",
                        icon = Icons.Filled.PlayArrow,
                        onClick = onPlayAlbum,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("album_play_button"),
                    )
                    Surface(
                        onClick = onShuffleAlbum,
                        shape = CircleShape,
                        color = SurfaceElevated,
                        modifier = Modifier
                            .size(48.dp)
                            .border(0.75.dp, GlassStroke, CircleShape)
                            .testTag("album_shuffle_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = stringResource(R.string.cd_shuffle),
                                tint = TextPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleDownloadAlbum,
                        shape = CircleShape,
                        color = SurfaceElevated,
                        modifier = Modifier
                            .size(48.dp)
                            .border(
                                0.75.dp,
                                if (isDownloaded) SuccessMint.copy(alpha = 0.6f) else GlassStroke,
                                CircleShape,
                            )
                            .testTag("album_download_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = stringResource(R.string.cd_download),
                                tint = if (isDownloaded) SuccessMint else TextPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // Numbered Tracklist matching Screen 2
        items(albumTracks, key = { it.id }) { track ->
            val isCurrent = state.currentTrack?.id == track.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isCurrent) SurfaceCard.copy(alpha = 0.85f) else ObsidianBlack.copy(alpha = 0f))
                    .clickable { onTrackClick(track) }
                    .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)
                    .testTag("album_track_${track.id}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.width(30.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (isCurrent && state.isPlaying) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Playing",
                            tint = VioletBright,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            text = track.trackNumber.toString(),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = if (isCurrent) LavenderAccent else TextMuted,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    }
                }

                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = if (isCurrent) LavenderAccent else TextPrimary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = formatDuration(track.durationSeconds),
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextMuted),
                )
                IconButton(onClick = { onTrackMoreClick(track) }) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumsCatalogScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onAlbumClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.24f)
            .testTag("albums_catalog_screen"),
    ) {
        SonoraSubTopBar(title = "Albums", onBackClick = onBackClick)
        if (state.albums.isEmpty()) {
            com.example.ui.components.SonoraEmptyState(
                icon = Icons.Filled.PlayArrow,
                title = "No music files found.",
                subtitle = "Add music files to your phone and tap Refresh to scan your library.",
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(156.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding + 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(state.albums, key = { it.id }) { album ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onAlbumClick(album.id) },
                ) {
                    SonoraArtwork(
                        artwork = album.artwork,
                        contentDescription = album.title,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(album.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${album.artistName} • ${album.year}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        }
    }
}
