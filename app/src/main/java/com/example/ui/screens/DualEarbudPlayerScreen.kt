package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.DualSide
import com.example.model.Playlist
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.state.DualEarbudUiState
import com.example.state.DualSideState
import com.example.state.formatDuration
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.theme.auvoraString

private val LeftAccent = Color(0xFF3B82F6)
private val LeftGradTop = Color(0xFF0A1D3D)
private val LeftGradBottom = Color(0xFF133362)

private val RightAccent = Color(0xFFF59E0B)
private val RightGradTop = Color(0xFF3A2006)
private val RightGradBottom = Color(0xFF5D3408)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualEarbudPlayerScreen(
    state: DualEarbudUiState,
    allTracks: List<Track>,
    playlists: List<Playlist>,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onRefreshRoute: () -> Unit,
    onSetDualMode: (Boolean) -> Unit,
    onOpenPicker: (DualSide?) -> Unit,
    onSelectTrack: (DualSide, Track, List<Track>) -> Unit,
    onTogglePlayPause: (DualSide) -> Unit,
    onSeek: (DualSide, Int) -> Unit,
    onPrevious: (DualSide) -> Unit,
    onNext: (DualSide) -> Unit,
    onCycleRepeat: (DualSide) -> Unit,
    onToggleShuffle: (DualSide) -> Unit,
    onVolumeChange: (DualSide, Float) -> Unit,
    onOpenQueue: (DualSide?) -> Unit,
    onRemoveFromQueue: (DualSide, String) -> Unit,
    onOpenPlaylists: (DualSide?) -> Unit,
    onSelectPlaylist: (DualSide, Playlist) -> Unit,
    onRunLeftTest: () -> Unit = {},
    onRunRightTest: () -> Unit = {},
    onRunSeparationTest: () -> Unit = {},
    onSetDeviceInfoDialogVisible: (Boolean) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val route = state.audioRoute
    val externalDevice = state.outputDevices.firstOrNull()
    val isHeadsetConnected = route.isBluetoothConnected || route.isWiredConnected || externalDevice != null
    val openBluetoothSettings: () -> Unit = {
        runCatching {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .testTag("dual_earbud_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
    ) {
        item {
            SonoraSubTopBar(
                title = auvoraString(R.string.dual_earbud_title),
                onBackClick = onBackClick,
            )
        }

        // Bluetooth / Stereo Headset Connection Status Card (no Device Speaker selection or warning banner)
        item {
            val statusColor = when {
                isHeadsetConnected && (route.isStereoReliable || externalDevice?.isStereoSupported == true) -> Color(0xFF22C55E)
                isHeadsetConnected -> Color(0xFFF59E0B)
                else -> cs.onSurfaceVariant
            }
            val connectedLabel = when {
                externalDevice != null -> "Connected: ${externalDevice.name}"
                route.isBluetoothConnected || route.isWiredConnected -> "Connected: ${route.outputName}"
                else -> "Disconnected: No earbuds detected"
            }
            val stereoLabel = when {
                !isHeadsetConnected -> "Connect Bluetooth or wired stereo earbuds"
                route.isStereoReliable || externalDevice?.isStereoSupported == true -> "Stereo Supported"
                else -> "Stereo Not Verified"
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.8.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .testTag("dual_audio_route_card"),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isHeadsetConnected) Icons.Filled.CheckCircle else Icons.Filled.Bluetooth,
                            contentDescription = stereoLabel,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = connectedLabel,
                            style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stereoLabel,
                            style = MaterialTheme.typography.bodySmall.copy(color = statusColor),
                            maxLines = 1,
                        )
                    }
                    IconButton(
                        onClick = onRefreshRoute,
                        modifier = Modifier.testTag("dual_refresh_devices_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Scan audio devices", tint = cs.primary)
                    }
                    IconButton(
                        onClick = { onSetDeviceInfoDialogVisible(true) },
                        modifier = Modifier.testTag("dual_device_info_button"),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = "Connection info", tint = cs.onSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // LEFT PLAYER (Blue Theme)
        item {
            DualSidePlayerCard(
                label = auvoraString(R.string.dual_left_player),
                earbudHint = "Left Earbud (L Channel)",
                sideState = state.left,
                accentColor = LeftAccent,
                gradientTop = LeftGradTop,
                gradientBottom = LeftGradBottom,
                testTagPrefix = "dual_left",
                onSelectAudio = { onOpenPicker(DualSide.LEFT) },
                onTogglePlayPause = { onTogglePlayPause(DualSide.LEFT) },
                onSeek = { onSeek(DualSide.LEFT, it) },
                onPrevious = { onPrevious(DualSide.LEFT) },
                onNext = { onNext(DualSide.LEFT) },
                onCycleRepeat = { onCycleRepeat(DualSide.LEFT) },
                onToggleShuffle = { onToggleShuffle(DualSide.LEFT) },
                onVolumeChange = { onVolumeChange(DualSide.LEFT, it) },
                onOpenQueue = { onOpenQueue(DualSide.LEFT) },
                onOpenPlaylists = { onOpenPlaylists(DualSide.LEFT) },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // RIGHT PLAYER (Orange/Yellow Theme)
        item {
            DualSidePlayerCard(
                label = auvoraString(R.string.dual_right_player),
                earbudHint = "Right Earbud (R Channel)",
                sideState = state.right,
                accentColor = RightAccent,
                gradientTop = RightGradTop,
                gradientBottom = RightGradBottom,
                testTagPrefix = "dual_right",
                onSelectAudio = { onOpenPicker(DualSide.RIGHT) },
                onTogglePlayPause = { onTogglePlayPause(DualSide.RIGHT) },
                onSeek = { onSeek(DualSide.RIGHT, it) },
                onPrevious = { onPrevious(DualSide.RIGHT) },
                onNext = { onNext(DualSide.RIGHT) },
                onCycleRepeat = { onCycleRepeat(DualSide.RIGHT) },
                onToggleShuffle = { onToggleShuffle(DualSide.RIGHT) },
                onVolumeChange = { onVolumeChange(DualSide.RIGHT, it) },
                onOpenQueue = { onOpenQueue(DualSide.RIGHT) },
                onOpenPlaylists = { onOpenPlaylists(DualSide.RIGHT) },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Stereo Channel Verification + Player Mode + Bluetooth Settings + Exit Dual Mode
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .testTag("dual_channel_test_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Channel Verification",
                            style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface, fontWeight = FontWeight.Bold),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRunLeftTest,
                            enabled = !state.isRunningChannelTest,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dual_left_test_button"),
                        ) {
                            Text("Left Test", maxLines = 1, style = MaterialTheme.typography.labelMedium.copy(color = LeftAccent, fontWeight = FontWeight.SemiBold))
                        }
                        OutlinedButton(
                            onClick = onRunRightTest,
                            enabled = !state.isRunningChannelTest,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dual_right_test_button"),
                        ) {
                            Text("Right Test", maxLines = 1, style = MaterialTheme.typography.labelMedium.copy(color = RightAccent, fontWeight = FontWeight.SemiBold))
                        }
                        OutlinedButton(
                            onClick = onRunSeparationTest,
                            enabled = !state.isRunningChannelTest,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dual_separation_test_button"),
                        ) {
                            Text("L/R Check", maxLines = 1, style = MaterialTheme.typography.labelMedium.copy(color = cs.primary, fontWeight = FontWeight.SemiBold))
                        }
                    }
                    state.channelTestStatus?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall.copy(color = cs.primary),
                            modifier = Modifier.testTag("dual_channel_test_status"),
                        )
                    }
                    Text(
                        text = "Software PCM routing sends Left and Right audio to strictly separate stereo channels. Physical earbud separation depends on your headset firmware.",
                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant, fontSize = 11.sp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom Actions: Bluetooth Settings + Mode Toggle + Exit Dual Mode
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ModeOptionButton(
                        label = auvoraString(R.string.dual_single_mode),
                        selected = !state.isDualModeEnabled,
                        accent = cs.primary,
                        onClick = { onSetDualMode(false) },
                        modifier = Modifier.weight(1f).testTag("dual_mode_single_button"),
                    )
                    ModeOptionButton(
                        label = auvoraString(R.string.dual_dual_mode),
                        selected = state.isDualModeEnabled,
                        accent = cs.primary,
                        onClick = { onSetDualMode(true) },
                        modifier = Modifier.weight(1f).testTag("dual_mode_dual_button"),
                    )
                }
                OutlinedButton(
                    onClick = openBluetoothSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dual_bluetooth_settings_button"),
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bluetooth Settings", color = cs.onSurface, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        onSetDualMode(false)
                        onBackClick()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dual_exit_mode_button"),
                ) {
                    Text(
                        text = auvoraString(R.string.dual_exit_mode),
                        color = cs.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    // Connection Info Dialog
    if (state.showDeviceInfoDialog) {
        AlertDialog(
            onDismissRequest = { onSetDeviceInfoDialogVisible(false) },
            containerColor = cs.surfaceContainerHigh,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text("Audio Output Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.outputDevices.isEmpty()) {
                        Text("No Bluetooth or wired stereo earbuds currently detected. Pair earbuds in Bluetooth Settings or plug in wired headphones, then tap Refresh.")
                    } else {
                        state.outputDevices.forEach { dev ->
                            val ch = if (dev.channelCounts.isEmpty()) "Auto" else dev.channelCounts.joinToString("/")
                            val sr = if (dev.sampleRates.isEmpty()) "Default" else dev.sampleRates.maxOrNull()?.let { "${it / 1000} kHz" } ?: "Default"
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.surfaceVariant)
                                    .padding(10.dp),
                            ) {
                                Text(dev.name, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                                Text("${dev.typeLabel} • ${if (dev.isStereoSupported) "Stereo Supported" else "Stereo Not Verified"}", style = MaterialTheme.typography.bodySmall)
                                Text("Channels: $ch • Max Rate: $sr", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        "Note: AUVORA inspects Android AudioManager outputs directly without requesting Bluetooth runtime permissions.",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { onSetDeviceInfoDialogVisible(false) }) {
                    Text("Close", color = cs.primary)
                }
            },
        )
    }

    // Track Picker Bottom Sheet
    state.pickerTargetSide?.let { targetSide ->
        ModalBottomSheet(
            onDismissRequest = { onOpenPicker(null) },
            containerColor = cs.surfaceContainerHigh,
            contentColor = cs.onSurface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            val sideAccent = if (targetSide == DualSide.LEFT) LeftAccent else RightAccent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Select Audio for ${if (targetSide == DualSide.LEFT) "Left" else "Right"} Earbud",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (allTracks.isEmpty()) {
                    Text(
                        text = "No local audio files found on your device. Grant audio permission and refresh Music library.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(allTracks, key = { "dual_pick_${it.id}" }) { track ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(cs.surfaceVariant)
                                    .clickable {
                                        onSelectTrack(targetSide, track, allTracks)
                                    }
                                    .padding(10.dp)
                                    .testTag("dual_pick_track_${track.id}"),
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
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${track.artistName} • ${formatDuration(track.durationSeconds)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                                        maxLines = 1,
                                    )
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Select", tint = sideAccent)
                            }
                        }
                    }
                }
            }
        }
    }

    // Queue Sheet per side
    state.queueSheetSide?.let { targetSide ->
        val sideState = if (targetSide == DualSide.LEFT) state.left else state.right
        ModalBottomSheet(
            onDismissRequest = { onOpenQueue(null) },
            containerColor = cs.surfaceContainerHigh,
            contentColor = cs.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "${if (targetSide == DualSide.LEFT) "Left" else "Right"} Up Next Queue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (sideState.queue.isEmpty()) {
                    Text(
                        "Queue is empty. Select a track or playlist for this earbud.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(sideState.queue, key = { "dual_q_${targetSide.name}_${it.id}" }) { tr ->
                            val isCurrent = sideState.selectedTrack?.id == tr.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) cs.primary.copy(alpha = 0.16f) else cs.surfaceVariant)
                                    .clickable {
                                        onSelectTrack(targetSide, tr, sideState.queue)
                                        onOpenQueue(null)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(tr.artistName, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant), maxLines = 1)
                                }
                                IconButton(onClick = { onRemoveFromQueue(targetSide, tr.id) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove from queue", tint = cs.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Playlist Picker Sheet per side
    state.playlistSheetSide?.let { targetSide ->
        ModalBottomSheet(
            onDismissRequest = { onOpenPlaylists(null) },
            containerColor = cs.surfaceContainerHigh,
            contentColor = cs.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Play Playlist on ${if (targetSide == DualSide.LEFT) "Left" else "Right"} Earbud",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (playlists.isEmpty()) {
                    Text(
                        "No playlists yet. Create a playlist in Music or Library first.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(playlists, key = { "dual_pl_${it.id}" }) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.surfaceVariant)
                                    .clickable { onSelectPlaylist(targetSide, pl) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = cs.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(pl.totalDurationLabel, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DualSidePlayerCard(
    label: String,
    earbudHint: String,
    sideState: DualSideState,
    accentColor: Color,
    gradientTop: Color,
    gradientBottom: Color,
    testTagPrefix: String,
    onSelectAudio: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenPlaylists: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = sideState.selectedTrack
    val duration = sideState.durationSeconds.coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(gradientTop, gradientBottom)))
            .border(1.1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .padding(16.dp)
            .testTag("${testTagPrefix}_panel"),
    ) {
        // Panel Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                    ),
                )
                Text(
                    text = earbudHint,
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.7f)),
                )
            }
            Surface(
                onClick = onSelectAudio,
                shape = RoundedCornerShape(50),
                color = accentColor.copy(alpha = 0.2f),
                modifier = Modifier
                    .border(0.8.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .testTag("${testTagPrefix}_select_audio"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = auvoraString(R.string.dual_select_audio),
                        style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Artwork + Title/Artist
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (track != null) {
                SonoraArtwork(
                    artwork = track.artwork,
                    contentDescription = track.title,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(64.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.2f))
                        .border(0.8.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Headphones, contentDescription = null, tint = accentColor, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "No track selected",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("${testTagPrefix}_track_title"),
                )
                Text(
                    text = track?.artistName ?: "Tap Select Audio to choose a song",
                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.76f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                sideState.statusNote?.let { note ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFFDE68A), fontSize = 10.sp),
                        maxLines = 2,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Seek Progress Bar
        Slider(
            value = sideState.positionSeconds.toFloat().coerceIn(0f, duration.toFloat()),
            onValueChange = { onSeek(it.toInt()) },
            valueRange = 0f..duration.toFloat(),
            enabled = track != null,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
            ),
            modifier = Modifier.fillMaxWidth().testTag("${testTagPrefix}_seek_slider"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(sideState.positionSeconds),
                style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.72f)),
            )
            Text(
                text = formatDuration(sideState.durationSeconds),
                style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.72f)),
            )
        }

        // Transport Controls Row (48dp touch targets)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("${testTagPrefix}_shuffle"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (sideState.isShuffleEnabled) accentColor else Color.White.copy(alpha = 0.65f),
                )
            }
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("${testTagPrefix}_prev"),
            ) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = accentColor,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("${testTagPrefix}_play_pause"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (sideState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (sideState.isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("${testTagPrefix}_next"),
            ) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(28.dp))
            }
            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("${testTagPrefix}_repeat"),
            ) {
                Icon(
                    imageVector = if (sideState.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "Repeat",
                    tint = if (sideState.repeatMode != RepeatMode.OFF) accentColor else Color.White.copy(alpha = 0.65f),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Independent Volume Control
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume", tint = accentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Slider(
                value = sideState.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                ),
                modifier = Modifier.weight(1f).testTag("${testTagPrefix}_volume_slider"),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${(sideState.volume * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.width(34.dp),
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(modifier = Modifier.height(10.dp))

        // Up Next & Playlist Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onOpenQueue,
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.2f),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .border(0.75.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .testTag("${testTagPrefix}_up_next_button"),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(auvoraString(R.string.dual_up_next), style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                }
            }
            Surface(
                onClick = onOpenPlaylists,
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                    .testTag("${testTagPrefix}_playlist_button"),
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(auvoraString(R.string.dual_playlist), style = MaterialTheme.typography.labelMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun ModeOptionButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent else cs.surfaceVariant,
        modifier = modifier
            .height(48.dp)
            .border(
                width = if (selected) 1.2.dp else 0.75.dp,
                color = if (selected) accent else cs.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else cs.onSurface,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}
