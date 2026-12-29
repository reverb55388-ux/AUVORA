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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PodcastEpisode
import com.example.state.SonoraUiState
import com.example.state.formatDuration
import com.example.state.formatSpeedLabel
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.SuccessMint

@Composable
fun PodcastDetailScreen(
    episodeId: String,
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onPlayEpisode: (PodcastEpisode, Int?) -> Unit,
    onToggleFavoriteEpisode: () -> Unit,
    onToggleDownloadEpisode: () -> Unit,
    onSelectOtherEpisode: (String) -> Unit,
    onShareEpisode: (PodcastEpisode) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val episode = state.podcastEpisodes.firstOrNull { it.id == episodeId }
    val show = episode?.let { ep -> state.podcastShows.firstOrNull { it.id == ep.showId } }
    if (episode == null || show == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .testTag("podcast_detail_screen"),
        ) {
            SonoraSubTopBar(title = "Podcasts", onBackClick = onBackClick)
            com.example.ui.components.SonoraEmptyState(
                icon = Icons.Filled.PlayArrow,
                title = "No music files found.",
                subtitle = "Local podcast audio files stored on your phone will appear here after scanning.",
            )
        }
        return
    }
    val moreEpisodes = state.podcastEpisodes.filter { it.id != episode.id }
    val isFav = episode.id in state.favoriteEpisodeIds
    val isDownloaded = episode.id in state.downloadedEpisodeIds
    val savedResumeSec = state.podcastPositionsSec[episode.id] ?: 0
    val speedOptions = remember { listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f) }

    var selectedTab by remember(episode.id) { mutableIntStateOf(0) }
    val tabs = listOf("About", "Chapters", "More Episodes")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.24f, alpha = 0.34f)
            .testTag("podcast_detail_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(
                onBackClick = onBackClick,
                isFavorite = isFav,
                onFavoriteClick = onToggleFavoriteEpisode,
                onMoreClick = { onShareEpisode(episode) },
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp),
            ) {
                // Square Podcast Artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 6.dp)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(0.75.dp, cs.outline, RoundedCornerShape(24.dp)),
                ) {
                    SonoraArtwork(
                        artwork = episode.artwork,
                        contentDescription = show.title,
                        cornerRadius = 24.dp,
                        showBorder = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.78f),
                                    0.58f to Color.Transparent,
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(18.dp),
                    ) {
                        Text(
                            text = show.title.replace(" ", "\n"),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 23.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = show.subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.85f)),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.headlineMedium.copy(color = cs.onBackground),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${episode.showTitle} • ${episode.durationMinutes} min",
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = episode.description,
                    style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant),
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Play / Resume Episode + Restart + Download Circle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraPrimaryPillButton(
                        text = if (savedResumeSec > 5) "Resume ${formatDuration(savedResumeSec)}" else "Play Episode",
                        icon = Icons.Filled.PlayArrow,
                        onClick = { onPlayEpisode(episode, null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("podcast_play_episode_button"),
                    )
                    if (savedResumeSec > 5) {
                        Surface(
                            onClick = { onPlayEpisode(episode, 0) },
                            shape = CircleShape,
                            color = cs.surfaceContainerHighest,
                            modifier = Modifier
                                .size(48.dp)
                                .border(0.75.dp, cs.outline, CircleShape)
                                .testTag("podcast_restart_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = "Restart episode",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onToggleDownloadEpisode,
                        shape = CircleShape,
                        color = cs.surfaceContainerHighest,
                        modifier = Modifier
                            .size(48.dp)
                            .border(
                                0.75.dp,
                                if (isDownloaded) SuccessMint.copy(alpha = 0.6f) else cs.outline,
                                CircleShape,
                            )
                            .testTag("podcast_download_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = stringResource(R.string.cd_download),
                                tint = if (isDownloaded) SuccessMint else cs.onSurface,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Playback Speed Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Speed",
                        style = MaterialTheme.typography.labelLarge.copy(color = cs.onSurfaceVariant),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(speedOptions) { speed ->
                            val label = formatSpeedLabel(speed)
                            val isSelected = kotlin.math.abs(state.audioPlaybackSpeed - speed) < 0.05f
                            SonoraFilterPill(
                                label = label,
                                selected = isSelected,
                                onClick = { onSelectPlaybackSpeed(speed) },
                                modifier = Modifier.testTag("podcast_speed_$label"),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Segmented Underline Tabs: About | Chapters | More Episodes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { selectedTab = idx }
                                .padding(vertical = 6.dp)
                                .testTag("podcast_tab_$idx"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = if (selected) cs.onBackground else cs.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 36.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(cs.primary)
                            )
                        }
                    }
                }
                HorizontalDivider(color = cs.outline.copy(alpha = 0.45f))
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            onClick = { selectedTab = 2 },
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, cs.outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SonoraArtwork(
                                    artwork = show.artwork,
                                    contentDescription = show.title,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.size(54.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(show.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface))
                                    Text("${show.episodeCount} episodes", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = cs.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Hosted by ${show.host}", style = MaterialTheme.typography.titleSmall.copy(color = cs.primary))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(show.description, style = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant))
                            }
                        }
                    }
                }
            }

            1 -> {
                items(episode.chapters, key = { it.id }) { chapter ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surfaceVariant)
                            .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .clickable { onPlayEpisode(episode, chapter.startSeconds) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chapter.durationLabel,
                            style = MaterialTheme.typography.labelLarge.copy(color = cs.primary),
                            modifier = Modifier.width(56.dp),
                        )
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play chapter", tint = cs.onSurface, modifier = Modifier.size(20.dp))
                    }
                }
            }

            else -> {
                items(moreEpisodes, key = { it.id }) { other ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surfaceVariant)
                            .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .clickable { onSelectOtherEpisode(other.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SonoraArtwork(
                            artwork = other.artwork,
                            contentDescription = other.title,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(54.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(other.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${other.showTitle} • ${other.durationMinutes} min", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun PodcastsScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onEpisodeClick: (String) -> Unit,
    onPlayEpisode: (PodcastEpisode) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.16f, alpha = 0.25f)
            .testTag("podcasts_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = "Podcasts", onBackClick = onBackClick)
        }

        if (state.podcastEpisodes.isEmpty()) {
            item {
                com.example.ui.components.SonoraEmptyState(
                    icon = Icons.Filled.PlayArrow,
                    title = "No music files found.",
                    subtitle = "Local podcast audio files stored on your phone will appear here after scanning.",
                )
            }
        } else {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Top Shows", style = MaterialTheme.typography.titleLarge.copy(color = cs.onBackground))
                    Spacer(modifier = Modifier.height(12.dp))
                    state.podcastShows.forEach { show ->
                        Surface(
                            onClick = {
                                val ep = state.podcastEpisodes.firstOrNull { it.showId == show.id }
                                if (ep != null) onEpisodeClick(ep.id)
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SonoraArtwork(
                                    artwork = show.artwork,
                                    contentDescription = show.title,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(62.dp),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(show.title, style = MaterialTheme.typography.titleMedium.copy(color = cs.onSurface))
                                    Text("${show.host} • ${show.episodeCount} episodes", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Text("Latest Episodes", style = MaterialTheme.typography.titleLarge.copy(color = cs.onBackground))
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        items(state.podcastEpisodes, key = { it.id }) { ep ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceVariant)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable { onEpisodeClick(ep.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SonoraArtwork(
                    artwork = ep.artwork,
                    contentDescription = ep.title,
                    cornerRadius = 12.dp,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(ep.title, style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${ep.showTitle} • ${ep.durationMinutes} min • ${ep.publishedLabel}", style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant))
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHighest)
                        .clickable { onPlayEpisode(ep) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = cs.onSurface, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
