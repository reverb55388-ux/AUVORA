package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioFilterOption
import com.example.model.AudioSortOption
import com.example.model.Playlist
import com.example.model.VideoLibraryFilter
import com.example.model.VideoSortOption

@Composable
fun SortMediaDialog(
    isVideoTab: Boolean,
    audioSortOption: AudioSortOption,
    videoSortOption: VideoSortOption,
    onSelectAudioSort: (AudioSortOption) -> Unit,
    onSelectVideoSort: (VideoSortOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = {
            Text(
                text = if (isVideoTab) "Sort Videos" else "Sort & Arrange Music",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (isVideoTab) {
                    VideoSortOption.entries.forEach { option ->
                        SelectionRow(
                            label = option.label,
                            selected = option == videoSortOption,
                            testTag = "sort_video_${option.name.lowercase()}",
                            onClick = {
                                onSelectVideoSort(option)
                                onDismiss()
                            },
                        )
                    }
                } else {
                    AudioSortOption.entries.forEach { option ->
                        SelectionRow(
                            label = option.label,
                            selected = option == audioSortOption,
                            testTag = "sort_audio_${option.name.lowercase()}",
                            onClick = {
                                onSelectAudioSort(option)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = cs.primary)
            }
        },
    )
}

@Composable
fun FilterMediaDialog(
    isVideoTab: Boolean,
    audioFilterOption: AudioFilterOption,
    videoFilterOption: VideoLibraryFilter,
    onSelectAudioFilter: (AudioFilterOption) -> Unit,
    onSelectVideoFilter: (VideoLibraryFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = {
            Text(
                text = if (isVideoTab) "Filter Videos" else "Filter Media",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (isVideoTab) {
                    VideoLibraryFilter.entries.forEach { option ->
                        SelectionRow(
                            label = option.label,
                            selected = option == videoFilterOption,
                            testTag = "filter_video_${option.name.lowercase()}",
                            onClick = {
                                onSelectVideoFilter(option)
                                onDismiss()
                            },
                        )
                    }
                } else {
                    AudioFilterOption.entries.forEach { option ->
                        SelectionRow(
                            label = option.label,
                            selected = option == audioFilterOption,
                            testTag = "filter_audio_${option.name.lowercase()}",
                            onClick = {
                                onSelectAudioFilter(option)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = cs.primary)
            }
        },
    )
}

@Composable
fun BatchAddToPlaylistDialog(
    selectedCount: Int,
    playlists: List<Playlist>,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: () -> Unit,
    onDismiss: () -> Unit,
    itemLabelSingular: String = "track",
    itemLabelPlural: String = "tracks",
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = {
            Text(
                text = "Add $selectedCount ${if (selectedCount == 1) itemLabelSingular else itemLabelPlural} to Playlist",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onDismiss()
                            onCreateNewPlaylist()
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag("batch_create_playlist_option"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = cs.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("New Playlist", style = MaterialTheme.typography.titleSmall.copy(color = cs.primary))
                }
                if (playlists.isNotEmpty()) {
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(4.dp))
                    playlists.forEach { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectPlaylist(playlist)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                .testTag("batch_playlist_${playlist.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.title,
                                    style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = playlist.totalDurationLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                    maxLines = 1,
                                )
                            }
                            Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun SelectionRow(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = cs.primary,
                unselectedColor = cs.onSurfaceVariant,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = if (selected) cs.primary else cs.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
        )
    }
}
