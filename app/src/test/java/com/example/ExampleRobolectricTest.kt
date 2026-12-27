package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.model.LibraryTab
import com.example.model.LocalVideo
import com.example.model.RepeatMode
import com.example.model.VideoHistoryEntry
import com.example.model.VideoLibraryFilter
import com.example.model.VideoSortOption
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.SonoraViewModel
import com.example.state.VideoLibraryUiState
import com.example.state.VideoLibraryViewModel
import com.example.ui.SonoraApp
import com.example.ui.theme.AuvoraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
    fun `viewModel playback favorite speed podcast resume and playlist creation work`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        vm.dismissSplash()
        assertFalse(vm.uiState.value.showSplash)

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
        val episode = vm.uiState.value.podcastEpisodes.first()
        vm.playPodcastEpisode(episode)
        vm.seekTo(185)
        vm.pauseIfPlaying()
        assertEquals(185, vm.uiState.value.podcastPositionsSec[episode.id])

        // Replaying with null startSeconds resumes at 185s; explicit 0 restarts
        vm.playTrack(vm.uiState.value.tracks.first())
        vm.playPodcastEpisode(episode)
        assertEquals(185, vm.uiState.value.positionSeconds)
        vm.playPodcastEpisode(episode, startSeconds = 0)
        assertEquals(0, vm.uiState.value.positionSeconds)

        val firstTrackId = vm.uiState.value.tracks.first().id
        val wasFav = firstTrackId in vm.uiState.value.favoriteTrackIds
        vm.toggleFavoriteTrack(firstTrackId)
        assertEquals(!wasFav, firstTrackId in vm.uiState.value.favoriteTrackIds)

        val initialCount = vm.uiState.value.playlists.size
        vm.createPlaylist("Midnight Ambient", "Chill late-night selection")
        assertEquals(initialCount + 1, vm.uiState.value.playlists.size)
        assertEquals("Midnight Ambient", vm.uiState.value.playlists.first().title)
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

        val uhd = sampleVideo(id = 1L, width = 3840, height = 2160)
        val fhd = sampleVideo(id = 2L, width = 1920, height = 1080)
        val hd = sampleVideo(id = 3L, width = 1280, height = 720)
        val sd = sampleVideo(id = 4L, width = 854, height = 480)
        assertEquals("4K", uhd.formatBadge)
        assertEquals("1080p", fhd.formatBadge)
        assertEquals("720p", hd.formatBadge)
        assertEquals("480p", sd.formatBadge)
    }

    @Test
    fun `videoLibraryUiState filters searches sorts and groups folders properly`() {
        val v1 = sampleVideo(
            id = 1L,
            title = "Aurora Concert",
            folderId = "f_camera",
            folderName = "Camera",
            durationMs = 120_000L,
            sizeBytes = 50_000_000L,
            width = 1920,
            height = 1080,
            dateAddedSeconds = 100L,
        )
        val v2 = sampleVideo(
            id = 2L,
            title = "Blue Ridge Drone",
            folderId = "f_drone",
            folderName = "Drone",
            durationMs = 300_000L,
            sizeBytes = 250_000_000L,
            width = 3840,
            height = 2160,
            dateAddedSeconds = 200L,
        )
        val v3 = sampleVideo(
            id = 3L,
            title = "Midnight Studio Jam",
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

        // Folders grouping
        assertEquals(2, state.folders.size)
        assertEquals("Camera", state.folders.first().name)
        assertEquals(2, state.folders.first().videoCount)

        // Default sort: newest first
        assertEquals(listOf("Midnight Studio Jam", "Blue Ridge Drone", "Aurora Concert"), state.filteredVideos.map { it.title })

        // Sort by title A-Z
        assertEquals(
            listOf("Aurora Concert", "Blue Ridge Drone", "Midnight Studio Jam"),
            state.copy(sortOption = VideoSortOption.TITLE_ASC).filteredVideos.map { it.title },
        )

        // Sort by resolution desc
        assertEquals(
            "Blue Ridge Drone",
            state.copy(sortOption = VideoSortOption.RESOLUTION_DESC).filteredVideos.first().title,
        )

        // Favorites filter
        val favs = state.copy(selectedFilter = VideoLibraryFilter.FAVORITES).filteredVideos
        assertEquals(listOf("Blue Ridge Drone"), favs.map { it.title })

        // History filter
        val history = state.copy(selectedFilter = VideoLibraryFilter.HISTORY).filteredVideos
        assertEquals(listOf("Aurora Concert"), history.map { it.title })

        // Folder filter + search query
        val cameraMatches = state.copy(selectedFolderId = "f_camera", searchQuery = "Midnight").filteredVideos
        assertEquals(listOf("Midnight Studio Jam"), cameraMatches.map { it.title })
    }

    @Test
    fun `videoLibraryViewModel updates filter sort search and playback state`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val videoVm = VideoLibraryViewModel(app)

        videoVm.selectFilter(VideoLibraryFilter.FAVORITES)
        assertEquals(VideoLibraryFilter.FAVORITES, videoVm.uiState.value.selectedFilter)

        videoVm.selectSortOption(VideoSortOption.DURATION_DESC)
        assertEquals(VideoSortOption.DURATION_DESC, videoVm.uiState.value.sortOption)

        videoVm.updateSearchQuery("concert")
        assertEquals("concert", videoVm.uiState.value.searchQuery)

        val clip = sampleVideo(id = 99L, title = "Acoustic Session")
        videoVm.prepareVideoPlayback(clip, listOf(clip))
        assertEquals(clip.uriString, videoVm.uiState.value.activeVideoUri)
        assertEquals(listOf(clip.uriString), videoVm.uiState.value.activePlaylistUris)

        // Video playlist creation, add/remove video, favorite toggle, and deletion
        videoVm.createVideoPlaylist("Concert Clips", "Live local recordings")
        val createdPl = videoVm.uiState.value.videoPlaylists.firstOrNull { it.title == "Concert Clips" }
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
    fun `navigation across music tabs video library and player works`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)
        vm.dismissSplash()

        composeRule.setContent {
            AuvoraTheme {
                SonoraApp(viewModel = vm, videoViewModel = videoVm)
            }
        }
        composeRule.waitForIdle()

        // Home screen visible with AUVORA logo, tagline, quick tiles, and Local Videos card
        composeRule.onNodeWithTag("auvora_brand_logo").assertIsDisplayed()
        composeRule.onNodeWithText("Your Sound. Your Screen.").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_music").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_podcasts").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_live").assertIsDisplayed()
        composeRule.onNodeWithTag("home_tile_curated").assertIsDisplayed()

        // Open Local Video Library from Home
        composeRule.onNodeWithTag("home_local_videos_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_library_screen").assertIsDisplayed()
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

        // Navigate to Library & test New Playlist dialog + Music & Videos tabs
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("new_playlist_button").assertIsDisplayed()
        vm.createPlaylist("Nebula Nights", "Late-night synth")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nebula Nights").assertIsDisplayed()

        // Switch Library filter tabs including Music
        composeRule.onNodeWithTag("library_tab_music").performClick()
        composeRule.waitForIdle()
        assertEquals(LibraryTab.MUSIC, vm.uiState.value.selectedLibraryTab)
        composeRule.onNodeWithTag("library_music_device_card").assertIsDisplayed()
        composeRule.onNodeWithTag("library_music_pick_button").assertIsDisplayed()

        composeRule.onNodeWithTag("library_tab_albums").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(LibraryTab.ALBUMS, vm.uiState.value.selectedLibraryTab)

        composeRule.onNodeWithTag("library_tab_videos").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(LibraryTab.VIDEOS, vm.uiState.value.selectedLibraryTab)

        // Navigate to Profile -> About AUVORA & Settings
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen").assertIsDisplayed()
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

        // Open MiniPlayer -> Full Player + cycle playback speed
        composeRule.onNodeWithTag("mini_player").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("player_speed_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1.25f, vm.uiState.value.audioPlaybackSpeed, 0.01f)
        composeRule.onNodeWithTag("player_play_pause_button").performClick()
        composeRule.waitForIdle()
        assertTrue(vm.uiState.value.isPlaying)

        // Collapse Player
        composeRule.onNodeWithTag("player_collapse_button").performClick()
        composeRule.waitForIdle()
    }

    private fun sampleVideo(
        id: Long,
        title: String = "Sample Clip",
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
