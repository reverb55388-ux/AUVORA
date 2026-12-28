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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.AudioFilterOption
import com.example.model.AudioPermissionStatus
import com.example.model.Track
import com.example.state.SonoraUiState
import com.example.state.formatDuration
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraMoreMenuCallbacks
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
fun MusicScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    moreMenuCallbacks: SonoraMoreMenuCallbacks,
    onSelectFilter: (AudioFilterOption) -> Unit,
    onOpenSortDialog: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onTrackOptionsClick: (Track) -> Unit,
    onToggleTrackSelection: (String) -> Unit,
    onSelectAllTracks: () -> Unit,
    onClearSelection: () -> Unit,
    onFavoriteSelected: () -> Unit,
    onAddSelectedToPlaylist: () -> Unit,
    onRefreshMedia: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
) {
    val displayedTracks = state.filteredAndSortedTracks
    val audioDenied = state.audioPermissionStatus == AudioPermissionStatus.DENIED

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.16f, alpha = 0.24f)
            .testTag("music_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraBrandTopBar(
                unreadNotifications = state.unreadNotificationCount,
                onSearchClick = onSearchClick,
                onNotificationsClick = onNotificationsClick,
                moreMenuCallbacks = moreMenuCallbacks,
            )
        }

        // Header summary row + Sort & Refresh controls
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Music",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = when {
                            audioDenied -> "Audio access denied"
                            state.tracks.isEmpty() -> "No music files found"
                            else -> "${displayedTracks.size} of ${state.tracks.size} song${if (state.tracks.size == 1) "" else "s"} • ${state.audioSortOption.label}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (displayedTracks.isNotEmpty() && !state.isMultiSelectMode) {
                        IconButton(
                            onClick = { onShuffleAll(displayedTracks) },
                            modifier = Modifier.testTag("music_shuffle_button"),
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle music", tint = LavenderAccent)
                        }
                    }
                    IconButton(
                        onClick = onOpenSortDialog,
                        modifier = Modifier.testTag("music_sort_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort music", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = onRefreshMedia,
                        modifier = Modifier.testTag("music_refresh_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh music library", tint = TextPrimary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Multi-Select Action Bar
        if (state.isMultiSelectMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .border(0.8.dp, VioletBright.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("music_multi_select_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onClearSelection,
                            modifier = Modifier.testTag("multi_select_close_button"),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Exit multi-select", tint = TextPrimary)
                        }
                        Text(
                            text = "${state.selectedTrackIds.size} selected",
                            style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        TextButton(
                            onClick = onSelectAllTracks,
                            modifier = Modifier.testTag("multi_select_all_button"),
                        ) {
                            Text("All", color = LavenderAccent)
                        }
                        IconButton(
                            onClick = onFavoriteSelected,
                            enabled = state.selectedTrackIds.isNotEmpty(),
                            modifier = Modifier.testTag("multi_select_favorite_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Favorite selected",
                                tint = if (state.selectedTrackIds.isNotEmpty()) VioletBright else TextSecondary,
                            )
                        }
                        IconButton(
                            onClick = onAddSelectedToPlaylist,
                            enabled = state.selectedTrackIds.isNotEmpty(),
                            modifier = Modifier.testTag("multi_select_playlist_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = "Add selected to playlist",
                                tint = if (state.selectedTrackIds.isNotEmpty()) LavenderAccent else TextSecondary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Audio Filter Pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AudioFilterOption.entries) { filter ->
                    SonoraFilterPill(
                        label = filter.label,
                        selected = state.audioFilterOption == filter,
                        onClick = { onSelectFilter(filter) },
                        modifier = Modifier.testTag("music_filter_${filter.name.lowercase()}"),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (displayedTracks.isEmpty()) {
            item {
                val emptyTitle = when {
                    audioDenied -> "Audio Access Turned Off"
                    state.tracks.isEmpty() -> "No music files found"
                    else -> "No matching tracks"
                }
                val emptySubtitle = when {
                    audioDenied -> "Open Android Settings to allow audio access so AUVORA can load music stored on your phone."
                    state.tracks.isEmpty() -> "Add music files to your phone and tap Refresh Library to scan your device."
                    else -> "Try changing the active filter or refreshing your library."
                }
                SonoraEmptyState(
                    icon = Icons.Filled.MusicNote,
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    actionLabel = if (audioDenied) "Open Settings" else "Refresh Library",
                    onActionClick = {
                        if (audioDenied) onOpenPermissionSettings() else onRefreshMedia()
                    },
                    actionModifier = Modifier.testTag("music_empty_action_button"),
                )
            }
        } else {
            items(displayedTracks, key = { "music_${it.id}" }) { track ->
                val isCurrent = state.currentTrack?.id == track.id
                val isSelected = track.id in state.selectedTrackIds
                val isFavorite = track.id in state.favoriteTrackIds
                MusicTrackListRow(
                    track = track,
                    isCurrent = isCurrent,
                    isFavorite = isFavorite,
                    isMultiSelectMode = state.isMultiSelectMode,
                    isSelected = isSelected,
                    onClick = {
                        if (state.isMultiSelectMode) onToggleTrackSelection(track.id)
                        else onPlayTrack(track, displayedTracks)
                    },
                    onMoreClick = { onTrackOptionsClick(track) },
                )
            }
        }
    }
}

@Composable
private fun MusicTrackListRow(
    track: Track,
    isCurrent: Boolean,
    isFavorite: Boolean,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected || isCurrent) SurfaceElevated else SurfaceCard)
            .border(
                width = if (isSelected || isCurrent) 1.dp else 0.75.dp,
                color = if (isSelected || isCurrent) VioletBright.copy(alpha = 0.65f) else GlassStroke.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("music_track_${track.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isMultiSelectMode) {
            Icon(
                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) VioletBright else TextSecondary,
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(22.dp),
            )
        }
        SonoraArtwork(
            artwork = track.artwork,
            contentDescription = track.title,
            cornerRadius = 12.dp,
            modifier = Modifier.size(50.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = if (isCurrent) LavenderAccent else TextPrimary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isFavorite) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = VioletBright,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Text(
                text = "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!isMultiSelectMode) {
            IconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Filled.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = TextSecondary,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) VioletPrimary.copy(alpha = 0.25f) else SurfaceCard),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}
