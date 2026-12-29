package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Track
import com.example.state.SonoraUiState
import com.example.state.formatDuration
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.SuccessMint

@Composable
fun DownloadsScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onRemoveDownloadTrack: (String) -> Unit,
    onEpisodeClick: (String) -> Unit,
    onPlayAllDownloads: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val downloadedTracks = state.tracks.filter { it.id in state.downloadedTrackIds }
    val downloadedEpisodes = state.podcastEpisodes.filter { it.id in state.downloadedEpisodeIds }
    val usedMb = downloadedTracks.size * 38 + downloadedEpisodes.size * 52

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.22f)
            .testTag("downloads_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = "Downloads", onBackClick = onBackClick)
        }
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .border(0.75.dp, cs.outline, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Offline Hi-Fi Storage", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                        Text("$usedMb MB / 4 GB", style = MaterialTheme.typography.labelMedium.copy(color = SuccessMint))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (usedMb / 4096f).coerceIn(0.02f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = cs.primary,
                        trackColor = cs.outlineVariant,
                    )
                    if (downloadedTracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        SonoraPrimaryPillButton(
                            text = "Play All Offline",
                            icon = Icons.Filled.PlayArrow,
                            onClick = onPlayAllDownloads,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (downloadedTracks.isEmpty() && downloadedEpisodes.isEmpty()) {
            item {
                SonoraEmptyState(
                    icon = Icons.Filled.DownloadDone,
                    title = "No Offline Audio",
                    subtitle = "Download albums or podcast episodes to listen anywhere without signal.",
                )
            }
        } else {
            if (downloadedTracks.isNotEmpty()) {
                item {
                    Text("Downloaded Tracks", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground), modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                }
                items(downloadedTracks, key = { "dl_tr_${it.id}" }) { track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceVariant)
                            .clickable { onTrackClick(track) }
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SonoraArtwork(track.artwork, track.title, cornerRadius = 10.dp, modifier = Modifier.size(46.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text("${track.artistName} • ${formatDuration(track.durationSeconds)}", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                        }
                        IconButton(onClick = { onRemoveDownloadTrack(track.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove download", tint = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            if (downloadedEpisodes.isNotEmpty()) {
                item {
                    Text("Downloaded Episodes", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground), modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                }
                items(downloadedEpisodes, key = { "dl_ep_${it.id}" }) { ep ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceVariant)
                            .clickable { onEpisodeClick(ep.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SonoraArtwork(ep.artwork, ep.title, cornerRadius = 10.dp, modifier = Modifier.size(46.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ep.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text("${ep.showTitle} • ${ep.durationMinutes} min", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onPlayAllFavorites: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onAlbumClick: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val favTracks = state.tracks.filter { it.id in state.favoriteTrackIds }
    val favAlbums = state.albums.filter { it.id in state.favoriteAlbumIds }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.24f)
            .testTag("favorites_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = "Favorites", onBackClick = onBackClick)
        }

        if (favTracks.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    SonoraPrimaryPillButton(
                        text = "Play Liked Tracks (${favTracks.size})",
                        icon = Icons.Filled.PlayArrow,
                        onClick = onPlayAllFavorites,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            items(favTracks, key = { "fav_s_${it.id}" }) { track ->
                CompactTrackRow(
                    track = track,
                    onClick = { onTrackClick(track) },
                    onMoreClick = { onTrackMoreClick(track) },
                )
            }
        }

        if (favAlbums.isNotEmpty()) {
            item {
                Text("Favorite Albums", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground), modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
            }
            items(favAlbums, key = { "fav_al_${it.id}" }) { album ->
                TrendingAlbumRowCard(
                    album = album,
                    onClick = { onAlbumClick(album.id) },
                    onPlayClick = { onAlbumClick(album.id) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }

        if (favTracks.isEmpty() && favAlbums.isEmpty()) {
            item {
                SonoraEmptyState(
                    icon = Icons.Filled.Favorite,
                    title = "No Favorites Saved",
                    subtitle = "Tap the heart button on any track, album, or podcast episode.",
                )
            }
        }
    }
}

@Composable
fun HistoryScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onClearHistory: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.2f)
            .testTag("history_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = "Listening History", onBackClick = onBackClick)
        }
        if (state.history.isEmpty()) {
            item {
                SonoraEmptyState(
                    icon = Icons.Filled.History,
                    title = "No Listening History",
                    subtitle = "Everything you stream in AUVORA will appear here.",
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Recently Played", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))
                    TextButton(onClick = onClearHistory) {
                        Text("Clear", color = cs.primary)
                    }
                }
            }
            val grouped = state.history.groupBy { it.groupLabel }
            grouped.forEach { (group, entries) ->
                item {
                    Text(
                        text = group,
                        style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurfaceVariant),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                items(entries, key = { it.id }) { entry ->
                    val track = state.tracks.firstOrNull { it.id == entry.trackId }
                    if (track != null) {
                        CompactTrackRow(
                            track = track,
                            onClick = { onTrackClick(track) },
                            onMoreClick = { onTrackMoreClick(track) },
                        )
                    }
                }
            }
        }
    }
}
