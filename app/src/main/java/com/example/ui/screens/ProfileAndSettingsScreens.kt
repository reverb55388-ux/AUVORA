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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.MediaPermissions
import com.example.R
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.AudioQuality
import com.example.model.UserSettings
import com.example.state.SonoraUiState
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraBrandTopBar
import com.example.ui.components.SonoraMoreMenuCallbacks
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.auvoraString

import androidx.compose.material.icons.filled.VideoLibrary

@Composable
fun ProfileScreen(
    state: SonoraUiState,
    localVideoCount: Int,
    bottomPadding: Dp,
    onSearchClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLocalVideos: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenAbout: () -> Unit,
    onToggleAmbientGlow: (Boolean) -> Unit = {},
    moreMenuCallbacks: SonoraMoreMenuCallbacks? = null,
    onOpenTheme: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.18f, alpha = 0.28f)
            .testTag("profile_screen"),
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

        // Profile Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(0.75.dp, cs.outline, RoundedCornerShape(24.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(cs.primary.copy(alpha = 0.18f), cs.surfaceVariant)
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SonoraArtwork(
                                artwork = ArtworkRef(R.drawable.img_auvora_logo, ArtworkPreset.GLASS_ORB),
                                contentDescription = "AUVORA Logo",
                                cornerRadius = 36.dp,
                                modifier = Modifier.size(68.dp),
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Your Device Library", style = MaterialTheme.typography.titleLarge.copy(color = cs.onSurface))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Filled.Verified, contentDescription = "Offline Local Media", tint = cs.primary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text("Offline Local Media", style = MaterialTheme.typography.bodyMedium.copy(color = cs.primary))
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Your Sound. Your Screen. • ${state.settings.audioQuality.badge}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ProfileStatPill("${state.localTracks.size}", "Tracks")
                            ProfileStatPill("$localVideoCount", "Videos")
                            ProfileStatPill("${state.favoriteTrackIds.size}", "Favorites")
                            ProfileStatPill("${state.playlists.size}", "Playlists")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Quick Collection Navigation Cards
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(auvoraString(R.string.profile_your_activity), style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))
                ProfileMenuRow(
                    icon = Icons.Filled.Favorite,
                    iconTint = cs.primary,
                    title = auvoraString(R.string.profile_favorites),
                    subtitle = "${state.favoriteTrackIds.size} tracks • ${state.favoriteAlbumIds.size} albums",
                    onClick = onOpenFavorites,
                    modifier = Modifier.testTag("profile_favorites_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.History,
                    iconTint = cs.secondary,
                    title = auvoraString(R.string.profile_history),
                    subtitle = "${state.history.size} recent tracks & sessions",
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("profile_history_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.DownloadDone,
                    iconTint = SuccessMint,
                    title = auvoraString(R.string.profile_downloads),
                    subtitle = "${state.downloadedTrackIds.size} tracks • ${state.downloadedEpisodeIds.size} episodes offline",
                    onClick = onOpenDownloads,
                    modifier = Modifier.testTag("profile_downloads_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.VideoLibrary,
                    iconTint = cs.primary,
                    title = auvoraString(R.string.profile_local_videos),
                    subtitle = "$localVideoCount device videos • folders & resume history",
                    onClick = onOpenLocalVideos,
                    modifier = Modifier.testTag("profile_videos_row"),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Audio & App Controls
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(auvoraString(R.string.profile_sound_preferences), style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))
                ProfileMenuRow(
                    icon = Icons.Filled.GraphicEq,
                    iconTint = cs.secondary,
                    title = auvoraString(R.string.profile_equalizer),
                    subtitle = state.selectedEqPreset.label,
                    onClick = onOpenEqualizer,
                    modifier = Modifier.testTag("profile_eq_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.Nightlight,
                    iconTint = cs.secondary,
                    title = auvoraString(R.string.profile_sleep_timer),
                    subtitle = state.sleepTimerOption.label,
                    onClick = onOpenSleepTimer,
                    modifier = Modifier.testTag("profile_sleep_timer_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.Palette,
                    iconTint = cs.primary,
                    title = auvoraString(R.string.menu_theme),
                    subtitle = "${state.settings.appearanceMode.label} • ${state.settings.mediaViewStyle.label} • ${state.settings.accentPalette.label}",
                    onClick = {
                        if (onOpenTheme != null) onOpenTheme()
                        else onToggleAmbientGlow(!state.settings.ambientGlowEnabled)
                    },
                    modifier = Modifier.testTag("profile_theme_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.Settings,
                    iconTint = cs.onSurface,
                    title = auvoraString(R.string.menu_settings),
                    subtitle = "Audio quality, crossfade, downloads & glow",
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_row"),
                )
                ProfileMenuRow(
                    icon = Icons.Filled.Info,
                    iconTint = cs.secondary,
                    title = auvoraString(R.string.menu_about),
                    subtitle = "${auvoraString(R.string.brand_tagline)} • v2.4.0",
                    onClick = onOpenAbout,
                    modifier = Modifier.testTag("profile_about_row"),
                )
            }
        }
    }
}

@Composable
private fun ProfileStatPill(value: String, label: String) {
    val cs = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = cs.onSurface))
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun SettingsScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onSelectQuality: (AudioQuality) -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onClearHistory: () -> Unit,
    onShowBanner: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDualEarbudPlayer: () -> Unit = {},
    onOpenVideoPlayerSettings: () -> Unit = {},
    onOpenTheme: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
    onOpenHiddenFiles: () -> Unit = {},
    onOpenNetworkStream: () -> Unit = {},
    onRestoreArtist: (String) -> Unit = {},
    onRestoreAllHiddenArtists: () -> Unit = {},
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val s = state.settings
    var showHiddenArtistsDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = s.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.2f)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
    ) {
        item {
            SonoraSubTopBar(title = auvoraString(R.string.menu_settings), onBackClick = onBackClick)
        }

        // Secret Feature & Personalization Quick Links
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Appearance & Audio Features", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))

                Surface(
                    onClick = onOpenDualEarbudPlayer,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.85.dp, cs.primary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_dual_earbud_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(auvoraString(R.string.settings_dual_earbud), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(
                                auvoraString(R.string.settings_dual_earbud_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.primary)
                    }
                }

                Surface(
                    onClick = onOpenVideoPlayerSettings,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_video_player_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = cs.primary, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Video Player Settings", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(
                                "Speed, aspect ratio, gestures, subtitles, HDR & PiP",
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }

                Surface(
                    onClick = onOpenTheme,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_theme_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(auvoraString(R.string.settings_theme_title), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(
                                "${s.appearanceMode.label} • ${s.mediaViewStyle.label} • ${s.accentPalette.label}",
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }

                Surface(
                    onClick = onOpenLanguage,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_language_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(auvoraString(R.string.menu_language), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(
                                auvoraString(R.string.menu_language_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }

                Surface(
                    onClick = onOpenHiddenFiles,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_hidden_files_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(auvoraString(R.string.menu_hidden_files), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(
                                auvoraString(R.string.menu_hidden_files_desc),
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }

                Surface(
                    onClick = onOpenNetworkStream,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_network_stream_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = cs.primary, modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Network Play", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(
                                "Direct http/https links & local SMB, FTP, DLNA shares",
                                style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Streaming Quality
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.HighQuality, contentDescription = null, tint = cs.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(auvoraString(R.string.settings_audio_quality), style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))
                }
                AudioQuality.entries.forEach { q ->
                    val selected = s.audioQuality == q
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) cs.primary.copy(alpha = 0.16f) else cs.surfaceVariant)
                            .border(0.75.dp, if (selected) cs.primary else cs.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .clickable { onSelectQuality(q) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(q.label, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(q.detail, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (selected) cs.primary else cs.outlineVariant)
                                .border(2.dp, if (selected) cs.primary else cs.outline, CircleShape)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Playback Controls
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Playback", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Crossfade", style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text("${s.crossfadeSeconds}s", style = MaterialTheme.typography.labelLarge.copy(color = cs.primary))
                        }
                        Slider(
                            value = s.crossfadeSeconds.toFloat(),
                            onValueChange = { val sec = it.toInt(); onUpdateSettings { prev -> prev.copy(crossfadeSeconds = sec) } },
                            valueRange = 0f..12f,
                            colors = SliderDefaults.colors(
                                thumbColor = cs.primary,
                                activeTrackColor = cs.primary,
                                inactiveTrackColor = cs.outlineVariant,
                            ),
                        )
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.4f))
                        SettingsToggleRow(
                            title = "Gapless Playback",
                            subtitle = "Seamless transitions across concept albums",
                            checked = s.gaplessPlayback,
                            onCheckedChange = { onUpdateSettings { prev -> prev.copy(gaplessPlayback = it) } },
                        )
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.4f))
                        SettingsToggleRow(
                            title = "Spatial Audio Stage",
                            subtitle = "Widen stereo image for headphones",
                            checked = s.spatialAudio,
                            onCheckedChange = { onUpdateSettings { prev -> prev.copy(spatialAudio = it) } },
                        )
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.4f))
                        SettingsToggleRow(
                            title = "Normalize Volume",
                            subtitle = "Consistent loudness across tracks",
                            checked = s.normalizeVolume,
                            onCheckedChange = { onUpdateSettings { prev -> prev.copy(normalizeVolume = it) } },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Interface, Downloads & Notifications
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Experience & Storage", style = MaterialTheme.typography.titleMedium.copy(color = cs.onBackground))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsToggleRow(
                            title = "Ambient Purple Glow",
                            subtitle = "Dynamic violet radial aura behind artwork",
                            checked = s.ambientGlowEnabled,
                            onCheckedChange = { onUpdateSettings { prev -> prev.copy(ambientGlowEnabled = it) } },
                        )
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.4f))
                        SettingsToggleRow(
                            title = "Download Over Wi-Fi Only",
                            subtitle = "Save cellular data for lossless albums",
                            checked = s.wifiOnlyDownloads,
                            onCheckedChange = { onUpdateSettings { prev -> prev.copy(wifiOnlyDownloads = it) } },
                        )
                        HorizontalDivider(color = cs.outline.copy(alpha = 0.4f))
                        SettingsToggleRow(
                            title = "New Release Alerts",
                            subtitle = "Notify when followed artists drop music",
                            checked = s.releaseNotifications,
                            onCheckedChange = { onUpdateSettings { prev -> prev.copy(releaseNotifications = it) } },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Storage & App Management (individual LazyColumn items for reliable scrolling & accessibility)
        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                onClick = { onClearHistory() },
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .testTag("settings_clear_history_row"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(auvoraString(R.string.settings_clear_history), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                    Text("Reset", style = MaterialTheme.typography.labelMedium.copy(color = cs.primary))
                }
            }
        }

        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                onClick = { showHiddenArtistsDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .testTag("settings_hidden_artists_row"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(auvoraString(R.string.settings_hidden_artists), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                        Text(
                            text = if (state.hiddenArtists.isEmpty()) "No hidden artists"
                            else "${state.hiddenArtists.size} hidden • Tap to restore",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.primary)
                }
            }
        }

        item {
            val cs = MaterialTheme.colorScheme
            Surface(
                onClick = { MediaPermissions.openAppPermissionSettings(context) },
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .testTag("settings_media_permissions_row"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(auvoraString(R.string.settings_media_permissions), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                        Text("Manage Android audio & video access", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.primary)
                }
            }
        }

        item {
            val cs = MaterialTheme.colorScheme
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                Surface(
                    onClick = onOpenAbout,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("settings_about_row"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(auvoraString(R.string.menu_about), style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                            Text(auvoraString(R.string.brand_tagline), style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.primary)
                    }
                }
                Text(
                    text = "AUVORA • Your Sound. Your Screen. • v2.4.0",
                    style = MaterialTheme.typography.labelSmall.copy(color = cs.onSurfaceVariant),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }

    if (showHiddenArtistsDialog) {
        HiddenArtistsDialog(
            hiddenArtists = state.hiddenArtists,
            onRestoreArtist = onRestoreArtist,
            onRestoreAll = {
                onRestoreAllHiddenArtists()
                showHiddenArtistsDialog = false
            },
            onDismiss = { showHiddenArtistsDialog = false },
        )
    }
}

@Composable
fun AboutAuvoraScreen(
    ambientGlowEnabled: Boolean,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = ambientGlowEnabled, centerFractionY = 0.22f, alpha = 0.34f)
            .testTag("about_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 24.dp),
    ) {
        item {
            SonoraSubTopBar(title = "About AUVORA", onBackClick = onBackClick)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(108.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.4.dp, cs.primary.copy(alpha = 0.7f), RoundedCornerShape(28.dp)),
                ) {
                    SonoraArtwork(
                        artwork = ArtworkRef(R.drawable.img_auvora_logo, ArtworkPreset.VELVET_PETALS),
                        contentDescription = "AUVORA Logo",
                        cornerRadius = 28.dp,
                        showBorder = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("AUVORA", style = MaterialTheme.typography.displayLarge.copy(color = cs.onBackground))
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Your Sound. Your Screen.",
                    style = MaterialTheme.typography.titleMedium.copy(color = cs.primary),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Version 2.4.0 • Spatial Audio & Local Video Edition",
                    style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                )
            }
        }
        item {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AboutFeatureCard(
                    icon = Icons.Filled.MusicNote,
                    title = "Local Music Player",
                    description = "Automatic MediaStore scanning for audio files on your phone, custom playlists, favorites, history, playback speed, and 5-band Equalizer.",
                )
                AboutFeatureCard(
                    icon = Icons.Filled.VideoLibrary,
                    title = "Local 4K Video Player",
                    description = "Automatic device MediaStore discovery, folder organization, subtitle & audio track switching, gesture brightness/volume, and position resume.",
                )
                AboutFeatureCard(
                    icon = Icons.Filled.Lock,
                    title = "Device-First Privacy",
                    description = "Your local music and video files stay strictly on your phone. AUVORA never uploads or duplicates personal media.",
                )
            }
        }
    }
}

@Composable
private fun AboutFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.linearGradient(listOf(cs.primary.copy(alpha = 0.14f), cs.surfaceVariant))
                )
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(cs.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                Spacer(modifier = Modifier.height(4.dp))
                Text(description, style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant))
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                uncheckedThumbColor = cs.onSurfaceVariant,
                uncheckedTrackColor = cs.outlineVariant,
            ),
        )
    }
}
