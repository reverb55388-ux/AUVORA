package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MediaKind
import com.example.model.RepeatMode
import com.example.model.SleepTimerOption
import com.example.state.SonoraUiState
import com.example.state.formatDuration
import com.example.state.formatSpeedLabel
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.LiveCrimson

@Composable
fun PlayerScreen(
    state: SonoraUiState,
    onCollapse: () -> Unit,
    onCastClick: () -> Unit,
    onMoreClick: () -> Unit,
    onArtistClick: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onSeek: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onEqualizerClick: () -> Unit,
    onHiFiClick: () -> Unit,
    onQueueClick: () -> Unit,
    onCycleSpeed: () -> Unit = {},
    onRetryPlayback: () -> Unit = {},
    onDismissPlaybackError: () -> Unit = {},
    onSleepTimerClick: () -> Unit = {},
    onSetAbA: () -> Unit = {},
    onSetAbB: () -> Unit = {},
    onClearAbRepeat: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val track = state.currentTrack
    if (track == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("No music files found.", style = MaterialTheme.typography.titleLarge.copy(color = cs.onBackground))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Add music files to your phone and select a track to play.",
                style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
                onClick = onCollapse,
                shape = RoundedCornerShape(50),
                color = cs.primary,
            ) {
                Text(
                    "Go Back",
                    style = MaterialTheme.typography.labelLarge.copy(color = cs.onPrimary),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
        return
    }
    val isFavorite = track.id in state.favoriteTrackIds
    val duration = track.durationSeconds.coerceAtLeast(1)

    var isScrubbing by remember(track.id) { mutableStateOf(false) }
    var scrubValue by remember(track.id) { mutableFloatStateOf(state.positionSeconds.toFloat()) }
    val displayPos = if (isScrubbing) scrubValue.toInt() else state.positionSeconds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.34f, alpha = 0.44f)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
            .testTag("player_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header: Down Chevron | Cast + More
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.testTag("player_collapse_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_collapse),
                    tint = cs.onBackground,
                    modifier = Modifier.size(30.dp),
                )
            }

            if (track.kind == MediaKind.LIVE_STREAM) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LiveCrimson.copy(alpha = 0.2f))
                        .border(0.75.dp, LiveCrimson, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "LIVE STREAM",
                        style = MaterialTheme.typography.labelSmall.copy(color = LiveCrimson, fontWeight = FontWeight.Bold),
                    )
                }
            } else if (track.isLocalFile) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(cs.primary.copy(alpha = 0.16f))
                        .border(0.75.dp, cs.primary.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "ON DEVICE",
                        style = MaterialTheme.typography.labelSmall.copy(color = cs.primary, fontWeight = FontWeight.Bold),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSleepTimerClick,
                    modifier = Modifier.testTag("player_sleep_timer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Nightlight,
                        contentDescription = "Sleep Timer",
                        tint = if (state.sleepTimerOption != SleepTimerOption.OFF) cs.primary else cs.onBackground,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onCastClick,
                    modifier = Modifier.testTag("player_cast_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cast,
                        contentDescription = stringResource(R.string.cd_cast),
                        tint = cs.onBackground,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.testTag("player_more_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = cs.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(horizontal = 26.dp),
        ) {
            state.playbackErrorMessage?.let { errMsg ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF2B1020),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        .testTag("audio_playback_error_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Playback error",
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Cannot Play Audio",
                                style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFECACA)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            androidx.compose.material3.TextButton(onClick = onDismissPlaybackError) {
                                Text("Dismiss", color = Color(0xFFE9D5FF))
                            }
                            androidx.compose.material3.TextButton(onClick = onRetryPlayback) {
                                Text("Retry", color = cs.primary)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Hero Artwork matching Screen 3
            SonoraArtwork(
                artwork = track.artwork,
                contentDescription = track.title,
                cornerRadius = 26.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )

            Spacer(modifier = Modifier.height(26.dp))

            // Track Title + Artist + Purple Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium.copy(color = cs.onBackground),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onArtistClick(track.artistId) },
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("player_favorite_button"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (isFavorite) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Scrubber + Timecodes (1:42 / 4:16)
            Slider(
                value = displayPos.toFloat().coerceIn(0f, duration.toFloat()),
                onValueChange = {
                    isScrubbing = true
                    scrubValue = it
                },
                onValueChangeFinished = {
                    isScrubbing = false
                    onSeek(scrubValue.toInt())
                },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = cs.primary,
                    activeTrackColor = cs.primary,
                    inactiveTrackColor = cs.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_scrubber"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDuration(displayPos),
                    style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurfaceVariant),
                )
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurfaceVariant.copy(alpha = 0.78f)),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Playback Controls Row: Shuffle | Prev | High-Contrast Circle Play/Pause | Next | Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("player_shuffle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        tint = if (state.isShuffleEnabled) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(23.dp),
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.testTag("player_prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous),
                        tint = cs.onBackground,
                        modifier = Modifier.size(34.dp),
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = cs.onBackground,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .size(70.dp)
                        .testTag("player_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = cs.background,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("player_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = cs.onBackground,
                        modifier = Modifier.size(34.dp),
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("player_repeat_button"),
                ) {
                    Icon(
                        imageVector = if (state.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = stringResource(R.string.cd_repeat),
                        tint = if (state.repeatMode != RepeatMode.OFF) cs.primary else cs.onSurfaceVariant,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Bottom Utility Dock: Equalizer | Speed | Hi-Fi Pill | Queue
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceVariant.copy(alpha = 0.9f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, cs.outline.copy(alpha = 0.7f), RoundedCornerShape(20.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onEqualizerClick,
                        modifier = Modifier.testTag("player_eq_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = stringResource(R.string.cd_equalizer),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onCycleSpeed,
                            shape = RoundedCornerShape(50),
                            color = cs.secondaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .border(0.75.dp, cs.outline, RoundedCornerShape(50))
                                .testTag("player_speed_button"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = formatSpeedLabel(state.audioPlaybackSpeed),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = cs.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }

                        Surface(
                            onClick = onHiFiClick,
                            shape = RoundedCornerShape(50),
                            color = cs.secondaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .border(0.75.dp, cs.primary.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .testTag("player_hifi_badge"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = state.settings.audioQuality.badge,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = cs.primary,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onQueueClick,
                        modifier = Modifier.testTag("player_queue_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = stringResource(R.string.cd_queue),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // A-B Repeat Loop Bar
            val hasAb = state.abRepeatStartSec != null || state.abRepeatEndSec != null
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (hasAb) cs.primary.copy(alpha = 0.14f) else cs.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 0.75.dp,
                        color = if (hasAb) cs.primary.copy(alpha = 0.55f) else cs.outline.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .testTag("player_ab_repeat_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "A–B Loop",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (hasAb) cs.primary else cs.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Surface(
                        onClick = onSetAbA,
                        shape = RoundedCornerShape(50),
                        color = if (state.abRepeatStartSec != null) cs.primary.copy(alpha = 0.25f) else cs.secondaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .testTag("player_ab_set_a_button"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = state.abRepeatStartSec?.let { "A ${formatDuration(it)}" } ?: "Set A",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (state.abRepeatStartSec != null) cs.primary else cs.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                    Surface(
                        onClick = onSetAbB,
                        shape = RoundedCornerShape(50),
                        color = if (state.abRepeatEndSec != null) cs.primary.copy(alpha = 0.25f) else cs.secondaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .testTag("player_ab_set_b_button"),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = state.abRepeatEndSec?.let { "B ${formatDuration(it)}" } ?: "Set B",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (state.abRepeatEndSec != null) cs.primary else cs.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                    if (hasAb) {
                        Surface(
                            onClick = onClearAbRepeat,
                            shape = RoundedCornerShape(50),
                            color = cs.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .testTag("player_ab_clear_button"),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurfaceVariant),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
