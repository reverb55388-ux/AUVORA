package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LocalVideo
import com.example.model.Track
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.formatDuration
import com.example.ui.components.SonoraArtwork
import com.example.ui.theme.auvoraString
import kotlinx.coroutines.launch

/**
 * Full Metadata Editor screen for both Audio tracks (Title, Artist, Album, Cover via Photo Picker)
 * and Video files (Title only — no unsupported audio-only tags).
 */
@Composable
fun EditTagsScreen(
    audioTrack: Track? = null,
    video: LocalVideo? = null,
    bottomPadding: Dp,
    isSaving: Boolean = false,
    saveErrorMessage: String? = null,
    onBackClick: () -> Unit,
    onCancelSave: (() -> Unit)? = null,
    onCopyCoverImage: suspend (mediaId: String, sourceUri: Uri) -> String? = { _, uri -> uri.toString() },
    onSaveAudioTags: (title: String, artist: String, album: String, coverUriString: String?) -> Unit = { _, _, _, _ -> },
    onSaveVideoTitle: (title: String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val isAudio = audioTrack != null

    var title by remember(audioTrack?.id, video?.uriString) {
        mutableStateOf(audioTrack?.title ?: video?.title.orEmpty())
    }
    var artist by remember(audioTrack?.id) { mutableStateOf(audioTrack?.artistName.orEmpty()) }
    var album by remember(audioTrack?.id) { mutableStateOf(audioTrack?.albumTitle.orEmpty()) }
    var coverUriString by remember(audioTrack?.id) {
        mutableStateOf(audioTrack?.artwork?.artworkUriString)
    }
    var isCopyingCover by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (isSaving) {
            onCancelSave?.invoke()
        } else {
            onBackClick()
        }
    }

    // Play-policy compliant zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { pickedUri ->
        if (pickedUri != null && audioTrack != null && !isSaving) {
            scope.launch {
                isCopyingCover = true
                try {
                    val savedPath = onCopyCoverImage(audioTrack.id, pickedUri)
                    if (savedPath != null) {
                        coverUriString = savedPath
                        onShowMessage("Cover updated — tap Save to keep")
                    } else {
                        onShowMessage("Could not read selected image")
                    }
                } finally {
                    isCopyingCover = false
                }
            }
        }
    }

    val filePath = when {
        audioTrack != null -> audioTrack.relativePath.ifBlank { audioTrack.mediaUriString.orEmpty() }
            .ifBlank { "Device Storage" }
        video != null -> video.folderName.ifBlank { video.uriString }
        else -> ""
    }
    val fileFormat = when {
        audioTrack != null -> audioTrack.genre.ifBlank { "AUDIO" }
        video != null -> video.formatBadge
        else -> ""
    }
    val fileSize = when {
        audioTrack != null && audioTrack.sizeBytes > 0L -> formatFileSize(audioTrack.sizeBytes)
        video != null && video.sizeBytes > 0L -> formatFileSize(video.sizeBytes)
        else -> "Unknown"
    }
    val durationText = when {
        audioTrack != null -> formatDuration(audioTrack.durationSeconds)
        video != null -> formatVideoDuration(video.durationMs)
        else -> "0:00"
    }

    fun submitSave() {
        if (isSaving || isCopyingCover) return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            validationError = "Name cannot be empty"
            return
        }
        validationError = null
        if (isAudio) {
            onSaveAudioTags(
                cleanTitle,
                artist.trim().ifEmpty { "Unknown Artist" },
                album.trim().ifEmpty { "Unknown Album" },
                coverUriString,
            )
        } else {
            onSaveVideoTitle(cleanTitle)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("edit_tags_screen"),
    ) {
        // Top Bar: Back | Edit Tags | Save pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { if (isSaving) onCancelSave?.invoke() else onBackClick() },
                modifier = Modifier.testTag("edit_tags_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = cs.onBackground)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isAudio) auvoraString(R.string.edit_tags_title) else auvoraString(R.string.edit_video_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    color = cs.onBackground,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = ::submitSave,
                enabled = !isSaving && !isCopyingCover,
                shape = RoundedCornerShape(50),
                color = if (isSaving || isCopyingCover) cs.primary.copy(alpha = 0.45f) else cs.primary,
                modifier = Modifier.testTag("edit_tags_save_button"),
            ) {
                Text(
                    text = if (isSaving) "Saving…" else auvoraString(R.string.edit_tags_save),
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (isSaving || isCopyingCover) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, cs.primary.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                            .testTag("edit_tags_saving_indicator"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = cs.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCopyingCover) "Preparing artwork..." else "Saving tags...",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = cs.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                                Text(
                                    text = "Please wait...",
                                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                )
                            }
                            if (isSaving && onCancelSave != null) {
                                OutlinedButton(
                                    onClick = onCancelSave,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("edit_tags_abort_save_button"),
                                ) {
                                    Text(auvoraString(R.string.action_cancel), color = cs.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            if (!saveErrorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFDC2626).copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .testTag("edit_tags_error_banner"),
                    ) {
                        Text(
                            text = saveErrorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFCA5A5)),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (validationError != null) validationError = null
                    },
                    enabled = !isSaving,
                    label = { Text(auvoraString(R.string.edit_tags_name)) },
                    singleLine = true,
                    isError = validationError != null,
                    supportingText = validationError?.let { err -> { Text(err) } },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline.copy(alpha = 0.6f),
                        focusedLabelColor = cs.primary,
                        unfocusedLabelColor = cs.onSurfaceVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_tags_name_input"),
                )
            }

            if (audioTrack != null) {
                item {
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text(auvoraString(R.string.edit_tags_artist)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outline.copy(alpha = 0.6f),
                            focusedLabelColor = cs.primary,
                            unfocusedLabelColor = cs.onSurfaceVariant,
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("edit_tags_artist_input"),
                    )
                }

                item {
                    OutlinedTextField(
                        value = album,
                        onValueChange = { album = it },
                        label = { Text(auvoraString(R.string.edit_tags_album)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outline.copy(alpha = 0.6f),
                            focusedLabelColor = cs.primary,
                            unfocusedLabelColor = cs.onSurfaceVariant,
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("edit_tags_album_input"),
                    )
                }

                // Album Cover Picker (zero-permission Photo Picker)
                item {
                    Text(
                        text = auvoraString(R.string.edit_tags_cover),
                        style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurfaceVariant),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val previewArt = remember(audioTrack.artwork, coverUriString) {
                            audioTrack.artwork.copy(artworkUriString = coverUriString)
                        }
                        SonoraArtwork(
                            artwork = previewArt,
                            contentDescription = "Album cover preview",
                            cornerRadius = 14.dp,
                            modifier = Modifier.size(84.dp),
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = cs.primary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .border(1.dp, cs.primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .testTag("edit_tags_change_cover_button"),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Image, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = auvoraString(R.string.edit_tags_change),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = cs.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                            if (coverUriString != null) {
                                OutlinedButton(
                                    onClick = {
                                        coverUriString = null
                                        onShowMessage("Cover reset — tap Save to keep")
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("edit_tags_reset_cover_button"),
                                ) {
                                    Text(auvoraString(R.string.edit_tags_reset), color = cs.onSurface)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Only supported video metadata (Display Title) can be edited safely on Android.",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Read-only File Path with Copy button
            item {
                Text(
                    text = "File Path",
                    style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurfaceVariant),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = filePath,
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("File Path", filePath))
                                onShowMessage("File path copied")
                            },
                            modifier = Modifier.testTag("edit_tags_copy_path_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy file path", tint = cs.primary, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            // Read-only Format / Size / Duration / Resolution
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetadataInfoRow("Format", fileFormat)
                        MetadataInfoRow("File Size", fileSize)
                        MetadataInfoRow("Duration", durationText)
                        if (video != null && video.resolutionLabel.isNotBlank()) {
                            MetadataInfoRow("Resolution", video.resolutionLabel)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "AUVORA attempts to update device tags when Android allows it and always keeps your edits locally across restarts.",
                    style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (isSaving) onCancelSave?.invoke() else onBackClick() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("edit_tags_cancel_button"),
                    ) {
                        Text(auvoraString(R.string.action_cancel), color = cs.onSurface)
                    }
                    Button(
                        onClick = ::submitSave,
                        enabled = !isSaving && !isCopyingCover,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("edit_tags_confirm_save_button"),
                    ) {
                        Text(if (isSaving) "Saving..." else auvoraString(R.string.edit_tags_save_changes), fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(bottomPadding + 20.dp))
            }
        }
    }
}

@Composable
private fun MetadataInfoRow(label: String, value: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface, fontWeight = FontWeight.SemiBold))
    }
}
