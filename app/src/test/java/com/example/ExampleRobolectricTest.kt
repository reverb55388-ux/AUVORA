package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.AudioPermissionStatus
import com.example.model.LibraryTab
import com.example.model.LocalVideo
import com.example.model.MediaKind
import com.example.model.PodcastEpisode
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.VideoHistoryEntry
import com.example.model.VideoLibraryFilter
import com.example.model.VideoPermissionStatus
import com.example.model.VideoSortOption
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.SonoraViewModel
import com.example.state.VideoLibraryUiState
import com.example.state.VideoLibraryViewModel
import com.example.ui.SonoraApp
import com.example.ui.screens.VideoLibraryScreen
import com.example.ui.theme.AuvoraTheme
import com.example.util.MediaPermissions
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name is AUVORA`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AUVORA", appName)
        assertEquals("Your Sound. Your Screen.", context.getString(R.string.brand_tagline))
    }

    @Test
    fun `fresh install contains strictly zero demo or sample media`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)

        val state = vm.uiState.value
        assertTrue(state.tracks.isEmpty())
        assertTrue(state.localTracks.isEmpty())
        assertTrue(state.albums.isEmpty())
        assertTrue(state.artists.isEmpty())
        assertTrue(state.podcastEpisodes.isEmpty())
        assertTrue(state.podcastShows.isEmpty())
        assertTrue(state.liveStations.isEmpty())
        assertTrue(state.heroBanners.isEmpty())
        assertTrue(state.playlists.isEmpty())
        assertTrue(state.history.isEmpty())
        assertTrue(state.favoriteTrackIds.isEmpty())
        assertTrue(state.queue.isEmpty())
        assertNull(state.currentTrack)
        assertEquals(AudioPermissionStatus.DENIED, state.audioPermissionStatus)

        val vState = videoVm.uiState.value
        assertTrue(vState.videos.isEmpty())
        assertTrue(vState.folders.isEmpty())
        assertEquals(VideoPermissionStatus.DENIED, vState.permissionStatus)
    }

    @Test
    fun `shared media permission state propagates to both audio and video viewmodels`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
        MediaPermissions.refresh(app)
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)

        assertTrue(MediaPermissions.state.value.isAllDenied)
        assertEquals(AudioPermissionStatus.DENIED, vm.uiState.value.audioPermissionStatus)
        assertEquals(VideoPermissionStatus.DENIED, videoVm.uiState.value.permissionStatus)

        // Single centralized refresh updates BOTH audio and video ViewModels automatically
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        MediaPermissions.refresh(app)
        composeRule.waitForIdle()

        assertTrue(MediaPermissions.state.value.hasAllFullAccess)
        assertEquals(AudioPermissionStatus.GRANTED, vm.uiState.value.audioPermissionStatus)
        assertTrue(vm.uiState.value.tracks.isEmpty())
        assertNull(vm.uiState.value.currentTrack)

        assertEquals(VideoPermissionStatus.GRANTED, videoVm.uiState.value.permissionStatus)
        assertTrue(videoVm.uiState.value.videos.isEmpty())
    }

    @Test
    fun `partial video access shows subtle Update Access without nagging card`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(Manifest.permission.READ_MEDIA_VIDEO)
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        val permState = MediaPermissions.refresh(app)
        assertEquals(AudioPermissionStatus.GRANTED, permState.audioStatus)
        assertEquals(VideoPermissionStatus.PARTIAL, permState.videoStatus)

        val videoVm = VideoLibraryViewModel(app)
        assertEquals(VideoPermissionStatus.PARTIAL, videoVm.uiState.value.permissionStatus)

        composeRule.setContent {
            AuvoraTheme {
                VideoLibraryScreen(
                    state = videoVm.uiState.value,
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onOpenPermissionSettings = {},
                    onRefreshClick = {},
                    onSelectFilter = videoVm::selectFilter,
                    onSelectFolder = videoVm::selectFolder,
                    onSelectSort = videoVm::selectSortOption,
                    onSearchQueryChange = videoVm::updateSearchQuery,
                    onPlayVideo = { _, _ -> },
                    onToggleFavorite = {},
                    onOpenOptions = {},
                    onDismissOptions = {},
                    onOpenInfoDialog = {},
                    onDismissInfoDialog = {},
                    onOpenOriginalLocation = {},
                    onRemoveFromLibraryOnly = {},
                    onRestoreHidden = {},
                    onClearHistory = {},
                    loadThumbnail = { null },
                )
            }
        }
        composeRule.waitForIdle()

        // Must NOT show the removed Partial Video Access Active card or Allow Access button
        assertTrue(composeRule.onAllNodesWithText("Partial Video Access Active").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Allow Access").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("grant_video_permission_button").fetchSemanticsNodes().isEmpty())

        // Must honestly reflect partial access and provide a subtle Update Access option
        composeRule.onNodeWithText("0 selected videos • Partial access").assertIsDisplayed()
        composeRule.onNodeWithTag("video_update_access_action").assertIsDisplayed()
    }

    @Test
    fun `full granted permissions show zero permission cards across Home Music and Video`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        MediaPermissions.refresh(app)
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)
        vm.dismissSplash()

        composeRule.setContent {
            AuvoraTheme {
                SonoraApp(viewModel = vm, videoViewModel = videoVm)
            }
        }
        composeRule.waitForIdle()

        // Onboarding skipped automatically when permissions are already granted
        assertTrue(composeRule.onAllNodesWithTag("permission_onboarding_screen").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("home_permission_banner").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("No music files found.").performScrollTo().assertIsDisplayed()

        // Video Library: no Allow Access, no Update Access, no Open Settings
        composeRule.onNodeWithTag("home_local_videos_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("grant_video_permission_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_update_access_action").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_open_settings_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("No video files found.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        // Music Library tab: no Open Settings button or Allow Audio Access button
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.waitForIdle()
        vm.selectLibraryTab(LibraryTab.MUSIC)
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("library_music_open_settings_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Allow Audio Access").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `viewModel playback favorite speed podcast resume and playlist creation work`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        vm.dismissSplash()
        assertFalse(vm.uiState.value.showSplash)

        // Before playing any real track, togglePlayPause is a safe no-op
        vm.togglePlayPause()
        assertFalse(vm.uiState.value.isPlaying)

        val track = unitTestTrack(id = "local_audio_1", title = "Field Recording")
        vm.playTrack(track, listOf(track))
        assertEquals(track.id, vm.uiState.value.currentTrack?.id)
        assertTrue(vm.uiState.value.isPlaying)

        vm.togglePlayPause()
        assertFalse(vm.uiState.value.isPlaying)
        vm.togglePlayPause()
        assertTrue(vm.uiState.value.isPlaying)

        vm.toggleShuffle()
        assertTrue(vm.uiState.value.isShuffleEnabled)

        vm.cycleRepeatMode()
        assertEquals(RepeatMode.ALL, vm.uiState.value.repeatMode)

        // Playback speed control
        assertEquals(1.0f, vm.uiState.value.audioPlaybackSpeed, 0.01f)
        vm.setAudioPlaybackSpeed(1.5f)
        assertEquals(1.5f, vm.uiState.value.audioPlaybackSpeed, 0.01f)
        vm.cycleAudioPlaybackSpeed()
        assertEquals(2.0f, vm.uiState.value.audioPlaybackSpeed, 0.01f)

        // Podcast resume playback position
        val episode = unitTestEpisode(id = "local_pod_1", title = "Voice Note Episode")
        vm.playPodcastEpisode(episode)
        vm.seekTo(185)
        vm.pauseIfPlaying()
        assertEquals(185, vm.uiState.value.podcastPositionsSec[episode.id])

        // Replaying with null startSeconds resumes at 185s; explicit 0 restarts
        vm.playTrack(track)
        vm.playPodcastEpisode(episode)
        assertEquals(185, vm.uiState.value.positionSeconds)
        vm.playPodcastEpisode(episode, startSeconds = 0)
        assertEquals(0, vm.uiState.value.positionSeconds)

        // Favorites toggle
        assertFalse(track.id in vm.uiState.value.favoriteTrackIds)
        vm.toggleFavoriteTrack(track.id)
        assertTrue(track.id in vm.uiState.value.favoriteTrackIds)

        // Playlist creation
        val initialCount = vm.uiState.value.playlists.size
        vm.createPlaylist("Roadtrip Mix", "Local audio files")
        assertEquals(initialCount + 1, vm.uiState.value.playlists.size)
        assertEquals("Roadtrip Mix", vm.uiState.value.playlists.first().title)
    }

    @Test
    fun `video formatting and LocalVideo formatBadge are accurate`() {
        assertEquals("00:45", formatVideoDuration(45_000L))
        assertEquals("03:05", formatVideoDuration(185_000L))
        assertEquals("1:02:09", formatVideoDuration(3_729_000L))

        assertEquals("0 MB", formatFileSize(0L))
        assertEquals("512 KB", formatFileSize(512L * 1024L))
        assertEquals("24.5 MB", formatFileSize((24.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", formatFileSize((1.5 * 1024 * 1024 * 1024).toLong()))

        val uhd = unitTestVideo(id = 1L, width = 3840, height = 2160)
        val fhd = unitTestVideo(id = 2L, width = 1920, height = 1080)
        val hd = unitTestVideo(id = 3L, width = 1280, height = 720)
        val sd = unitTestVideo(id = 4L, width = 854, height = 480)
        assertEquals("4K", uhd.formatBadge)
        assertEquals("1080p", fhd.formatBadge)
        assertEquals("720p", hd.formatBadge)
        assertEquals("480p", sd.formatBadge)
    }

    @Test
    fun `videoLibraryUiState filters searches sorts and groups folders properly`() {
        val v1 = unitTestVideo(
            id = 1L,
            title = "Clip Alpha",
            folderId = "f_camera",
            folderName = "Camera",
            durationMs = 120_000L,
            sizeBytes = 50_000_000L,
            width = 1920,
            height = 1080,
            dateAddedSeconds = 100L,
        )
        val v2 = unitTestVideo(
            id = 2L,
            title = "Clip Beta",
            folderId = "f_drone",
            folderName = "Drone",
            durationMs = 300_000L,
            sizeBytes = 250_000_000L,
            width = 3840,
            height = 2160,
            dateAddedSeconds = 200L,
        )
        val v3 = unitTestVideo(
            id = 3L,
            title = "Clip Gamma",
            folderId = "f_camera",
            folderName = "Camera",
            durationMs = 60_000L,
            sizeBytes = 20_000_000L,
            width = 1280,
            height = 720,
            dateAddedSeconds = 300L,
        )

        val state = VideoLibraryUiState(
            videos = listOf(v1, v2, v3),
            favoriteUris = setOf(v2.uriString),
            history = listOf(VideoHistoryEntry(v1.uriString, 1000L)),
        )

        assertEquals(2, state.folders.size)
        assertEquals("Camera", state.folders.first().name)
        assertEquals(2, state.folders.first().videoCount)

        assertEquals(listOf("Clip Gamma", "Clip Beta", "Clip Alpha"), state.filteredVideos.map { it.title })
        assertEquals(
            listOf("Clip Alpha", "Clip Beta", "Clip Gamma"),
            state.copy(sortOption = VideoSortOption.TITLE_ASC).filteredVideos.map { it.title },
        )
        assertEquals(
            "Clip Beta",
            state.copy(sortOption = VideoSortOption.RESOLUTION_DESC).filteredVideos.first().title,
        )
        assertEquals(listOf("Clip Beta"), state.copy(selectedFilter = VideoLibraryFilter.FAVORITES).filteredVideos.map { it.title })
        assertEquals(listOf("Clip Alpha"), state.copy(selectedFilter = VideoLibraryFilter.HISTORY).filteredVideos.map { it.title })
        assertEquals(listOf("Clip Gamma"), state.copy(selectedFolderId = "f_camera", searchQuery = "Gamma").filteredVideos.map { it.title })
    }

    @Test
    fun `videoLibraryViewModel updates filter sort search and playlists`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val videoVm = VideoLibraryViewModel(app)

        videoVm.selectFilter(VideoLibraryFilter.FAVORITES)
        assertEquals(VideoLibraryFilter.FAVORITES, videoVm.uiState.value.selectedFilter)

        videoVm.selectSortOption(VideoSortOption.DURATION_DESC)
        assertEquals(VideoSortOption.DURATION_DESC, videoVm.uiState.value.sortOption)

        videoVm.updateSearchQuery("session")
        assertEquals("session", videoVm.uiState.value.searchQuery)

        val clip = unitTestVideo(id = 99L, title = "Recording")
        videoVm.prepareVideoPlayback(clip, listOf(clip))
        assertEquals(clip.uriString, videoVm.uiState.value.activeVideoUri)
        assertEquals(listOf(clip.uriString), videoVm.uiState.value.activePlaylistUris)

        videoVm.createVideoPlaylist("Saved Clips", "Local recordings")
        val createdPl = videoVm.uiState.value.videoPlaylists.firstOrNull { it.title == "Saved Clips" }
        assertTrue(createdPl != null)
        val plId = createdPl!!.id
        videoVm.addVideoToPlaylist(clip.uriString, plId)
        assertTrue(clip.uriString in videoVm.uiState.value.videoPlaylists.first { it.id == plId }.videoUris)

        videoVm.toggleFavorite(clip.uriString)
        assertTrue(clip.uriString in videoVm.uiState.value.favoriteUris)

        videoVm.removeVideoFromPlaylist(clip.uriString, plId)
        assertFalse(clip.uriString in videoVm.uiState.value.videoPlaylists.first { it.id == plId }.videoUris)

        videoVm.deleteVideoPlaylist(plId)
        assertFalse(videoVm.uiState.value.videoPlaylists.any { it.id == plId })
    }

    @Test
    fun `first launch onboarding empty states and navigation work without demo media`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)
        vm.dismissSplash()

        composeRule.setContent {
            AuvoraTheme {
                SonoraApp(viewModel = vm, videoViewModel = videoVm)
            }
        }
        composeRule.waitForIdle()

        // First-launch permission rationale screen should appear when permissions are not granted
        if (composeRule.onAllNodesWithTag("permission_onboarding_screen").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Access Your Device Media").assertIsDisplayed()
            composeRule.onNodeWithTag("request_system_permissions_button").assertIsDisplayed()
            composeRule.onNodeWithTag("skip_permissions_button").performClick()
            composeRule.waitForIdle()
        }

        // Home screen visible with NO duplicate permission banner, zero fictional media, and hidden mini player
        composeRule.onNodeWithTag("auvora_brand_logo").assertIsDisplayed()
        composeRule.onNodeWithText("Your Sound. Your Screen.").assertIsDisplayed()
        composeRule.onNodeWithTag("home_device_overview_card").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("home_permission_banner").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("home_tile_music").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_videos").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_albums").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_artists").assertIsDisplayed()
        composeRule.onNodeWithText("Audio Access Turned Off").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Open Settings").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("mini_player").fetchSemanticsNodes().isEmpty())

        // Open Local Video Library from Home: NO Allow Access card, NO Partial card, shows simple denied explanation + Open Settings
        composeRule.onNodeWithTag("home_local_videos_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_library_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("video_pick_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("grant_video_permission_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Partial Video Access Active").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Video Access Turned Off").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("video_open_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_search_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("video_filter_folders").performClick()
        composeRule.waitForIdle()
        assertEquals(VideoLibraryFilter.FOLDERS, videoVm.uiState.value.selectedFilter)
        composeRule.onNodeWithTag("video_filter_playlists").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(VideoLibraryFilter.PLAYLISTS, videoVm.uiState.value.selectedFilter)
        composeRule.onNodeWithTag("new_video_playlist_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        // Navigate to Explore
        composeRule.onNodeWithTag("nav_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_screen").assertIsDisplayed()

        // Navigate to Library & verify Music tab uses Open Settings (NO Allow Audio Access / manual picker button)
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("library_music_device_card").assertIsDisplayed()
        composeRule.onNodeWithTag("library_music_open_settings_button").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("library_music_pick_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Allow Audio Access").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithTag("library_tab_playlists").performClick()
        composeRule.waitForIdle()
        assertEquals(LibraryTab.PLAYLISTS, vm.uiState.value.selectedLibraryTab)
        composeRule.onNodeWithTag("new_playlist_button").assertIsDisplayed()
        vm.createPlaylist("My Local Mix", "Saved tracks")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("My Local Mix").assertIsDisplayed()

        composeRule.onNodeWithTag("library_tab_videos").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(LibraryTab.VIDEOS, vm.uiState.value.selectedLibraryTab)

        // Navigate to Profile -> About AUVORA & Settings
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Your Device Library").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_screen").performTouchInput { swipeUp(startY = centerY, endY = top) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_about_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Your Sound. Your Screen.").assertIsDisplayed()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("profile_settings_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_media_permissions_row").performScrollTo().assertIsDisplayed()

        // Playing a real-shaped track makes MiniPlayer appear and open Full Player
        val activeTrack = unitTestTrack(id = "local_test_track", title = "Test Audio File")
        vm.playTrack(activeTrack, listOf(activeTrack))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mini_player").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("player_speed_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1.25f, vm.uiState.value.audioPlaybackSpeed, 0.01f)
        composeRule.onNodeWithTag("player_play_pause_button").performClick()
        composeRule.waitForIdle()
        assertFalse(vm.uiState.value.isPlaying)
        composeRule.onNodeWithTag("player_collapse_button").performClick()
        composeRule.waitForIdle()
    }

    private fun unitTestTrack(id: String, title: String) = Track(
        id = id,
        title = title,
        artistId = "art_test",
        artistName = "Device Artist",
        albumId = "alb_test",
        albumTitle = "Device Album",
        trackNumber = 1,
        durationSeconds = 210,
        artwork = ArtworkRef(null, ArtworkPreset.AURORA_WAVE),
        genre = "Local Audio",
        bitrateLabel = "MP3 • On Device",
        kind = MediaKind.TRACK,
        mediaUriString = null,
        isLocalFile = true,
    )

    private fun unitTestEpisode(id: String, title: String) = PodcastEpisode(
        id = id,
        showId = "show_local_podcasts",
        showTitle = "Device Podcasts",
        episodeNumber = 1,
        title = title,
        description = "Local podcast audio",
        durationMinutes = 20,
        durationSeconds = 1200,
        publishedLabel = "Local Audio",
        artwork = ArtworkRef(null, ArtworkPreset.AURORA_WAVE),
        chapters = emptyList(),
        isLocalFile = true,
    )

    private fun unitTestVideo(
        id: Long,
        title: String = "Clip",
        folderId: String = "f_movies",
        folderName: String = "Movies",
        durationMs: Long = 90_000L,
        sizeBytes: Long = 10_000_000L,
        width: Int = 1920,
        height: Int = 1080,
        dateAddedSeconds: Long = 100L,
    ) = LocalVideo(
        id = id,
        uriString = "content://media/external/video/media/$id",
        title = title,
        displayName = "$title.mp4",
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        width = width,
        height = height,
        resolutionLabel = "${width}×${height}",
        dateAddedSeconds = dateAddedSeconds,
        mimeType = "video/mp4",
        folderId = folderId,
        folderName = folderName,
        relativePath = "$folderName/$title.mp4",
    )
}
