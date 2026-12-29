package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.auvoraString

/**
 * Contextual Bulk Actions panel matching the approved AUVORA design:
 * Shows selected count, Select All / Deselect All, and actions:
 * Add to Playlist | Play Next (audio) | Share | Hide | Delete | Cancel.
 */
@Composable
fun BulkActionsBar(
    selectedCount: Int,
    allSelected: Boolean,
    showPlayNext: Boolean,
    onSelectAllToggle: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: (() -> Unit)? = null,
    onShare: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "bulk",
) {
    val cs = MaterialTheme.colorScheme
    val enabled = selectedCount > 0
    val orangeAccent = Color(0xFFFF9800)
    val blueAccent = Color(0xFF4F8DFF)
    val dangerRed = Color(0xFFEF4444)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
            .testTag("${testTagPrefix}_actions_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$selectedCount item${if (selectedCount == 1) "" else "s"} selected",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = cs.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_selected_count"),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onSelectAllToggle,
                        modifier = Modifier.testTag("${testTagPrefix}_select_all_toggle"),
                    ) {
                        Text(
                            text = if (allSelected) {
                                auvoraString(R.string.bulk_deselect_all)
                            } else {
                                auvoraString(R.string.bulk_select_all)
                            },
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("${testTagPrefix}_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cancel selection",
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BulkActionTile(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = auvoraString(R.string.bulk_add_to_playlist),
                    accent = orangeAccent,
                    enabled = enabled,
                    onClick = onAddToPlaylist,
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_action_playlist"),
                )
                if (showPlayNext && onPlayNext != null) {
                    BulkActionTile(
                        icon = Icons.Filled.PlayArrow,
                        label = auvoraString(R.string.bulk_play_next),
                        accent = cs.primary,
                        enabled = enabled,
                        onClick = onPlayNext,
                        modifier = Modifier.weight(1f).testTag("${testTagPrefix}_action_play_next"),
                    )
                }
                BulkActionTile(
                    icon = Icons.Filled.Share,
                    label = auvoraString(R.string.bulk_share),
                    accent = blueAccent,
                    enabled = enabled,
                    onClick = onShare,
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_action_share"),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BulkActionTile(
                    icon = Icons.Filled.VisibilityOff,
                    label = auvoraString(R.string.bulk_hide),
                    accent = cs.secondary,
                    enabled = enabled,
                    onClick = onHide,
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_action_hide"),
                )
                BulkActionTile(
                    icon = Icons.Filled.DeleteOutline,
                    label = auvoraString(R.string.bulk_delete),
                    accent = dangerRed,
                    enabled = enabled,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).testTag("${testTagPrefix}_action_delete"),
                )
                Surface(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .testTag("${testTagPrefix}_action_cancel"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(4.dp),
                    ) {
                        Text(
                            text = auvoraString(R.string.action_cancel),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = cs.onSurface,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tint = if (enabled) accent else cs.onSurfaceVariant.copy(alpha = 0.4f)
    Column(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) accent.copy(alpha = 0.13f) else cs.surfaceVariant.copy(alpha = 0.5f))
            .border(
                width = 0.75.dp,
                color = if (enabled) accent.copy(alpha = 0.42f) else cs.outline.copy(alpha = 0.25f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label.replace("\n", " "),
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.45f),
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DeleteMediaConfirmDialog(
    count: Int,
    mediaTypeLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val plural = if (count == 1) mediaTypeLabel else "${mediaTypeLabel}s"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Delete $count $plural?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = "Android will ask for your confirmation before deleting the selected $plural from your device storage. This action cannot be undone.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("delete_confirm_cancel"),
            ) {
                Text(auvoraString(R.string.action_cancel), color = cs.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("delete_confirm_button"),
            ) {
                Spacer(modifier = Modifier.width(2.dp))
                Text(auvoraString(R.string.bulk_delete))
            }
        },
    )
}

@Composable
fun DeleteSingleMediaConfirmDialog(
    title: String,
    fileInfo: String,
    mediaTypeLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceContainerHigh,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "Delete $mediaTypeLabel?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "\"$title\"",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = cs.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (fileInfo.isNotBlank()) {
                    Text(
                        text = fileInfo,
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    )
                }
                Text(
                    text = "This will ask Android to permanently delete the file from device storage. It is separate from Hide in AUVORA and cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("delete_single_confirm_cancel"),
            ) {
                Text(auvoraString(R.string.action_cancel), color = cs.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("delete_single_confirm_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(auvoraString(R.string.bulk_delete))
            }
        },
    )
}

