package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.MediaExportResult
import com.example.media.VideoMediaProcessor
import com.example.model.LocalVideo
import com.example.model.VideoAudioQuality
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.ui.components.SonoraFilterPill
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoToAudioSheet(
    video: LocalVideo,
    onDismiss: () -> Unit,
    onExportSuccess: (MediaExportResult.Success) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fileName by remember(video.uriString) {
        mutableStateOf(
            video.title.ifBlank { video.displayName.substringBeforeLast('.') }
                .ifBlank { "auvora_audio" }
        )
    }
    var selectedQuality by remember(video.uriString) { mutableStateOf(VideoAudioQuality.HIGH_192) }
    var preferLosslessCopy by remember(video.uriString) { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusLabel by remember { mutableStateOf("Ready to extract audio") }
    var exportResult by remember { mutableStateOf<MediaExportResult?>(null) }
    var exportJob by remember { mutableStateOf<Job?>(null) }

    ModalBottomSheet(
        onDismissRequest = {
            exportJob?.cancel()
            onDismiss()
        },
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("video_to_audio_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AudioFile, contentDescription = null, tint = cs.primary, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Video to Audio",
                        style = MaterialTheme.typography.titleLarge.copy(color = cs.onSurface, fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "${video.title} • ${formatVideoDuration(video.durationMs)} • ${formatFileSize(video.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Honest format badge + explanation (no fake MP3 claim)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Output Format", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = cs.primary.copy(alpha = 0.18f),
                            modifier = Modifier.border(0.75.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(50)),
                        ) {
                            Text(
                                text = "M4A / AAC",
                                style = MaterialTheme.typography.labelSmall.copy(color = cs.primary, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = "Extracts native AAC audio losslessly into M4A, or transcodes to your selected bitrate. Original video file stays untouched. MP3 encoding is not bundled offline.",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    )
                }
            }

            // Audio Quality & Copy/Transcode selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Audio Quality",
                    style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SonoraFilterPill(
                        label = "Original AAC",
                        selected = preferLosslessCopy,
                        onClick = { if (!isExporting) preferLosslessCopy = true },
                        modifier = Modifier.testTag("video_to_audio_quality_lossless"),
                    )
                    VideoAudioQuality.entries.forEach { q ->
                        SonoraFilterPill(
                            label = q.label,
                            selected = !preferLosslessCopy && selectedQuality == q,
                            onClick = {
                                if (!isExporting) {
                                    preferLosslessCopy = false
                                    selectedQuality = q
                                }
                            },
                            modifier = Modifier.testTag("video_to_audio_quality_${q.name}"),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                enabled = !isExporting,
                singleLine = true,
                label = { Text("Output File Name (.m4a)") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_to_audio_filename_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceVariant, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Saves to: ${VideoMediaProcessor.AUDIO_OUTPUT_FOLDER}",
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                )
            }

            if (isExporting) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = cs.primary,
                        trackColor = cs.outlineVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .testTag("video_to_audio_progress"),
                    )
                    Text(
                        text = "$statusLabel (${(progress * 100).toInt()}%)",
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
                            .border(0.75.dp, Color(0xFF22C55E).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .testTag("video_to_audio_success_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            val sizeSuffix = if (res.outputSizeBytes > 0L) " • ${formatFileSize(res.outputSizeBytes)}" else ""
                            Text(
                                text = "Saved ${res.outputName} (${res.formatLabel}$sizeSuffix) to ${res.outputFolderLabel}",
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
                            .border(0.75.dp, Color(0xFFEF4444).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .testTag("video_to_audio_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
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
                    Text(
                        text = "Export canceled. Original video was not modified.",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                    )
                }
                null -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (isExporting) {
                            exportJob?.cancel()
                            isExporting = false
                            exportResult = MediaExportResult.Cancelled
                        } else {
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("video_to_audio_cancel_button"),
                ) {
                    Text(if (isExporting) "Cancel Export" else "Close")
                }

                if (exportResult !is MediaExportResult.Success) {
                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            exportResult = null
                            isExporting = true
                            progress = 0.04f
                            statusLabel = "Starting export…"
                            exportJob = scope.launch {
                                val res = VideoMediaProcessor.extractAudioToM4a(
                                    context = context,
                                    video = video,
                                    desiredBaseName = fileName,
                                    audioQuality = selectedQuality,
                                    preferLosslessCopy = preferLosslessCopy,
                                    onProgress = { p ->
                                        progress = p.fraction
                                        statusLabel = p.statusLabel
                                    },
                                )
                                isExporting = false
                                exportResult = res
                                if (res is MediaExportResult.Success) {
                                    onExportSuccess(res)
                                }
                            }
                        },
                        enabled = !isExporting && fileName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("video_to_audio_extract_button"),
                    ) {
                        Text(if (isExporting) "Exporting…" else "Extract Audio", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
