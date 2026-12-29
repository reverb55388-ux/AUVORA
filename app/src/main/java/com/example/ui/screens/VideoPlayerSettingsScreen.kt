package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.HdrOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.VideoCapabilities
import com.example.model.SUPPORTED_SEEK_DURATIONS_SEC
import com.example.model.SUPPORTED_VIDEO_SPEEDS
import com.example.model.SubtitleColorOption
import com.example.model.SubtitlePositionOption
import com.example.model.SubtitleSizeOption
import com.example.model.VideoPlayerSettings
import com.example.model.VideoResizeMode
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraSubTopBar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoPlayerSettingsScreen(
    settings: VideoPlayerSettings,
    bottomPadding: Dp,
    onUpdateSettings: ((VideoPlayerSettings) -> VideoPlayerSettings) -> Unit,
    onBackClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val hdrInfo = remember(context, view) { VideoCapabilities.inspectHdrCapabilities(context, view) }

    BackHandler { onBackClick() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07040E))
            .testTag("video_player_settings_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 28.dp),
    ) {
        item {
            SonoraSubTopBar(
                title = "Video Player Settings",
                onBackClick = onBackClick,
            )
        }

        // HDR Display & Codec Capabilities
        item {
            SettingsCard(
                title = "Display & HDR Support",
                icon = Icons.Filled.HdrOn,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hdrInfo.displaySupportsHdr) Color(0xFF4C1D95).copy(alpha = 0.45f) else cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            0.75.dp,
                            if (hdrInfo.displaySupportsHdr) Color(0xFFA78BFA) else cs.outline.copy(alpha = 0.5f),
                            RoundedCornerShape(12.dp),
                        )
                        .testTag("video_settings_hdr_status"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = hdrInfo.statusSummary,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = if (hdrInfo.displaySupportsHdr) Color(0xFFDDD6FE) else cs.onSurface,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "Display HDR: ${if (hdrInfo.supportedHdrTypes.isEmpty()) "None reported (SDR)" else hdrInfo.supportedHdrTypes.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                        Text(
                            text = "Hardware Decoders: ${if (hdrInfo.hardwareHdrDecoders.isEmpty()) "Standard SDR / Software" else hdrInfo.hardwareHdrDecoders.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                    }
                }
            }
        }

        // Playback Defaults
        item {
            SettingsCard(
                title = "Playback & Screen",
                icon = Icons.Filled.Speed,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Default Playback Speed",
                    style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SUPPORTED_VIDEO_SPEEDS.forEach { sp ->
                        SonoraFilterPill(
                            label = "${sp}x",
                            selected = settings.defaultSpeed == sp,
                            onClick = { onUpdateSettings { it.copy(defaultSpeed = sp) } },
                            modifier = Modifier.testTag("video_settings_speed_$sp"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AspectRatio, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Default Aspect Ratio", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoResizeMode.entries.forEach { mode ->
                        SonoraFilterPill(
                            label = mode.label,
                            selected = settings.defaultAspectRatio == mode,
                            onClick = { onUpdateSettings { it.copy(defaultAspectRatio = mode) } },
                            modifier = Modifier.testTag("video_settings_aspect_${mode.name}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Seek Duration (Rewind / Forward)",
                    style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SUPPORTED_SEEK_DURATIONS_SEC.forEach { sec ->
                        SonoraFilterPill(
                            label = "${sec}s",
                            selected = settings.seekDurationSeconds == sec,
                            onClick = { onUpdateSettings { it.copy(seekDurationSeconds = sec) } },
                            modifier = Modifier.testTag("video_settings_seek_$sec"),
                        )
                    }
                }

                HorizontalDivider(color = cs.outline.copy(alpha = 0.35f))

                VideoSettingToggle(
                    title = "Resume Playback",
                    subtitle = "Continue videos from your last saved position",
                    checked = settings.resumePlaybackEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(resumePlaybackEnabled = v) } },
                    testTag = "video_settings_resume_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Keep Screen On",
                    subtitle = "Prevent display sleep while watching videos",
                    checked = settings.keepScreenOn,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenOn = v) } },
                    testTag = "video_settings_keep_screen_on_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Auto Rotation",
                    subtitle = "Allow sensor-based portrait/landscape rotation",
                    checked = settings.autoRotationEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoRotationEnabled = v) } },
                    testTag = "video_settings_auto_rotation_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Picture-in-Picture (PiP)",
                    subtitle = "Allow shrinking video into a floating PiP window",
                    checked = settings.pipEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(pipEnabled = v) } },
                    testTag = "video_settings_pip_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Background Playback Option",
                    subtitle = "Show Play-as-Audio handoff to background service",
                    checked = settings.backgroundPlaybackEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundPlaybackEnabled = v) } },
                    testTag = "video_settings_background_toggle",
                )
            }
        }

        // Gestures
        item {
            SettingsCard(
                title = "Touch Gestures",
                icon = Icons.Filled.TouchApp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                VideoSettingToggle(
                    title = "Gesture Controls",
                    subtitle = "Enable touch gestures on the video canvas",
                    checked = settings.gesturesEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(gesturesEnabled = v) } },
                    testTag = "video_settings_gestures_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Double-Tap to Seek",
                    subtitle = "Double-tap left/right side to jump ${settings.seekDurationSeconds}s",
                    checked = settings.doubleTapSeekEnabled,
                    enabled = settings.gesturesEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapSeekEnabled = v) } },
                    testTag = "video_settings_double_tap_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Brightness Gesture",
                    subtitle = "Swipe vertically on left side for screen brightness",
                    checked = settings.brightnessGestureEnabled,
                    enabled = settings.gesturesEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(brightnessGestureEnabled = v) } },
                    testTag = "video_settings_brightness_gesture_toggle",
                )
                HorizontalDivider(color = cs.outline.copy(alpha = 0.3f))
                VideoSettingToggle(
                    title = "Volume Gesture",
                    subtitle = "Swipe vertically on right side for media volume",
                    checked = settings.volumeGestureEnabled,
                    enabled = settings.gesturesEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(volumeGestureEnabled = v) } },
                    testTag = "video_settings_volume_gesture_toggle",
                )
            }
        }

        // Subtitles Default
        item {
            SettingsCard(
                title = "Subtitle Defaults (CC)",
                icon = Icons.Filled.Subtitles,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                // Live preview box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, Color(0xFF7C3AED).copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                ) {
                    val previewSp = when (settings.subtitleSize) {
                        SubtitleSizeOption.SMALL -> 13.sp
                        SubtitleSizeOption.MEDIUM -> 16.sp
                        SubtitleSizeOption.LARGE -> 19.sp
                        SubtitleSizeOption.EXTRA_LARGE -> 23.sp
                    }
                    Text(
                        text = "Sample AUVORA Subtitle • ${settings.subtitlePosition.label}",
                        color = Color(settings.subtitleColor.argb),
                        fontSize = previewSp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                    )
                }

                Text("Subtitle Size", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleSizeOption.entries.forEach { size ->
                        SonoraFilterPill(
                            label = size.label,
                            selected = settings.subtitleSize == size,
                            onClick = { onUpdateSettings { it.copy(subtitleSize = size) } },
                            modifier = Modifier.testTag("video_settings_sub_size_${size.name}"),
                        )
                    }
                }

                Text("Subtitle Color", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleColorOption.entries.forEach { color ->
                        SonoraFilterPill(
                            label = color.label,
                            selected = settings.subtitleColor == color,
                            onClick = { onUpdateSettings { it.copy(subtitleColor = color) } },
                            modifier = Modifier.testTag("video_settings_sub_color_${color.name}"),
                        )
                    }
                }

                Text("Subtitle Position", style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurface))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitlePositionOption.entries.forEach { pos ->
                        SonoraFilterPill(
                            label = pos.label,
                            selected = settings.subtitlePosition == pos,
                            onClick = { onUpdateSettings { it.copy(subtitlePosition = pos) } },
                            modifier = Modifier.testTag("video_settings_sub_pos_${pos.name}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF140D24),
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, Color(0xFF7C3AED).copy(alpha = 0.42f), RoundedCornerShape(18.dp)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface, fontWeight = FontWeight.Bold),
                )
            }
            content()
        }
    }
}

@Composable
private fun VideoSettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = if (enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.6f),
                ),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = cs.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.55f),
                ),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF7C3AED),
                uncheckedThumbColor = cs.onSurfaceVariant,
                uncheckedTrackColor = cs.outlineVariant,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
