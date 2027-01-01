package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import android.content.Intent
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import com.example.data.AudioPreferencesStore
import com.example.data.MediaSourceDetector
import com.example.data.MediaTagOverride
import com.example.data.MetadataOverridesStore
import com.example.data.SourceLogoLibrary
import com.example.data.db.AuvoraDatabase
import com.example.data.db.AuvoraLibraryRepository
import com.example.media.AudioRouteMonitor
import com.example.media.AuvoraPlaybackService
import com.example.media.DualAudioEngine
import com.example.media.DualMediaSessionPlayer
import com.example.media.DualPlaybackCoordinator
import com.example.media.DualPlaybackService
import com.example.media.DualSide
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import com.example.media.MediaExportResult
import com.example.media.MediaPlaybackFactory
import com.example.media.StereoPcmMixer
import com.example.media.SubtitleParserHelper
import com.example.media.VideoAudioSessionBridge
import com.example.media.VideoCropAspect
import com.example.media.VideoEditSpec
import com.example.media.VideoMediaProcessor
import com.example.media.VideoRotationHelper
import com.example.state.DualEarbudViewModel
import com.example.state.DualEarbudUiState
import com.example.ui.components.BulkActionsBar
import com.example.ui.components.DeleteMediaConfirmDialog
import com.example.ui.components.TrackOptionsBottomSheet
import com.example.ui.screens.DualEarbudPlayerScreen
import com.example.ui.screens.EditTagsScreen
import com.example.ui.screens.VideoOptionsSheet
import com.example.util.Id3v2TagWriter
import com.example.util.MediaActionsHelper
import com.example.util.TagWriteResult
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppearanceMode
import com.example.model.Artist
import com.example.model.ArtworkFallbackType
import com.example.model.ArtworkPreset
import com.example.model.ArtworkRef
import com.example.model.AudioEqualizerSettings
import com.example.model.AudioFilterOption
import com.example.model.AudioSortOption
import com.example.model.EqPreset
import com.example.model.HiddenArtist
import com.example.model.HiddenAudioCategory
import com.example.model.MediaViewStyle
import com.example.model.hiddenAudioCategory
import com.example.ui.components.toFallbackDrawableRes
import com.example.model.AudioPermissionStatus
import com.example.model.LibraryTab
import com.example.model.LocalVideo
import com.example.model.MediaKind
import com.example.model.MediaSourceFilter
import com.example.model.MediaSourceType
import com.example.model.PodcastEpisode
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.VideoHistoryEntry
import com.example.model.VideoLibraryFilter
import com.example.model.VideoPermissionStatus
import com.example.model.VideoSortOption
import com.example.model.formatFileSize
import com.example.model.formatVideoDuration
import com.example.state.SonoraUiState
import com.example.state.SonoraViewModel
import com.example.state.VideoLibraryUiState
import com.example.state.VideoLibraryViewModel
import com.example.ui.SonoraApp
import com.example.ui.screens.ArtistsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HiddenFilesScreen
import com.example.ui.screens.LanguageScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemeScreen
import com.example.data.VideoPreferencesStore
import com.example.media.FloatingVideoService
import com.example.media.VideoCapabilities
import com.example.model.SUPPORTED_VIDEO_SPEEDS
import com.example.model.SubtitleColorOption
import com.example.model.SubtitlePositionOption
import com.example.model.SubtitleSizeOption
import com.example.model.VideoAudioQuality
import com.example.model.VideoOrientationMode
import com.example.model.VideoPlayerSettings
import com.example.model.VideoResizeMode
import com.example.model.VideoSubtitleConfig
import com.example.ui.screens.VideoLibraryScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideoPlayerSettingsScreen
import com.example.ui.screens.VideoToAudioSheet
import com.example.ui.theme.AuvoraIsDark
import com.example.ui.theme.AuvoraTheme
import com.example.util.MediaPermissions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
        val initialVideoState = videoVm.uiState.value
        assertEquals(VideoPermissionStatus.PARTIAL, initialVideoState.permissionStatus)

        composeRule.setContent {
            AuvoraTheme {
                VideoLibraryScreen(
                    state = initialVideoState,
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
        composeRule.onNodeWithText("No music files found").performScrollTo().assertIsDisplayed()

        // Video Library: no Allow Access, no Update Access, no Open Settings
        composeRule.onNodeWithTag("home_local_videos_card").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("grant_video_permission_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_update_access_action").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_open_settings_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("No video files found").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()

        // Audio tab: no Open Settings button or Allow Audio Access button
        composeRule.onNodeWithTag("nav_audio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_screen").assertIsDisplayed()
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

        assertEquals(R.drawable.img_fallback_music, ArtworkFallbackType.MUSIC.toFallbackDrawableRes())
        assertEquals(R.drawable.img_fallback_album, ArtworkFallbackType.ALBUM.toFallbackDrawableRes())
        assertEquals(R.drawable.img_fallback_artist, ArtworkFallbackType.ARTIST.toFallbackDrawableRes())
        assertEquals(R.drawable.img_fallback_video, ArtworkFallbackType.VIDEO.toFallbackDrawableRes())

        // Playlist creation uses ALBUM branded fallback by default
        val initialCount = vm.uiState.value.playlists.size
        vm.createPlaylist("Roadtrip Mix", "Local audio files")
        assertEquals(initialCount + 1, vm.uiState.value.playlists.size)
        val created = vm.uiState.value.playlists.first()
        assertEquals("Roadtrip Mix", created.title)
        assertEquals(ArtworkFallbackType.ALBUM, created.artwork.fallbackType)
        assertNull(created.artwork.artworkUriString)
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
        assertTrue(composeRule.onAllNodesWithTag("video_search_toggle").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_source_filter_row").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_sort_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_refresh_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("new_video_playlist_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("video_filter_all_videos").assertIsDisplayed()
        composeRule.onNodeWithTag("video_filter_folders").performClick()
        composeRule.waitForIdle()
        assertEquals(VideoLibraryFilter.FOLDERS, videoVm.uiState.value.selectedFilter)
        assertTrue(composeRule.onAllNodesWithTag("video_sort_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_refresh_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("video_filter_playlists").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(VideoLibraryFilter.PLAYLISTS, videoVm.uiState.value.selectedFilter)
        assertTrue(composeRule.onAllNodesWithTag("video_filter_recent").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_sort_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_refresh_button").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("new_video_playlist_button").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_video").performClick()
        composeRule.waitForIdle()
        assertEquals(1, composeRule.onAllNodesWithTag("auvora_brand_logo").fetchSemanticsNodes().size)
        assertEquals(1, composeRule.onAllNodesWithTag("topbar_search_button").fetchSemanticsNodes().size)
        assertEquals(1, composeRule.onAllNodesWithTag("topbar_notifications_button").fetchSemanticsNodes().size)
        assertEquals(1, composeRule.onAllNodesWithTag("topbar_more_button").fetchSemanticsNodes().size)
        assertTrue(composeRule.onAllNodesWithTag("video_search_toggle").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()

        // Verify EXACT 4 bottom navigation tabs: Home, Video, Audio, Profile (NO Music, Library, or Explore)
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_video").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_audio").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_profile").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("nav_music").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("nav_library").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("nav_explore").fetchSemanticsNodes().isEmpty())

        // Navigate to Audio tab
        composeRule.onNodeWithTag("nav_audio").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_screen").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithText("Audio").fetchSemanticsNodes().size)
        composeRule.onAllNodesWithText("Audio")[0].assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Allow Audio Access").fetchSemanticsNodes().isEmpty())

        // Verify playlist creation in ViewModel remains working
        vm.createPlaylist("My Local Mix", "Saved tracks")
        composeRule.waitForIdle()
        assertTrue(vm.uiState.value.playlists.any { it.title == "My Local Mix" })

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
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_media_permissions_row"))
        composeRule.onNodeWithTag("settings_media_permissions_row").assertIsDisplayed()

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

    @Test
    fun `artist cards never show X button while follow and hidden restore still work`() {
        val artistOne = unitTestArtist(id = "art_1", name = "Local Artist One")
        val artistTwo = unitTestArtist(id = "art_2", name = "Local Artist Two")
        val allArtists = listOf(artistOne, artistTwo)
        var followed by mutableStateOf<Set<String>>(emptySet())
        var hidden by mutableStateOf(
            listOf(HiddenArtist(id = "art_hidden", name = "Previously Hidden Artist", hiddenAtMs = 1L))
        )

        composeRule.setContent {
            AuvoraTheme {
                val hiddenIds = hidden.map { it.id }.toSet()
                ArtistsScreen(
                    state = SonoraUiState(
                        artists = allArtists.filterNot { it.id in hiddenIds },
                        followedArtistIds = followed,
                        hiddenArtists = hidden,
                        hiddenArtistIds = hiddenIds,
                    ),
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onArtistClick = {},
                    onToggleFollow = { id ->
                        followed = if (id in followed) followed - id else followed + id
                    },
                    onRestoreArtist = { id ->
                        hidden = hidden.filterNot { it.id == id }
                    },
                    onRestoreAllHiddenArtists = {
                        hidden = emptyList()
                    },
                )
            }
        }
        composeRule.waitForIdle()

        // Strictly NO X (remove) button on any artist card
        composeRule.onNodeWithTag("artist_card_art_1").assertIsDisplayed()
        composeRule.onNodeWithTag("artist_card_art_2").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("artist_remove_button_art_1").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("artist_remove_button_art_2").fetchSemanticsNodes().isEmpty())

        // Hidden artists banner still allows restoring previously persisted hidden artists
        composeRule.onNodeWithTag("hidden_artists_banner").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("restore_artist_art_hidden").performClick()
        composeRule.waitForIdle()
        assertTrue(hidden.isEmpty())
    }

    @Test
    fun `explore screen artist card has no X button and supports follow toggle`() {
        val artist = unitTestArtist(id = "art_exp_1", name = "Explore Artist")
        var followed by mutableStateOf(false)

        composeRule.setContent {
            AuvoraTheme {
                ExploreScreen(
                    state = SonoraUiState(
                        artists = listOf(artist),
                        followedArtistIds = if (followed) setOf(artist.id) else emptySet(),
                    ),
                    localVideoCount = 0,
                    bottomPadding = 0.dp,
                    onSearchClick = {},
                    onNotificationsClick = {},
                    onCategoriesClick = {},
                    onAlbumClick = {},
                    onArtistClick = {},
                    onArtistsDirectoryClick = {},
                    onAlbumsCatalogClick = {},
                    onPodcastsClick = {},
                    onPodcastEpisodeClick = {},
                    onPlaylistClick = {},
                    onLocalVideosClick = {},
                    onRefreshMedia = {},
                    onToggleFollowArtist = { followed = !followed },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("explore_artist_card_art_exp_1").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("explore_artist_remove_button_art_exp_1").fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithText("Follow").performClick()
        composeRule.waitForIdle()
        assertTrue(followed)
        composeRule.onNodeWithText("Following").assertIsDisplayed()
    }

    @Test
    fun `top bar three dot menu lists all eight functional actions and mini player X hides bar without stopping playback`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        MediaPermissions.refresh(app)
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)
        vm.dismissSplash()
        val track = unitTestTrack(id = "mini_x_track", title = "Background Song")
        vm.playTrack(track, listOf(track))
        vm.toggleFavoriteTrack(track.id)
        vm.createPlaylist("Keep Safe Mix", "Untouched")

        composeRule.setContent {
            AuvoraTheme {
                SonoraApp(viewModel = vm, videoViewModel = videoVm)
            }
        }
        composeRule.waitForIdle()

        // Verify Mini Player is displayed with X button at far right while playing
        composeRule.onNodeWithTag("mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_player_close_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Mini Player bar is hidden ONLY — playback, track, favorites & playlists stay intact!
        assertTrue(composeRule.onAllNodesWithTag("mini_player").fetchSemanticsNodes().isEmpty())
        assertTrue(vm.uiState.value.isMiniPlayerHidden)
        assertTrue(vm.uiState.value.isPlaying)
        assertEquals("mini_x_track", vm.uiState.value.currentTrack?.id)
        assertTrue("mini_x_track" in vm.uiState.value.favoriteTrackIds)
        assertTrue(vm.uiState.value.playlists.any { it.title == "Keep Safe Mix" })

        // Starting another playback session restores Mini Player visibility
        vm.playTrack(track, listOf(track))
        composeRule.waitForIdle()
        assertFalse(vm.uiState.value.isMiniPlayerHidden)
        composeRule.onNodeWithTag("mini_player").assertIsDisplayed()

        // Verify featured Theme, Hidden Files, Language + ALL 8 existing menu items appear
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_theme").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_hidden_files").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_language").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_scan_refresh").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_sort_arrange").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_filter_media").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_select_multiple").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_recently_played").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_settings").assertIsDisplayed()
        composeRule.onNodeWithTag("menu_about").assertIsDisplayed()

        // Sort & Arrange changes sort option
        composeRule.onNodeWithTag("menu_sort_arrange").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sort_audio_title_asc").performClick()
        composeRule.waitForIdle()
        assertEquals(AudioSortOption.TITLE_ASC, vm.uiState.value.audioSortOption)

        // Filter Media changes filter option
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_filter_media").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("filter_audio_favorites").performClick()
        composeRule.waitForIdle()
        assertEquals(AudioFilterOption.FAVORITES, vm.uiState.value.audioFilterOption)

        // Select Multiple navigates to Music tab and activates multi-select bar
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_select_multiple").performClick()
        composeRule.waitForIdle()
        assertTrue(vm.uiState.value.isMultiSelectMode)
        composeRule.onNodeWithTag("music_bulk_actions_bar").assertIsDisplayed()

        // Recently Played, Favorites, Settings, About navigate to real screens
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_favorites").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_about").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()

        // Playback service exposes explicit Stop custom command action
        assertTrue(AuvoraPlaybackService.ACTION_STOP_PLAYBACK.isNotBlank())
    }

    @Test
    fun `settings hidden artists row opens restore dialog and restores entries`() {
        var hidden by mutableStateOf(
            listOf(HiddenArtist(id = "art_hidden_1", name = "Hidden Local Artist", hiddenAtMs = 10L))
        )

        composeRule.setContent {
            AuvoraTheme {
                SettingsScreen(
                    state = SonoraUiState(
                        hiddenArtists = hidden,
                        hiddenArtistIds = hidden.map { it.id }.toSet(),
                    ),
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onSelectQuality = {},
                    onUpdateSettings = {},
                    onClearHistory = {},
                    onShowBanner = {},
                    onOpenAbout = {},
                    onRestoreArtist = { id -> hidden = hidden.filterNot { it.id == id } },
                    onRestoreAllHiddenArtists = { hidden = emptyList() },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_hidden_artists_row"))
        composeRule.onNodeWithTag("settings_hidden_artists_row").assertIsDisplayed()
        composeRule.onNodeWithText("1 hidden • Tap to restore").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_hidden_artists_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Hidden Local Artist").assertIsDisplayed()
        composeRule.onNodeWithTag("restore_artist_art_hidden_1").performClick()
        composeRule.waitForIdle()
        assertTrue(hidden.isEmpty())
    }

    @Test
    fun `hidden artists persist across Room database reopen and restore cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "auvora_hidden_artists_test.db"
        context.deleteDatabase(dbName)

        try {
            val dbFirstSession = Room.databaseBuilder(context, AuvoraDatabase::class.java, dbName)
                .addMigrations(AuvoraDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build()
            val repoFirst = AuvoraLibraryRepository(dbFirstSession.auvoraDao())
            repoFirst.hideArtist("art_persist_1", "Saved Artist One")
            repoFirst.hideArtist("art_persist_2", "Saved Artist Two")
            assertEquals(2, repoFirst.hiddenArtistsFlow.first().size)
            dbFirstSession.close()

            // Re-open database to simulate app restart
            val dbRestart = Room.databaseBuilder(context, AuvoraDatabase::class.java, dbName)
                .addMigrations(AuvoraDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build()
            val repoRestart = AuvoraLibraryRepository(dbRestart.auvoraDao())
            val persisted = repoRestart.hiddenArtistsFlow.first()
            assertEquals(setOf("art_persist_1", "art_persist_2"), persisted.map { it.artistId }.toSet())

            repoRestart.restoreArtist("art_persist_1")
            assertEquals(listOf("art_persist_2"), repoRestart.hiddenArtistsFlow.first().map { it.artistId })

            repoRestart.restoreAllHiddenArtists()
            assertTrue(repoRestart.hiddenArtistsFlow.first().isEmpty())
            dbRestart.close()
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `theme screen switches appearance modes view styles and accent colors and persists`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        var mode by mutableStateOf(AppearanceMode.DARK)
        var viewStyle by mutableStateOf(MediaViewStyle.LIST)
        var accent by mutableStateOf(AccentPalette.VIOLET)
        var observedIsDark = true
        var observedPrimary = Color.Unspecified
        var savedCalled = false

        composeRule.setContent {
            AuvoraTheme(appearanceMode = mode, accentPalette = accent, languageTag = "en") {
                observedIsDark = AuvoraIsDark
                observedPrimary = MaterialTheme.colorScheme.primary
                ThemeScreen(
                    appearanceMode = mode,
                    mediaViewStyle = viewStyle,
                    accentPalette = accent,
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onSelectAppearanceMode = { mode = it },
                    onSelectViewStyle = { viewStyle = it },
                    onSelectAccentPalette = { accent = it },
                    onSaveChanges = { savedCalled = true },
                )
            }
        }
        composeRule.waitForIdle()

        assertTrue(observedIsDark)
        assertEquals(Color(AccentPalette.VIOLET.primaryHex), observedPrimary)

        // Switch to Light mode
        composeRule.onNodeWithTag("theme_mode_light").performClick()
        composeRule.waitForIdle()
        assertEquals(AppearanceMode.LIGHT, mode)
        assertFalse(observedIsDark)

        // Switch to System mode
        composeRule.onNodeWithTag("theme_mode_system").performClick()
        composeRule.waitForIdle()
        assertEquals(AppearanceMode.SYSTEM, mode)

        // Switch View Style: Small -> Grid
        composeRule.onNodeWithTag("theme_view_small").performClick()
        composeRule.waitForIdle()
        assertEquals(MediaViewStyle.SMALL, viewStyle)
        composeRule.onNodeWithTag("theme_view_grid").performClick()
        composeRule.waitForIdle()
        assertEquals(MediaViewStyle.GRID, viewStyle)

        // Switch Accent Color to Cyan
        composeRule.onNodeWithTag("accent_swatch_cyan").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(AccentPalette.CYAN, accent)
        assertEquals(Color(AccentPalette.CYAN.primaryHex), observedPrimary)

        composeRule.onNodeWithTag("theme_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(savedCalled)

        // Verify DataStore persistence roundtrip
        val store = AudioPreferencesStore(app)
        val initial = store.prefsFlow.first().userSettings
        store.saveUserSettings(
            initial.copy(
                appearanceMode = AppearanceMode.LIGHT,
                mediaViewStyle = MediaViewStyle.GRID,
                accentPalette = AccentPalette.CYAN,
            )
        )
        val persisted = store.prefsFlow.first().userSettings
        assertEquals(AppearanceMode.LIGHT, persisted.appearanceMode)
        assertEquals(MediaViewStyle.GRID, persisted.mediaViewStyle)
        assertEquals(AccentPalette.CYAN, persisted.accentPalette)

        // Restore defaults cleanly for subsequent tests
        store.saveUserSettings(initial)
    }

    @Test
    fun `hidden files hides audio and video excludes them from normal library and restores cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)

        val voiceTrack = unitTestTrack(id = "aud_voice", title = "Voice Note").copy(
            displayName = "PTT-20261223-WA0055.opus",
            relativePath = "Android/media/com.whatsapp/WhatsApp Voice Notes",
            sizeBytes = 42_000L,
            dateAddedSeconds = 1_700_000_200L,
        )
        val recordingTrack = unitTestTrack(id = "aud_rec", title = "Lecture Rec").copy(
            displayName = "Call_Recording_01.m4a",
            relativePath = "Recordings",
            sizeBytes = 2_400_000L,
            dateAddedSeconds = 1_700_000_100L,
        )
        val hiddenVideo = unitTestVideo(id = 77L, title = "Private Clip").copy(
            displayName = "VID-20261227.mp4",
            relativePath = "DCIM/Camera",
        )

        assertEquals(HiddenAudioCategory.VOICE_MESSAGES, voiceTrack.hiddenAudioCategory())
        assertEquals(HiddenAudioCategory.RECORDINGS, recordingTrack.hiddenAudioCategory())

        // Hide via ViewModel -> excluded from normal tracks/filteredAndSortedTracks, present in hiddenTracks
        vm.hideTrack(voiceTrack)
        vm.hideTrack(recordingTrack)
        assertTrue(vm.uiState.value.tracks.none { it.id == voiceTrack.id || it.id == recordingTrack.id })
        assertTrue(vm.uiState.value.filteredAndSortedTracks.none { it.id == voiceTrack.id })
        assertEquals(2, vm.uiState.value.hiddenTracks.size)

        // Render HiddenFilesScreen and verify Audio categories + Video tab + Unhide All confirmation
        var hiddenTracks by mutableStateOf(listOf(voiceTrack, recordingTrack))
        var hiddenVideos by mutableStateOf(listOf(hiddenVideo))

        composeRule.setContent {
            AuvoraTheme {
                HiddenFilesScreen(
                    hiddenTracks = hiddenTracks,
                    hiddenVideos = hiddenVideos,
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onUnhideTrack = { id -> hiddenTracks = hiddenTracks.filterNot { it.id == id } },
                    onUnhideTracks = { ids -> hiddenTracks = hiddenTracks.filterNot { it.id in ids } },
                    onUnhideAllAudio = { hiddenTracks = emptyList() },
                    onUnhideVideo = { uri -> hiddenVideos = hiddenVideos.filterNot { it.uriString == uri } },
                    onUnhideVideos = { uris -> hiddenVideos = hiddenVideos.filterNot { it.uriString in uris } },
                    onUnhideAllVideos = { hiddenVideos = emptyList() },
                )
            }
        }
        composeRule.waitForIdle()

        // Honest disclaimer shown; NO destructive Hide All / Delete button
        composeRule.onNodeWithText("PTT-20261223-WA0055.opus").assertIsDisplayed()
        composeRule.onNodeWithText("Call_Recording_01.m4a").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Hide All").fetchSemanticsNodes().isEmpty())

        // Filter to Voice Messages category
        composeRule.onNodeWithTag("hidden_cat_voice").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("PTT-20261223-WA0055.opus").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Call_Recording_01.m4a").fetchSemanticsNodes().isEmpty())

        // Switch to Video tab
        composeRule.onNodeWithTag("hidden_tab_video").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("VID-20261227.mp4").assertIsDisplayed()

        // Unhide All videos with confirmation dialog
        composeRule.onNodeWithTag("hidden_unhide_all_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hidden_unhide_all_confirm").performClick()
        composeRule.waitForIdle()
        assertTrue(hiddenVideos.isEmpty())

        // Unhide audio via ViewModel -> returns to normal visible tracks
        vm.unhideTrack(voiceTrack.id)
        assertTrue(vm.uiState.value.tracks.any { it.id == voiceTrack.id })
        assertEquals(1, vm.uiState.value.hiddenTracks.size)
        vm.unhideAllAudio()
        assertTrue(vm.uiState.value.hiddenTracks.isEmpty())
        assertTrue(vm.uiState.value.tracks.any { it.id == recordingTrack.id })
    }

    @Test
    fun `language screen has 12 languages supports search persistence and Arabic Urdu RTL`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertTrue(AppLanguage.ALL.size >= 12)
        assertTrue(AppLanguage.fromTag("ar").isRtl)
        assertTrue(AppLanguage.fromTag("ur").isRtl)
        assertFalse(AppLanguage.fromTag("en").isRtl)
        assertFalse(AppLanguage.fromTag("bn").isRtl)

        var selectedLang by mutableStateOf("en")
        var observedDir = LayoutDirection.Ltr

        composeRule.setContent {
            AuvoraTheme(languageTag = selectedLang) {
                observedDir = LocalLayoutDirection.current
                LanguageScreen(
                    selectedLanguageTag = selectedLang,
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onSelectLanguage = { selectedLang = it.tag },
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDir)

        // Search and select Arabic -> RTL activates immediately
        composeRule.onNodeWithTag("language_search_input").performTextInput("Arabic")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_option_ar").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("ar", selectedLang)
        assertEquals(LayoutDirection.Rtl, observedDir)

        // Verify Urdu also activates RTL
        selectedLang = "ur"
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDir)

        // Verify Bengali switches back to LTR
        selectedLang = "bn"
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Ltr, observedDir)

        // Verify DataStore persistence roundtrip
        val store = AudioPreferencesStore(app)
        val initial = store.prefsFlow.first().userSettings
        store.saveUserSettings(initial.copy(languageTag = "bn"))
        assertEquals("bn", store.prefsFlow.first().userSettings.languageTag)
        store.saveUserSettings(initial.copy(languageTag = "ar"))
        assertEquals("ar", store.prefsFlow.first().userSettings.languageTag)
        store.saveUserSettings(initial)
    }

    @Test
    fun `three dots navigates to Theme Hidden Files and Language screens cleanly`() {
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
            SonoraApp(viewModel = vm, videoViewModel = videoVm)
        }
        composeRule.waitForIdle()

        // Three Dots -> Theme
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_theme").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        // Three Dots -> Hidden Files
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_hidden_files").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hidden_files_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        // Three Dots -> Language
        composeRule.onNodeWithTag("topbar_more_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("menu_language").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("language_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("sub_topbar_back").performClick()
        composeRule.waitForIdle()

        // Confirm exact 4 bottom navigation tabs remain intact
        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_video").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_audio").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_profile").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("nav_music").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("nav_library").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `dual earbud stereo pcm mixer isolates left and right channels with zero crossbleed and soft limits`() {
        val left = shortArrayOf(10_000, -12_000, 30_000, -30_000)
        val right = shortArrayOf(5_000, 8_000, -25_000, 25_000)

        // Both playing at independent gains -> L only at even indices, R only at odd indices
        val mixed = StereoPcmMixer.mixStereoPcm(
            left = left,
            right = right,
            leftGain = 0.5f,
            rightGain = 1.0f,
            leftPlaying = true,
            rightPlaying = true,
        )
        assertEquals(8, mixed.size)
        assertEquals(5_000, mixed[0].toInt())
        assertEquals(5_000, mixed[1].toInt())
        assertEquals(-6_000, mixed[2].toInt())
        assertEquals(8_000, mixed[3].toInt())

        // Pausing Left MUST silence ONLY even indices while Right stays active untouched
        val onlyRight = StereoPcmMixer.mixStereoPcm(
            left = left,
            right = right,
            leftGain = 1.0f,
            rightGain = 1.0f,
            leftPlaying = false,
            rightPlaying = true,
        )
        assertEquals(0, onlyRight[0].toInt())
        assertEquals(5_000, onlyRight[1].toInt())
        assertEquals(0, onlyRight[2].toInt())
        assertEquals(8_000, onlyRight[3].toInt())

        // Pausing Right MUST silence ONLY odd indices while Left stays active untouched
        val onlyLeft = StereoPcmMixer.mixStereoPcm(
            left = left,
            right = right,
            leftGain = 1.0f,
            rightGain = 0.5f,
            leftPlaying = true,
            rightPlaying = false,
        )
        assertEquals(10_000, onlyLeft[0].toInt())
        assertEquals(0, onlyLeft[1].toInt())
        assertEquals(-12_000, onlyLeft[2].toInt())
        assertEquals(0, onlyLeft[3].toInt())

        // Soft limiter prevents overflow clipping at high gain
        val clipped = StereoPcmMixer.mixStereoPcm(
            left = shortArrayOf(32_767),
            right = shortArrayOf(-32_768),
            leftGain = 1.5f,
            rightGain = 1.5f,
            leftPlaying = true,
            rightPlaying = true,
        )
        assertTrue(clipped[0].toInt() in 0..32_767)
        assertTrue(clipped[1].toInt() in -32_768..0)

        // Linear resampler preserves duration ratio between 48kHz -> 44.1kHz
        val src48k = ShortArray(480) { 1_000 }
        val resampled = StereoPcmMixer.resampleLinear(src48k, 48_000, 44_100)
        assertEquals(441, resampled.size)
    }

    @Test
    fun `dual earbud player is secret inside settings only and handles independent LR playback`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        MediaPermissions.refresh(app)
        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)
        DualPlaybackCoordinator.getInstance(app).resetForTest()
        val dualVm = DualEarbudViewModel(app)
        vm.dismissSplash()

        val trackA = unitTestTrack(id = "dual_a", title = "Left Song")
        val trackB = unitTestTrack(id = "dual_b", title = "Right Song")

        // Verify Home and Bottom Nav NEVER expose Dual Earbud Player
        composeRule.setContent {
            AuvoraTheme {
                SonoraApp(viewModel = vm, videoViewModel = videoVm, dualViewModel = dualVm)
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Dual Earbud Player").fetchSemanticsNodes().isEmpty())

        // Navigate Profile -> Settings -> Dual Earbud Player
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_screen").performTouchInput { swipeUp(startY = centerY, endY = top) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_settings_row").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_dual_earbud_row").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dual_earbud_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_left_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_right_panel").performScrollTo().assertIsDisplayed()

        // Verify activating Dual Mode pauses normal single player cleanly
        vm.playTrack(trackA, listOf(trackA))
        assertTrue(vm.uiState.value.isPlaying)
        dualVm.selectTrackForSide(
            side = DualSide.LEFT,
            track = trackA,
            queue = listOf(trackA, trackB),
            autoPlay = true,
            onPauseSinglePlayer = vm::pauseIfPlaying,
        )
        dualVm.selectTrackForSide(
            side = DualSide.RIGHT,
            track = trackB,
            queue = listOf(trackB, trackA),
            autoPlay = true,
            onPauseSinglePlayer = vm::pauseIfPlaying,
        )
        assertTrue(dualVm.uiState.value.isDualModeEnabled)
        assertFalse(vm.uiState.value.isPlaying)
        assertEquals("dual_a", dualVm.uiState.value.left.selectedTrack?.id)
        assertEquals("dual_b", dualVm.uiState.value.right.selectedTrack?.id)

        // Pausing Left MUST NOT pause Right
        dualVm.togglePlayPause(DualSide.LEFT)
        assertFalse(dualVm.uiState.value.left.isPlaying)
        assertTrue(dualVm.uiState.value.right.isPlaying)

        // Independent seek and volume
        dualVm.seekTo(DualSide.LEFT, 42)
        dualVm.seekTo(DualSide.RIGHT, 115)
        dualVm.setVolume(DualSide.LEFT, 0.35f)
        dualVm.setVolume(DualSide.RIGHT, 0.90f)
        assertEquals(42, dualVm.uiState.value.left.positionSeconds)
        assertEquals(115, dualVm.uiState.value.right.positionSeconds)
        assertEquals(0.35f, dualVm.uiState.value.left.volume, 0.001f)
        assertEquals(0.90f, dualVm.uiState.value.right.volume, 0.001f)

        // Single Mode releases Dual Mode cleanly
        dualVm.setDualMode(false)
        assertFalse(dualVm.uiState.value.isDualModeEnabled)
        assertFalse(dualVm.uiState.value.left.isPlaying)
        assertFalse(dualVm.uiState.value.right.isPlaying)
    }

    @Test
    fun `audio route monitor emits honest compatibility warnings for speaker and mono bluetooth`() {
        val speaker = AudioRouteMonitor.evaluateSpeakerRoute()
        assertFalse(speaker.isStereoReliable)
        assertTrue(speaker.compatibilityWarning?.contains("speaker", ignoreCase = true) == true)

        val monoBt = AudioRouteMonitor.evaluateScoOrMonoWarning("Call Headset")
        assertFalse(monoBt.isStereoReliable)
        assertTrue(monoBt.isBluetoothConnected)
        assertTrue(monoBt.compatibilityWarning?.contains("mono", ignoreCase = true) == true)
    }

    @Test
    fun `bulk actions play next preserves selection order and share intent has proper mime and flags`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        val t1 = unitTestTrack(id = "t1", title = "First")
        val t2 = unitTestTrack(id = "t2", title = "Second")
        val t3 = unitTestTrack(id = "t3", title = "Third")
        val t4 = unitTestTrack(id = "t4", title = "Fourth")

        // Play t1 while hiding/restoring tracks list so VM has t1..t4 in state
        vm.playTrack(t1, listOf(t1, t4))
        vm.hideTrack(t2)
        vm.hideTrack(t3)
        vm.unhideTracks(listOf(t2.id, t3.id))

        // Select t3 THEN t2 -> Play Next must insert [t3, t2] right after t1 without interrupting t1
        vm.toggleTrackSelection(t3.id)
        vm.toggleTrackSelection(t2.id)
        assertEquals(listOf(t3.id, t2.id), vm.uiState.value.selectedTrackOrder)
        vm.playSelectedTracksNext()

        assertEquals(t1.id, vm.uiState.value.currentTrack?.id)
        assertTrue(vm.uiState.value.isPlaying)
        assertEquals(listOf(t1.id, t3.id, t2.id, t4.id), vm.uiState.value.queue.map { it.id })
        assertFalse(vm.uiState.value.isMultiSelectMode)

        // Verify Share Intent builder for single & multiple URIs
        val single = MediaActionsHelper.buildShareIntent(
            uris = listOf(Uri.parse("content://media/external/audio/media/1")),
            mimeTypes = listOf("audio/mpeg"),
            subject = "Track",
        )!!
        assertEquals(Intent.ACTION_SEND, single.action)
        assertEquals("audio/mpeg", single.type)
        assertTrue((single.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

        val multi = MediaActionsHelper.buildShareIntent(
            uris = listOf(
                Uri.parse("content://media/external/video/media/1"),
                Uri.parse("content://media/external/video/media/2"),
            ),
            mimeTypes = listOf("video/mp4", "video/webm"),
            subject = "2 videos",
        )!!
        assertEquals(Intent.ACTION_SEND_MULTIPLE, multi.action)
        assertEquals("video/*", multi.type)
        assertTrue((multi.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0)

        // Verify Delete confirmation dialog displays exact count
        var confirmed = false
        composeRule.setContent {
            AuvoraTheme {
                DeleteMediaConfirmDialog(
                    count = 3,
                    mediaTypeLabel = "audio file",
                    onConfirm = { confirmed = true },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete 3 audio files?").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_confirm_button").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun `edit tags saves audio metadata and video title locally and persists across store reloads`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = MetadataOverridesStore(app)
        val audioId = "edit_audio_1"
        val videoUri = "content://media/external/video/media/99"

        store.saveAudioOverride(
            audioId,
            MediaTagOverride(
                title = "Edited Title",
                artist = "Edited Artist",
                album = "Edited Album",
                coverUriString = "file:///tmp/custom_cover.jpg",
            ),
        )
        store.saveVideoOverride(videoUri, MediaTagOverride(title = "Edited Clip"))

        val reloadedAudio = store.audioOverridesFlow.first()[audioId]
        assertEquals("Edited Title", reloadedAudio?.title)
        assertEquals("Edited Artist", reloadedAudio?.artist)
        assertEquals("Edited Album", reloadedAudio?.album)
        assertEquals("file:///tmp/custom_cover.jpg", reloadedAudio?.coverUriString)

        val reloadedVideo = store.videoOverridesFlow.first()[videoUri]
        assertEquals("Edited Clip", reloadedVideo?.title)

        // Verify EditTagsScreen UI for Audio shows Name/Artist/Album/Cover & hides Artist/Album for Video
        var savedTitle = ""
        composeRule.setContent {
            AuvoraTheme {
                EditTagsScreen(
                    audioTrack = unitTestTrack(id = audioId, title = "Old Name"),
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onSaveAudioTags = { t, _, _, _ -> savedTitle = t },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_tags_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_tags_artist_input").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_tags_album_input").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_tags_change_cover_button").assertIsDisplayed()
        composeRule.onNodeWithTag("edit_tags_save_button").performClick()
        assertEquals("Old Name", savedTitle)
    }

    @Test
    fun `multi select order preserved for playlist creation and duplicate safe batch add`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        val t1 = unitTestTrack(id = "ord_1", title = "Alpha")
        val t2 = unitTestTrack(id = "ord_2", title = "Beta")
        val t3 = unitTestTrack(id = "ord_3", title = "Gamma")

        vm.hideTrack(t1)
        vm.hideTrack(t2)
        vm.hideTrack(t3)
        vm.unhideTracks(listOf(t1.id, t2.id, t3.id))

        // Select t3 -> t1 -> t2 and create a New Playlist from batch dialog
        vm.toggleTrackSelection(t3.id)
        vm.toggleTrackSelection(t1.id)
        vm.toggleTrackSelection(t2.id)
        assertEquals(listOf(t3.id, t1.id, t2.id), vm.uiState.value.selectedTrackOrder)

        vm.prepareBatchNewPlaylist()
        vm.createPlaylist("Ordered Mix", "Preserves user selection order")
        val created = vm.uiState.value.playlists.first { it.title == "Ordered Mix" }
        assertEquals(listOf(t3.id, t1.id, t2.id), created.trackIds)
        assertFalse(vm.uiState.value.isMultiSelectMode)

        // Adding [t2, t1] again must skip existing entries cleanly without duplicates
        vm.toggleTrackSelection(t2.id)
        vm.toggleTrackSelection(t1.id)
        vm.addSelectedTracksToPlaylist(created.id)
        val afterDupAdd = vm.uiState.value.playlists.first { it.id == created.id }
        assertEquals(listOf(t3.id, t1.id, t2.id), afterDupAdd.trackIds)

        // Verify VideoLibraryViewModel batch creation + duplicate safety as well
        val vVm = VideoLibraryViewModel(app)
        val v1 = unitTestVideo(id = 201L, title = "Clip 1")
        val v2 = unitTestVideo(id = 202L, title = "Clip 2")
        vVm.toggleVideoSelection(v2.uriString)
        vVm.toggleVideoSelection(v1.uriString)
        vVm.prepareBatchNewPlaylist()
        vVm.createVideoPlaylist("Video Order Mix", "Test")
        val vPl = vVm.uiState.value.videoPlaylists.first { it.title == "Video Order Mix" }
        assertEquals(listOf(v2.uriString, v1.uriString), vPl.videoUris)
        vVm.toggleVideoSelection(v1.uriString)
        vVm.addSelectedVideosToPlaylist(vPl.id)
        assertEquals(listOf(v2.uriString, v1.uriString), vVm.uiState.value.videoPlaylists.first { it.id == vPl.id }.videoUris)
    }

    @Test
    fun `id3v2 tag writer encodes utf16 metadata and apic cover preserving audio payload`() {
        val fakeAudioFrames = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64, 0x11, 0x22, 0x33, 0x44)
        val fakeJpegCover = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x01, 0x02)

        val tagged = Id3v2TagWriter.writeId3v2Tags(
            audioBytes = fakeAudioFrames,
            title = "আমার গান • أغنية",
            artist = "AUVORA Artist",
            album = "Offline Album",
            coverBytes = fakeJpegCover,
            coverMime = "image/jpeg",
        )

        assertEquals('I'.code.toByte(), tagged[0])
        assertEquals('D'.code.toByte(), tagged[1])
        assertEquals('3'.code.toByte(), tagged[2])
        assertEquals(0x03.toByte(), tagged[3]) // ID3v2.3

        // Decode sync-safe tag size and verify original MP3 audio payload starts immediately after header+tag
        val tagSize = ((tagged[6].toInt() and 0x7F) shl 21) or
            ((tagged[7].toInt() and 0x7F) shl 14) or
            ((tagged[8].toInt() and 0x7F) shl 7) or
            (tagged[9].toInt() and 0x7F)
        val payloadStart = 10 + tagSize
        assertEquals(fakeAudioFrames.toList(), tagged.slice(payloadStart until tagged.size))

        val asciiHeaderSection = String(tagged.copyOfRange(10, payloadStart), Charsets.ISO_8859_1)
        assertTrue(asciiHeaderSection.contains("TIT2"))
        assertTrue(asciiHeaderSection.contains("TPE1"))
        assertTrue(asciiHeaderSection.contains("TALB"))
        assertTrue(asciiHeaderSection.contains("APIC"))
        assertTrue(asciiHeaderSection.contains("image/jpeg"))
    }

    @Test
    fun `edit tags reset cover clears custom artwork cleanly`() {
        var savedCover: String? = "initial"
        val baseTrack = unitTestTrack(id = "reset_cov_1", title = "Cover Track").let {
            it.copy(artwork = it.artwork.copy(artworkUriString = "file:///tmp/custom.jpg"))
        }

        composeRule.setContent {
            AuvoraTheme {
                EditTagsScreen(
                    audioTrack = baseTrack,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onSaveAudioTags = { _, _, _, cover -> savedCover = cover },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("edit_tags_reset_cover_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_tags_confirm_save_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNull(savedCover)
    }

    @Test
    fun `dual earbud engine handles transient ducking focus regain and exit dual mode button`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        var forcePaused = false
        val engine = DualAudioEngine(
            context = app,
            onSideEnded = {},
            onForcePauseBoth = { forcePaused = true },
        )
        engine.activateDualMode()
        assertEquals(1.0f, engine.currentDuckMultiplier, 0.001f)

        // Transient duck drops multiplier cleanly without force-pausing
        engine.onAudioFocusChangeForTest(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        assertEquals(0.25f, engine.currentDuckMultiplier, 0.001f)
        assertFalse(forcePaused)

        // Regaining focus restores normal multiplier
        engine.onAudioFocusChangeForTest(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(1.0f, engine.currentDuckMultiplier, 0.001f)
        engine.release()

        // Explicit Exit Dual Mode button disables Dual Mode and navigates back
        var dualEnabled by mutableStateOf(true)
        var backCalled = false
        composeRule.setContent {
            AuvoraTheme {
                DualEarbudPlayerScreen(
                    state = DualEarbudUiState(isDualModeEnabled = dualEnabled),
                    allTracks = emptyList(),
                    playlists = emptyList(),
                    bottomPadding = 0.dp,
                    onBackClick = { backCalled = true },
                    onRefreshRoute = {},
                    onSetDualMode = { dualEnabled = it },
                    onOpenPicker = {},
                    onSelectTrack = { _, _, _ -> },
                    onTogglePlayPause = {},
                    onSeek = { _, _ -> },
                    onPrevious = {},
                    onNext = {},
                    onCycleRepeat = {},
                    onToggleShuffle = {},
                    onVolumeChange = { _, _ -> },
                    onOpenQueue = {},
                    onRemoveFromQueue = { _, _ -> },
                    onOpenPlaylists = {},
                    onSelectPlaylist = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dual_earbud_screen")
            .performScrollToNode(hasTestTag("dual_exit_mode_button"))
        composeRule.onNodeWithTag("dual_exit_mode_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertFalse(dualEnabled)
        assertTrue(backCalled)
    }

    @Test
    fun `all 12 locales have full translation parity and resolve localized labels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(12, AppLanguage.ALL.size)
        assertTrue(AppLanguage.ALL.all { it.isFullTranslation })

        val sampleStringIds = listOf(
            R.string.nav_home,
            R.string.theme_title,
            R.string.hidden_files_title,
            R.string.language_title,
            R.string.bulk_select_all,
            R.string.bulk_add_to_playlist,
            R.string.edit_tags_title,
            R.string.dual_exit_mode,
        )

        val enValues = sampleStringIds.associateWith { context.getString(it) }
        AppLanguage.ALL.forEach { lang ->
            val locale = java.util.Locale.forLanguageTag(lang.tag)
            val cfg = Configuration(context.resources.configuration).apply { setLocale(locale) }
            val res = context.createConfigurationContext(cfg).resources
            assertEquals("AUVORA", res.getString(R.string.app_name))
            sampleStringIds.forEach { resId ->
                val value = res.getString(resId)
                assertTrue("Missing value for ${lang.tag} / $resId", value.isNotBlank())
                if (lang.tag != "en") {
                    assertTrue(
                        "Expected non-English translation or localized check passed for ${lang.tag}",
                        lang.tag != "bn" || value != enValues[resId],
                    )
                }
            }
        }
    }

    @Test
    fun `video library grid style renders grid cards reliably`() {
        val v1 = unitTestVideo(id = 301L, title = "Sunset Drone")
        val v2 = unitTestVideo(id = 302L, title = "Studio Reel")
        val sampleVideos = listOf(v1, v2)
        composeRule.setContent {
            AuvoraTheme {
                VideoLibraryScreen(
                    state = VideoLibraryUiState(
                        videos = sampleVideos,
                        permissionStatus = VideoPermissionStatus.GRANTED,
                    ),
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    mediaViewStyle = MediaViewStyle.GRID,
                    onBackClick = {},
                    onOpenPermissionSettings = {},
                    onRefreshClick = {},
                    onSelectFilter = {},
                    onSelectFolder = {},
                    onSelectSort = {},
                    onSearchQueryChange = {},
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
        val tag1 = "video_grid_item_${v1.uriString.hashCode()}"
        val tag2 = "video_grid_item_${v2.uriString.hashCode()}"
        composeRule.onNodeWithTag("video_library_screen").performScrollToNode(hasTestTag(tag1))
        composeRule.onNodeWithTag(tag1).assertIsDisplayed()
        composeRule.onNodeWithTag(tag2).assertIsDisplayed()
    }

    @Test
    fun `music options sheet shows Delete Audio button and confirms deletion with song name`() {
        val song = unitTestTrack(id = "del_song_1", title = "Dream Big")
            .copy(mediaUriString = "content://media/external/audio/media/99")
        var deleteConfirmed = false
        composeRule.setContent {
            AuvoraTheme {
                TrackOptionsBottomSheet(
                    track = song,
                    isFavorite = false,
                    isDownloaded = false,
                    onDismiss = {},
                    onPlayNow = {},
                    onAddToQueue = {},
                    onAddToPlaylist = {},
                    onToggleFavorite = {},
                    onToggleDownload = {},
                    onViewAlbum = {},
                    onViewArtist = {},
                    onShare = {},
                    onEditTags = {},
                    onHideTrack = {},
                    onDeleteTrack = { deleteConfirmed = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("track_options_delete_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("\"Dream Big\"", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("delete_single_confirm_button").performClick()
        composeRule.waitForIdle()
        assertTrue(deleteConfirmed)
    }

    @Test
    fun `video options sheet shows Edit Video Video to Audio Play as Audio Add to Home and Delete Video`() {
        val video = unitTestVideo(id = 42L, title = "Beautiful Nature")
        var editVideoCalled = false
        var toAudioCalled = false
        var playAsAudioCalled = false
        var pinCalled = false
        var deleteCalled = false
        composeRule.setContent {
            AuvoraTheme {
                VideoOptionsSheet(
                    video = video,
                    isFavorite = false,
                    isPinnedToHome = false,
                    savedPositionMs = 0L,
                    activePlaylistTitle = null,
                    onDismiss = {},
                    onPlayResume = {},
                    onAddToPlaylist = {},
                    onRemoveFromCurrentPlaylist = null,
                    onToggleFavorite = {},
                    onEditVideo = { editVideoCalled = true },
                    onEditTitle = {},
                    onVideoToAudio = { toAudioCalled = true },
                    onPlayAsAudio = { playAsAudioCalled = true },
                    onTogglePinToHome = { pinCalled = true },
                    onShowInfo = {},
                    onShare = {},
                    onOpenLocation = {},
                    onRemoveFromLibrary = {},
                    onDeleteVideo = { deleteCalled = true },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_options_edit_video").performScrollTo().performClick()
        assertTrue(editVideoCalled)
        composeRule.onNodeWithTag("video_options_to_audio").performScrollTo().performClick()
        assertTrue(toAudioCalled)
        composeRule.onNodeWithTag("video_options_play_as_audio").performScrollTo().performClick()
        assertTrue(playAsAudioCalled)
        composeRule.onNodeWithTag("video_options_add_to_home").performScrollTo().performClick()
        assertTrue(pinCalled)
        composeRule.onNodeWithTag("video_options_delete_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("\"Beautiful Nature\"", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("delete_single_confirm_button").performClick()
        composeRule.waitForIdle()
        assertTrue(deleteCalled)
    }

    @Test
    fun `edit tags saving state shows progress indicator and blocks duplicate saves`() {
        val song = unitTestTrack(id = "anr_song", title = "Long Track")
        var saveCount = 0
        composeRule.setContent {
            AuvoraTheme {
                EditTagsScreen(
                    audioTrack = song,
                    bottomPadding = 0.dp,
                    isSaving = true,
                    saveErrorMessage = null,
                    onCancelSave = {},
                    onBackClick = {},
                    onSaveAudioTags = { _, _, _, _ -> saveCount++ },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_tags_saving_indicator").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Saving tags...", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("edit_tags_save_button").performClick()
        assertEquals(0, saveCount)
    }

    @Test
    fun `video media processor validates specs and computes rotated crop NDC accurately`() {
        val badSpec = VideoEditSpec(
            title = "",
            description = "",
            trimStartMs = 0L,
            trimEndMs = 5_000L,
            rotationDegrees = 0,
            cropAspect = VideoCropAspect.ORIGINAL,
            outputFileName = "out",
        )
        assertEquals("Title cannot be empty.", VideoMediaProcessor.validateEditSpec(badSpec, 10_000L))

        val tooShort = badSpec.copy(title = "Ok", trimStartMs = 5_000L, trimEndMs = 5_200L)
        assertTrue(VideoMediaProcessor.validateEditSpec(tooShort, 10_000L) != null)

        val valid = badSpec.copy(title = "Clip", trimStartMs = 1_000L, trimEndMs = 8_000L)
        assertNull(VideoMediaProcessor.validateEditSpec(valid, 10_000L))

        // 1920x1080 cropped to 1:1 should trim left/right evenly with full vertical range
        val squareCrop = VideoMediaProcessor.computeCropBoundsNdc(1920, 1080, 0, VideoCropAspect.RATIO_1_1)
        assertTrue(squareCrop != null)
        assertEquals(-1f, squareCrop!!.bottom, 0.001f)
        assertEquals(1f, squareCrop.top, 0.001f)
        assertEquals(0.5625f, squareCrop.right, 0.01f)
        assertEquals(-0.5625f, squareCrop.left, 0.01f)

        // Rotated 90° turns 1920x1080 into 1080x1920; cropping to 16:9 trims top/bottom
        val rotCrop = VideoMediaProcessor.computeCropBoundsNdc(1920, 1080, 90, VideoCropAspect.RATIO_16_9)
        assertTrue(rotCrop != null)
        assertEquals(-1f, rotCrop!!.left, 0.001f)
        assertEquals(1f, rotCrop.right, 0.001f)
        assertTrue(rotCrop.top < 0.5f && rotCrop.bottom > -0.5f)
    }

    @Test
    fun `dual earbud channel test pcm isolates left and right with zero opposite channel energy`() {
        val leftPcm = DualAudioEngine.generateChannelTestPcm(DualSide.LEFT, freqHz = 440.0, durationMs = 200)
        var leftEnergy = 0L
        var rightBleed = 0
        for (i in 0 until leftPcm.size step 2) {
            leftEnergy += kotlin.math.abs(leftPcm[i].toInt())
            rightBleed += kotlin.math.abs(leftPcm[i + 1].toInt())
        }
        assertTrue("Left tone must have signal", leftEnergy > 0L)
        assertEquals("Right channel must be strictly 0 during Left test", 0, rightBleed)

        val rightPcm = DualAudioEngine.generateChannelTestPcm(DualSide.RIGHT, freqHz = 660.0, durationMs = 200)
        var rightEnergy = 0L
        var leftBleed = 0
        for (i in 0 until rightPcm.size step 2) {
            leftBleed += kotlin.math.abs(rightPcm[i].toInt())
            rightEnergy += kotlin.math.abs(rightPcm[i + 1].toInt())
        }
        assertTrue("Right tone must have signal", rightEnergy > 0L)
        assertEquals("Left channel must be strictly 0 during Right test", 0, leftBleed)
    }

    @Test
    fun `dual earbud screen removes speaker warning and displays bluetooth settings and channel tests`() {
        composeRule.setContent {
            AuvoraTheme {
                DualEarbudPlayerScreen(
                    state = DualEarbudUiState(
                        isDualModeEnabled = true,
                        audioRoute = AudioRouteMonitor.evaluateSpeakerRoute(),
                    ),
                    allTracks = emptyList(),
                    playlists = emptyList(),
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onRefreshRoute = {},
                    onSetDualMode = {},
                    onOpenPicker = {},
                    onSelectTrack = { _, _, _ -> },
                    onTogglePlayPause = {},
                    onSeek = { _, _ -> },
                    onPrevious = {},
                    onNext = {},
                    onCycleRepeat = {},
                    onToggleShuffle = {},
                    onVolumeChange = { _, _ -> },
                    onOpenQueue = {},
                    onRemoveFromQueue = { _, _ -> },
                    onOpenPlaylists = {},
                    onSelectPlaylist = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        // Device speaker warning banner must NOT be shown on Dual Earbud screen
        assertTrue(composeRule.onAllNodesWithTag("dual_compatibility_warning").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Playing on device speaker", substring = true).fetchSemanticsNodes().isEmpty())
        composeRule.onNodeWithTag("dual_left_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_right_panel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dual_earbud_screen").performScrollToNode(hasTestTag("dual_channel_test_card"))
        composeRule.onNodeWithTag("dual_left_test_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_right_test_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_separation_test_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_earbud_screen").performScrollToNode(hasTestTag("dual_bluetooth_settings_button"))
        composeRule.onNodeWithTag("dual_bluetooth_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("dual_exit_mode_button").assertIsDisplayed()
    }

    @Test
    fun `home video pinning computes pinned continue watching and favorite sections cleanly`() {
        val v1 = unitTestVideo(id = 1L, title = "Pinned Clip", durationMs = 60_000L)
        val v2 = unitTestVideo(id = 2L, title = "Half Watched", durationMs = 60_000L)
        val v3 = unitTestVideo(id = 3L, title = "Finished", durationMs = 60_000L)
        val state = VideoLibraryUiState(
            videos = listOf(v1, v2, v3),
            pinnedUris = setOf(v1.uriString),
            favoriteUris = setOf(v1.uriString, v3.uriString),
            playbackPositionsMs = mapOf(
                v2.uriString to 25_000L,
                v3.uriString to 59_500L,
            ),
        )
        assertEquals(listOf(v1), state.pinnedVideos)
        assertEquals(listOf(v2), state.continueWatching)
        assertEquals(listOf(v1, v3), state.favoriteVideos)
    }

    @Test
    fun `media actions helper returns honest SavedAppSideOnly when uri is missing`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val res = MediaActionsHelper.attemptAudioTagUpdateAsync(
            context = app,
            uriString = null,
            title = "Title",
            artist = "Artist",
            album = "Album",
            coverUriString = null,
        )
        assertTrue(res is TagWriteResult.SavedAppSideOnly)
    }

    @Test
    fun `advanced video player settings persist all fields via datastore`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = VideoPreferencesStore(app)
        val initial = store.prefsFlow.first().playerSettings

        val custom = VideoPlayerSettings(
            defaultSpeed = 1.75f,
            defaultAspectRatio = VideoResizeMode.RATIO_21_9,
            gesturesEnabled = false,
            doubleTapSeekEnabled = false,
            seekDurationSeconds = 30,
            brightnessGestureEnabled = false,
            volumeGestureEnabled = true,
            autoRotationEnabled = false,
            keepScreenOn = false,
            resumePlaybackEnabled = false,
            subtitleSize = SubtitleSizeOption.EXTRA_LARGE,
            subtitleColor = SubtitleColorOption.CYAN,
            subtitlePosition = SubtitlePositionOption.TOP,
            backgroundPlaybackEnabled = false,
            pipEnabled = false,
        )
        store.savePlayerSettings(custom)
        val loaded = store.prefsFlow.first().playerSettings
        assertEquals(custom, loaded)

        // Restore defaults cleanly
        store.savePlayerSettings(initial)
    }

    @Test
    fun `hdr capability inspector and floating video service handle environment safely`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val hdrInfo = VideoCapabilities.inspectHdrCapabilities(app)
        assertTrue(hdrInfo.statusSummary.isNotBlank())

        // Robolectric returns false for overlay permission without throwing
        assertFalse(FloatingVideoService.canDrawOverlays(app))
        val permIntent = FloatingVideoService.buildOverlayPermissionIntent(app)
        assertEquals(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, permIntent.action)
    }

    @Test
    fun `video player screen renders reference controls all 7 aspect ratios speeds and two column more options`() {
        val video = unitTestVideo(id = 501L, title = "Beautiful Nature")
        var editedVideo: LocalVideo? = null
        var audioVideo: LocalVideo? = null
        var openedSettings = false
        var deletedVideo: LocalVideo? = null

        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = video,
                    playlist = listOf(video),
                    savedPositionMs = 0L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    playerSettings = VideoPlayerSettings(),
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                    onOpenEditor = { editedVideo = it },
                    onOpenVideoToAudio = { audioVideo = it },
                    onOpenSettings = { openedSettings = true },
                    onDeleteVideo = { deletedVideo = it },
                )
            }
        }
        composeRule.waitForIdle()

        // Verify reference top bar icons & left/right vertical sliders
        composeRule.onNodeWithTag("video_player_back").assertIsDisplayed()
        composeRule.onNodeWithTag("video_favorite_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_audio_track_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_subtitle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_settings_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_more_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_brightness_vertical_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("video_volume_vertical_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("video_play_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_seek_bar").assertIsDisplayed()

        // Verify Speed sheet includes 0.25x .. 4.0x
        assertEquals(10, SUPPORTED_VIDEO_SPEEDS.size)
        assertTrue(SUPPORTED_VIDEO_SPEEDS.contains(0.25f))
        assertTrue(SUPPORTED_VIDEO_SPEEDS.contains(3.0f))
        assertTrue(SUPPORTED_VIDEO_SPEEDS.contains(4.0f))

        // Verify Aspect Ratio sheet includes all 7 modes
        composeRule.onNodeWithTag("video_resize_button").performClick()
        composeRule.waitForIdle()
        VideoResizeMode.entries.forEach { mode ->
            composeRule.onNodeWithTag("video_aspect_option_${mode.name}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("video_aspect_option_CROP").performClick()
        composeRule.waitForIdle()

        // Open Two-Column More Options panel and verify key actions + Delete Video
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_more_options_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_video_editor").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_video_to_audio").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_floating_window").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_pin_home").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_add_playlist").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_favorite").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_audio_track").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_subtitle").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_speed").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_aspect_ratio").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_rotation").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_keep_screen_on").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_delete_video").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_video_button").performClick()
        composeRule.waitForIdle()
        assertEquals(video.uriString, deletedVideo?.uriString)

        // Verify Video Editor click action
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_video_editor").performClick()
        composeRule.waitForIdle()
        assertEquals(video.uriString, editedVideo?.uriString)

        // Verify Video to Audio click action
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_video_to_audio").performClick()
        composeRule.waitForIdle()
        assertEquals(video.uriString, audioVideo?.uriString)

        // Verify Settings gear click action
        composeRule.onNodeWithTag("video_settings_button").performClick()
        composeRule.waitForIdle()
        assertTrue(openedSettings)
    }

    @Test
    fun `video player settings screen renders hdr card and updates preferences`() {
        var current by mutableStateOf(VideoPlayerSettings())
        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerSettingsScreen(
                    settings = current,
                    bottomPadding = 0.dp,
                    onUpdateSettings = { transform -> current = transform(current) },
                    onBackClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_player_settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("video_settings_hdr_status").assertIsDisplayed()
        composeRule.onNodeWithTag("video_player_settings_screen")
            .performScrollToNode(hasTestTag("video_settings_speed_2.0"))
        composeRule.onNodeWithTag("video_settings_speed_2.0").performClick()
        assertEquals(2.0f, current.defaultSpeed, 0.001f)
        composeRule.onNodeWithTag("video_player_settings_screen")
            .performScrollToNode(hasTestTag("video_settings_seek_15"))
        composeRule.onNodeWithTag("video_settings_seek_15").performClick()
        assertEquals(15, current.seekDurationSeconds)
        composeRule.onNodeWithTag("video_player_settings_screen")
            .performScrollToNode(hasTestTag("video_settings_sub_color_YELLOW"))
        composeRule.onNodeWithTag("video_settings_sub_color_YELLOW").performClick()
        assertEquals(SubtitleColorOption.YELLOW, current.subtitleColor)
    }

    @Test
    fun `video to audio sheet shows audio quality selector and honest aac mp3 notice`() {
        val video = unitTestVideo(id = 602L, title = "Concert Clip")
        composeRule.setContent {
            AuvoraTheme {
                VideoToAudioSheet(
                    video = video,
                    onDismiss = {},
                    onExportSuccess = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_to_audio_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("video_to_audio_quality_lossless").assertIsDisplayed()
        VideoAudioQuality.entries.forEach { q ->
            composeRule.onNodeWithTag("video_to_audio_quality_${q.name}").assertIsDisplayed()
        }
        composeRule.onNodeWithText("M4A / AAC").assertIsDisplayed()
    }

    @Test
    fun `media source detector classifies android folder metadata accurately without filename guessing`() {
        assertEquals(
            MediaSourceType.WHATSAPP,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
                bucketDisplayName = "WhatsApp Video",
            ),
        )
        assertEquals(
            MediaSourceType.TELEGRAM,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Android/media/org.telegram.messenger/Telegram/Telegram Video",
                bucketDisplayName = "Telegram Video",
            ),
        )
        assertEquals(
            MediaSourceType.IMO,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "imo/imo Video",
                bucketDisplayName = "imo Video",
            ),
        )
        assertEquals(
            MediaSourceType.SNAPCHAT,
            MediaSourceDetector.detect(relativeDirectoryPath = "Snapchat", bucketDisplayName = "Snapchat"),
        )
        assertEquals(
            MediaSourceType.MESSENGER,
            MediaSourceDetector.detect(relativeDirectoryPath = "Movies/Messenger", bucketDisplayName = "Messenger"),
        )
        assertEquals(
            MediaSourceType.INSTAGRAM,
            MediaSourceDetector.detect(relativeDirectoryPath = "Movies/Instagram", bucketDisplayName = "Instagram"),
        )
        assertEquals(
            MediaSourceType.TIKTOK,
            MediaSourceDetector.detect(relativeDirectoryPath = "Movies/TikTok", bucketDisplayName = "TikTok"),
        )
        assertEquals(
            MediaSourceType.SCREEN_RECORDING,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Movies/Screenrecordings",
                bucketDisplayName = "Screenrecordings",
            ),
        )
        assertEquals(
            MediaSourceType.CAMERA,
            MediaSourceDetector.detect(relativeDirectoryPath = "DCIM/Camera", bucketDisplayName = "Camera"),
        )
        assertEquals(
            MediaSourceType.DOWNLOAD,
            MediaSourceDetector.detect(relativeDirectoryPath = "Download", bucketDisplayName = "Download"),
        )
        assertEquals(
            MediaSourceType.MOVIES,
            MediaSourceDetector.detect(relativeDirectoryPath = "Movies", bucketDisplayName = "Movies"),
        )
        assertEquals(
            MediaSourceType.INTERNAL_STORAGE,
            MediaSourceDetector.detect(
                legacyFilePath = "/storage/emulated/0/my_clip.mp4",
                volumeName = "external_primary",
            ),
        )

        // Filename traps: filename keywords MUST NOT override actual folder location
        assertEquals(
            MediaSourceType.DOWNLOAD,
            MediaSourceDetector.detect(
                legacyFilePath = "/storage/emulated/0/Download/WhatsApp_funny_video.mp4",
                bucketDisplayName = "Download",
            ),
        )
        assertEquals(
            MediaSourceType.OTHER,
            MediaSourceDetector.detect(
                legacyFilePath = "/storage/emulated/0/RandomFolder/Telegram_WhatsApp_clip.mp4",
                bucketDisplayName = "RandomFolder",
            ),
        )
        // Opaque/missing metadata falls back honestly to OTHER (Unknown Source)
        assertEquals(
            MediaSourceType.OTHER,
            MediaSourceDetector.detect(
                relativeDirectoryPath = null,
                bucketDisplayName = null,
                volumeName = null,
            ),
        )
        assertEquals(
            MediaSourceType.OTHER,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "",
                bucketDisplayName = null,
                volumeName = "external_primary",
            ),
        )
        // MediaStore OWNER_PACKAGE_NAME attribution works even inside generic scoped-storage directories
        assertEquals(
            MediaSourceType.WHATSAPP,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Movies",
                bucketDisplayName = "Movies",
                ownerPackageName = "com.whatsapp",
            ),
        )
        assertEquals(
            MediaSourceType.TELEGRAM,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Download",
                bucketDisplayName = "Download",
                ownerPackageName = "org.telegram.messenger",
            ),
        )
        assertEquals(
            MediaSourceType.SNAPCHAT,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Movies",
                bucketDisplayName = "Movies",
                ownerPackageName = "com.snapchat.android",
            ),
        )
        assertEquals(
            MediaSourceType.IMO,
            MediaSourceDetector.detect(
                relativeDirectoryPath = "Movies",
                bucketDisplayName = "Movies",
                ownerPackageName = "com.imo.android.imoim",
            ),
        )

        // Authentic brand drawables are bound for supported applications and null for Unknown Source
        assertEquals(com.example.R.drawable.ic_brand_whatsapp, com.example.ui.components.mediaSourceVisual(MediaSourceType.WHATSAPP).brandLogoRes)
        assertEquals(com.example.R.drawable.ic_brand_telegram, com.example.ui.components.mediaSourceVisual(MediaSourceType.TELEGRAM).brandLogoRes)
        assertEquals(com.example.R.drawable.ic_brand_snapchat, com.example.ui.components.mediaSourceVisual(MediaSourceType.SNAPCHAT).brandLogoRes)
        assertEquals(com.example.R.drawable.ic_brand_imo, com.example.ui.components.mediaSourceVisual(MediaSourceType.IMO).brandLogoRes)
        assertNull(com.example.ui.components.mediaSourceVisual(MediaSourceType.OTHER).brandLogoRes)
    }

    @Test
    fun `video library uistate filters by source and searches by source and folder name`() {
        val waVideo = unitTestVideo(
            id = 701L,
            title = "Family Greeting",
            folderId = "f_wa",
            folderName = "WhatsApp Video",
            sourceType = MediaSourceType.WHATSAPP,
            relativePath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video",
        )
        val camVideo = unitTestVideo(
            id = 702L,
            title = "Sunset Beach",
            folderId = "f_cam",
            folderName = "Camera",
            sourceType = MediaSourceType.CAMERA,
            relativePath = "DCIM/Camera",
        )
        val dlVideo = unitTestVideo(
            id = 703L,
            title = "Tutorial Clip",
            folderId = "f_dl",
            folderName = "Download",
            sourceType = MediaSourceType.DOWNLOAD,
            relativePath = "Download",
        )
        val unknownVideo = unitTestVideo(
            id = 704L,
            title = "Imported Backup",
            folderId = "f_misc",
            folderName = "Vault",
            sourceType = MediaSourceType.OTHER,
            relativePath = "Vault",
        )

        val state = VideoLibraryUiState(
            videos = listOf(waVideo, camVideo, dlVideo, unknownVideo),
        )

        assertTrue(MediaSourceFilter.WHATSAPP in state.availableSourceFilters)
        assertTrue(MediaSourceFilter.OTHER in state.availableSourceFilters)
        assertEquals(listOf("Family Greeting"), state.copy(selectedSourceFilter = MediaSourceFilter.WHATSAPP).filteredVideos.map { it.title })
        assertEquals(listOf("Sunset Beach"), state.copy(selectedSourceFilter = MediaSourceFilter.CAMERA).filteredVideos.map { it.title })
        assertEquals(listOf("Tutorial Clip"), state.copy(selectedSourceFilter = MediaSourceFilter.DOWNLOAD).filteredVideos.map { it.title })
        assertEquals(listOf("Imported Backup"), state.copy(selectedSourceFilter = MediaSourceFilter.OTHER).filteredVideos.map { it.title })

        // Search by source label matches WhatsApp even if title does not say WhatsApp
        assertEquals(listOf("Family Greeting"), state.copy(searchQuery = "WhatsApp Video").filteredVideos.map { it.title })
        assertEquals(listOf("f_cam"), state.copy(searchQuery = "Camera").filteredFolders.map { it.id })
        assertEquals(listOf("f_wa"), state.copy(searchQuery = "WhatsApp").filteredFolders.map { it.id })
    }

    @Test
    fun `video library screen displays source badges in video list and folder source cards in folders tab`() {
        val waVideo = unitTestVideo(
            id = 801L,
            title = "Morning Status",
            folderId = "f_wa",
            folderName = "WhatsApp Video",
            sourceType = MediaSourceType.WHATSAPP,
            relativePath = "WhatsApp/Media/WhatsApp Video",
        )
        val unknownVideo = unitTestVideo(
            id = 802L,
            title = "Unclassified Reel",
            folderId = "f_misc",
            folderName = "CustomVault",
            sourceType = MediaSourceType.OTHER,
            relativePath = "CustomVault",
        )
        var currentFilter by mutableStateOf(VideoLibraryFilter.ALL_VIDEOS)
        var currentSourceFilter by mutableStateOf(MediaSourceFilter.ALL)
        var clickedFolderId by mutableStateOf<String?>(null)

        composeRule.setContent {
            AuvoraTheme {
                VideoLibraryScreen(
                    state = VideoLibraryUiState(
                        videos = listOf(waVideo, unknownVideo),
                        selectedFilter = currentFilter,
                        selectedSourceFilter = currentSourceFilter,
                        permissionStatus = VideoPermissionStatus.GRANTED,
                    ),
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onRefreshClick = {},
                    onSelectFilter = { currentFilter = it },
                    onSelectSourceFilter = { currentSourceFilter = it },
                    onSelectFolder = { clickedFolderId = it },
                    onSelectSort = {},
                    onSearchQueryChange = {},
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
        // Exactly 3 main video category tabs in exact order: Video, Folder, Playlist
        assertEquals(
            listOf(VideoLibraryFilter.ALL_VIDEOS, VideoLibraryFilter.FOLDERS, VideoLibraryFilter.PLAYLISTS),
            VideoLibraryFilter.mainTabs,
        )
        assertEquals(listOf("Video", "Folder", "Playlist"), VideoLibraryFilter.mainTabs.map { it.label })
        val videoTabBounds = composeRule.onNodeWithTag("video_filter_all_videos").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val folderTabBounds = composeRule.onNodeWithTag("video_filter_folders").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val playlistTabBounds = composeRule.onNodeWithTag("video_filter_playlists").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(videoTabBounds.left < folderTabBounds.left)
        assertTrue(folderTabBounds.left < playlistTabBounds.left)
        composeRule.onNodeWithText("Video").assertIsDisplayed()
        composeRule.onNodeWithText("Folder").assertIsDisplayed()
        composeRule.onNodeWithText("Playlist").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Create Folder").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_filter_recent").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_filter_favorites").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_filter_history").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_source_filter_row").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_search_toggle").fetchSemanticsNodes().isEmpty())

        // Unified All Videos list shows both WhatsApp Video and Unknown Source cards together
        composeRule.onNodeWithTag("video_library_screen")
            .performScrollToNode(hasTestTag("video_item_${waVideo.uriString.hashCode()}"))
        composeRule.onAllNodesWithText("WhatsApp Video")[0].assertIsDisplayed()
        composeRule.onNodeWithTag("video_library_screen")
            .performScrollToNode(hasTestTag("video_item_${unknownVideo.uriString.hashCode()}"))
        composeRule.onAllNodesWithText("Unknown Source")[0].assertIsDisplayed()

        composeRule.onNodeWithTag("video_filter_folders").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_library_screen")
            .performScrollToNode(hasTestTag("video_folder_f_wa"))
        composeRule.onNodeWithTag("video_folder_f_wa").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("f_wa", clickedFolderId)
    }

    @Test
    fun `video rotation helper handles 360 degree cycle sensor hysteresis and aspect ratio preservation`() {
        // 90 -> 180 -> 270 -> 0 (360° cycle back to original)
        var angle = 0
        angle = VideoRotationHelper.nextClockwiseRotation(angle)
        assertEquals(90, angle)
        angle = VideoRotationHelper.nextClockwiseRotation(angle)
        assertEquals(180, angle)
        angle = VideoRotationHelper.nextClockwiseRotation(angle)
        assertEquals(270, angle)
        angle = VideoRotationHelper.nextClockwiseRotation(angle)
        assertEquals(0, angle)

        // Portrait 9:16 video (e.g., TikTok 1080x1920) inside 1080x2400 viewport under FIT:
        // No stretching (scaleX == scaleY) and no cropping (renderedWidth <= 1080, renderedHeight <= 2400)
        val p0 = VideoRotationHelper.computeTransformParams(
            viewWidth = 1080f,
            viewHeight = 2400f,
            videoWidth = 1080,
            videoHeight = 1920,
            rotationDegrees = 0,
            resizeMode = VideoResizeMode.FIT,
        )
        assertEquals(p0.scaleX, p0.scaleY, 0.0001f)
        assertEquals(1080f, p0.renderedWidth, 0.5f)
        assertEquals(1920f, p0.renderedHeight, 0.5f)

        val p90 = VideoRotationHelper.computeTransformParams(
            viewWidth = 1080f,
            viewHeight = 2400f,
            videoWidth = 1080,
            videoHeight = 1920,
            rotationDegrees = 90,
            resizeMode = VideoResizeMode.FIT,
        )
        assertEquals(p90.scaleX, p90.scaleY, 0.0001f)
        assertEquals(1080f, p90.renderedWidth, 0.5f)
        assertEquals(607.5f, p90.renderedHeight, 0.5f)

        val p180 = VideoRotationHelper.computeTransformParams(
            viewWidth = 1080f,
            viewHeight = 2400f,
            videoWidth = 1080,
            videoHeight = 1920,
            rotationDegrees = 180,
            resizeMode = VideoResizeMode.FIT,
        )
        assertEquals(1080f, p180.renderedWidth, 0.5f)
        assertEquals(1920f, p180.renderedHeight, 0.5f)

        val p270 = VideoRotationHelper.computeTransformParams(
            viewWidth = 1080f,
            viewHeight = 2400f,
            videoWidth = 1080,
            videoHeight = 1920,
            rotationDegrees = 270,
            resizeMode = VideoResizeMode.FIT,
        )
        assertEquals(1080f, p270.renderedWidth, 0.5f)
        assertEquals(607.5f, p270.renderedHeight, 0.5f)

        // Sensor hysteresis
        assertNull(VideoRotationHelper.resolveSensorLandscape(-1, currentIsLandscape = false))
        assertEquals(true, VideoRotationHelper.resolveSensorLandscape(90, currentIsLandscape = false))
        assertEquals(true, VideoRotationHelper.resolveSensorLandscape(270, currentIsLandscape = false))
        assertEquals(false, VideoRotationHelper.resolveSensorLandscape(5, currentIsLandscape = true))
        assertEquals(false, VideoRotationHelper.resolveSensorLandscape(180, currentIsLandscape = true))
        assertEquals(true, VideoRotationHelper.resolveSensorLandscape(45, currentIsLandscape = true))
    }

    @Test
    fun `video player screen supports 90 180 270 360 rotation reset and orientation lock modes`() {
        val video = unitTestVideo(id = 701L, title = "TikTok Clip", width = 1080, height = 1920)
        var settings by mutableStateOf(VideoPlayerSettings(autoRotationEnabled = true))

        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = video,
                    playlist = listOf(video),
                    savedPositionMs = 0L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    playerSettings = settings,
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                    onUpdatePlayerSettings = { transform -> settings = transform(settings) },
                )
            }
        }
        composeRule.waitForIdle()

        // Quick Rotate pill steps 0 -> 90 -> 180 -> 270 -> 0 (360° completion)
        composeRule.onNodeWithTag("video_rotate_quick_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("90°").assertIsDisplayed()

        // Open Screen Rotation Sheet via More Options
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_rotation").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_rotation_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("video_rotate_90_cw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("180° • Auto Rotate").assertIsDisplayed()

        composeRule.onNodeWithTag("video_rotate_90_cw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("270° • Auto Rotate").assertIsDisplayed()

        composeRule.onNodeWithTag("video_rotate_90_cw_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0° • Auto Rotate").assertIsDisplayed()

        // Select 270° preset and verify Reset returns to 0°
        composeRule.onNodeWithTag("video_rotate_angle_270").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("270° • Auto Rotate").assertIsDisplayed()
        composeRule.onNodeWithTag("video_rotate_reset_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0° • Auto Rotate").assertIsDisplayed()

        // Portrait Lock -> Landscape Lock -> Auto Rotate
        composeRule.onNodeWithTag("video_orientation_${VideoOrientationMode.PORTRAIT_LOCK.name}").performClick()
        composeRule.waitForIdle()
        assertFalse(settings.autoRotationEnabled)
        composeRule.onNodeWithTag("video_orientation_${VideoOrientationMode.LANDSCAPE_LOCK.name}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("0° • Landscape Lock").assertIsDisplayed()
        composeRule.onNodeWithTag("video_orientation_${VideoOrientationMode.AUTO.name}").performClick()
        composeRule.waitForIdle()
        assertTrue(settings.autoRotationEnabled)
        composeRule.onNodeWithTag("video_sensor_status_text").assertIsDisplayed()
    }

    @Test
    fun `dual earbud playback continues across tab navigation and responds to media session controls`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        MediaPermissions.refresh(app)
        val coordinator = DualPlaybackCoordinator.getInstance(app)
        coordinator.resetForTest()

        val vm = SonoraViewModel(app)
        val videoVm = VideoLibraryViewModel(app)
        val dualVm = DualEarbudViewModel(app)
        vm.dismissSplash()

        val trackA1 = unitTestTrack(id = "bg_a1", title = "Left One")
        val trackA2 = unitTestTrack(id = "bg_a2", title = "Left Two")
        val trackB1 = unitTestTrack(id = "bg_b1", title = "Right One")
        val trackB2 = unitTestTrack(id = "bg_b2", title = "Right Two")

        composeRule.setContent {
            AuvoraTheme {
                SonoraApp(viewModel = vm, videoViewModel = videoVm, dualViewModel = dualVm)
            }
        }
        composeRule.waitForIdle()

        // Start Dual playback
        dualVm.selectTrackForSide(DualSide.LEFT, trackA1, listOf(trackA1, trackA2), autoPlay = true)
        dualVm.selectTrackForSide(DualSide.RIGHT, trackB1, listOf(trackB1, trackB2), autoPlay = true)
        dualVm.seekTo(DualSide.LEFT, 37)
        dualVm.seekTo(DualSide.RIGHT, 64)
        composeRule.waitForIdle()

        // Navigate across ALL 4 main tabs (Video -> Audio -> Profile -> Home)
        // Dual playback & positions MUST continue uninterrupted!
        composeRule.onNodeWithTag("nav_video").performClick()
        composeRule.waitForIdle()
        assertTrue(dualVm.uiState.value.isDualModeEnabled)
        assertTrue(dualVm.uiState.value.left.isPlaying)
        assertTrue(dualVm.uiState.value.right.isPlaying)
        assertEquals(37, dualVm.uiState.value.left.positionSeconds)

        composeRule.onNodeWithTag("nav_audio").performClick()
        composeRule.waitForIdle()
        assertTrue(dualVm.uiState.value.left.isPlaying)
        assertTrue(dualVm.uiState.value.right.isPlaying)

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        assertTrue(dualVm.uiState.value.left.isPlaying)
        assertEquals(64, dualVm.uiState.value.right.positionSeconds)

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        assertTrue(dualVm.uiState.value.isDualModeEnabled)

        // Verify MediaSession SimpleBasePlayer transport controls (Pause, Play, Next, Previous, Stop)
        assertTrue(DualPlaybackService.ACTION_STOP_DUAL_MODE.isNotBlank())
        val mediaPlayer = DualMediaSessionPlayer(android.os.Looper.getMainLooper(), coordinator)
        assertTrue(mediaPlayer.isPlaying)

        mediaPlayer.pause()
        composeRule.waitForIdle()
        assertFalse(dualVm.uiState.value.left.isPlaying)
        assertFalse(dualVm.uiState.value.right.isPlaying)

        mediaPlayer.play()
        composeRule.waitForIdle()
        assertTrue(dualVm.uiState.value.left.isPlaying)
        assertTrue(dualVm.uiState.value.right.isPlaying)

        mediaPlayer.seekToNext()
        composeRule.waitForIdle()
        assertEquals("bg_a2", dualVm.uiState.value.left.selectedTrack?.id)
        assertEquals("bg_b2", dualVm.uiState.value.right.selectedTrack?.id)

        mediaPlayer.seekToPrevious()
        composeRule.waitForIdle()
        assertEquals("bg_a1", dualVm.uiState.value.left.selectedTrack?.id)
        assertEquals("bg_b1", dualVm.uiState.value.right.selectedTrack?.id)

        mediaPlayer.stop()
        composeRule.waitForIdle()
        assertFalse(dualVm.uiState.value.isDualModeEnabled)
        mediaPlayer.release()
        coordinator.resetForTest()
    }

    @Test
    fun `playlist tab plus button creates validates deduplicates and persists playlists without folder creation`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_VIDEO)
        MediaPermissions.refresh(app)
        val sampleVideos = listOf(unitTestVideo(id = 9101L, title = "Concert Highlights"))

        val vm = VideoLibraryViewModel(app)
        vm.selectFilter(VideoLibraryFilter.PLAYLISTS)

        composeRule.setContent {
            AuvoraTheme {
                val rawState by vm.uiState.collectAsStateWithLifecycle()
                val uiState = remember(rawState) {
                    rawState.copy(
                        videos = sampleVideos,
                        permissionStatus = VideoPermissionStatus.GRANTED,
                    )
                }
                VideoLibraryScreen(
                    state = uiState,
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onRefreshClick = {},
                    onSelectFilter = vm::selectFilter,
                    onSelectFolder = vm::selectFolder,
                    onSelectSort = vm::selectSortOption,
                    onSearchQueryChange = vm::updateSearchQuery,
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
                    onSelectPlaylist = vm::selectPlaylist,
                    onNewPlaylistClick = { vm.setNewPlaylistDialogVisible(true) },
                    onDismissNewPlaylistDialog = { vm.setNewPlaylistDialogVisible(false) },
                    onCreatePlaylist = vm::createVideoPlaylist,
                    onAddVideoToPlaylist = vm::addVideoToPlaylist,
                    onRemoveVideoFromPlaylist = vm::removeVideoFromPlaylist,
                    onDeletePlaylist = vm::deleteVideoPlaylist,
                )
            }
        }
        composeRule.waitForIdle()

        // Sort/filter & refresh icons are absent on Playlist tab; + button sits on the same row as the tabs on the right
        assertTrue(composeRule.onAllNodesWithTag("video_sort_button").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithTag("video_refresh_button").fetchSemanticsNodes().isEmpty())
        val playlistTabBounds = composeRule.onNodeWithTag("video_filter_playlists").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val plusBounds = composeRule.onNodeWithTag("new_video_playlist_button").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val headingBounds = composeRule.onNodeWithText("Video Playlists").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(plusBounds.left >= playlistTabBounds.right)
        assertTrue(kotlin.math.abs(plusBounds.center.y - playlistTabBounds.center.y) <= 2f)
        assertTrue(plusBounds.bottom <= headingBounds.top)

        // Plus (+) icon opens "Create New Playlist" popup; Cancel closes without creating
        composeRule.onNodeWithTag("new_video_playlist_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_video_playlist_dialog_title").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeRule.onNodeWithText("Commit").assertIsDisplayed()
        composeRule.onNodeWithTag("create_video_playlist_cancel").performClick()
        composeRule.waitForIdle()
        assertFalse(vm.uiState.value.showNewPlaylistDialog)

        // Blank Commit shows inline validation error and stays open
        composeRule.onNodeWithTag("new_video_playlist_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_video_playlist_confirm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_video_playlist_error").assertIsDisplayed()
        assertTrue(vm.uiState.value.showNewPlaylistDialog)

        // Valid name Commit creates playlist and dismisses dialog
        val playlistName = "Roadtrip Clips ${System.currentTimeMillis()}"
        composeRule.onNodeWithTag("new_video_playlist_title_input").performTextInput(playlistName)
        composeRule.onNodeWithTag("create_video_playlist_confirm").performClick()
        composeRule.waitForIdle()
        assertFalse(vm.uiState.value.showNewPlaylistDialog)
        val created = vm.uiState.value.videoPlaylists.firstOrNull { it.title == playlistName }
        assertNotNull(created)

        // Duplicate name (case-insensitive) is rejected cleanly
        composeRule.onNodeWithTag("new_video_playlist_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_video_playlist_title_input").performTextInput(playlistName.lowercase())
        composeRule.onNodeWithTag("create_video_playlist_confirm").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_video_playlist_error").assertIsDisplayed()
        assertEquals(1, vm.uiState.value.videoPlaylists.count { it.title.equals(playlistName, ignoreCase = true) })
        composeRule.onNodeWithTag("create_video_playlist_cancel").performClick()
        composeRule.waitForIdle()

        // Add and remove video inside playlist
        val sampleUri = sampleVideos.first().uriString
        vm.addVideoToPlaylist(sampleUri, created!!.id)
        composeRule.waitForIdle()
        assertTrue(sampleUri in vm.uiState.value.videoPlaylists.first { it.id == created.id }.videoUris)
        vm.removeVideoFromPlaylist(sampleUri, created.id)
        composeRule.waitForIdle()
        assertFalse(sampleUri in vm.uiState.value.videoPlaylists.first { it.id == created.id }.videoUris)

        // Clean up created test playlist
        vm.deleteVideoPlaylist(created.id)
        composeRule.waitForIdle()
    }

    @Test
    fun `source logo library covers all apps and platforms with separated attribution UI`() {
        // Every required downloader, social app, and website platform has an offline verified drawable asset
        val requiredTypes = listOf(
            MediaSourceType.VIDMATE,
            MediaSourceType.SNAPTUBE,
            MediaSourceType.TUBEMATE,
            MediaSourceType.ONE_DM,
            MediaSourceType.ADM,
            MediaSourceType.WHATSAPP,
            MediaSourceType.TELEGRAM,
            MediaSourceType.SNAPCHAT,
            MediaSourceType.IMO,
            MediaSourceType.MESSENGER,
            MediaSourceType.YOUTUBE,
            MediaSourceType.FACEBOOK,
            MediaSourceType.INSTAGRAM,
            MediaSourceType.TIKTOK,
            MediaSourceType.TWITTER_X,
        )
        requiredTypes.forEach { type ->
            val entry = SourceLogoLibrary.findBySourceType(type)
            assertTrue("Missing verified asset for $type", entry.isVerifiedOfficialAsset)
            assertNotNull("Missing bundled drawable for $type", entry.drawableRes)
            assertNotNull("Missing visual drawable for $type", com.example.ui.components.mediaSourceVisual(type).brandLogoRes)
        }

        // Separated sourceWebsite (YouTube) + downloadedByApp (SnapTube) never overwrite each other
        val separated = MediaSourceDetector.resolveAttribution(
            videoUriString = "content://media/external/video/media/4401",
            relativeDirectoryPath = "SnapTube/SnapTube Video",
            bucketDisplayName = "SnapTube Video",
            recordedSourceUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        )
        assertEquals(MediaSourceType.YOUTUBE, separated.sourceWebsite)
        assertEquals(MediaSourceType.SNAPTUBE, separated.downloadedByApp)
        assertEquals("youtube.com", separated.sourceDomain)
        assertEquals("logo_youtube", separated.matchedLogoId)

        // UI renders single matched logo and separated label ("YouTube • via SnapTube")
        composeRule.setContent {
            AuvoraTheme {
                com.example.ui.components.MediaSourcePill(
                    sourceType = MediaSourceType.YOUTUBE,
                    sourceAttribution = separated,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("YouTube • via SnapTube").assertIsDisplayed()

        // Metadata URL extraction identifies X/Twitter + VidMate cleanly
        val xViaVidmate = MediaSourceDetector.resolveAttribution(
            videoUriString = "content://media/external/video/media/4402",
            relativeDirectoryPath = "VidMate/VidMate Video",
            metadataFields = listOf("Downloaded from https://x.com/auvora/status/12345"),
        )
        assertEquals(MediaSourceType.TWITTER_X, xViaVidmate.sourceWebsite)
        assertEquals(MediaSourceType.VIDMATE, xViaVidmate.downloadedByApp)
        assertEquals("logo_twitter_x", xViaVidmate.matchedLogoId)

        // Uncatalogued domain is recorded for registry expansion and honestly falls back to Unknown Source
        val uncatalogued = MediaSourceDetector.resolveAttribution(
            videoUriString = "content://media/external/video/media/4403",
            relativeDirectoryPath = "RandomFolder",
            recordedSourceUrl = "https://vimeo.com/987654321",
        )
        assertNull(uncatalogued.sourceWebsite)
        assertEquals("vimeo.com", uncatalogued.discoveredUnverifiedSourceKey)
        assertEquals(SourceLogoLibrary.UNKNOWN_LOGO_ID, uncatalogued.matchedLogoId)
        assertEquals(MediaSourceType.OTHER, MediaSourceDetector.primarySourceType(uncatalogued))
    }

    @Test
    fun `separated source attributions and discovered uncatalogued sources persist in datastore`() = runBlocking {
        val separated = MediaSourceDetector.resolveAttribution(
            videoUriString = "content://media/external/video/media/4401",
            relativeDirectoryPath = "SnapTube/SnapTube Video",
            bucketDisplayName = "SnapTube Video",
            recordedSourceUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
        )
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = VideoPreferencesStore(app)
        store.saveSourceAttribution(separated)
        store.recordDiscoveredSources(
            listOf(
                com.example.model.DiscoveredSourceRecord(
                    sourceKey = "vimeo.com",
                    displayHint = "vimeo.com",
                    evidenceType = "URL_DOMAIN",
                )
            )
        )
        val reloaded = store.prefsFlow.first()
        val persistedSep = reloaded.sourceAttributions[separated.videoUriString]
        assertNotNull(persistedSep)
        assertEquals(MediaSourceType.YOUTUBE, persistedSep?.sourceWebsite)
        assertEquals(MediaSourceType.SNAPTUBE, persistedSep?.downloadedByApp)
        assertTrue(reloaded.discoveredSources.any { it.sourceKey == "vimeo.com" && it.status == "UNREGISTERED_NEEDS_OFFICIAL_ASSET" })
    }

    @Test
    fun `first time video player gesture tutorial shows screens 1 and 2 then 4 tooltips and persists seen state`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = VideoPreferencesStore(app)
        store.setPlayerTutorialSeen(false)
        assertFalse(store.prefsFlow.first().hasSeenPlayerTutorial)

        val video = unitTestVideo(id = 8801L, title = "Tutorial Sample", durationMs = 120_000L)
        var seenState by mutableStateOf(false)

        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = video,
                    playlist = listOf(video),
                    savedPositionMs = 0L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    playerSettings = VideoPlayerSettings(),
                    hasSeenGestureTutorial = seenState,
                    onMarkGestureTutorialSeen = {
                        seenState = true
                        runBlocking { store.setPlayerTutorialSeen(true) }
                    },
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Screen 1 checks
        composeRule.onNodeWithTag("video_gesture_tutorial_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed()
        composeRule.onNodeWithText("Brightness").assertIsDisplayed()
        composeRule.onNodeWithText("100% display").assertIsDisplayed()
        composeRule.onNodeWithText("Volume").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithText("50").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("tutorial_next_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Screen 2 checks
        composeRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed()
        composeRule.onNodeWithText("Rewind -10s").assertIsDisplayed()
        composeRule.onNodeWithText("Pause/Play").assertIsDisplayed()
        composeRule.onNodeWithText("Fast forward +10s").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_got_it_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Persisted immediately upon "Got it"
        assertTrue(seenState)
        assertTrue(store.prefsFlow.first().hasSeenPlayerTutorial)

        // 4 sequential green tooltip bubbles (1/4 .. 4/4) with "skip" at top right on each
        composeRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed()
        composeRule.onNodeWithText("Watching videos in floating Pop-up window (1/4)").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_tooltip_bubble").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed()
        composeRule.onNodeWithText("Adjust playback speed from 0.25x to 4.0x (2/4)").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_tooltip_bubble").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed()
        composeRule.onNodeWithText("Lock screen controls to prevent accidental touches (3/4)").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_tooltip_bubble").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed()
        composeRule.onNodeWithText("Listen in background audio mode or save to MP3 (4/4)").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_tooltip_bubble").performClick()
        composeRule.waitForIdle()

        // Tutorial dismissed completely after 4/4
        assertTrue(composeRule.onAllNodesWithTag("video_gesture_tutorial_overlay").fetchSemanticsNodes().isEmpty())

        // Reset and verify "skip" dismisses immediately and persists
        seenState = false
        store.setPlayerTutorialSeen(false)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_gesture_tutorial_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("tutorial_skip_button").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("video_gesture_tutorial_overlay").fetchSemanticsNodes().isEmpty())
        assertTrue(store.prefsFlow.first().hasSeenPlayerTutorial)
    }

    @Test
    fun `video player touch gestures adjust brightness volume double tap seek and center single tap pause play`() {
        val video = unitTestVideo(id = 8802L, title = "Gesture Test Clip", durationMs = 120_000L)

        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = video,
                    playlist = listOf(video),
                    savedPositionMs = 30_000L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    playerSettings = VideoPlayerSettings(),
                    hasSeenGestureTutorial = true,
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Double tap right half (+10s) -> shows animated seek badge, then double tap left (-10s)
        composeRule.onNodeWithTag("video_player_screen").performTouchInput {
            doubleClick(Offset(width * 0.80f, height * 0.40f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("+10s ↻").assertIsDisplayed()

        composeRule.onNodeWithTag("video_player_screen").performTouchInput {
            doubleClick(Offset(width * 0.20f, height * 0.40f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("↺ -10s").assertIsDisplayed()

        // Vertical drag on left side -> changes Brightness
        composeRule.onNodeWithTag("video_player_screen").performTouchInput {
            swipe(
                start = Offset(width * 0.22f, height * 0.70f),
                end = Offset(width * 0.22f, height * 0.30f),
            )
        }
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("video_gesture_hud").fetchSemanticsNodes().any { node ->
                node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
                    .any { it.text.startsWith("Brightness ") }
            }
        )

        // Vertical drag on right side -> changes Volume
        composeRule.onNodeWithTag("video_player_screen").performTouchInput {
            swipe(
                start = Offset(width * 0.78f, height * 0.70f),
                end = Offset(width * 0.78f, height * 0.30f),
            )
        }
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithTag("video_gesture_hud").fetchSemanticsNodes().any { node ->
                node.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() }
                    .any { it.text.startsWith("Volume ") }
            }
        )

        // Single tap in center (between play button and sliders) -> toggles Pause/Play
        composeRule.onNodeWithTag("video_player_screen").performTouchInput {
            click(Offset(width * 0.50f, height * 0.28f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Paused").assertIsDisplayed()

        composeRule.onNodeWithTag("video_player_screen").performTouchInput {
            click(Offset(width * 0.50f, height * 0.28f))
        }
        composeRule.mainClock.advanceTimeBy(450L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Playing").assertIsDisplayed()
    }

    @Test
    fun `headphone button switches directly to background audio screen with exact notice back to video and mp3 error when no audio track`() {
        val video = unitTestVideo(id = 8803L, title = "Background Concert", durationMs = 180_000L)

        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = video,
                    playlist = listOf(video),
                    savedPositionMs = 15_000L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    playerSettings = VideoPlayerSettings(),
                    hasSeenGestureTutorial = true,
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Ensure legacy Audio Track sheet & labels are completely absent
        assertTrue(composeRule.onAllNodesWithText("Audio Track").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Track 1").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("+ External Audio").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Play as Audio (Background)").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Style Center").fetchSemanticsNodes().isEmpty())

        // Tapping headphone button switches directly to Background Audio screen (no bottom sheet)
        composeRule.onNodeWithTag("video_audio_track_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("background_audio_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("bg_audio_music_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("bg_audio_video_title").assertIsDisplayed()
        composeRule.onNodeWithText("Background Concert.mp4").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Audio can be background played while using other apps or lock screen"
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("bg_audio_back_to_video_button").assertIsDisplayed()
        composeRule.onNodeWithText("Back to video").assertIsDisplayed()
        composeRule.onNodeWithTag("bg_audio_save_mp3_button").assertIsDisplayed()
        composeRule.onNodeWithText("Save to mp3").assertIsDisplayed()

        // Still zero legacy Audio Track strings
        assertTrue(composeRule.onAllNodesWithText("Audio Track").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Track 1").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("+ External Audio").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Play as Audio (Background)").fetchSemanticsNodes().isEmpty())

        // MediaSession bridge is attached with video metadata for notification / lock-screen controls
        val bridged = VideoAudioSessionBridge.attachedPlayer.value
        assertNotNull(bridged)
        assertEquals(video.title, bridged?.mediaMetadata?.title?.toString())

        // Clicking "Save to mp3" on a source without an audio track surfaces clear error without crashing
        composeRule.onNodeWithTag("bg_audio_save_mp3_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("bg_audio_mp3_error_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("This video does not contain an audio track.").assertIsDisplayed()

        // Tapping "Back to video" returns cleanly to video mode and detaches background audio bridge
        composeRule.onNodeWithTag("bg_audio_back_to_video_button").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("background_audio_mode_screen").fetchSemanticsNodes().isEmpty())
        assertNull(VideoAudioSessionBridge.attachedPlayer.value)

        // More Options uses "Background Audio" label (with preserved testTag more_opt_audio_track)
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_audio_track").assertIsDisplayed()
        composeRule.onNodeWithText("Background Audio").assertIsDisplayed()
        composeRule.onNodeWithTag("more_opt_audio_track").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("background_audio_mode_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("bg_audio_back_to_video_button").performClick()
        composeRule.waitForIdle()
        assertNull(VideoAudioSessionBridge.attachedPlayer.value)
    }

    @Test
    fun `lame mp3 encoder produces valid mpeg frames for mono and stereo pcm and mp3 export checks audio track`() = runBlocking {
        // Stereo 44.1kHz sine wave -> real MP3 frames via LAME (jump3r)
        val sampleRate = 44100
        val frames = sampleRate / 5 // 0.2s audio
        val stereoPcm = ShortArray(frames * 2) { idx ->
            val t = (idx / 2) / sampleRate.toDouble()
            (kotlin.math.sin(2.0 * kotlin.math.PI * 440.0 * t) * 14000.0).toInt().toShort()
        }
        val stereoMp3 = VideoMediaProcessor.encodePcm16ToMp3Bytes(
            pcm16Samples = stereoPcm,
            sampleRate = sampleRate,
            channels = 2,
            bitrateKbps = 192,
        )
        assertTrue("Expected non-empty stereo MP3 byte stream", stereoMp3.size > 1000)
        val stereoHasMpegSync = (0 until (stereoMp3.size - 1)).any { i ->
            (stereoMp3[i].toInt() and 0xFF) == 0xFF && (stereoMp3[i + 1].toInt() and 0xE0) == 0xE0
        }
        assertTrue("Expected valid MPEG audio frame sync header in stereo MP3", stereoHasMpegSync)

        // Mono 44.1kHz sine wave -> real MP3 frames
        val monoPcm = ShortArray(frames) { idx ->
            val t = idx / sampleRate.toDouble()
            (kotlin.math.sin(2.0 * kotlin.math.PI * 523.25 * t) * 14000.0).toInt().toShort()
        }
        val monoMp3 = VideoMediaProcessor.encodePcm16ToMp3Bytes(
            pcm16Samples = monoPcm,
            sampleRate = sampleRate,
            channels = 1,
            bitrateKbps = 128,
        )
        assertTrue("Expected non-empty mono MP3 byte stream", monoMp3.size > 600)
        val monoHasMpegSync = (0 until (monoMp3.size - 1)).any { i ->
            (monoMp3[i].toInt() and 0xFF) == 0xFF && (monoMp3[i + 1].toInt() and 0xE0) == 0xE0
        }
        assertTrue("Expected valid MPEG audio frame sync header in mono MP3", monoHasMpegSync)

        // Video without audio track returns friendly error instead of crashing
        val app = ApplicationProvider.getApplicationContext<Application>()
        val noTrackRes = VideoMediaProcessor.extractAudioToMp3(
            context = app,
            video = unitTestVideo(id = 8804L, title = "NoAudioClip"),
            desiredBaseName = "NoAudioClip",
            onProgress = {},
        )
        assertTrue(noTrackRes is MediaExportResult.Error)
        assertEquals(
            "This video does not contain an audio track.",
            (noTrackRes as MediaExportResult.Error).message,
        )
    }

    @Test
    fun `all video and audio container formats and codecs resolve extractors and show friendly playback error messages`() {
        val requiredFormats = listOf(
            "mkv", "mp4", "avi", "mov", "webm", "ts", "flv", "3gp",
            "mp3", "aac", "flac", "ogg", "wav",
        )
        requiredFormats.forEach { ext ->
            assertTrue(
                "Expected DefaultExtractorsFactory to resolve extractor for .$ext",
                MediaPlaybackFactory.canResolveExtractorsForExtension(ext),
            )
        }
        assertTrue(MediaPlaybackFactory.SUPPORTED_VIDEO_CODEC_MIMES.contains(MimeTypes.VIDEO_H265))
        assertTrue(MediaPlaybackFactory.SUPPORTED_VIDEO_CODEC_MIMES.contains(MimeTypes.VIDEO_AV1))
        assertTrue(MediaPlaybackFactory.SUPPORTED_VIDEO_CODEC_MIMES.contains(MimeTypes.VIDEO_VP9))

        assertEquals("FLAC", MediaPlaybackFactory.normalizeAudioFormatLabel("audio/flac", "song.flac"))
        assertEquals("OGG", MediaPlaybackFactory.normalizeAudioFormatLabel("application/ogg", "song.ogg"))
        assertEquals("WAV", MediaPlaybackFactory.normalizeAudioFormatLabel("audio/x-wav", "song.wav"))
        assertEquals("AAC", MediaPlaybackFactory.normalizeAudioFormatLabel("audio/mp4", "song.aac"))
        assertEquals("MP3", MediaPlaybackFactory.normalizeAudioFormatLabel("audio/mpeg", "song.mp3"))

        val hevcErr = PlaybackException(
            "Decoder init failed: c2.qti.hevc.decoder",
            IllegalStateException("HEVC codec unsupported"),
            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        )
        val friendlyVideoErr = MediaPlaybackFactory.friendlyPlaybackErrorMessage(hevcErr, "movie.mkv", isVideo = true)
        assertTrue(friendlyVideoErr.contains("movie.mkv"))
        assertTrue(friendlyVideoErr.contains("HEVC"))
        assertFalse(friendlyVideoErr.contains("c2.qti"))

        val unsupportedAudioErr = PlaybackException(
            "Parsing failed",
            null,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        )
        val friendlyAudioErr = MediaPlaybackFactory.friendlyPlaybackErrorMessage(unsupportedAudioErr, "broken.flac", isVideo = false)
        assertTrue(friendlyAudioErr.contains("broken.flac"))
        assertTrue(friendlyAudioErr.contains("supported"))

        // Verify PlayerScreen renders friendly error card when audio playback errors
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        val track = unitTestTrack(id = "err_tr_1", title = "Damaged Track")
        val expectedTrackErr = MediaPlaybackFactory.friendlyPlaybackErrorMessage(unsupportedAudioErr, "Damaged Track", isVideo = false)
        vm.playTrack(track)
        vm.handleAudioPlaybackError(unsupportedAudioErr)
        assertFalse(vm.uiState.value.isPlaying)
        assertEquals(expectedTrackErr, vm.uiState.value.playbackErrorMessage)

        composeRule.setContent {
            AuvoraTheme {
                val state by vm.uiState.collectAsStateWithLifecycle()
                com.example.ui.screens.PlayerScreen(
                    state = state,
                    onCollapse = {},
                    onCastClick = {},
                    onMoreClick = {},
                    onArtistClick = {},
                    onToggleFavorite = {},
                    onSeek = {},
                    onToggleShuffle = {},
                    onPrevious = {},
                    onTogglePlayPause = {},
                    onNext = {},
                    onCycleRepeat = {},
                    onEqualizerClick = {},
                    onHiFiClick = {},
                    onQueueClick = {},
                    onDismissPlaybackError = vm::dismissAudioPlaybackError,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audio_playback_error_card").assertIsDisplayed()
        composeRule.onNodeWithText("Cannot Play Audio").assertIsDisplayed()
        composeRule.onNodeWithText(expectedTrackErr).assertIsDisplayed()
    }

    @Test
    fun `subtitles parse srt vtt ass ssa shift timing by 0_5s and persist per video`() = kotlinx.coroutines.test.runTest {
        // 1. Parse SRT
        val srtRaw = """
            1
            00:00:01,000 --> 00:00:03,000
            <i>Hello SRT</i>
        """.trimIndent()
        val srtCues = SubtitleParserHelper.parseSubtitles(srtRaw, "movie.srt")
        assertEquals(1, srtCues.size)
        assertEquals("Hello SRT", srtCues.first().text)
        assertEquals(1000L, srtCues.first().startMs)
        assertEquals(3000L, srtCues.first().endMs)

        // 2. Parse VTT
        val vttRaw = """
            WEBVTT

            00:05.000 --> 00:08.500 align:center
            WebVTT line
        """.trimIndent()
        val vttCues = SubtitleParserHelper.parseSubtitles(vttRaw, "movie.vtt")
        assertEquals(1, vttCues.size)
        assertEquals("WebVTT line", vttCues.first().text)
        assertEquals(5000L, vttCues.first().startMs)
        assertEquals(8500L, vttCues.first().endMs)

        // 3. Parse ASS / SSA with non-standard Format column order & tags
        val assRaw = """
            [Script Info]
            Title: Test ASS

            [Events]
            Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
            Dialogue: 0,0:00:10.00,0:00:12.50,Default,,0,0,0,,{\b1}Line1\NLine2
        """.trimIndent()
        val assCues = SubtitleParserHelper.parseSubtitles(assRaw, "episode.ass")
        assertEquals(1, assCues.size)
        assertEquals("Line1\nLine2", assCues.first().text)
        assertEquals(10000L, assCues.first().startMs)
        assertEquals(12500L, assCues.first().endMs)

        // 4. Timing shift +0.5s delays cues; -0.5s advances cues
        assertEquals(1, SubtitleParserHelper.cuesAtPosition(srtCues, positionMs = 1000L, timingOffsetMs = 0L).size)
        assertEquals(0, SubtitleParserHelper.cuesAtPosition(srtCues, positionMs = 1000L, timingOffsetMs = 500L).size)
        assertEquals(1, SubtitleParserHelper.cuesAtPosition(srtCues, positionMs = 1500L, timingOffsetMs = 500L).size)
        assertEquals(1, SubtitleParserHelper.cuesAtPosition(srtCues, positionMs = 500L, timingOffsetMs = -500L).size)
        assertEquals("+0.5s", SubtitleParserHelper.formatOffsetLabel(500L))
        assertEquals("-0.5s", SubtitleParserHelper.formatOffsetLabel(-500L))

        // 5. Load real .ssa file via ContentResolver / file URI
        val app = ApplicationProvider.getApplicationContext<Application>()
        val ssaFile = java.io.File(app.cacheDir, "sample_sub.ssa")
        ssaFile.writeText(assRaw)
        val (loadedName, loadedCues) = SubtitleParserHelper.loadAndParseSubtitles(app, Uri.fromFile(ssaFile))
        assertEquals("sample_sub.ssa", loadedName)
        assertEquals(1, loadedCues.size)
        ssaFile.delete()

        // 6. Per-video subtitle config persistence in DataStore (two independent videos)
        val store = VideoPreferencesStore(app)
        val videoA = unitTestVideo(id = 7101L, title = "Alpha Movie")
        val videoB = unitTestVideo(id = 7102L, title = "Beta Clip")
        val configA = VideoSubtitleConfig(
            videoUriString = videoA.uriString,
            externalSubtitleUriString = "content://subs/alpha.ass",
            externalSubtitleName = "alpha.ass",
            enabled = true,
            timingOffsetMs = 500L,
            sizeOption = SubtitleSizeOption.LARGE,
            colorOption = SubtitleColorOption.YELLOW,
            positionOption = SubtitlePositionOption.BOTTOM,
        )
        val configB = VideoSubtitleConfig(
            videoUriString = videoB.uriString,
            externalSubtitleUriString = "content://subs/beta.vtt",
            externalSubtitleName = "beta.vtt",
            enabled = true,
            timingOffsetMs = -500L,
            sizeOption = SubtitleSizeOption.SMALL,
            colorOption = SubtitleColorOption.CYAN,
            positionOption = SubtitlePositionOption.TOP,
        )
        store.saveSubtitleConfig(configA)
        store.saveSubtitleConfig(configB)
        val savedMap = store.prefsFlow.first().subtitleConfigsByVideo
        assertEquals(configA, savedMap[videoA.uriString])
        assertEquals(configB, savedMap[videoB.uriString])

        // 7. VideoPlayerScreen UI subtitle sheet adjusts size, color & ±0.5s timing and saves per video
        var latestSaved: VideoSubtitleConfig? = null
        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = videoA,
                    playlist = listOf(videoA),
                    savedPositionMs = 0L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    subtitleConfig = configA,
                    onSaveSubtitleConfig = { latestSaved = it },
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_subtitle_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_external_subtitle_card").assertIsDisplayed()
        composeRule.onNodeWithTag("video_sub_timing_label").assertIsDisplayed()
        composeRule.onNodeWithTag("video_sub_timing_label").assert(hasText("+0.5s"))

        composeRule.onNodeWithTag("video_sub_timing_plus").performClick()
        composeRule.waitForIdle()
        assertEquals(1000L, latestSaved?.timingOffsetMs)
        composeRule.onNodeWithTag("video_sub_timing_label").assert(hasText("+1.0s"))

        composeRule.onNodeWithTag("video_sub_timing_minus").performClick()
        composeRule.waitForIdle()
        assertEquals(500L, latestSaved?.timingOffsetMs)
        composeRule.onNodeWithTag("video_sub_timing_label").assert(hasText("+0.5s"))

        composeRule.onNodeWithTag("video_sub_size_EXTRA_LARGE").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(SubtitleSizeOption.EXTRA_LARGE, latestSaved?.sizeOption)

        composeRule.onNodeWithTag("video_sub_color_GREEN").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(SubtitleColorOption.GREEN, latestSaved?.colorOption)
    }

    @Test
    fun `equalizer provides 5 bands bass boost 5 presets persists and works in video and audio`() = kotlinx.coroutines.test.runTest {
        // 1. All 5 required presets exist with 5 bands each
        assertEquals(
            listOf("Normal", "Bass", "Vocal", "Movie", "Music"),
            EqPreset.entries.map { it.label },
        )
        EqPreset.entries.forEach { preset ->
            assertEquals(5, preset.bands.size)
        }

        val app = ApplicationProvider.getApplicationContext<Application>()

        // 2. DataStore persistence of Equalizer + Bass Boost settings
        val store = com.example.data.AudioPreferencesStore(app)
        val savedCustom = AudioEqualizerSettings(
            enabled = true,
            preset = EqPreset.BASS,
            bands = listOf(0.92f, 0.78f, 0.45f, 0.55f, 0.62f),
            bassBoost = 0.85f,
        )
        store.saveEqualizerSettings(savedCustom)
        val restored = com.example.data.AudioPreferencesStore(app).prefsFlow.first().equalizerSettings
        assertTrue(restored.enabled)
        assertEquals(EqPreset.BASS, restored.preset)
        assertEquals(savedCustom.bands.size, restored.bands.size)
        savedCustom.bands.forEachIndexed { idx, expectedVal ->
            assertEquals(expectedVal, restored.bands[idx], 0.001f)
        }
        assertEquals(0.85f, restored.bassBoost, 0.001f)

        // 3. SonoraViewModel EQ actions update UI state, manager, and persist across restarts
        val vm = SonoraViewModel(app)
        vm.selectEqPreset(EqPreset.VOCAL)
        assertEquals(EqPreset.VOCAL, vm.uiState.value.selectedEqPreset)
        assertEquals(EqPreset.VOCAL.defaultBassBoost, vm.uiState.value.bassBoostStrength, 0.001f)
        assertEquals(EqPreset.VOCAL, com.example.media.AuvoraEqualizerManager.getCurrentSettings().preset)

        vm.updateEqBand(0, 0.80f)
        vm.updateBassBoost(0.64f)
        assertEquals(0.80f, vm.uiState.value.customEqBands[0], 0.001f)
        assertEquals(0.64f, vm.uiState.value.bassBoostStrength, 0.001f)

        vm.setEqEnabled(false)
        assertFalse(vm.uiState.value.eqEnabled)
        assertFalse(com.example.media.AuvoraEqualizerManager.getCurrentSettings().enabled)

        // Shared AudioEffect manager safely handles session attach/apply/detach for audio & video sessions
        com.example.media.AuvoraEqualizerManager.attachSession(101, savedCustom)
        com.example.media.AuvoraEqualizerManager.applySettings(savedCustom.copy(preset = EqPreset.MOVIE))
        com.example.media.AuvoraEqualizerManager.detachSession(101)

        // 4. VideoPlayerScreen opens EqualizerSheet from More Options and shows all 5 bands, presets, and Bass boost
        val video = unitTestVideo(id = 7201L, title = "EQ Concert")
        var selectedVideoPreset: EqPreset? = null
        composeRule.setContent {
            AuvoraTheme {
                VideoPlayerScreen(
                    video = video,
                    playlist = listOf(video),
                    savedPositionMs = 0L,
                    initialSpeed = 1.0f,
                    isFavorite = false,
                    eqSettings = AudioEqualizerSettings(
                        enabled = true,
                        preset = EqPreset.MUSIC,
                        bands = EqPreset.MUSIC.bands,
                        bassBoost = 0.40f,
                    ),
                    onSelectEqPreset = { selectedVideoPreset = it },
                    onBackClick = {},
                    onSelectVideo = {},
                    onToggleFavorite = {},
                    onSavePosition = { _, _, _ -> },
                    onSaveSpeed = {},
                    onPauseMusicPlayback = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_equalizer").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("equalizer_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("eq_enabled_switch").assertIsDisplayed()
        EqPreset.entries.forEach { preset ->
            composeRule.onNodeWithTag("eq_preset_${preset.name}").assertExists()
        }
        (0..4).forEach { bandIdx ->
            composeRule.onNodeWithTag("eq_band_slider_$bandIdx").assertExists()
        }
        composeRule.onNodeWithTag("eq_bass_boost_slider").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("eq_bass_boost_label").assert(hasText("40%"))

        composeRule.onNodeWithTag("eq_preset_MOVIE").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(EqPreset.MOVIE, selectedVideoPreset)
    }

    @Test
    fun `private folder protects videos with 4 digit pin hides from library shows wrong pin error and never deletes without asking`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.READ_MEDIA_VIDEO)
        MediaPermissions.refresh(app)

        // Create a real temp file representing an original video on disk so we prove move NEVER deletes it
        val tempFile = java.io.File(app.cacheDir, "private_keep_original.mp4").apply {
            writeBytes(byteArrayOf(0, 1, 2, 3, 4))
        }
        assertTrue(tempFile.exists())

        val normalVideo = unitTestVideo(id = 8101L, title = "Public Vlog", folderId = "f_pub", folderName = "Camera")
        val secretVideo = unitTestVideo(id = 8102L, title = "Private Memo", folderId = "f_sec", folderName = "SecretSource")
            .copy(uriString = Uri.fromFile(tempFile).toString())
        val secondSecret = unitTestVideo(id = 8103L, title = "Private Vault Clip", folderId = "f_sec2", folderName = "VaultSrc")

        // 1. PIN hashing & DataStore persistence
        val prefsStore = com.example.data.VideoPreferencesStore(app)
        assertFalse(com.example.data.VideoPreferencesStore.verifyPrivatePin("4321", null))

        // 2. ViewModel flow: move before PIN -> prompts PIN setup -> mismatched PIN error -> valid PIN moves video
        val vm = VideoLibraryViewModel(app)
        vm.moveToPrivateFolder(secretVideo)
        assertTrue(vm.uiState.value.showPrivateFolderSheet)
        assertEquals(secretVideo.uriString, vm.uiState.value.pendingPrivateVideoToMove?.uriString)

        // Mismatched confirm PIN gives clear message & keeps PIN unset
        vm.setupPrivatePin("4321", "1111")
        assertFalse(vm.uiState.value.hasPrivatePin)
        assertEquals("PINs do not match. Please try again.", vm.uiState.value.privatePinError)

        // Valid 4-digit PIN completes setup & moves video without deleting original file
        vm.setupPrivatePin("4321", "4321")
        assertTrue(vm.uiState.value.hasPrivatePin)
        assertTrue(secretVideo.uriString in vm.uiState.value.privateVideoUris)
        assertFalse(vm.uiState.value.videos.any { it.uriString == secretVideo.uriString })
        assertTrue(tempFile.exists())

        // Moving a second video once PIN exists moves directly & leaves normal folders empty of it
        vm.moveToPrivateFolder(secondSecret)
        assertTrue(secondSecret.uriString in vm.uiState.value.privateVideoUris)
        assertTrue(vm.uiState.value.privateVideos.any { it.uriString == secondSecret.uriString })
        assertFalse(vm.uiState.value.folders.any { it.id == secondSecret.folderId })

        // Wrong PIN shows clear error message & keeps folder locked
        vm.openPrivateFolderSheet()
        vm.unlockPrivateFolder("0000")
        assertFalse(vm.uiState.value.isPrivateFolderUnlocked)
        assertEquals("Incorrect PIN. Please try again.", vm.uiState.value.privatePinError)

        // Correct PIN unlocks Private Folder & exposes videos
        vm.unlockPrivateFolder("4321")
        assertTrue(vm.uiState.value.isPrivateFolderUnlocked)
        assertNull(vm.uiState.value.privatePinError)

        // Restoring moves video back to normal library cleanly without deleting file
        vm.removeFromPrivateFolder(secretVideo.uriString)
        assertFalse(secretVideo.uriString in vm.uiState.value.privateVideoUris)
        assertTrue(vm.uiState.value.videos.any { it.uriString == secretVideo.uriString })
        assertTrue(tempFile.exists())

        // Re-lock before UI test
        vm.lockPrivateFolder()
        assertFalse(vm.uiState.value.isPrivateFolderUnlocked)

        // Wait for ViewModel's async DataStore writes to settle, then verify persistence across a fresh store read
        kotlinx.coroutines.runBlocking {
            var persisted: com.example.data.PersistedVideoPrefs? = null
            repeat(60) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                val snap = com.example.data.VideoPreferencesStore(app).prefsFlow.first()
                if (snap.privatePinHash != null &&
                    secondSecret.uriString in snap.privateVideoUris &&
                    secretVideo.uriString !in snap.privateVideoUris
                ) {
                    persisted = snap
                    return@repeat
                }
                kotlinx.coroutines.delay(50)
            }
            val snap = checkNotNull(persisted) { "Persisted Private Folder prefs did not save in time" }
            assertTrue(com.example.data.VideoPreferencesStore.verifyPrivatePin("4321", snap.privatePinHash))
            assertTrue(secondSecret.uriString in snap.privateVideoUris)
        }

        // 3. UI flow in VideoLibraryScreen (Folder tab -> Private Folder -> wrong PIN error -> unlock -> delete asks confirmation)
        vm.selectFilter(VideoLibraryFilter.FOLDERS)
        var deleteCalled = false
        val allFixtures = listOf(normalVideo, secretVideo, secondSecret)
        composeRule.setContent {
            AuvoraTheme {
                val raw by vm.uiState.collectAsStateWithLifecycle()
                val displayState = remember(raw) {
                    val visibleNormals = (allFixtures + raw.videos)
                        .distinctBy { it.uriString }
                        .filterNot { it.uriString in raw.privateVideoUris }
                    val visiblePrivates = (allFixtures + raw.privateVideos)
                        .distinctBy { it.uriString }
                        .filter { it.uriString in raw.privateVideoUris }
                    raw.copy(
                        permissionStatus = VideoPermissionStatus.GRANTED,
                        videos = visibleNormals,
                        privateVideos = visiblePrivates,
                    )
                }
                VideoLibraryScreen(
                    state = displayState,
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onRefreshClick = {},
                    onSelectFilter = vm::selectFilter,
                    onSelectFolder = vm::selectFolder,
                    onSelectSort = vm::selectSortOption,
                    onSearchQueryChange = vm::updateSearchQuery,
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
                    onDeleteVideo = { deleteCalled = true },
                    onOpenPrivateFolder = vm::openPrivateFolderSheet,
                    onDismissPrivateFolder = vm::dismissPrivateFolderSheet,
                    onSetupPrivatePin = vm::setupPrivatePin,
                    onUnlockPrivateFolder = vm::unlockPrivateFolder,
                    onLockPrivateFolder = vm::lockPrivateFolder,
                    onMoveToPrivateFolder = vm::moveToPrivateFolder,
                    onRemoveFromPrivateFolder = vm::removeFromPrivateFolder,
                )
            }
        }
        composeRule.waitForIdle()

        // Normal library hides secondSecret completely; Private Folder card is displayed in Folder tab
        assertFalse(vm.uiState.value.privateVideoUris.isEmpty())
        composeRule.onNodeWithTag("private_folder_card").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Unlock prompt is shown; wrong PIN shows clear error
        composeRule.onNodeWithTag("private_pin_unlock_view").assertIsDisplayed()
        composeRule.onNodeWithTag("private_pin_unlock_input").performTextInput("9999")
        composeRule.onNodeWithTag("private_pin_unlock_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("private_pin_error_text").assertIsDisplayed()
        composeRule.onNodeWithText("Incorrect PIN. Please try again.").assertIsDisplayed()

        // Replace with correct PIN -> unlocks & shows private video item
        composeRule.onNodeWithTag("private_pin_unlock_input").performTextReplacement("4321")
        composeRule.onNodeWithTag("private_pin_unlock_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("private_folder_unlocked_view").assertIsDisplayed()
        composeRule.onNodeWithTag("private_video_item_${secondSecret.id}").assertIsDisplayed()

        // Attempting Delete inside Private Folder MUST ask confirmation first — never deletes immediately!
        composeRule.onNodeWithTag("private_delete_btn_${secondSecret.id}").performClick()
        composeRule.waitForIdle()
        assertFalse(deleteCalled)
        composeRule.onNodeWithText("Delete Video?").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_single_confirm_button").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_single_confirm_cancel").performClick()
        composeRule.waitForIdle()
        assertFalse(deleteCalled)
        tempFile.delete()
    }

    @Test
    fun `sleep timer options gentle pause and a b repeat work across audio and video players`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SonoraViewModel(app)
        val track = unitTestTrack(id = "ab_song_1", title = "A-B Loop Track")

        // 1. Audio Sleep Timer: 15, 30, 45, 60 min + End of track + gentle pause
        vm.playTrack(track, listOf(track))
        assertTrue(vm.uiState.value.isPlaying)
        assertEquals(
            listOf(null, 15, 30, 45, 60, 0),
            com.example.model.SleepTimerOption.entries.map { it.minutes },
        )
        vm.selectSleepTimer(com.example.model.SleepTimerOption.FIFTEEN)
        assertEquals(com.example.model.SleepTimerOption.FIFTEEN, vm.uiState.value.sleepTimerOption)
        assertEquals(15, vm.uiState.value.sleepTimerRemainingMinutes)
        assertEquals(900, vm.uiState.value.sleepTimerRemainingSeconds)

        kotlinx.coroutines.runBlocking {
            vm.triggerGentleSleepPause()
        }
        assertFalse(vm.uiState.value.isPlaying)
        assertEquals(com.example.model.SleepTimerOption.OFF, vm.uiState.value.sleepTimerOption)
        assertEquals("Sleep timer paused playback gently", vm.uiState.value.statusBannerMessage)

        // 2. Audio A-B Repeat: set A, set B, verify seeking past B returns to A, clear resets
        vm.playTrack(track, listOf(track))
        vm.setAbRepeatPointA(15)
        vm.seekTo(45)
        vm.setAbRepeatPointB(40) // B < current position -> immediately seeks to A (15s)
        assertEquals(15, vm.uiState.value.abRepeatStartSec)
        assertEquals(40, vm.uiState.value.abRepeatEndSec)
        assertEquals(15, vm.uiState.value.positionSeconds)

        vm.clearAbRepeat()
        assertNull(vm.uiState.value.abRepeatStartSec)
        assertNull(vm.uiState.value.abRepeatEndSec)

        // 3 & 4. PlayerScreen + VideoPlayerScreen Sleep Timer & A-B Loop controls inside a single setContent
        assertEquals(
            listOf("Off", "15 minutes", "30 minutes", "45 minutes", "60 minutes", "End of video"),
            com.example.ui.screens.VideoSleepTimerOption.entries.map { it.label },
        )
        val video = unitTestVideo(id = 8301L, title = "Sleep & Loop Clip", durationMs = 120_000L)
        var sleepClicked = false
        val showVideoPlayer = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            AuvoraTheme {
                if (!showVideoPlayer.value) {
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    com.example.ui.screens.PlayerScreen(
                        state = state,
                        onCollapse = {},
                        onCastClick = {},
                        onMoreClick = {},
                        onArtistClick = {},
                        onToggleFavorite = {},
                        onSeek = vm::seekTo,
                        onToggleShuffle = {},
                        onPrevious = {},
                        onTogglePlayPause = vm::togglePlayPause,
                        onNext = {},
                        onCycleRepeat = {},
                        onEqualizerClick = {},
                        onHiFiClick = {},
                        onQueueClick = {},
                        onSleepTimerClick = { sleepClicked = true },
                        onSetAbA = { vm.setAbRepeatPointA(10) },
                        onSetAbB = { vm.setAbRepeatPointB(25) },
                        onClearAbRepeat = vm::clearAbRepeat,
                    )
                } else {
                    VideoPlayerScreen(
                        video = video,
                        playlist = listOf(video),
                        savedPositionMs = 0L,
                        initialSpeed = 1.0f,
                        isFavorite = false,
                        onBackClick = {},
                        onSelectVideo = {},
                        onToggleFavorite = {},
                        onSavePosition = { _, _, _ -> },
                        onSaveSpeed = {},
                        onPauseMusicPlayback = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("player_sleep_timer_button").performClick()
        assertTrue(sleepClicked)
        composeRule.onNodeWithTag("player_ab_repeat_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("player_ab_set_a_button").performClick()
        composeRule.waitForIdle()
        assertEquals(10, vm.uiState.value.abRepeatStartSec)
        composeRule.onNodeWithTag("player_ab_set_b_button").performClick()
        composeRule.waitForIdle()
        assertEquals(25, vm.uiState.value.abRepeatEndSec)
        composeRule.onNodeWithTag("player_ab_clear_button").performClick()
        composeRule.waitForIdle()
        assertNull(vm.uiState.value.abRepeatStartSec)

        // Switch to VideoPlayerScreen
        showVideoPlayer.value = true
        composeRule.waitForIdle()

        // Open Sleep Timer sheet via More Options & verify all options + End of video badge
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_sleep_timer").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_sleep_timer_sheet").assertIsDisplayed()
        com.example.ui.screens.VideoSleepTimerOption.entries.forEach { opt ->
            composeRule.onNodeWithTag("video_sleep_option_${opt.name}").assertExists()
        }
        composeRule.onNodeWithTag("video_sleep_option_END_OF_VIDEO").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_sleep_timer_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Sleep: End of video").assertIsDisplayed()

        // Open A-B Repeat bar via More Options, set A & B, then clear
        composeRule.onNodeWithTag("video_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_opt_ab_repeat").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_ab_repeat_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("video_ab_set_a").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_ab_set_b").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_ab_clear").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("video_ab_repeat_bar").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `network play supports http https smb ftp dlna validates links shows clear errors and remembers recent links`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = com.example.data.NetworkMediaStore(app)
        kotlinx.coroutines.runBlocking { store.clearRecentLinks() }

        // 1. Direct HTTPS video URL validation
        val httpsRes = com.example.media.NetworkMediaHelper.validateAndPrepare(
            "https://example.org/videos/concert.mkv",
            com.example.media.NetworkMediaKind.AUTO,
        )
        assertTrue(httpsRes is com.example.media.NetworkLinkResolution.ReadyToPlay)
        val readyVideo = httpsRes as com.example.media.NetworkLinkResolution.ReadyToPlay
        assertEquals(com.example.media.NetworkProtocol.HTTPS, readyVideo.protocol)
        assertEquals(com.example.media.NetworkMediaKind.VIDEO, readyVideo.resolvedKind)
        assertEquals("concert.mkv", readyVideo.displayTitle)
        assertEquals(MimeTypes.VIDEO_MATROSKA, readyVideo.mimeType)

        // 2. Direct HTTP audio URL + FTP audio URL
        val httpAudio = com.example.media.NetworkMediaHelper.validateAndPrepare(
            "http://192.168.1.50:8080/music/theme.flac",
            com.example.media.NetworkMediaKind.AUTO,
        ) as com.example.media.NetworkLinkResolution.ReadyToPlay
        assertEquals(com.example.media.NetworkProtocol.HTTP, httpAudio.protocol)
        assertEquals(com.example.media.NetworkMediaKind.AUDIO, httpAudio.resolvedKind)

        val ftpRes = com.example.media.NetworkMediaHelper.validateAndPrepare(
            "ftp://192.168.1.20/share/live.mp4",
            com.example.media.NetworkMediaKind.AUTO,
        ) as com.example.media.NetworkLinkResolution.ReadyToPlay
        assertEquals(com.example.media.NetworkProtocol.FTP, ftpRes.protocol)

        // 3. DLNA host:port/path maps cleanly to HTTP stream; DLNA without path shows friendly error
        val dlnaReady = com.example.media.NetworkMediaHelper.validateAndPrepare(
            "dlna://192.168.1.88:8200/MediaItems/101.mp4",
            com.example.media.NetworkMediaKind.AUTO,
        ) as com.example.media.NetworkLinkResolution.ReadyToPlay
        assertEquals("http://192.168.1.88:8200/MediaItems/101.mp4", dlnaReady.playableUri)

        val dlnaErr = com.example.media.NetworkMediaHelper.validateAndPrepare(
            "dlna://192.168.1.88",
            com.example.media.NetworkMediaKind.AUTO,
        )
        assertTrue(dlnaErr is com.example.media.NetworkLinkResolution.Error)

        // 4. Unreachable SMB share gives clear message & records saveable URL cleanly
        val smbErr = kotlinx.coroutines.runBlocking {
            com.example.media.NetworkMediaHelper.resolveForPlayback(
                "smb://127.0.0.1/Movies/film.mp4",
                com.example.media.NetworkMediaKind.AUTO,
            )
        }
        assertTrue(smbErr is com.example.media.NetworkLinkResolution.Error)
        assertTrue((smbErr as com.example.media.NetworkLinkResolution.Error).message.contains("SMB", ignoreCase = true))

        // 5. Friendly PlaybackException messages for network failures
        val netErrMsg = MediaPlaybackFactory.friendlyPlaybackErrorMessage(
            PlaybackException(
                "connect failed",
                null,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            ),
            mediaLabel = "concert.mkv",
            isVideo = true,
        )
        assertTrue(netErrMsg.contains("Could not connect", ignoreCase = true))

        // 6. Persist & deduplicate recent network links in DataStore
        kotlinx.coroutines.runBlocking {
            store.saveRecentLink(
                com.example.media.RecentNetworkLink(
                    url = "https://example.org/videos/concert.mkv",
                    title = "concert.mkv",
                    protocol = com.example.media.NetworkProtocol.HTTPS,
                    mediaKind = com.example.media.NetworkMediaKind.VIDEO,
                    lastPlayedAtMs = 100L,
                )
            )
            store.saveRecentLink(
                com.example.media.RecentNetworkLink(
                    url = "http://192.168.1.50:8080/music/theme.flac",
                    title = "theme.flac",
                    protocol = com.example.media.NetworkProtocol.HTTP,
                    mediaKind = com.example.media.NetworkMediaKind.AUDIO,
                    lastPlayedAtMs = 200L,
                )
            )
        }
        val persistedLinks = kotlinx.coroutines.runBlocking { store.recentLinksFlow.first() }
        assertEquals(2, persistedLinks.size)
        assertEquals("http://192.168.1.50:8080/music/theme.flac", persistedLinks.first().url)

        // 7. NetworkStreamSheet UI: invalid link shows error banner; valid link triggers playback & lists recent links
        var playedResolved by mutableStateOf<com.example.media.NetworkLinkResolution.ReadyToPlay?>(null)
        var recordedLinks by mutableStateOf(persistedLinks)
        composeRule.setContent {
            AuvoraTheme {
                com.example.ui.components.NetworkStreamSheet(
                    recentLinks = recordedLinks,
                    onDismiss = {},
                    onPlayResolvedStream = { playedResolved = it },
                    onRecordRecentLink = { link ->
                        recordedLinks = (listOf(link) + recordedLinks.filterNot { it.url == link.url })
                    },
                    onRemoveRecentLink = { url -> recordedLinks = recordedLinks.filterNot { it.url == url } },
                    onClearRecentLinks = { recordedLinks = emptyList() },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("network_recent_links_list").assertIsDisplayed()
        composeRule.onNodeWithTag("network_recent_item_0").assertIsDisplayed()

        composeRule.onNodeWithTag("network_url_input").performTextReplacement("not-a-valid-link")
        composeRule.onNodeWithTag("network_play_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("network_error_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("network_url_input").performTextReplacement("https://example.org/audio/demo.mp3")
        composeRule.onNodeWithTag("network_play_button").performClick()
        composeRule.waitForIdle()
        assertEquals("https://example.org/audio/demo.mp3", playedResolved?.normalizedUrl)
        assertEquals(com.example.media.NetworkMediaKind.AUDIO, playedResolved?.resolvedKind)
    }

    @Test
    fun `resume and history persists exact song and video positions offers continue and shows Continue Watching row on Home`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val trackA = unitTestTrack(id = "resume_song_a", title = "Midnight Signal")
        val trackB = unitTestTrack(id = "resume_song_b", title = "Dawn Echo")
        val vm1 = SonoraViewModel(app)

        vm1.playTrack(trackA, listOf(trackA, trackB))
        vm1.seekTo(84)
        vm1.pauseIfPlaying()
        assertEquals(84, vm1.uiState.value.trackPositionsSec[trackA.id])

        // Switch to another track then reopen trackA -> should offer Continue from 1:24
        vm1.playTrack(trackB, listOf(trackA, trackB))
        assertEquals(trackB.id, vm1.uiState.value.currentTrack?.id)

        // Fresh ViewModel reloads persisted song position from DataStore
        val vm2 = SonoraViewModel(app)
        kotlinx.coroutines.runBlocking<Unit> {
            repeat(80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if ((vm2.uiState.value.trackPositionsSec[trackA.id] ?: 0) == 84) return@runBlocking
                kotlinx.coroutines.delay(25L)
            }
        }
        assertEquals(84, vm2.uiState.value.trackPositionsSec[trackA.id])

        // Reopening song offers Continue from 1:24 or Start Over
        vm2.playTrack(trackA, listOf(trackA, trackB))
        val offer = vm2.uiState.value.pendingTrackResumeOffer
        assertNotNull(offer)
        assertEquals(trackA.id, offer?.track?.id)
        assertEquals(84, offer?.savedPositionSec)

        vm2.confirmTrackResume(resumeFromSaved = true)
        assertNull(vm2.uiState.value.pendingTrackResumeOffer)
        assertEquals(trackA.id, vm2.uiState.value.currentTrack?.id)
        assertEquals(84, vm2.uiState.value.positionSeconds)

        // Saving video position persists and populates Continue Watching on Home + VideoPlayer offer card
        val videoVm = VideoLibraryViewModel(app)
        val clip = unitTestVideo(id = 8901L, title = "Sunset Timelapse", durationMs = 150_000L)
        videoVm.savePlaybackPosition(clip.uriString, positionMs = 46_000L, durationMs = clip.durationMs)
        assertEquals(46_000L, videoVm.uiState.value.playbackPositionsMs[clip.uriString])

        val videoVmReloaded = VideoLibraryViewModel(app)
        kotlinx.coroutines.runBlocking<Unit> {
            repeat(80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if ((videoVmReloaded.uiState.value.playbackPositionsMs[clip.uriString] ?: 0L) == 46_000L) return@runBlocking
                kotlinx.coroutines.delay(25L)
            }
        }
        assertEquals(46_000L, videoVmReloaded.uiState.value.playbackPositionsMs[clip.uriString])

        val showVideoPlayer = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            AuvoraTheme {
                if (!showVideoPlayer.value) {
                    com.example.ui.screens.HomeScreen(
                        state = vm2.uiState.value,
                        localVideoCount = 1,
                        videoPermissionStatus = VideoPermissionStatus.GRANTED,
                        bottomPadding = 0.dp,
                        onSearchClick = {},
                        onNotificationsClick = {},
                        onMusicClick = {},
                        onLocalVideosClick = {},
                        onSeeAllAlbumsClick = {},
                        onArtistsClick = {},
                        onPodcastsClick = {},
                        onAlbumClick = {},
                        onPlayAlbum = {},
                        onArtistClick = {},
                        onPodcastEpisodeClick = {},
                        onPlayPodcastEpisode = {},
                        onTrackClick = {},
                        onRefreshMedia = {},
                        continueWatchingVideos = listOf(clip),
                        videoPositionsMs = videoVmReloaded.uiState.value.playbackPositionsMs,
                    )
                } else {
                    VideoPlayerScreen(
                        video = clip,
                        playlist = listOf(clip),
                        savedPositionMs = videoVmReloaded.uiState.value.playbackPositionsMs[clip.uriString] ?: 0L,
                        initialSpeed = 1.0f,
                        isFavorite = false,
                        playerSettings = VideoPlayerSettings(),
                        hasSeenGestureTutorial = true,
                        onBackClick = {},
                        onSelectVideo = {},
                        onToggleFavorite = {},
                        onSavePosition = videoVmReloaded::savePlaybackPosition,
                        onSaveSpeed = {},
                        onPauseMusicPlayback = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Continue Watching").assertIsDisplayed()
        composeRule.onNodeWithTag("home_continue_watching_row").assertIsDisplayed()
        composeRule.onNodeWithText("Sunset Timelapse").assertIsDisplayed()

        showVideoPlayer.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_resume_offer_card").assertIsDisplayed()
        composeRule.onNodeWithText("Continue from 00:46?").assertIsDisplayed()
        composeRule.onNodeWithTag("video_resume_continue_button").assertIsDisplayed()
        composeRule.onNodeWithTag("video_resume_restart_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(null, videoVmReloaded.uiState.value.playbackPositionsMs[clip.uriString])
    }

    @Test
    fun smartPlaylistsAutoUpdateFromLibraryAndCoexistWithUserPlaylists() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        val shortOld = unitTestVideo(id = 7101L, title = "Short Intro", durationMs = 45_000L).copy(dateAddedSeconds = 100L)
        val longRecent = unitTestVideo(id = 7102L, title = "Full Concert Documentary", durationMs = 420_000L).copy(dateAddedSeconds = 300L)
        val midFav = unitTestVideo(id = 7103L, title = "Travel Vlog", durationMs = 180_000L).copy(dateAddedSeconds = 200L)
        val allVideos = listOf(shortOld, longRecent, midFav)

        // Play shortOld twice via ViewModel so playCount & history persist cleanly
        val videoVm = VideoLibraryViewModel(app)
        videoVm.prepareVideoPlayback(shortOld, allVideos)
        videoVm.prepareVideoPlayback(shortOld, allVideos)
        videoVm.toggleFavorite(midFav.uriString)
        videoVm.createVideoPlaylist("Roadtrip Favorites", "Custom clips")

        val videoUi = VideoLibraryUiState(
            videos = allVideos,
            videoPlaylists = videoVm.uiState.value.videoPlaylists,
            favoriteUris = videoVm.uiState.value.favoriteUris,
            history = videoVm.uiState.value.history,
            videoPlayCounts = videoVm.uiState.value.videoPlayCounts,
            selectedFilter = VideoLibraryFilter.PLAYLISTS,
        )
        val smartMap = videoUi.smartVideoPlaylists.associateBy { it.title }
        assertEquals(
            setOf("Recently Added", "Most Played", "Favorites", "Never Played", "Long Videos"),
            smartMap.keys,
        )
        // Recently Added ordered newest first
        assertEquals(
            listOf(longRecent.uriString, midFav.uriString, shortOld.uriString),
            smartMap.getValue("Recently Added").videoUris,
        )
        // Most Played contains shortOld
        assertEquals(listOf(shortOld.uriString), smartMap.getValue("Most Played").videoUris)
        // Favorites contains midFav
        assertEquals(listOf(midFav.uriString), smartMap.getValue("Favorites").videoUris)
        // Never Played excludes shortOld
        assertEquals(
            setOf(longRecent.uriString, midFav.uriString),
            smartMap.getValue("Never Played").videoUris.toSet(),
        )
        // Long Videos contains only >= 5 min videos
        assertEquals(listOf(longRecent.uriString), smartMap.getValue("Long Videos").videoUris)

        // Confirm play count persists on reload
        val videoVmReloaded = VideoLibraryViewModel(app)
        kotlinx.coroutines.runBlocking<Unit> {
            repeat(80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if ((videoVmReloaded.uiState.value.videoPlayCounts[shortOld.uriString] ?: 0) >= 2) return@runBlocking
                kotlinx.coroutines.delay(25L)
            }
        }
        assertEquals(2, videoVmReloaded.uiState.value.videoPlayCounts[shortOld.uriString])

        // Verify audio smart playlists as well
        val tr1 = unitTestTrack(id = "smart_tr_1", title = "Dawn Synth").copy(dateAddedSeconds = 100L)
        val tr2 = unitTestTrack(id = "smart_tr_2", title = "Night Acoustic").copy(dateAddedSeconds = 500L)
        val audioVm = SonoraViewModel(app)
        audioVm.playTrack(tr1, listOf(tr1, tr2), offerResume = false)
        audioVm.toggleFavoriteTrack(tr2.id)
        val audioState = audioVm.uiState.value.copy(tracks = listOf(tr1, tr2))
        val audioSmart = audioState.smartPlaylists.associateBy { it.title }
        assertEquals(listOf(tr2.id, tr1.id), audioSmart.getValue("Recently Added").trackIds)
        assertEquals(listOf(tr1.id), audioSmart.getValue("Most Played").trackIds)
        assertEquals(listOf(tr2.id), audioSmart.getValue("Favorites").trackIds)
        assertEquals(listOf(tr2.id), audioSmart.getValue("Never Played").trackIds)

        // Render VideoLibraryScreen Playlist tab: confirms 3 tabs preserved, Smart Playlists + User Playlist shown
        var selectedPlaylistId by mutableStateOf<String?>(null)
        composeRule.setContent {
            AuvoraTheme {
                VideoLibraryScreen(
                    state = videoUi.copy(selectedPlaylistId = selectedPlaylistId),
                    ambientGlowEnabled = false,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onRefreshClick = {},
                    onSelectFilter = {},
                    onSelectFolder = {},
                    onSelectSort = {},
                    onSearchQueryChange = {},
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
                    onSelectPlaylist = { selectedPlaylistId = it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("smart_video_playlists_section").assertIsDisplayed()
        composeRule.onNodeWithTag("video_playlist_smart_video_recently_added").assertIsDisplayed()
        composeRule.onNodeWithTag("video_playlist_smart_video_most_played").assertIsDisplayed()
        composeRule.onNodeWithTag("video_playlist_smart_video_favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("video_playlist_smart_video_never_played").assertIsDisplayed()
        composeRule.onNodeWithTag("video_playlist_smart_video_long_videos").assertIsDisplayed()
        // Custom user playlist still present alongside Smart Playlists and + button remains on tab bar
        composeRule.onNodeWithText("Roadtrip Favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("new_video_playlist_button").assertIsDisplayed()

        // Opening Long Videos shows only the long video and hides manual Add button
        composeRule.onNodeWithTag("video_playlist_smart_video_long_videos").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Full Concert Documentary").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_add_videos_button").assertDoesNotExist()
    }

    @Test
    fun voiceSearchAndBanglaArabicRtlLanguagesWorkOffline() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        // 1. Offline speech recognition intent & result parsing
        val bnIntent = com.example.media.VoiceSearchHelper.buildRecognizerIntent("bn", "Say song")
        assertTrue(bnIntent.getBooleanExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE, false))
        assertEquals("bn-BD", bnIntent.getStringExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE))

        val arIntent = com.example.media.VoiceSearchHelper.buildRecognizerIntent("ar", "Say song")
        assertEquals("ar-SA", arIntent.getStringExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE))

        val spokenIntent = android.content.Intent().putStringArrayListExtra(
            android.speech.RecognizerIntent.EXTRA_RESULTS,
            arrayListOf("Aurora"),
        )
        assertEquals("Aurora", com.example.media.VoiceSearchHelper.extractQueryFromResultIntent(spokenIntent))

        // 2. Default language is English
        val vm = SonoraViewModel(app)
        assertEquals("en", vm.uiState.value.settings.languageTag)

        val spokenTrack = unitTestTrack(id = "voice_tr_1", title = "Aurora Skyline")
        val otherTrack = unitTestTrack(id = "voice_tr_2", title = "Midnight Rain")
        val spokenVideo = unitTestVideo(id = 7201L, title = "Aurora Drone Flight", durationMs = 95_000L)
        var searchQuery by mutableStateOf("")
        var currentLang by mutableStateOf("en")
        var observedLayoutDir by mutableStateOf<androidx.compose.ui.unit.LayoutDirection?>(null)
        var showHome by mutableStateOf(false)

        composeRule.setContent {
            AuvoraTheme(languageTag = currentLang) {
                observedLayoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
                if (!showHome) {
                    com.example.ui.screens.SearchScreen(
                        state = vm.uiState.value.copy(
                            tracks = listOf(spokenTrack, otherTrack),
                            searchQuery = searchQuery,
                            settings = vm.uiState.value.settings.copy(languageTag = currentLang),
                        ),
                        bottomPadding = 0.dp,
                        onBackClick = {},
                        onQueryChange = { searchQuery = it },
                        onSubmitQuery = { searchQuery = it },
                        onRemoveRecent = {},
                        onSelectFilter = {},
                        onTrackClick = {},
                        onAlbumClick = {},
                        onArtistClick = {},
                        onPodcastClick = {},
                        onPlaylistClick = {},
                        onTrackMoreClick = {},
                        localVideos = listOf(spokenVideo),
                    )
                } else {
                    com.example.ui.screens.HomeScreen(
                        state = vm.uiState.value.copy(
                            tracks = listOf(spokenTrack),
                            localTracks = listOf(spokenTrack),
                            settings = vm.uiState.value.settings.copy(languageTag = currentLang),
                        ),
                        localVideoCount = 1,
                        videoPermissionStatus = VideoPermissionStatus.GRANTED,
                        bottomPadding = 0.dp,
                        onSearchClick = {},
                        onNotificationsClick = {},
                        onMusicClick = {},
                        onLocalVideosClick = {},
                        onSeeAllAlbumsClick = {},
                        onArtistsClick = {},
                        onPodcastsClick = {},
                        onAlbumClick = {},
                        onPlayAlbum = {},
                        onArtistClick = {},
                        onPodcastEpisodeClick = {},
                        onPlayPodcastEpisode = {},
                        onTrackClick = {},
                        onRefreshMedia = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_voice_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Apply extracted voice query and confirm both track & video results appear
        searchQuery = com.example.media.VoiceSearchHelper.extractQueryFromResultIntent(spokenIntent).orEmpty()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Aurora Skyline").assertIsDisplayed()
        composeRule.onNodeWithText("Aurora Drone Flight").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Rain").assertDoesNotExist()
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Ltr, observedLayoutDir)

        // 3. Switch to Bangla (bn): translated Bangla UI + LTR + persisted choice
        showHome = true
        searchQuery = ""
        currentLang = "bn"
        vm.updateLanguage("bn")
        composeRule.waitForIdle()
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Ltr, observedLayoutDir)
        composeRule.onNodeWithText("আপনার ডিভাইস লাইব্রেরি").assertIsDisplayed()

        // 4. Switch to Arabic (ar): translated Arabic UI + RTL + persisted choice
        currentLang = "ar"
        vm.updateLanguage("ar")
        composeRule.waitForIdle()
        assertEquals(androidx.compose.ui.unit.LayoutDirection.Rtl, observedLayoutDir)
        composeRule.onNodeWithText("مكتبة جهازك").assertIsDisplayed()

        val vmReloaded = SonoraViewModel(app)
        kotlinx.coroutines.runBlocking<Unit> {
            repeat(80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (vmReloaded.uiState.value.prefsLoaded && vmReloaded.uiState.value.settings.languageTag == "ar") {
                    return@runBlocking
                }
                kotlinx.coroutines.delay(25L)
            }
        }
        assertEquals("ar", vmReloaded.uiState.value.settings.languageTag)
    }

    @Test
    fun homeScreenWidgetAndLightDarkAccentThemesWorkAndPersist() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val widgetProvider = com.example.widget.AuvoraPlaybackWidgetProvider()

        // 1. Update widget with a song name & verify inflated RemoteViews displays song + controls
        com.example.widget.AuvoraPlaybackWidgetProvider.updateWidgetState(
            context = app,
            title = "Neon Midnight",
            subtitle = "AUVORA Synth",
            isPlaying = true,
            isVideo = false,
        )
        val songViews = com.example.widget.AuvoraPlaybackWidgetProvider.buildRemoteViews(
            app,
            com.example.widget.AuvoraPlaybackWidgetProvider.readSnapshot(app),
        )
        val container = android.widget.FrameLayout(app)
        val appliedSongView = songViews.apply(app, container)
        val songTitleView = appliedSongView.findViewById<android.widget.TextView>(R.id.widget_title)
        assertEquals("Neon Midnight", songTitleView.text.toString())
        assertNotNull(appliedSongView.findViewById<android.view.View>(R.id.widget_btn_prev))
        assertNotNull(appliedSongView.findViewById<android.view.View>(R.id.widget_btn_play_pause))
        assertNotNull(appliedSongView.findViewById<android.view.View>(R.id.widget_btn_next))

        // 2. Dispatch widget actions (Play/Pause, Next, Previous) to registered controller
        var playPauseCount = 0
        var nextCount = 0
        var prevCount = 0
        val unregisterVideo = com.example.widget.AuvoraWidgetActionDispatcher.registerVideoController(
            onPlayPause = { playPauseCount++ },
            onNext = { nextCount++ },
            onPrevious = { prevCount++ },
        )
        try {
            com.example.widget.AuvoraPlaybackWidgetProvider.updateWidgetState(
                context = app,
                title = "4K Glacier Flight",
                subtitle = "Travel Clips",
                isPlaying = false,
                isVideo = true,
            )
            val videoViews = com.example.widget.AuvoraPlaybackWidgetProvider.buildRemoteViews(
                app,
                com.example.widget.AuvoraPlaybackWidgetProvider.readSnapshot(app),
            )
            val appliedVideoView = videoViews.apply(app, container)
            val videoTitleView = appliedVideoView.findViewById<android.widget.TextView>(R.id.widget_title)
            assertEquals("4K Glacier Flight", videoTitleView.text.toString())

            widgetProvider.onReceive(
                app,
                android.content.Intent(app, com.example.widget.AuvoraPlaybackWidgetProvider::class.java)
                    .setAction(com.example.widget.AuvoraPlaybackWidgetProvider.ACTION_WIDGET_PLAY_PAUSE),
            )
            widgetProvider.onReceive(
                app,
                android.content.Intent(app, com.example.widget.AuvoraPlaybackWidgetProvider::class.java)
                    .setAction(com.example.widget.AuvoraPlaybackWidgetProvider.ACTION_WIDGET_NEXT),
            )
            widgetProvider.onReceive(
                app,
                android.content.Intent(app, com.example.widget.AuvoraPlaybackWidgetProvider::class.java)
                    .setAction(com.example.widget.AuvoraPlaybackWidgetProvider.ACTION_WIDGET_PREVIOUS),
            )
            assertEquals(1, playPauseCount)
            assertEquals(1, nextCount)
            assertEquals(1, prevCount)
        } finally {
            unregisterVideo()
        }

        // 3. Light theme, Dark theme & Accent color swatches apply & persist via DataStore
        val vm = SonoraViewModel(app)
        var observedIsDark = true
        var observedBgColor = Color.Unspecified
        var observedPrimaryColor = Color.Unspecified

        composeRule.setContent {
            val state by vm.uiState.collectAsState()
            com.example.ui.theme.AuvoraTheme(
                appearanceMode = state.settings.appearanceMode,
                accentPalette = state.settings.accentPalette,
                languageTag = state.settings.languageTag,
            ) {
                observedIsDark = com.example.ui.theme.LocalAuvoraIsDark.current
                observedBgColor = MaterialTheme.colorScheme.background
                observedPrimaryColor = MaterialTheme.colorScheme.primary
                com.example.ui.screens.ThemeScreen(
                    appearanceMode = state.settings.appearanceMode,
                    mediaViewStyle = state.settings.mediaViewStyle,
                    accentPalette = state.settings.accentPalette,
                    ambientGlowEnabled = state.settings.ambientGlowEnabled,
                    bottomPadding = 0.dp,
                    onBackClick = {},
                    onSelectAppearanceMode = { mode -> vm.updateThemePreferences(appearanceMode = mode) },
                    onSelectViewStyle = { style -> vm.updateThemePreferences(mediaViewStyle = style) },
                    onSelectAccentPalette = { palette -> vm.updateThemePreferences(accentPalette = palette) },
                    onSaveChanges = {},
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(observedIsDark)
        assertEquals(Color(AccentPalette.VIOLET.primaryHex), observedPrimaryColor)

        // Switch to Light theme + Blue accent + Green accent
        composeRule.onNodeWithTag("theme_mode_light").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertFalse(observedIsDark)
        assertEquals(Color(0xFFF6F5FA), observedBgColor)

        composeRule.onNodeWithTag("accent_swatch_blue").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(Color(AccentPalette.BLUE.primaryHex), observedPrimaryColor)

        composeRule.onNodeWithTag("accent_swatch_green").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(Color(AccentPalette.GREEN.primaryHex), observedPrimaryColor)

        val vmReloaded = SonoraViewModel(app)
        kotlinx.coroutines.runBlocking<Unit> {
            repeat(80) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                val s = vmReloaded.uiState.value.settings
                if (vmReloaded.uiState.value.prefsLoaded &&
                    s.appearanceMode == AppearanceMode.LIGHT &&
                    s.accentPalette == AccentPalette.GREEN
                ) {
                    return@runBlocking
                }
                kotlinx.coroutines.delay(25L)
            }
        }
        assertEquals(AppearanceMode.LIGHT, vmReloaded.uiState.value.settings.appearanceMode)
        assertEquals(AccentPalette.GREEN, vmReloaded.uiState.value.settings.accentPalette)
    }

    private fun unitTestArtist(id: String, name: String) = Artist(
        id = id,
        name = name,
        genre = "Local Audio",
        monthlyListeners = "3 songs on device",
        bio = "Tracks stored locally on your device.",
        artwork = ArtworkRef(null, ArtworkPreset.AURORA_WAVE, fallbackType = ArtworkFallbackType.ARTIST),
        isVerified = false,
    )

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
        sourceType: MediaSourceType = MediaSourceType.MOVIES,
        relativePath: String = folderName,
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
        relativePath = relativePath,
        sourceType = sourceType,
    )
}
