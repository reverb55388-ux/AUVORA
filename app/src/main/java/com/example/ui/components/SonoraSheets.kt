package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioQuality
import com.example.model.EqPreset
import com.example.model.NotificationItem
import com.example.model.OutputDevice
import com.example.model.Playlist
import com.example.model.SleepTimerOption
import com.example.model.Track
import com.example.state.formatDuration
import com.example.ui.theme.SuccessMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsBottomSheet(
    track: Track,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    onDismiss: () -> Unit,
    onPlayNow: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDownload: () -> Unit,
    onViewAlbum: () -> Unit,
    onViewArtist: () -> Unit,
    onShare: () -> Unit,
    onEditTags: (() -> Unit)? = null,
    onHideTrack: (() -> Unit)? = null,
    onDeleteTrack: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onPlayNow()
                        onDismiss()
                    }
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SonoraArtwork(
                    artwork = track.artwork,
                    contentDescription = track.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(58.dp),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${track.artistName} • ${track.albumTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${formatDuration(track.durationSeconds)} • ${track.genre.ifBlank { "AUDIO" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = cs.outline.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(6.dp))

            SheetActionRow(
                icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                iconTint = if (isFavorite) cs.primary else cs.onSurface,
                label = if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                onClick = { onToggleFavorite(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Add to Up Next Queue",
                onClick = { onAddToQueue(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = "Add to Playlist",
                onClick = onAddToPlaylist,
            )
            SheetActionRow(
                icon = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                iconTint = if (isDownloaded) SuccessMint else cs.onSurface,
                label = if (isDownloaded) "Remove Offline Download" else "Download in Hi-Fi",
                onClick = { onToggleDownload(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.Filled.Album,
                label = "Go to Album",
                onClick = { onViewAlbum(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.Filled.Person,
                label = "Go to Artist",
                onClick = { onViewArtist(); onDismiss() },
            )
            if (onEditTags != null) {
                SheetActionRow(
                    icon = Icons.Filled.Edit,
                    iconTint = cs.secondary,
                    label = "Edit Tags",
                    onClick = { onEditTags(); onDismiss() },
                )
            }
            SheetActionRow(
                icon = Icons.Filled.Share,
                label = "Share Audio",
                onClick = { onShare(); onDismiss() },
            )
            if (onHideTrack != null) {
                SheetActionRow(
                    icon = Icons.Filled.VisibilityOff,
                    iconTint = cs.secondary,
                    label = "Hide in AUVORA (keeps file)",
                    onClick = { onHideTrack(); onDismiss() },
                )
            }
            if (onDeleteTrack != null && !track.mediaUriString.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    color = androidx.compose.ui.graphics.Color(0xFFDC2626).copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            androidx.compose.ui.graphics.Color(0xFFEF4444).copy(alpha = 0.65f),
                            RoundedCornerShape(14.dp),
                        )
                        .testTag("track_options_delete_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete Audio",
                            tint = androidx.compose.ui.graphics.Color(0xFFF87171),
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Delete Audio",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = androidx.compose.ui.graphics.Color(0xFFFCA5A5),
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .testTag("track_options_cancel_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = cs.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }

    if (showDeleteConfirm && onDeleteTrack != null) {
        DeleteSingleMediaConfirmDialog(
            title = track.title,
            fileInfo = "${track.artistName} • ${formatDuration(track.durationSeconds)} • ${track.genre.ifBlank { "AUDIO" }}",
            mediaTypeLabel = "Audio",
            onConfirm = {
                showDeleteConfirm = false
                onDismiss()
                onDeleteTrack()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun NewPlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, description: String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text("Create New Playlist", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Give your custom AUVORA collection a name.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist Name") },
                    placeholder = { Text("My Playlist") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedLabelColor = cs.secondary,
                        unfocusedLabelColor = cs.onSurfaceVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_playlist_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    placeholder = { Text("Personal collection") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                        focusedLabelColor = cs.secondary,
                        unfocusedLabelColor = cs.onSurfaceVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            SonoraPrimaryPillButton(
                text = "Create",
                onClick = { if (title.isNotBlank()) onCreate(title, description) },
                modifier = Modifier.testTag("confirm_create_playlist_button"),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Add to Playlist", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                TextButton(onClick = {
                    onDismiss()
                    onCreateNewPlaylist()
                }) {
                    Text("+ New", color = cs.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                "Select a playlist for \"${track.title}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    val alreadyIn = track.id in playlist.trackIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cs.surfaceVariant)
                            .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .clickable { onSelectPlaylist(playlist) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SonoraArtwork(
                            artwork = playlist.artwork,
                            contentDescription = playlist.title,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(46.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(playlist.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Text(playlist.totalDurationLabel, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        if (alreadyIn) {
                            Icon(Icons.Filled.Check, contentDescription = "Added", tint = cs.primary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpNextQueueSheet(
    currentTrack: Track,
    queue: List<Track>,
    onDismiss: () -> Unit,
    onSelectTrack: (Track) -> Unit,
    onRemoveTrack: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text("Up Next Queue", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
            Text("${queue.size} tracks in rotation", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(queue, key = { it.id }) { track ->
                    val isCurrent = track.id == currentTrack.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) cs.primary.copy(alpha = 0.2f) else cs.surfaceVariant)
                            .border(
                                0.75.dp,
                                if (isCurrent) cs.primary else cs.outline.copy(alpha = 0.5f),
                                RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelectTrack(track) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SonoraArtwork(
                            artwork = track.artwork,
                            contentDescription = track.title,
                            cornerRadius = 10.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = if (isCurrent) cs.primary else cs.onSurface,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        if (!isCurrent && queue.size > 1) {
                            IconButton(onClick = { onRemoveTrack(track.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove from queue", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerSheet(
    selectedPreset: EqPreset,
    bands: List<Float>,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onDismiss: () -> Unit,
    eqEnabled: Boolean = true,
    bassBoost: Float = selectedPreset.defaultBassBoost,
    onToggleEnabled: (Boolean) -> Unit = {},
    onBassBoostChange: (Float) -> Unit = {},
    onReset: () -> Unit = { onSelectPreset(EqPreset.NORMAL) },
) {
    val cs = MaterialTheme.colorScheme
    val labels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("equalizer_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = cs.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "AUVORA Equalizer",
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("eq_reset_button"),
                ) {
                    Text("Reset", color = cs.secondary)
                }
                androidx.compose.material3.Switch(
                    checked = eqEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("eq_enabled_switch"),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EqPreset.entries.forEach { preset ->
                    SonoraFilterPill(
                        label = preset.label,
                        selected = preset == selectedPreset,
                        onClick = { onSelectPreset(preset) },
                        modifier = Modifier.testTag("eq_preset_${preset.name}"),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            bands.take(5).forEachIndexed { idx, value ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = labels.getOrElse(idx) { "" },
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.width(56.dp),
                    )
                    Slider(
                        value = value,
                        enabled = eqEnabled,
                        onValueChange = { onBandChange(idx, it) },
                        colors = SliderDefaults.colors(
                            thumbColor = cs.primary,
                            activeTrackColor = cs.primary,
                            inactiveTrackColor = cs.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("eq_band_slider_$idx"),
                    )
                    val db = ((value - 0.5f) * 24f).toInt()
                    Text(
                        text = if (db > 0) "+$db dB" else "$db dB",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Bass",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.primary,
                    modifier = Modifier.width(56.dp),
                )
                Slider(
                    value = bassBoost.coerceIn(0f, 1f),
                    enabled = eqEnabled,
                    onValueChange = { onBassBoostChange(it) },
                    colors = SliderDefaults.colors(
                        thumbColor = cs.secondary,
                        activeTrackColor = cs.secondary,
                        inactiveTrackColor = cs.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("eq_bass_boost_slider"),
                )
                Text(
                    text = "${(bassBoost.coerceIn(0f, 1f) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(color = cs.secondary, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier
                        .width(48.dp)
                        .testTag("eq_bass_boost_label"),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiFiQualitySheet(
    currentQuality: AudioQuality,
    spatialAudio: Boolean,
    onSelectQuality: (AudioQuality) -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.HighQuality, contentDescription = null, tint = cs.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Hi-Fi Audio Engine", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
            }
            AudioQuality.entries.forEach { quality ->
                val selected = quality == currentQuality
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant)
                        .border(0.75.dp, if (selected) cs.primary else cs.outline, RoundedCornerShape(16.dp))
                        .clickable { onSelectQuality(quality) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(quality.label, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(quality.detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = cs.primary)
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceVariant)
                    .clickable { onToggleSpatial(!spatialAudio) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Spatial Headphone Stage", style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                    Text("360° binaural soundfield processing", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Text(
                    text = if (spatialAudio) "ON" else "OFF",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (spatialAudio) cs.primary else cs.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastDevicesSheet(
    devices: List<OutputDevice>,
    selectedDeviceId: String,
    onSelectDevice: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Connect to a Device", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
            devices.forEach { device ->
                val selected = device.id == selectedDeviceId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant)
                        .border(0.75.dp, if (selected) cs.primary else cs.outline, RoundedCornerShape(16.dp))
                        .clickable { onSelectDevice(device.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (device.id.contains("headphones")) Icons.Filled.Headphones else Icons.Filled.Speaker,
                        contentDescription = null,
                        tint = if (selected) cs.primary else cs.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(device.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        Text(device.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = "Active", tint = cs.primary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    currentOption: SleepTimerOption,
    onSelectOption: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Nightlight, contentDescription = null, tint = cs.secondary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
            }
            SleepTimerOption.entries.forEach { option ->
                val selected = option == currentOption
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant)
                        .clickable { onSelectOption(option) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(option.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface)
                    if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = cs.primary)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<NotificationItem>,
    onMarkAllRead: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = cs.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Notifications", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                }
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = onMarkAllRead) {
                        Text("Mark all read", color = cs.primary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (notifications.isEmpty()) {
                SonoraEmptyState(
                    icon = Icons.Filled.Notifications,
                    title = "You're all caught up.",
                    subtitle = "No new notifications right now.",
                )
            }
            notifications.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .border(
                            0.75.dp,
                            if (item.isUnread) cs.primary.copy(alpha = 0.55f) else cs.outline.copy(alpha = 0.5f),
                            RoundedCornerShape(16.dp),
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onNotificationClick(item)
                            onDismiss()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (item.isUnread) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(item.message, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(item.timeAgo, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
