package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HiddenAudioCategory
import com.example.model.HiddenMediaTab
import com.example.model.HiddenSortOption
import com.example.model.LocalVideo
import com.example.model.Track
import com.example.model.hiddenAudioCategory
import com.example.state.formatDuration
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.auvoraString
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private data class HiddenItemInfo(
    val title: String,
    val displayName: String,
    val path: String,
    val sizeLabel: String,
    val durationLabel: String,
    val dateLabel: String,
    val typeLabel: String,
)

@Composable
fun HiddenFilesScreen(
    hiddenTracks: List<Track>,
    hiddenVideos: List<LocalVideo>,
    ambientGlowEnabled: Boolean,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onUnhideTrack: (String) -> Unit,
    onUnhideTracks: (Collection<String>) -> Unit,
    onUnhideAllAudio: () -> Unit,
    onUnhideVideo: (String) -> Unit,
    onUnhideVideos: (Collection<String>) -> Unit,
    onUnhideAllVideos: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var selectedTab by remember { mutableStateOf(HiddenMediaTab.AUDIO) }
    var audioCategory by remember { mutableStateOf(HiddenAudioCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(HiddenSortOption.NAME) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showUnhideAllConfirm by remember { mutableStateOf(false) }
    var showUnhideSelectedConfirm by remember { mutableStateOf(false) }
    var infoDialogItem by remember { mutableStateOf<HiddenItemInfo?>(null) }

    BackHandler(enabled = multiSelectMode) {
        multiSelectMode = false
        selectedIds = emptySet()
    }

    val filteredAudio = remember(hiddenTracks, audioCategory, searchQuery, sortOption) {
        val byCat = if (audioCategory == HiddenAudioCategory.ALL) {
            hiddenTracks
        } else {
            hiddenTracks.filter { it.hiddenAudioCategory() == audioCategory }
        }
        val q = searchQuery.trim()
        val searched = if (q.isEmpty()) byCat else byCat.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.displayName.contains(q, ignoreCase = true) ||
                it.artistName.contains(q, ignoreCase = true) ||
                it.relativePath.contains(q, ignoreCase = true)
        }
        when (sortOption) {
            HiddenSortOption.NAME -> searched.sortedBy { it.displayName.ifBlank { it.title }.lowercase(Locale.US) }
            HiddenSortOption.DATE -> searched.sortedByDescending { it.dateAddedSeconds }
            HiddenSortOption.SIZE -> searched.sortedByDescending { it.sizeBytes }
        }
    }

    val filteredVideos = remember(hiddenVideos, searchQuery, sortOption) {
        val q = searchQuery.trim()
        val searched = if (q.isEmpty()) hiddenVideos else hiddenVideos.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.displayName.contains(q, ignoreCase = true) ||
                it.folderName.contains(q, ignoreCase = true) ||
                it.relativePath.contains(q, ignoreCase = true)
        }
        when (sortOption) {
            HiddenSortOption.NAME -> searched.sortedBy { it.displayName.ifBlank { it.title }.lowercase(Locale.US) }
            HiddenSortOption.DATE -> searched.sortedByDescending { it.dateAddedSeconds }
            HiddenSortOption.SIZE -> searched.sortedByDescending { it.sizeBytes }
        }
    }

    val currentTabHasItems = if (selectedTab == HiddenMediaTab.AUDIO) hiddenTracks.isNotEmpty() else hiddenVideos.isNotEmpty()
    val currentVisibleIds = if (selectedTab == HiddenMediaTab.AUDIO) {
        filteredAudio.map { it.id }.toSet()
    } else {
        filteredVideos.map { it.uriString }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = ambientGlowEnabled, centerFractionY = 0.08f, alpha = 0.2f)
            .testTag("hidden_files_screen"),
    ) {
        SonoraSubTopBar(
            title = auvoraString(R.string.hidden_files_title),
            onBackClick = onBackClick,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            // Honest app-level hiding disclaimer
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.primary.copy(alpha = 0.1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .border(0.75.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = auvoraString(R.string.hidden_disclaimer),
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Audio / Video Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HiddenTabButton(
                    icon = Icons.Filled.AudioFile,
                    label = "${auvoraString(R.string.hidden_audio)} (${hiddenTracks.size})",
                    selected = selectedTab == HiddenMediaTab.AUDIO,
                    testTag = "hidden_tab_audio",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedTab = HiddenMediaTab.AUDIO
                        multiSelectMode = false
                        selectedIds = emptySet()
                    },
                )
                HiddenTabButton(
                    icon = Icons.Filled.VideoFile,
                    label = "${auvoraString(R.string.hidden_video)} (${hiddenVideos.size})",
                    selected = selectedTab == HiddenMediaTab.VIDEO,
                    testTag = "hidden_tab_video",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedTab = HiddenMediaTab.VIDEO
                        multiSelectMode = false
                        selectedIds = emptySet()
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Audio Category Filter Pills
            if (selectedTab == HiddenMediaTab.AUDIO) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SonoraFilterPill(
                        label = auvoraString(R.string.hidden_all),
                        selected = audioCategory == HiddenAudioCategory.ALL,
                        onClick = { audioCategory = HiddenAudioCategory.ALL },
                        modifier = Modifier.testTag("hidden_cat_all"),
                    )
                    SonoraFilterPill(
                        label = auvoraString(R.string.hidden_voice_messages),
                        selected = audioCategory == HiddenAudioCategory.VOICE_MESSAGES,
                        onClick = { audioCategory = HiddenAudioCategory.VOICE_MESSAGES },
                        modifier = Modifier.testTag("hidden_cat_voice"),
                    )
                    SonoraFilterPill(
                        label = auvoraString(R.string.hidden_recordings),
                        selected = audioCategory == HiddenAudioCategory.RECORDINGS,
                        onClick = { audioCategory = HiddenAudioCategory.RECORDINGS },
                        modifier = Modifier.testTag("hidden_cat_recordings"),
                    )
                    SonoraFilterPill(
                        label = auvoraString(R.string.hidden_others),
                        selected = audioCategory == HiddenAudioCategory.OTHERS,
                        onClick = { audioCategory = HiddenAudioCategory.OTHERS },
                        modifier = Modifier.testTag("hidden_cat_others"),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Search input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(auvoraString(R.string.hidden_search_hint), maxLines = 1) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = cs.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surfaceVariant,
                    unfocusedContainerColor = cs.surfaceVariant,
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("hidden_search_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sort pills + multi-select bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SortChip(
                    label = auvoraString(R.string.hidden_sort_name),
                    selected = sortOption == HiddenSortOption.NAME,
                    onClick = { sortOption = HiddenSortOption.NAME },
                )
                SortChip(
                    label = auvoraString(R.string.hidden_sort_date),
                    selected = sortOption == HiddenSortOption.DATE,
                    onClick = { sortOption = HiddenSortOption.DATE },
                )
                SortChip(
                    label = auvoraString(R.string.hidden_sort_size),
                    selected = sortOption == HiddenSortOption.SIZE,
                    onClick = { sortOption = HiddenSortOption.SIZE },
                )
                Spacer(modifier = Modifier.weight(1f))
                if (multiSelectMode) {
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == currentVisibleIds.size) emptySet() else currentVisibleIds
                        },
                    ) {
                        Text(
                            text = if (selectedIds.size == currentVisibleIds.size) {
                                auvoraString(R.string.bulk_deselect_all)
                            } else {
                                auvoraString(R.string.bulk_select_all)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(color = cs.primary),
                        )
                    }
                }
            }

            if (multiSelectMode && selectedIds.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.labelLarge.copy(color = cs.onBackground),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { multiSelectMode = false; selectedIds = emptySet() }) {
                            Text(auvoraString(R.string.action_cancel))
                        }
                        SonoraPrimaryPillButton(
                            text = auvoraString(R.string.hidden_unhide_selected),
                            icon = Icons.Filled.Visibility,
                            onClick = { showUnhideSelectedConfirm = true },
                            modifier = Modifier.testTag("hidden_unhide_selected_button"),
                        )
                    }
                }
            }

            // Content list
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (selectedTab == HiddenMediaTab.AUDIO) {
                    if (filteredAudio.isEmpty()) {
                        item {
                            SonoraEmptyState(
                                icon = Icons.Filled.VisibilityOff,
                                title = auvoraString(R.string.hidden_empty_audio),
                                subtitle = auvoraString(R.string.hidden_empty_subtitle),
                                modifier = Modifier.padding(top = 24.dp),
                            )
                        }
                    } else {
                        items(filteredAudio, key = { it.id }) { track ->
                            val isSelected = track.id in selectedIds
                            val subtitle = buildHiddenMetaLabel(
                                sizeBytes = track.sizeBytes,
                                durationText = formatDuration(track.durationSeconds),
                                path = track.relativePath.ifBlank { track.artistName },
                            )
                            HiddenMediaRow(
                                title = track.displayName.ifBlank { track.title },
                                subtitle = subtitle,
                                isVideo = false,
                                multiSelectMode = multiSelectMode,
                                isSelected = isSelected,
                                testTag = "hidden_audio_row_${track.id}",
                                onRowClick = {
                                    if (multiSelectMode) {
                                        selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                    }
                                },
                                onUnhide = { onUnhideTrack(track.id) },
                                onEnterMultiSelect = {
                                    multiSelectMode = true
                                    selectedIds = selectedIds + track.id
                                },
                                onShowInfo = {
                                    infoDialogItem = HiddenItemInfo(
                                        title = track.title,
                                        displayName = track.displayName.ifBlank { track.title },
                                        path = track.relativePath.ifBlank { "Device Storage" },
                                        sizeLabel = formatFileSize(track.sizeBytes),
                                        durationLabel = formatDuration(track.durationSeconds),
                                        dateLabel = formatDateSeconds(track.dateAddedSeconds),
                                        typeLabel = "Audio • ${track.genre}",
                                    )
                                },
                            )
                        }
                    }
                } else {
                    if (filteredVideos.isEmpty()) {
                        item {
                            SonoraEmptyState(
                                icon = Icons.Filled.VisibilityOff,
                                title = auvoraString(R.string.hidden_empty_video),
                                subtitle = auvoraString(R.string.hidden_empty_subtitle),
                                modifier = Modifier.padding(top = 24.dp),
                            )
                        }
                    } else {
                        items(filteredVideos, key = { it.uriString }) { video ->
                            val isSelected = video.uriString in selectedIds
                            val subtitle = buildHiddenMetaLabel(
                                sizeBytes = video.sizeBytes,
                                durationText = formatDuration((video.durationMs / 1000L).toInt()),
                                path = video.relativePath.ifBlank { video.folderName },
                            )
                            HiddenMediaRow(
                                title = video.displayName.ifBlank { video.title },
                                subtitle = subtitle,
                                isVideo = true,
                                multiSelectMode = multiSelectMode,
                                isSelected = isSelected,
                                testTag = "hidden_video_row_${video.id}",
                                onRowClick = {
                                    if (multiSelectMode) {
                                        selectedIds = if (isSelected) selectedIds - video.uriString else selectedIds + video.uriString
                                    }
                                },
                                onUnhide = { onUnhideVideo(video.uriString) },
                                onEnterMultiSelect = {
                                    multiSelectMode = true
                                    selectedIds = selectedIds + video.uriString
                                },
                                onShowInfo = {
                                    infoDialogItem = HiddenItemInfo(
                                        title = video.title,
                                        displayName = video.displayName.ifBlank { video.title },
                                        path = video.relativePath.ifBlank { video.folderName },
                                        sizeLabel = formatFileSize(video.sizeBytes),
                                        durationLabel = formatDuration((video.durationMs / 1000L).toInt()),
                                        dateLabel = formatDateSeconds(video.dateAddedSeconds),
                                        typeLabel = "Video • ${video.resolutionLabel}",
                                    )
                                },
                            )
                        }
                    }
                }
            }

            // Bottom safe bulk action (Unhide All ONLY — no destructive delete/trash action)
            if (currentTabHasItems) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = bottomPadding + 12.dp, top = 6.dp),
                ) {
                    OutlinedButton(
                        onClick = { showUnhideAllConfirm = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("hidden_unhide_all_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = auvoraString(R.string.hidden_unhide_all),
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(bottomPadding))
            }
        }
    }

    if (showUnhideAllConfirm) {
        AlertDialog(
            onDismissRequest = { showUnhideAllConfirm = false },
            containerColor = cs.surfaceVariant,
            title = { Text(auvoraString(R.string.hidden_unhide_all_title)) },
            text = { Text(auvoraString(R.string.hidden_unhide_all_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnhideAllConfirm = false
                        multiSelectMode = false
                        selectedIds = emptySet()
                        if (selectedTab == HiddenMediaTab.AUDIO) onUnhideAllAudio() else onUnhideAllVideos()
                    },
                    modifier = Modifier.testTag("hidden_unhide_all_confirm"),
                ) {
                    Text(auvoraString(R.string.action_confirm), color = cs.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnhideAllConfirm = false }) {
                    Text(auvoraString(R.string.action_cancel))
                }
            },
        )
    }

    if (showUnhideSelectedConfirm) {
        AlertDialog(
            onDismissRequest = { showUnhideSelectedConfirm = false },
            containerColor = cs.surfaceVariant,
            title = { Text("Unhide ${selectedIds.size} item${if (selectedIds.size == 1) "" else "s"}?") },
            text = { Text("Selected files will return to your AUVORA library. Original files on your device are unchanged.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toUnhide = selectedIds.toList()
                        showUnhideSelectedConfirm = false
                        multiSelectMode = false
                        selectedIds = emptySet()
                        if (selectedTab == HiddenMediaTab.AUDIO) onUnhideTracks(toUnhide) else onUnhideVideos(toUnhide)
                    },
                ) {
                    Text(auvoraString(R.string.action_confirm), color = cs.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnhideSelectedConfirm = false }) {
                    Text(auvoraString(R.string.action_cancel))
                }
            },
        )
    }

    infoDialogItem?.let { info ->
        AlertDialog(
            onDismissRequest = { infoDialogItem = null },
            containerColor = cs.surfaceVariant,
            title = { Text(auvoraString(R.string.action_file_info)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("Name", info.displayName)
                    InfoLine("Type", info.typeLabel)
                    InfoLine("Duration", info.durationLabel)
                    InfoLine("Size", info.sizeLabel)
                    InfoLine("Folder", info.path)
                    InfoLine("Added", info.dateLabel)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = auvoraString(R.string.hidden_disclaimer),
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { infoDialogItem = null }) {
                    Text("OK", color = cs.primary)
                }
            },
        )
    }
}

