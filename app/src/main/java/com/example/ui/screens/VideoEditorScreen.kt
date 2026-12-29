package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.MediaExportResult
import com.example.media.VideoCropAspect
import com.example.media.VideoEditSpec
import com.example.media.VideoMediaProcessor
import com.example.model.LocalVideo
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.ui.components.AuvoraFallbackArtworkImage
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraSubTopBar
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoEditorScreen(
    video: LocalVideo,
    bottomPadding: Dp,
    loadThumbnail: suspend (LocalVideo) -> Bitmap?,
    onCopyThumbnail: suspend (videoUriString: String, sourceUri: Uri) -> String?,
    onSaveDetails: (title: String, description: String, customThumbUri: String?) -> Unit,
    onExportComplete: (MediaExportResult.Success) -> Unit,
    onBackClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val durationMs = video.durationMs.coerceAtLeast(1000L)

    var title by remember(video.uriString) { mutableStateOf(video.title) }
    var description by remember(video.uriString) { mutableStateOf(video.description) }
    var customThumbUri by remember(video.uriString) { mutableStateOf(video.customThumbnailUriString) }
    var rotationDegrees by remember(video.uriString) { mutableIntStateOf(0) }
    var cropAspect by remember(video.uriString) { mutableStateOf(VideoCropAspect.ORIGINAL) }
    var trimRange by remember(video.uriString) { mutableStateOf(0f..durationMs.toFloat()) }
    var exportName by remember(video.uriString) {
        mutableStateOf("${video.title.ifBlank { "auvora_video" }}_edited")
    }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStatus by remember { mutableStateOf("") }
    var exportResult by remember { mutableStateOf<MediaExportResult?>(null) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isCopyingThumb by remember { mutableStateOf(false) }
    var isPreviewingSelection by remember(video.uriString) { mutableStateOf(false) }

    var previewPlayer by remember(video.uriString) { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(isPreviewingSelection, video.uriString) {
        if (!isPreviewingSelection) {
            previewPlayer?.release()
            previewPlayer = null
            onDispose {}
        } else {
            val player = ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(video.uriString)), trimRange.start.toLong())
                prepare()
                playWhenReady = true
            }
            previewPlayer = player
            onDispose {
                player.release()
                if (previewPlayer === player) previewPlayer = null
            }
        }
    }

    LaunchedEffect(isPreviewingSelection, trimRange, previewPlayer) {
        val player = previewPlayer ?: return@LaunchedEffect
        val startMs = trimRange.start.toLong().coerceAtLeast(0L)
        val endMs = trimRange.endInclusive.toLong().coerceAtLeast(startMs + 500L)
        while (isPreviewingSelection) {
            val pos = player.currentPosition
            if (pos >= endMs) {
                player.seekTo(startMs)
            }
            delay(180L)
        }
    }

    val thumbPreview by produceState<Bitmap?>(initialValue = null, video.uriString, customThumbUri) {
        value = loadThumbnail(video.copy(customThumbnailUriString = customThumbUri))
    }

    val freeSpaceBytes = remember(context) { VideoMediaProcessor.availableStorageBytes(context) }

    val thumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isCopyingThumb = true
            scope.launch {
                val copied = onCopyThumbnail(video.uriString, uri)
                if (copied != null) customThumbUri = copied
                isCopyingThumb = false
            }
        }
    }

    BackHandler {
        if (isExporting) {
            exportJob?.cancel()
            isExporting = false
            exportResult = MediaExportResult.Cancelled
        } else {
            onBackClick()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("video_editor_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 32.dp),
    ) {
        item {
            SonoraSubTopBar(
                title = "Edit Video",
                onBackClick = {
                    if (isExporting) {
                        exportJob?.cancel()
                        isExporting = false
                    }
                    onBackClick()
                },
            )
        }

        // Preview + Thumbnail picker
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .border(0.8.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = thumbPreview
                    val activePreview = previewPlayer
                    if (isPreviewingSelection && activePreview != null) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = activePreview
                                    useController = false
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                }
                            },
                            update = { it.player = activePreview },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = rotationDegrees.toFloat() }
                                .testTag("video_editor_preview_player"),
                        )
                    } else if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = rotationDegrees.toFloat() },
                        )
                    } else {
                        AuvoraFallbackArtworkImage(
                            drawableRes = R.drawable.img_fallback_video,
                            contentDescription = video.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = rotationDegrees.toFloat() },
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "${video.resolutionLabel} • ${rotationDegrees}° • ${cropAspect.label}",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (!isExporting) isPreviewingSelection = !isPreviewingSelection
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("video_editor_preview_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isPreviewingSelection) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPreviewingSelection) "Stop Preview" else "Preview Clip")
                    }

                    OutlinedButton(
                        onClick = {
                            thumbPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isExporting && !isCopyingThumb,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("video_editor_change_thumbnail_button"),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCopyingThumb) "Updating…" else "Thumbnail")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Title & Description (App-side details + MediaStore title attempt)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Video Details", style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface, fontWeight = FontWeight.Bold))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    enabled = !isExporting,
                    singleLine = true,
                    label = { Text("Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("video_editor_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    enabled = !isExporting,
                    minLines = 2,
                    maxLines = 4,
                    label = { Text("Description / Notes (saved in AUVORA)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outline,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("video_editor_description_input"),
                )
                Button(
                    onClick = {
                        if (title.isBlank()) {
                            validationError = "Title cannot be empty."
                            return@Button
                        }
                        onSaveDetails(title.trim(), description.trim(), customThumbUri)
                    },
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("video_editor_save_details_button"),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Details", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Real Video Export Copy: Trim, Rotate, Crop
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column {
                        Text(
                            text = "Trim, Rotate & Crop Export",
                            style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Exports a new MP4 copy to ${VideoMediaProcessor.VIDEO_OUTPUT_FOLDER}. Original video is never modified or deleted.",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                    }

                    // Trim slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ContentCut, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Trim Range", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                            }
                            Text(
                                text = "${formatVideoDuration(trimRange.start.toLong())} – ${formatVideoDuration(trimRange.endInclusive.toLong())}",
                                style = MaterialTheme.typography.labelMedium.copy(color = cs.primary),
                            )
                        }
                        RangeSlider(
                            value = trimRange,
                            onValueChange = { if (!isExporting) trimRange = it },
                            valueRange = 0f..durationMs.toFloat(),
                            enabled = !isExporting,
                            colors = SliderDefaults.colors(
                                thumbColor = cs.primary,
                                activeTrackColor = cs.primary,
                                inactiveTrackColor = cs.outlineVariant,
                            ),
                            modifier = Modifier.testTag("video_editor_trim_slider"),
                        )
                    }

                    // Rotation
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rotation", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 90, 180, 270).forEach { deg ->
                                SonoraFilterPill(
                                    label = "${deg}°",
                                    selected = rotationDegrees == deg,
                                    onClick = { if (!isExporting) rotationDegrees = deg },
                                    modifier = Modifier.testTag("video_editor_rotate_$deg"),
                                )
                            }
                        }
                    }

                    // Crop Aspect
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Crop, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Crop Aspect Ratio", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VideoCropAspect.entries.forEach { aspect ->
                                SonoraFilterPill(
                                    label = aspect.label,
                                    selected = cropAspect == aspect,
                                    onClick = { if (!isExporting) cropAspect = aspect },
                                    modifier = Modifier.testTag("video_editor_crop_${aspect.name}"),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = exportName,
                        onValueChange = { exportName = it },
                        enabled = !isExporting,
                        singleLine = true,
                        label = { Text("Exported File Name (.mp4)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outline,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("video_editor_export_name_input"),
                    )

                    Text(
                        text = "Free storage: ${if (freeSpaceBytes == Long.MAX_VALUE) "Unknown" else formatFileSize(freeSpaceBytes)} • Original: ${formatFileSize(video.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    )

                    validationError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall.copy(color = cs.error))
                    }

                    if (isExporting) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { exportProgress.coerceIn(0f, 1f) },
                                color = cs.primary,
                                trackColor = cs.outlineVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .testTag("video_editor_export_progress"),
                            )
                            Text(
                                text = "$exportStatus (${(exportProgress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium.copy(color = cs.primary),
                            )
                        }
                    }

                    when (val res = exportResult) {
                        is MediaExportResult.Success -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF14532D).copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.75.dp, Color(0xFF22C55E).copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val sizeNote = if (res.outputSizeBytes > 0L) " (${formatFileSize(res.outputSizeBytes)})" else ""
                                    Text(
                                        text = "Exported ${res.outputName}$sizeNote to ${res.outputFolderLabel} • ${res.formatLabel}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFDCFCE7)),
                                    )
                                }
                            }
                        }
                        is MediaExportResult.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF7F1D1D).copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.75.dp, Color(0xFFEF4444).copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = res.message,
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFEE2E2)),
                                    )
                                }
                            }
                        }
                        MediaExportResult.Cancelled -> {
                            Text("Export canceled.", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                        }
                        null -> Unit
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (isExporting) {
                            OutlinedButton(
                                onClick = {
                                    exportJob?.cancel()
                                    isExporting = false
                                    exportResult = MediaExportResult.Cancelled
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("video_editor_cancel_export_button"),
                            ) {
                                Text("Cancel Export")
                            }
                        } else {
                            Button(
                                onClick = {
                                    val spec = VideoEditSpec(
                                        title = title,
                                        description = description,
                                        trimStartMs = trimRange.start.toLong(),
                                        trimEndMs = trimRange.endInclusive.toLong(),
                                        rotationDegrees = rotationDegrees,
                                        cropAspect = cropAspect,
                                        outputFileName = exportName,
                                    )
                                    val err = VideoMediaProcessor.validateEditSpec(spec, video.durationMs)
                                    if (err != null) {
                                        validationError = err
                                        return@Button
                                    }
                                    isPreviewingSelection = false
                                    validationError = null
                                    exportResult = null
                                    isExporting = true
                                    exportProgress = 0.03f
                                    exportStatus = "Preparing export…"
                                    exportJob = scope.launch {
                                        val res = VideoMediaProcessor.exportEditedVideo(
                                            context = context,
                                            video = video,
                                            spec = spec,
                                            onProgress = { p ->
                                                exportProgress = p.fraction
                                                exportStatus = p.statusLabel
                                            },
                                        )
                                        isExporting = false
                                        exportResult = res
                                        if (res is MediaExportResult.Success) {
                                            onExportComplete(res)
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("video_editor_export_button"),
                            ) {
                                Text("Export Edited Copy", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
