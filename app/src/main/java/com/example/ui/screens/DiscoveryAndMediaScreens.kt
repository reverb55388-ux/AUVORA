package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.VoiceSearchHelper
import com.example.media.VoiceSearchSession
import com.example.model.Artist
import com.example.model.ArtworkFallbackType
import com.example.model.LocalVideo
import com.example.model.SearchFilter
import com.example.model.Track
import com.example.model.formatVideoDuration
import com.example.state.SonoraUiState
import com.example.state.formatDuration
import com.example.ui.components.MediaSourcePill
import com.example.ui.components.SonoraArtwork
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.SonoraFilterPill
import com.example.ui.components.SonoraPrimaryPillButton
import com.example.ui.components.SonoraSubTopBar
import com.example.ui.components.sonoraRadialGlow
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.auvoraString

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onTrackClick: (Track) -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPodcastClick: (String) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    localVideos: List<LocalVideo> = emptyList(),
    onVideoClick: (LocalVideo, List<LocalVideo>) -> Unit = { _, _ -> },
    loadVideoThumbnail: suspend (LocalVideo) -> Bitmap? = { null },
) {
    val q = state.searchQuery.trim()
    val matchedTracks = remember(q, state.tracks) {
        if (q.isEmpty()) emptyList()
        else state.tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artistName.contains(q, ignoreCase = true) ||
                it.genre.contains(q, ignoreCase = true)
        }
    }
    val matchedVideos = remember(q, localVideos) {
        if (q.isEmpty()) emptyList()
        else localVideos.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.displayName.contains(q, ignoreCase = true) ||
                it.folderName.contains(q, ignoreCase = true) ||
                it.resolutionLabel.contains(q, ignoreCase = true) ||
                it.relativePath.contains(q, ignoreCase = true) ||
                it.sourceType.folderLabel.contains(q, ignoreCase = true) ||
                it.sourceType.videoBadgeLabel.contains(q, ignoreCase = true) ||
                it.sourceType.shortLabel.contains(q, ignoreCase = true)
        }
    }
    val matchedAlbums = remember(q, state.albums) {
        if (q.isEmpty()) emptyList()
        else state.albums.filter { it.title.contains(q, ignoreCase = true) || it.artistName.contains(q, ignoreCase = true) }
    }
    val matchedArtists = remember(q, state.artists) {
        if (q.isEmpty()) emptyList()
        else state.artists.filter { it.name.contains(q, ignoreCase = true) || it.genre.contains(q, ignoreCase = true) }
    }
    val matchedPodcasts = remember(q, state.podcastEpisodes) {
        if (q.isEmpty()) emptyList()
        else state.podcastEpisodes.filter { it.title.contains(q, ignoreCase = true) || it.showTitle.contains(q, ignoreCase = true) }
    }
    val allSearchPlaylists = state.playlists + state.smartPlaylists
    val matchedPlaylists = remember(q, allSearchPlaylists) {
        if (q.isEmpty()) emptyList()
        else allSearchPlaylists.filter { it.title.contains(q, ignoreCase = true) }
    }

    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var isVoiceListening by remember { mutableStateOf(false) }
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }

    val searchTitle = auvoraString(R.string.search_title)
    val searchPlaceholder = auvoraString(R.string.search_placeholder)
    val voicePromptText = auvoraString(R.string.voice_prompt)
    val voicePermissionNeeded = auvoraString(R.string.voice_permission_needed)
    val voiceUnavailableText = auvoraString(R.string.voice_unavailable)
    val voiceListeningText = auvoraString(R.string.voice_listening)

    val voiceActivityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        isVoiceListening = false
        val spoken = VoiceSearchHelper.extractQueryFromResultIntent(result.data)
        if (!spoken.isNullOrBlank()) {
            voiceStatusMessage = null
            onQueryChange(spoken)
            onSubmitQuery(spoken)
        }
    }

    val voiceSession = remember(context) {
        VoiceSearchSession(
            context = context,
            onListeningChanged = { listening -> isVoiceListening = listening },
            onPartialText = { partial ->
                voiceStatusMessage = null
                onQueryChange(partial)
            },
            onFinalText = { finalText ->
                voiceStatusMessage = null
                onQueryChange(finalText)
                onSubmitQuery(finalText)
            },
            onErrorMessage = { err -> voiceStatusMessage = err },
        )
    }

    DisposableEffect(voiceSession) {
        onDispose { voiceSession.destroy() }
    }

    fun launchVoiceSearch() {
        voiceStatusMessage = null
        if (isVoiceListening) {
            voiceSession.stop()
            return
        }
        val startedDirect = voiceSession.start(state.settings.languageTag, voicePromptText)
        if (!startedDirect) {
            val intent = VoiceSearchHelper.buildRecognizerIntent(state.settings.languageTag, voicePromptText)
            val canResolveActivity = runCatching {
                intent.resolveActivity(context.packageManager) != null
            }.getOrDefault(false)
            if (canResolveActivity) {
                isVoiceListening = true
                voiceActivityLauncher.launch(intent)
            } else {
                voiceStatusMessage = voiceUnavailableText
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchVoiceSearch()
        } else {
            voiceStatusMessage = voicePermissionNeeded
        }
    }

    fun onMicTap() {
        if (VoiceSearchHelper.hasRecordAudioPermission(context)) {
            launchVoiceSearch()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.22f)
            .testTag("search_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = searchTitle, onBackClick = onBackClick)
        }

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(searchPlaceholder, color = cs.onSurfaceVariant.copy(alpha = 0.72f)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = cs.secondary) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = cs.onSurfaceVariant)
                            }
                        }
                        IconButton(
                            onClick = { onMicTap() },
                            modifier = Modifier.testTag("search_voice_button"),
                        ) {
                            Icon(
                                imageVector = if (isVoiceListening) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                                contentDescription = auvoraString(R.string.voice_search_cd),
                                tint = if (isVoiceListening) cs.primary else cs.secondary,
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(state.searchQuery) }),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cs.surfaceVariant,
                    unfocusedContainerColor = cs.surfaceVariant,
                    focusedBorderColor = cs.primary,
                    unfocusedBorderColor = cs.outline,
                    focusedTextColor = cs.onSurface,
                    unfocusedTextColor = cs.onSurface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .testTag("search_input_field"),
            )
            if (isVoiceListening || voiceStatusMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isVoiceListening) cs.primary.copy(alpha = 0.18f) else cs.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(
                            0.75.dp,
                            if (isVoiceListening) cs.primary else cs.outline.copy(alpha = 0.55f),
                            RoundedCornerShape(14.dp),
                        )
                        .testTag("voice_search_status_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isVoiceListening) voiceListeningText else voiceStatusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (isVoiceListening) cs.primary else cs.onSurfaceVariant,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (isVoiceListening) voiceSession.stop()
                                voiceStatusMessage = null
                            },
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchFilter.entries) { filter ->
                    val filterLabel = when (filter) {
                        SearchFilter.ALL -> auvoraString(R.string.search_filter_all)
                        SearchFilter.TRACKS -> auvoraString(R.string.search_filter_tracks)
                        SearchFilter.VIDEOS -> auvoraString(R.string.search_filter_videos)
                        SearchFilter.ALBUMS -> auvoraString(R.string.search_filter_albums)
                        SearchFilter.ARTISTS -> auvoraString(R.string.search_filter_artists)
                        SearchFilter.PODCASTS -> auvoraString(R.string.search_filter_podcasts)
                        SearchFilter.PLAYLISTS -> auvoraString(R.string.search_filter_playlists)
                    }
                    SonoraFilterPill(
                        label = filterLabel,
                        selected = state.selectedSearchFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}"),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (q.isEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    if (state.recentSearches.isNotEmpty()) {
                        Text(auvoraString(R.string.search_recent), style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.recentSearches.forEach { term ->
                                Surface(
                                    onClick = { onQueryChange(term) },
                                    shape = RoundedCornerShape(50),
                                    color = cs.surfaceContainerHighest,
                                    modifier = Modifier.border(0.75.dp, cs.outline, RoundedCornerShape(50)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(term, style = MaterialTheme.typography.labelMedium.copy(color = cs.onSurface))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Remove",
                                            tint = cs.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveRecent(term) },
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                    }
                    if (state.tracks.isEmpty() && localVideos.isEmpty()) {
                        SonoraEmptyState(
                            icon = Icons.Filled.Search,
                            title = auvoraString(R.string.empty_no_music),
                            subtitle = "Add music or video files to your phone and tap Refresh to scan your library.",
                        )
                    } else if (state.tracks.isNotEmpty()) {
                        Text(auvoraString(R.string.search_on_device), style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
            items(state.tracks.take(4), key = { "instant_${it.id}" }) { track ->
                CompactTrackRow(
                    track = track,
                    onClick = { onTrackClick(track) },
                    onMoreClick = { onTrackMoreClick(track) },
                )
            }
        } else {
            val f = state.selectedSearchFilter
            val showTracks = f == SearchFilter.ALL || f == SearchFilter.TRACKS
            val showVideos = f == SearchFilter.ALL || f == SearchFilter.VIDEOS
            val showAlbums = f == SearchFilter.ALL || f == SearchFilter.ALBUMS
            val showArtists = f == SearchFilter.ALL || f == SearchFilter.ARTISTS
            val showPodcasts = f == SearchFilter.ALL || f == SearchFilter.PODCASTS
            val showPlaylists = f == SearchFilter.ALL || f == SearchFilter.PLAYLISTS

            val anyResults = (showTracks && matchedTracks.isNotEmpty()) ||
                (showVideos && matchedVideos.isNotEmpty()) ||
                (showAlbums && matchedAlbums.isNotEmpty()) ||
                (showArtists && matchedArtists.isNotEmpty()) ||
                (showPodcasts && matchedPodcasts.isNotEmpty()) ||
                (showPlaylists && matchedPlaylists.isNotEmpty())

            if (!anyResults) {
                item {
                    SonoraEmptyState(
                        icon = Icons.Filled.Search,
                        title = auvoraString(R.string.search_no_matches),
                        subtitle = auvoraString(R.string.search_no_matches_subtitle),
                    )
                }
            } else {
                if (showTracks && matchedTracks.isNotEmpty()) {
                    item { SearchSectionTitle(auvoraString(R.string.search_section_tracks)) }
                    items(matchedTracks, key = { "sr_tr_${it.id}" }) { track ->
                        CompactTrackRow(
                            track = track,
                            onClick = { onTrackClick(track) },
                            onMoreClick = { onTrackMoreClick(track) },
                        )
                    }
                }
                if (showVideos && matchedVideos.isNotEmpty()) {
                    item { SearchSectionTitle(auvoraString(R.string.search_section_videos)) }
                    items(matchedVideos, key = { "sr_vid_${it.uriString}" }) { video ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surfaceVariant)
                                .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .clickable { onVideoClick(video, matchedVideos) }
                                .padding(10.dp)
                                .testTag("search_video_${video.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VideoThumbnailBox(
                                video = video,
                                loadThumbnail = loadVideoThumbnail,
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(video.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${video.resolutionLabel} • ${formatVideoDuration(video.durationMs)} • ${video.folderName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                MediaSourcePill(
                                    sourceType = video.sourceType,
                                    sourceAttribution = video.sourceAttribution,
                                )
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play video", tint = cs.secondary)
                        }
                    }
                }
                if (showAlbums && matchedAlbums.isNotEmpty()) {
                    item { SearchSectionTitle(auvoraString(R.string.search_section_albums)) }
                    items(matchedAlbums, key = { "sr_al_${it.id}" }) { album ->
                        TrendingAlbumRowCard(
                            album = album,
                            onClick = { onAlbumClick(album.id) },
                            onPlayClick = { onAlbumClick(album.id) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                }
                if (showArtists && matchedArtists.isNotEmpty()) {
                    item { SearchSectionTitle(auvoraString(R.string.search_section_artists)) }
                    items(matchedArtists, key = { "sr_ar_${it.id}" }) { artist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surfaceVariant)
                                .border(0.75.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .clickable { onArtistClick(artist.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SonoraArtwork(
                                artwork = artist.artwork,
                                contentDescription = artist.name,
                                cornerRadius = 24.dp,
                                fallbackTypeOverride = ArtworkFallbackType.ARTIST,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(artist.name, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text(artist.genre, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (showPodcasts && matchedPodcasts.isNotEmpty()) {
                    item { SearchSectionTitle(auvoraString(R.string.search_section_podcasts)) }
                    items(matchedPodcasts, key = { "sr_pod_${it.id}" }) { ep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surfaceVariant)
                                .border(0.75.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .clickable { onPodcastClick(ep.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SonoraArtwork(ep.artwork, ep.title, cornerRadius = 12.dp, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(ep.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${ep.showTitle} • ${ep.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (showPlaylists && matchedPlaylists.isNotEmpty()) {
                    item { SearchSectionTitle(auvoraString(R.string.search_section_playlists)) }
                    items(matchedPlaylists, key = { "sr_pl_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(cs.surfaceVariant)
                                .border(0.75.dp, cs.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .clickable { onPlaylistClick(pl.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SonoraArtwork(pl.artwork, pl.title, cornerRadius = 12.dp, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(pl.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Text(pl.totalDurationLabel, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}

@Composable
fun CompactTrackRow(
    track: Track,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(cs.surfaceVariant)
            .border(0.75.dp, cs.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SonoraArtwork(track.artwork, track.title, cornerRadius = 10.dp, modifier = Modifier.size(46.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artistName} • ${formatDuration(track.durationSeconds)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
        IconButton(onClick = onMoreClick) {
            Icon(Icons.Filled.MoreHoriz, contentDescription = stringResource(R.string.cd_more_options), tint = cs.onSurfaceVariant)
        }
    }
}

@Composable
fun CategoriesScreen(
    initialCategoryId: String?,
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var selectedCategoryId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    val selectedCategory = state.categories.firstOrNull { it.id == selectedCategoryId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.16f, alpha = 0.25f)
            .testTag("categories_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(
                title = selectedCategory?.title ?: "Music Categories",
                onBackClick = {
                    if (selectedCategory != null) selectedCategoryId = null else onBackClick()
                },
            )
        }

        if (selectedCategory == null) {
            if (state.categories.isEmpty()) {
                item {
                    SonoraEmptyState(
                        icon = Icons.Filled.Search,
                        title = "No music files found.",
                        subtitle = "Add music files to your phone and tap Refresh to scan your library.",
                    )
                }
            } else {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Browse Formats & Genres", style = MaterialTheme.typography.titleLarge, color = cs.onBackground)
                        state.categories.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { cat ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(116.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(cat.primaryHex).copy(alpha = 0.78f), Color(cat.secondaryHex))
                                                )
                                            )
                                            .border(0.75.dp, cs.primary.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                            .clickable { selectedCategoryId = cat.id }
                                            .padding(14.dp),
                                    ) {
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            Text(cat.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            Text(
                                                cat.subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.82f)),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(cat.trackCountLabel, style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.92f)))
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filtered = state.tracks.filter {
                it.genre.contains(selectedCategory.title, ignoreCase = true)
            }.ifEmpty { state.tracks.take(8) }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Text(selectedCategory.subtitle, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            items(filtered, key = { "cat_tr_${it.id}" }) { track ->
                CompactTrackRow(
                    track = track,
                    onClick = { onTrackClick(track) },
                    onMoreClick = { onTrackMoreClick(track) },
                )
            }
        }
    }
}

@Composable
fun ArtistsScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onArtistClick: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onHideArtist: (Artist) -> Unit = {},
    onRestoreArtist: (String) -> Unit = {},
    onRestoreAllHiddenArtists: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    var showHiddenArtistsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.14f, alpha = 0.22f)
            .testTag("artists_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = "Artists", onBackClick = onBackClick)
        }

        if (state.hiddenArtists.isNotEmpty()) {
            item {
                Surface(
                    onClick = { showHiddenArtistsDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .border(0.75.dp, cs.outline, RoundedCornerShape(14.dp))
                        .testTag("hidden_artists_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${state.hiddenArtists.size} hidden artist${if (state.hiddenArtists.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Restore",
                                style = MaterialTheme.typography.labelMedium.copy(color = cs.secondary),
                            )
                        }
                    }
                }
            }
        }

        if (state.artists.isEmpty()) {
            item {
                if (state.hiddenArtists.isNotEmpty()) {
                    SonoraEmptyState(
                        icon = Icons.Filled.Restore,
                        title = "All Artists Hidden",
                        subtitle = "Original music and video files remain safely on your phone. Restore artists anytime.",
                        actionLabel = "Restore Hidden Artists",
                        onActionClick = onRestoreAllHiddenArtists,
                        actionModifier = Modifier.testTag("restore_all_artists_button"),
                    )
                } else {
                    SonoraEmptyState(
                        icon = Icons.Filled.Search,
                        title = "No music files found.",
                        subtitle = "Add music files to your phone and tap Refresh to scan your library.",
                    )
                }
            }
        }

        items(state.artists, key = { it.id }) { artist ->
            val following = artist.id in state.followedArtistIds
            Surface(
                onClick = { onArtistClick(artist.id) },
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .border(0.75.dp, cs.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .testTag("artist_card_${artist.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraArtwork(
                        artwork = artist.artwork,
                        contentDescription = artist.name,
                        cornerRadius = 30.dp,
                        fallbackTypeOverride = ArtworkFallbackType.ARTIST,
                        modifier = Modifier.size(60.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (artist.isVerified) {
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = cs.secondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(artist.genre, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(artist.monthlyListeners, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    SonoraFilterPill(
                        label = if (following) "Following" else "Follow",
                        selected = following,
                        onClick = { onToggleFollow(artist.id) },
                    )
                }
            }
        }
    }

    if (showHiddenArtistsDialog) {
        HiddenArtistsDialog(
            hiddenArtists = state.hiddenArtists,
            onRestoreArtist = { id ->
                onRestoreArtist(id)
                if (state.hiddenArtists.size <= 1) showHiddenArtistsDialog = false
            },
            onRestoreAll = {
                onRestoreAllHiddenArtists()
                showHiddenArtistsDialog = false
            },
            onDismiss = { showHiddenArtistsDialog = false },
        )
    }
}

@Composable
fun RemoveArtistConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmRemove: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = {
            Text("Remove Artist?", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
        },
        text = {
            Text(
                "This artist will be hidden from your AUVORA library. Original music and video files will not be deleted.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("artist_remove_cancel_button"),
            ) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmRemove,
                colors = ButtonDefaults.textButtonColors(contentColor = cs.primary),
                modifier = Modifier.testTag("artist_remove_confirm_button"),
            ) {
                Text("Remove", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun HiddenArtistsDialog(
    hiddenArtists: List<com.example.model.HiddenArtist>,
    onRestoreArtist: (String) -> Unit,
    onRestoreAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cs.surfaceVariant,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = {
            Text("Hidden Artists", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
        },
        text = {
            if (hiddenArtists.isEmpty()) {
                Text("No artists are currently hidden.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Hidden artists stay on your phone. Restore any entry to show it in AUVORA again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    HorizontalDivider(color = cs.outline.copy(alpha = 0.5f))
                    hiddenArtists.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.titleSmall.copy(color = cs.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { onRestoreArtist(entry.id) },
                                modifier = Modifier.testTag("restore_artist_${entry.id}"),
                            ) {
                                Text("Restore", color = cs.primary)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (hiddenArtists.isNotEmpty()) {
                TextButton(
                    onClick = onRestoreAll,
                    modifier = Modifier.testTag("dialog_restore_all_artists_button"),
                ) {
                    Text("Restore All", color = cs.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = cs.onSurface)
            }
        },
    )
}

@Composable
fun ArtistDetailScreen(
    artistId: String,
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onToggleFollow: () -> Unit,
    onPlayTopTracks: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onAlbumClick: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val artist = state.artists.firstOrNull { it.id == artistId }
    if (artist == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .testTag("artist_detail_screen"),
        ) {
            SonoraSubTopBar(title = "Artist", onBackClick = onBackClick)
            SonoraEmptyState(
                icon = Icons.Filled.Search,
                title = "No music files found.",
                subtitle = "Add music files to your phone and tap Refresh to scan your library.",
            )
        }
        return
    }
    val artistTracks = state.tracks.filter { it.artistId == artist.id }
    val artistAlbums = state.albums.filter { it.artistId == artist.id }
    val following = artist.id in state.followedArtistIds

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.22f, alpha = 0.34f)
            .testTag("artist_detail_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(onBackClick = onBackClick)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SonoraArtwork(
                    artwork = artist.artwork,
                    contentDescription = artist.name,
                    cornerRadius = 70.dp,
                    fallbackTypeOverride = ArtworkFallbackType.ARTIST,
                    modifier = Modifier.size(140.dp),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(artist.name, style = MaterialTheme.typography.headlineLarge, color = cs.onBackground)
                    if (artist.isVerified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = cs.secondary, modifier = Modifier.size(20.dp))
                    }
                }
                Text(artist.monthlyListeners, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Text(artist.bio, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SonoraPrimaryPillButton(
                        text = "Play Top Tracks",
                        icon = Icons.Filled.PlayArrow,
                        onClick = onPlayTopTracks,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(50),
                        color = if (following) cs.primary.copy(alpha = 0.22f) else cs.surfaceContainerHighest,
                        modifier = Modifier
                            .height(48.dp)
                            .border(0.75.dp, if (following) cs.primary else cs.outline, RoundedCornerShape(50)),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (following) "Following" else "Follow", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
        item {
            Text("Popular Tracks", style = MaterialTheme.typography.titleLarge, color = cs.onBackground, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }
        items(artistTracks.take(5), key = { "ad_tr_${it.id}" }) { track ->
            CompactTrackRow(
                track = track,
                onClick = { onTrackClick(track) },
                onMoreClick = { onTrackMoreClick(track) },
            )
        }
        if (artistAlbums.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(18.dp))
                Text("Discography", style = MaterialTheme.typography.titleLarge, color = cs.onBackground, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            }
            items(artistAlbums, key = { "ad_al_${it.id}" }) { album ->
                TrendingAlbumRowCard(
                    album = album,
                    onClick = { onAlbumClick(album.id) },
                    onPlayClick = { onAlbumClick(album.id) },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
fun LiveMusicScreen(
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onPlayStation: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.20f, alpha = 0.30f)
            .testTag("live_music_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(title = "Live Music & Radio", onBackClick = onBackClick)
        }

        val featuredLive = state.liveStations.firstOrNull()
        if (featuredLive == null) {
            item {
                SonoraEmptyState(
                    icon = Icons.Filled.Sensors,
                    title = "Local Media Only",
                    subtitle = "AUVORA plays offline music and video files stored directly on your phone. Online live radio is disabled.",
                )
            }
        } else {
        item {
            Surface(
                onClick = { onPlayStation(featuredLive.id) },
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            ) {
                Box(modifier = Modifier.height(210.dp)) {
                    SonoraArtwork(
                        artwork = featuredLive.artwork,
                        contentDescription = featuredLive.title,
                        cornerRadius = 24.dp,
                        showBorder = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(LiveCrimson)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(Icons.Filled.Sensors, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("LIVE • ${featuredLive.listenerCount}", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(featuredLive.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("${featuredLive.hostOrDj} • ${featuredLive.audioQuality}", style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.82f)))
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("All Channels & Upcoming Streams", style = MaterialTheme.typography.titleMedium, color = cs.onBackground, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        }

        items(state.liveStations, key = { it.id }) { station ->
            val isReminded = station.id in state.remindedLiveIds
            val isActive = state.activeLiveStationId == station.id && state.isPlaying
            Surface(
                onClick = { if (station.isLiveNow) onPlayStation(station.id) else onToggleReminder(station.id) },
                shape = RoundedCornerShape(18.dp),
                color = if (isActive) cs.primary.copy(alpha = 0.2f) else cs.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 5.dp)
                    .border(0.75.dp, if (isActive) cs.primary else cs.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraArtwork(station.artwork, station.title, cornerRadius = 14.dp, modifier = Modifier.size(58.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(station.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${station.hostOrDj} • ${station.listenerCount}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Text(
                            text = station.scheduleLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (station.isLiveNow) LiveCrimson else cs.secondary,
                            ),
                        )
                    }
                    if (station.isLiveNow) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Tune in", tint = cs.onPrimary)
                        }
                    } else {
                        IconButton(onClick = { onToggleReminder(station.id) }) {
                            Icon(
                                Icons.Filled.NotificationsActive,
                                contentDescription = "Remind me",
                                tint = if (isReminded) cs.primary else cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    state: SonoraUiState,
    bottomPadding: Dp,
    onBackClick: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onShufflePlaylist: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val playlist = (state.playlists + state.smartPlaylists).firstOrNull { it.id == playlistId }
    if (playlist == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .testTag("playlist_detail_screen"),
        ) {
            SonoraSubTopBar(title = "Playlist", onBackClick = onBackClick)
            SonoraEmptyState(
                icon = Icons.Filled.PlayArrow,
                title = "Playlist Not Found",
                subtitle = "Create a playlist from the Library tab to organize your local music.",
            )
        }
        return
    }
    val playlistTracks = playlist.trackIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .sonoraRadialGlow(enabled = state.settings.ambientGlowEnabled, centerFractionY = 0.24f, alpha = 0.34f)
            .testTag("playlist_detail_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding + 20.dp),
    ) {
        item {
            SonoraSubTopBar(onBackClick = onBackClick)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SonoraArtwork(
                    artwork = playlist.artwork,
                    contentDescription = playlist.title,
                    cornerRadius = 24.dp,
                    modifier = Modifier
                        .size(210.dp)
                        .aspectRatio(1f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(playlist.title, style = MaterialTheme.typography.headlineLarge, color = cs.onBackground)
                Text(playlist.description, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SonoraPrimaryPillButton(
                        text = "Play",
                        icon = Icons.Filled.PlayArrow,
                        onClick = onPlayPlaylist,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onShufflePlaylist,
                        shape = CircleShape,
                        color = cs.surfaceContainerHighest,
                        modifier = Modifier
                            .size(48.dp)
                            .border(0.75.dp, cs.outline, CircleShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = cs.onSurface)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
        if (playlistTracks.isEmpty()) {
            item {
                SonoraEmptyState(
                    icon = Icons.Filled.PlayArrow,
                    title = "Playlist Is Empty",
                    subtitle = "Use the ••• menu on any track to add songs here.",
                )
            }
        } else {
            items(playlistTracks, key = { "pl_tr_${it.id}" }) { track ->
                CompactTrackRow(
                    track = track,
                    onClick = { onTrackClick(track) },
                    onMoreClick = { onTrackMoreClick(track) },
                )
            }
        }
    }
}