@Composable
private fun HiddenTabButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) cs.primary else cs.surfaceVariant,
        modifier = modifier
            .height(44.dp)
            .border(
                width = 0.75.dp,
                color = if (selected) cs.primary else cs.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(50),
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                    fontSize = 13.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SortChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) cs.primary.copy(alpha = 0.16f) else cs.surfaceVariant,
        modifier = Modifier
            .height(34.dp)
            .border(
                width = 0.75.dp,
                color = if (selected) cs.primary else cs.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp),
            ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (selected) cs.primary else cs.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HiddenMediaRow(
    title: String,
    subtitle: String,
    isVideo: Boolean,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    testTag: String,
    onRowClick: () -> Unit,
    onUnhide: () -> Unit,
    onEnterMultiSelect: () -> Unit,
    onShowInfo: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) cs.primary.copy(alpha = 0.14f) else cs.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 0.6.dp,
                color = if (isSelected) cs.primary else cs.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
            )
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onRowClick,
                onLongClick = onEnterMultiSelect,
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (multiSelectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (isSelected) cs.primary else cs.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isVideo) Icons.Filled.VideoFile else Icons.Filled.AudioFile,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(24.dp),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(cs.surface)
                        .border(1.dp, cs.outline.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = "Hidden in AUVORA",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("${testTag}_menu"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Item options",
                        tint = cs.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = cs.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text(auvoraString(R.string.hidden_unhide)) },
                        leadingIcon = { Icon(Icons.Filled.Visibility, contentDescription = null, tint = cs.primary) },
                        onClick = {
                            menuExpanded = false
                            onUnhide()
                        },
                        modifier = Modifier.testTag("${testTag}_unhide"),
                    )
                    DropdownMenuItem(
                        text = { Text(auvoraString(R.string.action_select)) },
                        leadingIcon = { Icon(Icons.Filled.CheckBox, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEnterMultiSelect()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(auvoraString(R.string.action_file_info)) },
                        leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onShowInfo()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodySmall.copy(
                color = cs.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            ),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun buildHiddenMetaLabel(sizeBytes: Long, durationText: String, path: String): String {
    val parts = buildList {
        if (sizeBytes > 0L) add(formatFileSize(sizeBytes))
        add(durationText)
        if (path.isNotBlank()) add(path)
    }
    return parts.joinToString(" • ")
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Unknown size"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    return String.format(Locale.US, "%.2f GB", mb / 1024.0)
}

private fun formatDateSeconds(seconds: Long): String {
    if (seconds <= 0L) return "Unknown"
    return runCatching {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(seconds * 1000L))
    }.getOrDefault("Unknown")
}
