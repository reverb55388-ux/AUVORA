package com.example.ui

import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.MainActivity
import com.example.model.LibraryTab
import com.example.model.LocalVideo
import com.example.state.DualEarbudViewModel
import com.example.state.SonoraViewModel
import com.example.state.VideoLibraryViewModel
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AuvoraLogoMark
import com.example.ui.components.BatchAddToPlaylistDialog
import com.example.ui.components.CastDevicesSheet
import com.example.ui.components.EqualizerSheet
import com.example.ui.components.FilterMediaDialog
import com.example.ui.components.HiFiQualitySheet
import com.example.media.NetworkMediaHelper
import com.example.media.NetworkMediaKind
import com.example.ui.components.MainNavTab
import com.example.ui.components.NetworkStreamSheet
import com.example.ui.components.NewPlaylistDialog
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.SonoraBottomNavBar
import com.example.ui.components.SonoraMiniPlayer
import com.example.ui.components.SonoraMoreMenuCallbacks
import com.example.ui.components.SonoraStatusToast
import com.example.ui.components.SortMediaDialog
import com.example.ui.components.TrackOptionsBottomSheet
import com.example.ui.components.UpNextQueueSheet
import com.example.ui.screens.AboutAuvoraScreen
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsCatalogScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.ArtistsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.DualEarbudPlayerScreen
import com.example.ui.screens.EditTagsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HiddenFilesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveMusicScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PodcastDetailScreen
import com.example.ui.screens.PodcastsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemeScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.screens.VideoLibraryScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideoPlayerSettingsScreen
import com.example.ui.screens.VideoToAudioSheet
import com.example.ui.theme.AuvoraIsDark
import com.example.ui.theme.AuvoraTheme
import com.example.ui.theme.auvoraString
import com.example.util.MediaActionsHelper
import com.example.util.MediaPermissions
import com.example.util.TagWriteResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

object SonoraRoutes {
    const val HOME = "home"
    const val VIDEO = "video"
    const val AUDIO = "audio"
    const val LIBRARY = "library"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val CATEGORIES = "categories?categoryId={categoryId}"
    const val ARTISTS = "artists"
    const val ARTIST_DETAIL = "artist_detail/{artistId}"
    const val ALBUMS = "albums"
    const val ALBUM_DETAIL = "album_detail/{albumId}"
    const val PODCASTS = "podcasts"
    const val PODCAST_DETAIL = "podcast_detail/{episodeId}"
    const val LIVE_MUSIC = "live_music"
    const val PLAYLIST_DETAIL = "playlist_detail/{playlistId}"
    const val DOWNLOADS = "downloads"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val THEME = "theme"
    const val HIDDEN_FILES = "hidden_files"
    const val LANGUAGE = "language"
    const val DUAL_EARBUD = "dual_earbud"
    const val EDIT_AUDIO_TAGS = "edit_audio_tags/{trackId}"
    const val EDIT_VIDEO_TAGS = "edit_video_tags"
    const val VIDEO_EDITOR = "video_editor"
    const val VIDEO_PLAYER_SETTINGS = "video_player_settings"
    const val PLAYER = "player"
    const val VIDEOS = "videos"
    const val VIDEO_PLAYER = "video_player"

    fun categories(categoryId: String? = null) =
        if (categoryId != null) "categories?categoryId=$categoryId" else "categories"

    fun artistDetail(artistId: String) = "artist_detail/$artistId"
    fun albumDetail(albumId: String) = "album_detail/$albumId"
    fun podcastDetail(episodeId: String) = "podcast_detail/$episodeId"
    fun playlistDetail(playlistId: String) = "playlist_detail/$playlistId"
    fun editAudioTags(trackId: String) = "edit_audio_tags/${Uri.encode(trackId)}"
}

@Composable
fun SonoraApp(
    viewModel: SonoraViewModel = viewModel(),
    videoViewModel: VideoLibraryViewModel = viewModel(),
    dualViewModel: DualEarbudViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val videoState by videoViewModel.uiState.collectAsStateWithLifecycle()
    val dualState by dualViewModel.uiState.collectAsStateWithLifecycle()

    val sharedPermissions by MediaPermissions.state.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                MediaPermissions.refresh(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(videoState.statusMessage) {
        val msg = videoState.statusMessage
        if (msg != null) {
            viewModel.showBanner(msg)
            videoViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(dualState.statusMessage) {
        val msg = dualState.statusMessage
        if (msg != null) {
            viewModel.showBanner(msg)
            dualViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(viewModel, dualViewModel) {
        dualViewModel.registerPauseSinglePlayer(viewModel::pauseIfPlaying)
    }

    LaunchedEffect(state.tracks) {
        dualViewModel.restoreLastTracksIfAvailable(state.tracks)
    }

    AuvoraTheme(
        appearanceMode = state.settings.appearanceMode,
        accentPalette = state.settings.accentPalette,
        languageTag = state.settings.languageTag,
    ) {
        val isDark = AuvoraIsDark
        val view = LocalView.current
        DisposableEffect(view, isDark) {
            val window = (context as? android.app.Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
            onDispose {}
        }

        if (state.showSplash) {
            SplashScreen(onFinished = viewModel::dismissSplash)
            return@AuvoraTheme
        }

    if (state.prefsLoaded &&
        !state.firstLaunchPermissionsPrompted &&
        !sharedPermissions.hasAnyAccess
    ) {
        PermissionOnboardingScreen(
            onPermissionsResolved = {
                viewModel.markFirstLaunchPermissionsPrompted()
            },
            onContinueWithoutPermission = {
                viewModel.markFirstLaunchPermissionsPrompted()
            },
        )
        return@AuvoraTheme
    }

    val openPermissionSettings: () -> Unit = { MediaPermissions.openAppPermissionSettings(context) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isPlayerScreen = currentRoute == SonoraRoutes.PLAYER ||
        currentRoute == SonoraRoutes.VIDEO_PLAYER ||
        currentRoute == SonoraRoutes.DUAL_EARBUD ||
        currentRoute == SonoraRoutes.EDIT_AUDIO_TAGS ||
        currentRoute == SonoraRoutes.EDIT_VIDEO_TAGS ||
        currentRoute == SonoraRoutes.VIDEO_EDITOR ||
        currentRoute == SonoraRoutes.VIDEO_PLAYER_SETTINGS

    val appScope = rememberCoroutineScope()
    val pipFlow = remember(context) { (context as? MainActivity)?.isInPipMode ?: MutableStateFlow(false) }
    val isInPipMode by pipFlow.collectAsStateWithLifecycle()

    var showSortDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showBatchPlaylistDialog by remember { mutableStateOf(false) }
    var showVideoBatchPlaylistDialog by remember { mutableStateOf(false) }
    var showNetworkStreamSheet by remember { mutableStateOf(false) }
    var videoForEditTags by remember { mutableStateOf<LocalVideo?>(null) }
    var videoForEditor by remember { mutableStateOf<LocalVideo?>(null) }
    var videoForToAudio by remember { mutableStateOf<LocalVideo?>(null) }

    var isSavingTags by remember { mutableStateOf(false) }
    var tagSaveError by remember { mutableStateOf<String?>(null) }
    var activeTagSaveJob by remember { mutableStateOf<Job?>(null) }

    var pendingDeleteIsVideo by remember { mutableStateOf(false) }
    var pendingDeleteUris by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingTagWriteAudio by remember { mutableStateOf<List<String>?>(null) } // [trackId, uriString, title, artist, album, coverUriString]
    var pendingTagWriteVideo by remember { mutableStateOf<Pair<String, String>?>(null) } // uriString to title

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingDeleteUris.isNotEmpty()) {
            val verification = MediaActionsHelper.verifyDeletedUris(context, pendingDeleteUris)
            if (verification.deletedUris.isNotEmpty()) {
                val deletedSet = verification.deletedUris.toSet()
                if (pendingDeleteIsVideo) {
                    videoViewModel.removeDeletedVideoUris(deletedSet)
                    videoViewModel.refreshLibrary()
                } else {
                    viewModel.removeDeletedTrackIds(deletedSet)
                    viewModel.refreshAudioLibrary()
                }
            }
            val msg = when {
                verification.failedUris.isEmpty() ->
                    "Deleted ${verification.deletedUris.size} file${if (verification.deletedUris.size == 1) "" else "s"}"
                verification.deletedUris.isEmpty() ->
                    "Device kept ${verification.failedUris.size} file${if (verification.failedUris.size == 1) "" else "s"}"
                else ->
                    "Deleted ${verification.deletedUris.size}, ${verification.failedUris.size} remaining"
            }
            viewModel.showBanner(msg)
        } else {
            viewModel.showBanner("Delete canceled — no files removed")
        }
        pendingDeleteUris = emptyList()
    }

    val writeConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pendingAudio = pendingTagWriteAudio
        val pendingVideo = pendingTagWriteVideo
        pendingTagWriteAudio = null
        pendingTagWriteVideo = null

        if (result.resultCode == Activity.RESULT_OK && pendingAudio != null && pendingAudio.size >= 5) {
            val trackId = pendingAudio[0]
            val uriStr = pendingAudio[1].ifEmpty { null }
            val t = pendingAudio[2]
            val a = pendingAudio[3]
            val alb = pendingAudio[4]
            val cov = pendingAudio.getOrNull(5)?.ifEmpty { null }
            appScope.launch {
                val retryResult = MediaActionsHelper.attemptAudioTagUpdateAsync(
                    context = context,
                    uriString = uriStr,
                    title = t,
                    artist = a,
                    album = alb,
                    coverUriString = cov,
                )
                val note = when (retryResult) {
                    is TagWriteResult.UpdatedInMediaStore -> "Embedded tags & MediaStore updated"
                    is TagWriteResult.UpdatedMediaStoreOnly -> retryResult.reason
                    is TagWriteResult.NeedsPermission -> "Saved inside AUVORA"
                    is TagWriteResult.SavedAppSideOnly -> retryResult.reason
                }
                viewModel.applyAudioTagOverride(
                    trackId = trackId,
                    title = t,
                    artist = a,
                    album = alb,
                    coverUriString = cov,
                    statusNote = note,
                )
                viewModel.refreshAudioLibrary()
            }
        } else if (result.resultCode == Activity.RESULT_OK && pendingVideo != null) {
            val (vUri, vTitle) = pendingVideo
            appScope.launch {
                val retryResult = MediaActionsHelper.attemptVideoTitleUpdateAsync(
                    context = context,
                    uriString = vUri,
                    title = vTitle,
                )
                val note = when (retryResult) {
                    is TagWriteResult.UpdatedInMediaStore -> "Video title updated in MediaStore & AUVORA"
                    is TagWriteResult.UpdatedMediaStoreOnly -> retryResult.reason
                    is TagWriteResult.NeedsPermission -> "Title saved inside AUVORA"
                    is TagWriteResult.SavedAppSideOnly -> retryResult.reason
                }
                videoViewModel.applyVideoTitleOverride(vUri, vTitle, note)
                videoViewModel.refreshLibrary()
            }
        } else if (result.resultCode == Activity.RESULT_OK) {
            viewModel.showBanner("Permission granted — saved inside AUVORA")
        } else {
            viewModel.showBanner("Device write denied — edits kept safely inside AUVORA")
        }
    }

    fun requestMediaDeletion(isVideo: Boolean, uriStrings: List<String>) {
        if (uriStrings.isEmpty()) {
            viewModel.showBanner("No deletable device files selected")
            return
        }
        val uris = uriStrings.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
        val sender = MediaActionsHelper.createDeleteIntentSender(context, uris)
        if (sender != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pendingDeleteIsVideo = isVideo
            pendingDeleteUris = uriStrings
            deleteConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            val res = MediaActionsHelper.deleteUrisDirect(context, uriStrings)
            if (res.deletedUris.isNotEmpty()) {
                if (isVideo) videoViewModel.removeDeletedVideoUris(res.deletedUris.toSet())
                else viewModel.removeDeletedTrackIds(res.deletedUris.toSet())
            }
            val msg = when {
                res.failedUris.isEmpty() -> "Deleted ${res.deletedUris.size} file${if (res.deletedUris.size == 1) "" else "s"}"
                res.deletedUris.isEmpty() -> "Android denied deleting ${res.failedUris.size} file${if (res.failedUris.size == 1) "" else "s"}"
                else -> "Deleted ${res.deletedUris.size}, failed ${res.failedUris.size}"
            }
            viewModel.showBanner(msg)
        }
    }

    fun navigateTopTab(tab: MainNavTab) {
        navController.navigate(tab.route) {
            popUpTo(SonoraRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val refreshAllMedia: () -> Unit = {
        MediaPermissions.refresh(context)
        viewModel.refreshAudioLibrary()
        videoViewModel.refreshLibrary()
    }

    val moreMenuCallbacks = remember(currentRoute, navController) {
        SonoraMoreMenuCallbacks(
            onTheme = { navController.navigate(SonoraRoutes.THEME) },
            onHiddenFiles = { navController.navigate(SonoraRoutes.HIDDEN_FILES) },
            onLanguage = { navController.navigate(SonoraRoutes.LANGUAGE) },
            onScanRefresh = {
                refreshAllMedia()
                viewModel.showBanner("Scanning local music & videos")
            },
            onSortAndArrange = { showSortDialog = true },
            onFilterMedia = { showFilterDialog = true },
            onSelectMultiple = {
                val enabling = !viewModel.uiState.value.isMultiSelectMode
                viewModel.setMultiSelectMode(enabling)
                if (enabling && currentRoute != SonoraRoutes.AUDIO) {
                    navigateTopTab(MainNavTab.AUDIO)
                }
            },
            onRecentlyPlayed = { navController.navigate(SonoraRoutes.HISTORY) },
            onFavorites = { navController.navigate(SonoraRoutes.FAVORITES) },
            onSettings = { navController.navigate(SonoraRoutes.SETTINGS) },
            onAbout = { navController.navigate(SonoraRoutes.ABOUT) },
        )
    }

    val cs = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        val useNavigationRail = maxWidth >= 720.dp
        val contentBottomPadding = if (isPlayerScreen) 0.dp else if (useNavigationRail) 84.dp else 148.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail && !isPlayerScreen) {
                NavigationRail(
                    containerColor = cs.surfaceContainerLow,
                    contentColor = cs.onSurface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .border(0.5.dp, cs.outline.copy(alpha = 0.5f))
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    AuvoraLogoMark(modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(24.dp))
                    MainNavTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val tabLabel = auvoraString(tab.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabLabel,
                                )
                            },
                            label = { Text(tabLabel) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = cs.primary,
                                selectedTextColor = cs.primary,
                                indicatorColor = cs.primary.copy(alpha = 0.2f),
                                unselectedIconColor = cs.onSurfaceVariant,
                                unselectedTextColor = cs.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                NavHost(
                    navController = navController,
                    startDestination = SonoraRoutes.HOME,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(SonoraRoutes.HOME) {
                        HomeScreen(
                            state = state,
                            localVideoCount = videoState.videos.size,
                            videoPermissionStatus = videoState.permissionStatus,
                            bottomPadding = contentBottomPadding,
                            onSearchClick = { navController.navigate(SonoraRoutes.SEARCH) },
                            onNotificationsClick = { viewModel.setNotificationsSheetVisible(true) },
                            onMusicClick = { navigateTopTab(MainNavTab.AUDIO) },
                            onLocalVideosClick = { navigateTopTab(MainNavTab.VIDEO) },
                            onSeeAllAlbumsClick = { navController.navigate(SonoraRoutes.ALBUMS) },
                            onArtistsClick = { navController.navigate(SonoraRoutes.ARTISTS) },
                            onPodcastsClick = { navController.navigate(SonoraRoutes.PODCASTS) },
                            onAlbumClick = { navController.navigate(SonoraRoutes.albumDetail(it)) },
                            onPlayAlbum = { viewModel.playAlbum(it) },
                            onArtistClick = { navController.navigate(SonoraRoutes.artistDetail(it)) },
                            onPodcastEpisodeClick = { navController.navigate(SonoraRoutes.podcastDetail(it)) },
                            onPlayPodcastEpisode = { viewModel.playPodcastEpisode(it) },
                            onTrackClick = { id ->
                                state.tracks.firstOrNull { it.id == id }?.let { viewModel.playTrack(it) }
                            },
                            onRefreshMedia = refreshAllMedia,
                            onOpenPermissionSettings = openPermissionSettings,
                            moreMenuCallbacks = moreMenuCallbacks,
                            pinnedVideos = videoState.pinnedVideos,
                            continueWatchingVideos = videoState.continueWatching,
                            recentVideos = videoState.videos.sortedByDescending { it.dateAddedSeconds },
                            favoriteVideos = videoState.favoriteVideos,
                            videoPositionsMs = videoState.playbackPositionsMs,
                            loadVideoThumbnail = videoViewModel::loadThumbnail,
                            onPlayVideo = { video, list ->
                                videoViewModel.prepareVideoPlayback(video, list)
                                navController.navigate(SonoraRoutes.VIDEO_PLAYER)
                            },
                            onUnpinVideo = { video ->
                                videoViewModel.removePinnedFromHome(video.uriString)
                            },
                            onNetworkPlayClick = { showNetworkStreamSheet = true },
                        )
                    }

                    composable(SonoraRoutes.VIDEO) {
                        VideoLibraryScreen(
                            state = videoState,
                            ambientGlowEnabled = state.settings.ambientGlowEnabled,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navigateTopTab(MainNavTab.HOME) },
                            onOpenPermissionSettings = openPermissionSettings,
                            onRefreshClick = {
                                MediaPermissions.refresh(context)
                                videoViewModel.refreshLibrary()
                            },
                            onSelectFilter = videoViewModel::selectFilter,
                            onSelectSourceFilter = videoViewModel::selectSourceFilter,
                            onSelectFolder = videoViewModel::selectFolder,
                            onSelectSort = videoViewModel::selectSortOption,
                            onSearchQueryChange = videoViewModel::updateSearchQuery,
                            onPlayVideo = { video, list ->
                                videoViewModel.prepareVideoPlayback(video, list)
                                navController.navigate(SonoraRoutes.VIDEO_PLAYER)
                            },
                            onToggleFavorite = videoViewModel::toggleFavorite,
                            onOpenOptions = videoViewModel::openVideoOptions,
                            onDismissOptions = { videoViewModel.openVideoOptions(null) },
                            onOpenInfoDialog = videoViewModel::openVideoInfo,
                            onDismissInfoDialog = { videoViewModel.openVideoInfo(null) },
                            onOpenOriginalLocation = videoViewModel::openOriginalLocation,
                            onRemoveFromLibraryOnly = videoViewModel::removeFromLibraryOnly,
                            onRestoreHidden = videoViewModel::restoreHiddenVideos,
                            onClearHistory = videoViewModel::clearVideoHistory,
                            loadThumbnail = videoViewModel::loadThumbnail,
                            onSelectPlaylist = videoViewModel::selectPlaylist,
                            onNewPlaylistClick = { videoViewModel.setNewPlaylistDialogVisible(true) },
                            onDismissNewPlaylistDialog = { videoViewModel.setNewPlaylistDialogVisible(false) },
                            onCreatePlaylist = videoViewModel::createVideoPlaylist,
                            onAddToPlaylistClick = { video -> videoViewModel.openAddToPlaylist(video) },
                            onDismissAddToPlaylist = { videoViewModel.openAddToPlaylist(null) },
                            onAddVideoToPlaylist = videoViewModel::addVideoToPlaylist,
                            onRemoveVideoFromPlaylist = videoViewModel::removeVideoFromPlaylist,
                            onDeletePlaylist = videoViewModel::deleteVideoPlaylist,
                            isTopLevelTab = true,
                            unreadNotifications = state.unreadNotificationCount,
                            onSearchClick = { navController.navigate(SonoraRoutes.SEARCH) },
                            onNotificationsClick = { viewModel.setNotificationsSheetVisible(true) },
                            moreMenuCallbacks = moreMenuCallbacks,
                            onToggleVideoSelection = videoViewModel::toggleVideoSelection,
                            onSelectAllVideos = videoViewModel::selectAllFilteredVideos,
                            onDeselectAllVideos = videoViewModel::deselectAllVideos,
                            onClearVideoSelection = videoViewModel::clearVideoSelection,
                            onAddSelectedVideosToPlaylist = { showVideoBatchPlaylistDialog = true },
                            onShareSelectedVideos = {
                                val orderedUris = videoState.selectedVideoOrder.filter { it in videoState.selectedVideoUris }
                                    .ifEmpty { videoState.selectedVideoUris.toList() }
                                val selected = orderedUris.mapNotNull { uri -> videoState.videos.firstOrNull { it.uriString == uri } }
                                if (!MediaActionsHelper.shareVideos(context, selected)) {
                                    viewModel.showBanner("No shareable video selected")
                                }
                            },
                            onHideSelectedVideos = videoViewModel::hideSelectedVideos,
                            onDeleteSelectedVideos = {
                                val orderedUris = videoState.selectedVideoOrder.filter { it in videoState.selectedVideoUris }
                                    .ifEmpty { videoState.selectedVideoUris.toList() }
                                requestMediaDeletion(isVideo = true, uriStrings = orderedUris)
                            },
                            onShareVideo = { video ->
                                if (!MediaActionsHelper.shareVideos(context, listOf(video))) {
                                    viewModel.showBanner("Could not share this video")
                                }
                            },
                            onEditVideoTags = { video ->
                                videoForEditTags = video
                                navController.navigate(SonoraRoutes.EDIT_VIDEO_TAGS)
                            },
                            onEditVideo = { video ->
                                videoForEditor = video
                                navController.navigate(SonoraRoutes.VIDEO_EDITOR)
                            },
                            onVideoToAudio = { video ->
                                videoForToAudio = video
                            },
                            onPlayVideoAsAudio = { video ->
                                viewModel.playVideoAsAudio(video)
                            },
                            onTogglePinToHome = { video ->
                                videoViewModel.togglePinToHome(video.uriString)
                            },
                            onDeleteVideo = { video ->
                                requestMediaDeletion(isVideo = true, uriStrings = listOf(video.uriString))
                            },
                            mediaViewStyle = state.settings.mediaViewStyle,
                            onOpenPrivateFolder = videoViewModel::openPrivateFolderSheet,
                            onDismissPrivateFolder = videoViewModel::dismissPrivateFolderSheet,
                            onSetupPrivatePin = videoViewModel::setupPrivatePin,
                            onUnlockPrivateFolder = videoViewModel::unlockPrivateFolder,
                            onLockPrivateFolder = videoViewModel::lockPrivateFolder,
                            onMoveToPrivateFolder = videoViewModel::moveToPrivateFolder,
                            onRemoveFromPrivateFolder = videoViewModel::removeFromPrivateFolder,
                        )
                    }

                    composable(SonoraRoutes.AUDIO) {
                        MusicScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onSearchClick = { navController.navigate(SonoraRoutes.SEARCH) },
                            onNotificationsClick = { viewModel.setNotificationsSheetVisible(true) },
                            moreMenuCallbacks = moreMenuCallbacks,
                            onSelectFilter = viewModel::setAudioFilterOption,
                            onOpenSortDialog = { showSortDialog = true },
                            onPlayTrack = { track, list -> viewModel.playTrack(track, list) },
                            onShuffleAll = { list ->
                                if (list.isNotEmpty()) {
                                    val shuffled = list.shuffled()
                                    viewModel.playTrack(shuffled.first(), shuffled)
                                }
                            },
                            onTrackOptionsClick = { viewModel.openTrackOptions(it) },
                            onToggleTrackSelection = viewModel::toggleTrackSelection,
                            onSelectAllTracks = viewModel::selectAllFilteredTracks,
                            onDeselectAllTracks = viewModel::deselectAllTracks,
                            onClearSelection = viewModel::clearTrackSelection,
                            onFavoriteSelected = viewModel::favoriteSelectedTracks,
                            onAddSelectedToPlaylist = { showBatchPlaylistDialog = true },
                            onPlaySelectedNext = viewModel::playSelectedTracksNext,
                            onShareSelected = {
                                val orderedIds = state.selectedTrackOrder.filter { it in state.selectedTrackIds }
                                    .ifEmpty { state.selectedTrackIds.toList() }
                                val selected = orderedIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                                if (!MediaActionsHelper.shareAudioTracks(context, selected)) {
                                    viewModel.showBanner("No shareable audio files selected")
                                }
                            },
                            onHideSelected = viewModel::hideSelectedTracks,
                            onDeleteSelected = {
                                val orderedIds = state.selectedTrackOrder.filter { it in state.selectedTrackIds }
                                    .ifEmpty { state.selectedTrackIds.toList() }
                                val selectedTracks = orderedIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
                                val uris = selectedTracks.mapNotNull { it.mediaUriString }
                                if (uris.isEmpty()) {
                                    viewModel.showBanner("No deletable device audio files selected")
                                } else {
                                    requestMediaDeletion(isVideo = false, uriStrings = uris)
                                }
                            },
                            onRefreshMedia = {
                                MediaPermissions.refresh(context)
                                viewModel.refreshAudioLibrary()
                            },
                            onOpenPermissionSettings = openPermissionSettings,
                        )
                    }

                    composable(SonoraRoutes.LIBRARY) {
                        LibraryScreen(
                            state = state,
                            videoState = videoState,
                            bottomPadding = contentBottomPadding,
                            onSearchClick = { navController.navigate(SonoraRoutes.SEARCH) },
                            onNotificationsClick = { viewModel.setNotificationsSheetVisible(true) },
                            onSelectTab = viewModel::selectLibraryTab,
                            onNewPlaylistClick = { viewModel.setNewPlaylistDialogVisible(true) },
                            onPlaylistClick = { navController.navigate(SonoraRoutes.playlistDetail(it)) },
                            onAlbumClick = { navController.navigate(SonoraRoutes.albumDetail(it)) },
                            onPodcastClick = { navController.navigate(SonoraRoutes.podcastDetail(it)) },
                            onTrackClick = { viewModel.playTrack(it) },
                            onTrackOptionsClick = { viewModel.openTrackOptions(it) },
                            onOpenFullDownloads = { navController.navigate(SonoraRoutes.DOWNLOADS) },
                            onOpenFullFavorites = { navController.navigate(SonoraRoutes.FAVORITES) },
                            onOpenFullHistory = { navController.navigate(SonoraRoutes.HISTORY) },
                            onOpenFullVideos = { navigateTopTab(MainNavTab.VIDEO) },
                            onPlayLocalVideo = { video, list ->
                                videoViewModel.prepareVideoPlayback(video, list)
                                navController.navigate(SonoraRoutes.VIDEO_PLAYER)
                            },
                            loadVideoThumbnail = videoViewModel::loadThumbnail,
                            onOpenPermissionSettings = openPermissionSettings,
                            onRefreshAudioLibrary = {
                                MediaPermissions.refresh(context)
                                viewModel.refreshAudioLibrary()
                            },
                            onOpenAlbums = { navController.navigate(SonoraRoutes.ALBUMS) },
                            onOpenArtists = { navController.navigate(SonoraRoutes.ARTISTS) },
                            moreMenuCallbacks = moreMenuCallbacks,
                        )
                    }

                    composable(SonoraRoutes.PROFILE) {
                        ProfileScreen(
                            state = state,
                            localVideoCount = videoState.videos.size,
                            bottomPadding = contentBottomPadding,
                            onSearchClick = { navController.navigate(SonoraRoutes.SEARCH) },
                            onNotificationsClick = { viewModel.setNotificationsSheetVisible(true) },
                            onOpenFavorites = { navController.navigate(SonoraRoutes.FAVORITES) },
                            onOpenHistory = { navController.navigate(SonoraRoutes.HISTORY) },
                            onOpenDownloads = { navController.navigate(SonoraRoutes.DOWNLOADS) },
                            onOpenLocalVideos = { navigateTopTab(MainNavTab.VIDEO) },
                            onOpenSettings = { navController.navigate(SonoraRoutes.SETTINGS) },
                            onOpenTheme = { navController.navigate(SonoraRoutes.THEME) },
                            onOpenEqualizer = { viewModel.setEqualizerSheetVisible(true) },
                            onOpenSleepTimer = { viewModel.setSleepTimerSheetVisible(true) },
                            onOpenAbout = { navController.navigate(SonoraRoutes.ABOUT) },
                            onToggleAmbientGlow = { enabled ->
                                viewModel.updateSettings { it.copy(ambientGlowEnabled = enabled) }
                            },
                            moreMenuCallbacks = moreMenuCallbacks,
                        )
                    }

                    composable(SonoraRoutes.SEARCH) {
                        SearchScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onQueryChange = viewModel::updateSearchQuery,
                            onSubmitQuery = viewModel::submitSearchQuery,
                            onRemoveRecent = viewModel::removeRecentSearch,
                            onSelectFilter = viewModel::selectSearchFilter,
                            onTrackClick = { viewModel.playTrack(it) },
                            onAlbumClick = { navController.navigate(SonoraRoutes.albumDetail(it)) },
                            onArtistClick = { navController.navigate(SonoraRoutes.artistDetail(it)) },
                            onPodcastClick = { navController.navigate(SonoraRoutes.podcastDetail(it)) },
                            onPlaylistClick = { navController.navigate(SonoraRoutes.playlistDetail(it)) },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                            localVideos = videoState.videos,
                            onVideoClick = { video, list ->
                                videoViewModel.prepareVideoPlayback(video, list)
                                navController.navigate(SonoraRoutes.VIDEO_PLAYER)
                            },
                            loadVideoThumbnail = videoViewModel::loadThumbnail,
                        )
                    }

                    composable(
                        route = SonoraRoutes.CATEGORIES,
                        arguments = listOf(navArgument("categoryId") { nullable = true; defaultValue = null }),
                    ) { entry ->
                        CategoriesScreen(
                            initialCategoryId = entry.arguments?.getString("categoryId"),
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onTrackClick = { viewModel.playTrack(it) },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                        )
                    }

                    composable(SonoraRoutes.ARTISTS) {
                        ArtistsScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onArtistClick = { navController.navigate(SonoraRoutes.artistDetail(it)) },
                            onToggleFollow = viewModel::toggleFollowArtist,
                            onHideArtist = viewModel::hideArtist,
                            onRestoreArtist = viewModel::restoreArtist,
                            onRestoreAllHiddenArtists = viewModel::restoreAllHiddenArtists,
                        )
                    }

                    composable(
                        route = SonoraRoutes.ARTIST_DETAIL,
                        arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
                    ) { entry ->
                        val artistId = entry.arguments?.getString("artistId") ?: state.artists.firstOrNull()?.id.orEmpty()
                        ArtistDetailScreen(
                            artistId = artistId,
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onToggleFollow = { viewModel.toggleFollowArtist(artistId) },
                            onPlayTopTracks = {
                                val tracks = state.tracks.filter { it.artistId == artistId }
                                if (tracks.isNotEmpty()) viewModel.playTrack(tracks.first(), tracks)
                            },
                            onTrackClick = { viewModel.playTrack(it) },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                            onAlbumClick = { navController.navigate(SonoraRoutes.albumDetail(it)) },
                        )
                    }

                    composable(SonoraRoutes.ALBUMS) {
                        AlbumsCatalogScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onAlbumClick = { navController.navigate(SonoraRoutes.albumDetail(it)) },
                        )
                    }

                    composable(
                        route = SonoraRoutes.ALBUM_DETAIL,
                        arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
                    ) { entry ->
                        val albumId = entry.arguments?.getString("albumId") ?: state.albums.firstOrNull()?.id.orEmpty()
                        AlbumDetailScreen(
                            albumId = albumId,
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onArtistClick = { navController.navigate(SonoraRoutes.artistDetail(it)) },
                            onPlayAlbum = { viewModel.playAlbum(albumId, shuffled = false) },
                            onShuffleAlbum = { viewModel.playAlbum(albumId, shuffled = true) },
                            onToggleFavoriteAlbum = { viewModel.toggleFavoriteAlbum(albumId) },
                            onToggleDownloadAlbum = { viewModel.toggleDownloadAlbum(albumId) },
                            onTrackClick = { track ->
                                val albumTracks = state.tracks.filter { it.albumId == albumId }
                                viewModel.playTrack(track, albumTracks)
                            },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                        )
                    }

                    composable(SonoraRoutes.PODCASTS) {
                        PodcastsScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onEpisodeClick = { navController.navigate(SonoraRoutes.podcastDetail(it)) },
                            onPlayEpisode = { viewModel.playPodcastEpisode(it) },
                        )
                    }

                    composable(
                        route = SonoraRoutes.PODCAST_DETAIL,
                        arguments = listOf(navArgument("episodeId") { type = NavType.StringType }),
                    ) { entry ->
                        val episodeId = entry.arguments?.getString("episodeId") ?: state.podcastEpisodes.firstOrNull()?.id.orEmpty()
                        PodcastDetailScreen(
                            episodeId = episodeId,
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onPlayEpisode = { ep, sec ->
                                viewModel.playPodcastEpisode(ep, sec)
                            },
                            onToggleFavoriteEpisode = { viewModel.toggleFavoriteEpisode(episodeId) },
                            onToggleDownloadEpisode = { viewModel.toggleDownloadEpisode(episodeId) },
                            onSelectOtherEpisode = { navController.navigate(SonoraRoutes.podcastDetail(it)) },
                            onShareEpisode = { viewModel.showBanner("Link copied for \"${it.title}\"") },
                            onSelectPlaybackSpeed = viewModel::setAudioPlaybackSpeed,
                        )
                    }

                    composable(SonoraRoutes.LIVE_MUSIC) {
                        LiveMusicScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onPlayStation = { stationId ->
                                state.liveStations.firstOrNull { it.id == stationId }?.let {
                                    viewModel.playLiveStation(it)
                                }
                            },
                            onToggleReminder = viewModel::toggleLiveReminder,
                        )
                    }

                    composable(
                        route = SonoraRoutes.PLAYLIST_DETAIL,
                        arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                    ) { entry ->
                        val playlistId = entry.arguments?.getString("playlistId") ?: state.playlists.firstOrNull()?.id.orEmpty()
                        PlaylistDetailScreen(
                            playlistId = playlistId,
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onPlayPlaylist = { viewModel.playPlaylist(playlistId, shuffled = false) },
                            onShufflePlaylist = { viewModel.playPlaylist(playlistId, shuffled = true) },
                            onTrackClick = { viewModel.playTrack(it) },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                        )
                    }

                    composable(SonoraRoutes.DOWNLOADS) {
                        DownloadsScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onTrackClick = { viewModel.playTrack(it) },
                            onRemoveDownloadTrack = viewModel::toggleDownloadTrack,
                            onEpisodeClick = { navController.navigate(SonoraRoutes.podcastDetail(it)) },
                            onPlayAllDownloads = {
                                val tracks = state.tracks.filter { it.id in state.downloadedTrackIds }
                                if (tracks.isNotEmpty()) viewModel.playTrack(tracks.first(), tracks)
                            },
                        )
                    }

                    composable(SonoraRoutes.FAVORITES) {
                        FavoritesScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onPlayAllFavorites = {
                                val favs = state.tracks.filter { it.id in state.favoriteTrackIds }
                                if (favs.isNotEmpty()) viewModel.playTrack(favs.first(), favs)
                            },
                            onTrackClick = { viewModel.playTrack(it) },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                            onAlbumClick = { navController.navigate(SonoraRoutes.albumDetail(it)) },
                        )
                    }

                    composable(SonoraRoutes.HISTORY) {
                        HistoryScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onClearHistory = viewModel::clearHistory,
                            onTrackClick = { viewModel.playTrack(it) },
                            onTrackMoreClick = { viewModel.openTrackOptions(it) },
                        )
                    }

                    composable(SonoraRoutes.SETTINGS) {
                        SettingsScreen(
                            state = state,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onSelectQuality = viewModel::updateAudioQuality,
                            onUpdateSettings = viewModel::updateSettings,
                            onClearHistory = viewModel::clearHistory,
                            onShowBanner = viewModel::showBanner,
                            onOpenAbout = { navController.navigate(SonoraRoutes.ABOUT) },
                            onOpenDualEarbudPlayer = { navController.navigate(SonoraRoutes.DUAL_EARBUD) },
                            onOpenVideoPlayerSettings = { navController.navigate(SonoraRoutes.VIDEO_PLAYER_SETTINGS) },
                            onOpenTheme = { navController.navigate(SonoraRoutes.THEME) },
                            onOpenLanguage = { navController.navigate(SonoraRoutes.LANGUAGE) },
                            onOpenHiddenFiles = { navController.navigate(SonoraRoutes.HIDDEN_FILES) },
                            onOpenNetworkStream = { showNetworkStreamSheet = true },
                            onRestoreArtist = viewModel::restoreArtist,
                            onRestoreAllHiddenArtists = viewModel::restoreAllHiddenArtists,
                        )
                    }

                    composable(SonoraRoutes.DUAL_EARBUD) {
                        DualEarbudPlayerScreen(
                            state = dualState,
                            allTracks = state.tracks,
                            playlists = state.playlists,
                            bottomPadding = 0.dp,
                            onBackClick = { navController.popBackStack() },
                            onRefreshRoute = dualViewModel::refreshAudioRoute,
                            onSetDualMode = { enabled ->
                                dualViewModel.setDualMode(enabled, onPauseSinglePlayer = viewModel::pauseIfPlaying)
                            },
                            onOpenPicker = dualViewModel::openTrackPicker,
                            onSelectTrack = { side, track, queue ->
                                dualViewModel.selectTrackForSide(side, track, queue, autoPlay = true, onPauseSinglePlayer = viewModel::pauseIfPlaying)
                            },
                            onTogglePlayPause = { side ->
                                dualViewModel.togglePlayPause(side, onPauseSinglePlayer = viewModel::pauseIfPlaying)
                            },
                            onSeek = dualViewModel::seekTo,
                            onPrevious = dualViewModel::skipPrevious,
                            onNext = dualViewModel::skipNext,
                            onCycleRepeat = dualViewModel::cycleRepeat,
                            onToggleShuffle = dualViewModel::toggleShuffle,
                            onVolumeChange = dualViewModel::setVolume,
                            onOpenQueue = dualViewModel::openQueueSheet,
                            onRemoveFromQueue = dualViewModel::removeFromQueue,
                            onOpenPlaylists = dualViewModel::openPlaylistSheet,
                            onSelectPlaylist = { side, pl ->
                                dualViewModel.playPlaylistOnSide(side, pl, state.tracks, onPauseSinglePlayer = viewModel::pauseIfPlaying)
                            },
                            onRunLeftTest = dualViewModel::runLeftChannelTest,
                            onRunRightTest = dualViewModel::runRightChannelTest,
                            onRunSeparationTest = dualViewModel::runSeparationTest,
                            onSetDeviceInfoDialogVisible = dualViewModel::setDeviceInfoDialogVisible,
                        )
                    }

                    composable(
                        route = SonoraRoutes.EDIT_AUDIO_TAGS,
                        arguments = listOf(navArgument("trackId") { type = NavType.StringType }),
                    ) { entry ->
                        val rawId = entry.arguments?.getString("trackId")?.let(Uri::decode).orEmpty()
                        val track = state.tracks.firstOrNull { it.id == rawId }
                            ?: state.hiddenTracks.firstOrNull { it.id == rawId }
                        if (track == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            EditTagsScreen(
                                audioTrack = track,
                                bottomPadding = 0.dp,
                                isSaving = isSavingTags,
                                saveErrorMessage = tagSaveError,
                                onCancelSave = {
                                    activeTagSaveJob?.cancel()
                                    activeTagSaveJob = null
                                    isSavingTags = false
                                    tagSaveError = "Save canceled — no changes written."
                                },
                                onBackClick = {
                                    if (!isSavingTags) {
                                        tagSaveError = null
                                        navController.popBackStack()
                                    }
                                },
                                onCopyCoverImage = viewModel::copyCustomCover,
                                onSaveAudioTags = { newTitle, newArtist, newAlbum, coverUri ->
                                    if (isSavingTags) return@EditTagsScreen
                                    tagSaveError = null
                                    isSavingTags = true
                                    activeTagSaveJob = appScope.launch {
                                        try {
                                            val result = MediaActionsHelper.attemptAudioTagUpdateAsync(
                                                context = context,
                                                uriString = track.mediaUriString,
                                                title = newTitle,
                                                artist = newArtist,
                                                album = newAlbum,
                                                coverUriString = coverUri,
                                            )
                                            val note = when (result) {
                                                is TagWriteResult.UpdatedInMediaStore -> {
                                                    viewModel.refreshAudioLibrary()
                                                    "Embedded tags & MediaStore updated"
                                                }
                                                is TagWriteResult.UpdatedMediaStoreOnly -> {
                                                    viewModel.refreshAudioLibrary()
                                                    result.reason
                                                }
                                                is TagWriteResult.NeedsPermission -> {
                                                    pendingTagWriteAudio = listOf(
                                                        track.id,
                                                        track.mediaUriString.orEmpty(),
                                                        newTitle,
                                                        newArtist,
                                                        newAlbum,
                                                        coverUri.orEmpty(),
                                                    )
                                                    writeConsentLauncher.launch(IntentSenderRequest.Builder(result.intentSender).build())
                                                    "Saved in AUVORA — confirm prompt to write device tags"
                                                }
                                                is TagWriteResult.SavedAppSideOnly -> result.reason
                                            }
                                            viewModel.applyAudioTagOverride(
                                                trackId = track.id,
                                                title = newTitle,
                                                artist = newArtist,
                                                album = newAlbum,
                                                coverUriString = coverUri,
                                                statusNote = note,
                                            )
                                            navController.popBackStack()
                                        } catch (ce: CancellationException) {
                                            throw ce
                                        } catch (t: Throwable) {
                                            tagSaveError = t.message?.takeIf { it.isNotBlank() }
                                                ?: "Failed to save tags. Original file was not altered."
                                        } finally {
                                            isSavingTags = false
                                            activeTagSaveJob = null
                                        }
                                    }
                                },
                                onShowMessage = viewModel::showBanner,
                            )
                        }
                    }

                    composable(SonoraRoutes.EDIT_VIDEO_TAGS) {
                        val video = videoForEditTags
                        if (video == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            EditTagsScreen(
                                video = video,
                                bottomPadding = 0.dp,
                                isSaving = isSavingTags,
                                saveErrorMessage = tagSaveError,
                                onCancelSave = {
                                    activeTagSaveJob?.cancel()
                                    activeTagSaveJob = null
                                    isSavingTags = false
                                    tagSaveError = "Save canceled — no changes written."
                                },
                                onBackClick = {
                                    if (!isSavingTags) {
                                        tagSaveError = null
                                        navController.popBackStack()
                                    }
                                },
                                onSaveVideoTitle = { newTitle ->
                                    if (isSavingTags) return@EditTagsScreen
                                    tagSaveError = null
                                    isSavingTags = true
                                    activeTagSaveJob = appScope.launch {
                                        try {
                                            val result = MediaActionsHelper.attemptVideoTitleUpdateAsync(
                                                context = context,
                                                uriString = video.uriString,
                                                title = newTitle,
                                            )
                                            val note = when (result) {
                                                is TagWriteResult.UpdatedInMediaStore -> {
                                                    videoViewModel.refreshLibrary()
                                                    "Video title updated in MediaStore & AUVORA"
                                                }
                                                is TagWriteResult.UpdatedMediaStoreOnly -> {
                                                    videoViewModel.refreshLibrary()
                                                    result.reason
                                                }
                                                is TagWriteResult.NeedsPermission -> {
                                                    pendingTagWriteVideo = video.uriString to newTitle
                                                    writeConsentLauncher.launch(IntentSenderRequest.Builder(result.intentSender).build())
                                                    "Title saved in AUVORA — confirm prompt to write device tag"
                                                }
                                                is TagWriteResult.SavedAppSideOnly -> result.reason
                                            }
                                            videoViewModel.applyVideoTitleOverride(video.uriString, newTitle, note)
                                            navController.popBackStack()
                                        } catch (ce: CancellationException) {
                                            throw ce
                                        } catch (t: Throwable) {
                                            tagSaveError = t.message?.takeIf { it.isNotBlank() }
                                                ?: "Failed to save video title."
                                        } finally {
                                            isSavingTags = false
                                            activeTagSaveJob = null
                                        }
                                    }
                                },
                                onShowMessage = viewModel::showBanner,
                            )
                        }
                    }

                    composable(SonoraRoutes.VIDEO_EDITOR) {
                        val video = videoForEditor
                        if (video == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            VideoEditorScreen(
                                video = video,
                                bottomPadding = 0.dp,
                                loadThumbnail = videoViewModel::loadThumbnail,
                                onCopyThumbnail = videoViewModel::copyCustomThumbnail,
                                onSaveDetails = { newTitle, newDesc, customThumb ->
                                    videoViewModel.applyVideoMetadataOverride(
                                        uriString = video.uriString,
                                        title = newTitle,
                                        description = newDesc,
                                        customThumbnailUri = customThumb,
                                        statusNote = "Video details saved in AUVORA",
                                    )
                                    appScope.launch {
                                        val res = MediaActionsHelper.attemptVideoTitleUpdateAsync(
                                            context = context,
                                            uriString = video.uriString,
                                            title = newTitle,
                                        )
                                        if (res is TagWriteResult.UpdatedInMediaStore || res is TagWriteResult.UpdatedMediaStoreOnly) {
                                            videoViewModel.refreshLibrary()
                                        }
                                    }
                                },
                                onExportComplete = { success ->
                                    videoViewModel.refreshLibrary()
                                    viewModel.showBanner("Exported ${success.outputName} to ${success.outputFolderLabel}")
                                },
                                onBackClick = { navController.popBackStack() },
                            )
                        }
                    }

                    composable(SonoraRoutes.ABOUT) {
                        AboutAuvoraScreen(
                            ambientGlowEnabled = state.settings.ambientGlowEnabled,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    composable(SonoraRoutes.THEME) {
                        ThemeScreen(
                            appearanceMode = state.settings.appearanceMode,
                            mediaViewStyle = state.settings.mediaViewStyle,
                            accentPalette = state.settings.accentPalette,
                            ambientGlowEnabled = state.settings.ambientGlowEnabled,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onSelectAppearanceMode = { mode ->
                                viewModel.updateThemePreferences(appearanceMode = mode)
                            },
                            onSelectViewStyle = { style ->
                                viewModel.updateThemePreferences(mediaViewStyle = style)
                            },
                            onSelectAccentPalette = { palette ->
                                viewModel.updateThemePreferences(accentPalette = palette)
                            },
                            onSaveChanges = {
                                viewModel.showBanner("Theme saved")
                                navController.popBackStack()
                            },
                        )
                    }

                    composable(SonoraRoutes.HIDDEN_FILES) {
                        HiddenFilesScreen(
                            hiddenTracks = state.hiddenTracks,
                            hiddenVideos = videoState.hiddenVideos,
                            ambientGlowEnabled = state.settings.ambientGlowEnabled,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onUnhideTrack = viewModel::unhideTrack,
                            onUnhideTracks = viewModel::unhideTracks,
                            onUnhideAllAudio = viewModel::unhideAllAudio,
                            onUnhideVideo = videoViewModel::unhideVideo,
                            onUnhideVideos = videoViewModel::unhideVideos,
                            onUnhideAllVideos = videoViewModel::restoreHiddenVideos,
                        )
                    }

                    composable(SonoraRoutes.LANGUAGE) {
                        LanguageScreen(
                            selectedLanguageTag = state.settings.languageTag,
                            ambientGlowEnabled = state.settings.ambientGlowEnabled,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onSelectLanguage = { lang ->
                                viewModel.updateLanguage(lang.tag)
                                viewModel.showBanner("Language: ${lang.englishName}")
                            },
                        )
                    }

                    composable(SonoraRoutes.PLAYER) {
                        val activeTrack = state.currentTrack
                        if (activeTrack == null) {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        } else {
                            PlayerScreen(
                                state = state,
                                onCollapse = { navController.popBackStack() },
                                onCastClick = { viewModel.setCastSheetVisible(true) },
                                onMoreClick = { viewModel.openTrackOptions(activeTrack) },
                                onArtistClick = { artistId ->
                                    navController.popBackStack()
                                    navController.navigate(SonoraRoutes.artistDetail(artistId))
                                },
                                onToggleFavorite = { viewModel.toggleFavoriteTrack(activeTrack.id) },
                                onSeek = viewModel::seekTo,
                                onToggleShuffle = viewModel::toggleShuffle,
                                onPrevious = viewModel::skipPrevious,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNext = viewModel::skipNext,
                                onCycleRepeat = viewModel::cycleRepeatMode,
                                onEqualizerClick = { viewModel.setEqualizerSheetVisible(true) },
                                onHiFiClick = { viewModel.setHiFiSheetVisible(true) },
                                onQueueClick = { viewModel.setQueueSheetVisible(true) },
                                onCycleSpeed = viewModel::cycleAudioPlaybackSpeed,
                                onRetryPlayback = viewModel::retryAudioPlayback,
                                onDismissPlaybackError = viewModel::dismissAudioPlaybackError,
                                onSleepTimerClick = { viewModel.setSleepTimerSheetVisible(true) },
                                onSetAbA = { viewModel.setAbRepeatPointA() },
                                onSetAbB = { viewModel.setAbRepeatPointB() },
                                onClearAbRepeat = viewModel::clearAbRepeat,
                            )
                        }
                    }

                    composable(SonoraRoutes.VIDEOS) {
                        VideoLibraryScreen(
                            state = videoState,
                            ambientGlowEnabled = state.settings.ambientGlowEnabled,
                            bottomPadding = contentBottomPadding,
                            onBackClick = { navController.popBackStack() },
                            onOpenPermissionSettings = openPermissionSettings,
                            onRefreshClick = {
                                MediaPermissions.refresh(context)
                                videoViewModel.refreshLibrary()
                            },
                            onSelectFilter = videoViewModel::selectFilter,
                            onSelectSourceFilter = videoViewModel::selectSourceFilter,
                            onSelectFolder = videoViewModel::selectFolder,
                            onSelectSort = videoViewModel::selectSortOption,
                            onSearchQueryChange = videoViewModel::updateSearchQuery,
                            onPlayVideo = { video, list ->
                                videoViewModel.prepareVideoPlayback(video, list)
                                navController.navigate(SonoraRoutes.VIDEO_PLAYER)
                            },
                            onToggleFavorite = videoViewModel::toggleFavorite,
                            onOpenOptions = videoViewModel::openVideoOptions,
                            onDismissOptions = { videoViewModel.openVideoOptions(null) },
                            onOpenInfoDialog = videoViewModel::openVideoInfo,
                            onDismissInfoDialog = { videoViewModel.openVideoInfo(null) },
                            onOpenOriginalLocation = videoViewModel::openOriginalLocation,
                            onRemoveFromLibraryOnly = videoViewModel::removeFromLibraryOnly,
                            onRestoreHidden = videoViewModel::restoreHiddenVideos,
                            onClearHistory = videoViewModel::clearVideoHistory,
                            loadThumbnail = videoViewModel::loadThumbnail,
                            onSelectPlaylist = videoViewModel::selectPlaylist,
                            onNewPlaylistClick = { videoViewModel.setNewPlaylistDialogVisible(true) },
                            onDismissNewPlaylistDialog = { videoViewModel.setNewPlaylistDialogVisible(false) },
                            onCreatePlaylist = videoViewModel::createVideoPlaylist,
                            onAddToPlaylistClick = { video -> videoViewModel.openAddToPlaylist(video) },
                            onDismissAddToPlaylist = { videoViewModel.openAddToPlaylist(null) },
                            onAddVideoToPlaylist = videoViewModel::addVideoToPlaylist,
                            onRemoveVideoFromPlaylist = videoViewModel::removeVideoFromPlaylist,
                            onDeletePlaylist = videoViewModel::deleteVideoPlaylist,
                            onToggleVideoSelection = videoViewModel::toggleVideoSelection,
                            onSelectAllVideos = videoViewModel::selectAllFilteredVideos,
                            onDeselectAllVideos = videoViewModel::deselectAllVideos,
                            onClearVideoSelection = videoViewModel::clearVideoSelection,
                            onAddSelectedVideosToPlaylist = { showVideoBatchPlaylistDialog = true },
                            onShareSelectedVideos = {
                                val orderedUris = videoState.selectedVideoOrder.filter { it in videoState.selectedVideoUris }
                                    .ifEmpty { videoState.selectedVideoUris.toList() }
                                val selected = orderedUris.mapNotNull { uri -> videoState.videos.firstOrNull { it.uriString == uri } }
                                if (!MediaActionsHelper.shareVideos(context, selected)) {
                                    viewModel.showBanner("No shareable video selected")
                                }
                            },
                            onHideSelectedVideos = videoViewModel::hideSelectedVideos,
                            onDeleteSelectedVideos = {
                                val orderedUris = videoState.selectedVideoOrder.filter { it in videoState.selectedVideoUris }
                                    .ifEmpty { videoState.selectedVideoUris.toList() }
                                requestMediaDeletion(isVideo = true, uriStrings = orderedUris)
                            },
                            onShareVideo = { video ->
                                if (!MediaActionsHelper.shareVideos(context, listOf(video))) {
                                    viewModel.showBanner("Could not share this video")
                                }
                            },
                            onEditVideoTags = { video ->
                                videoForEditTags = video
                                navController.navigate(SonoraRoutes.EDIT_VIDEO_TAGS)
                            },
                            onEditVideo = { video ->
                                videoForEditor = video
                                navController.navigate(SonoraRoutes.VIDEO_EDITOR)
                            },
                            onVideoToAudio = { video ->
                                videoForToAudio = video
                            },
                            onPlayVideoAsAudio = { video ->
                                viewModel.playVideoAsAudio(video)
                            },
                            onTogglePinToHome = { video ->
                                videoViewModel.togglePinToHome(video.uriString)
                            },
                            onDeleteVideo = { video ->
                                requestMediaDeletion(isVideo = true, uriStrings = listOf(video.uriString))
                            },
                            mediaViewStyle = state.settings.mediaViewStyle,
                            onOpenPrivateFolder = videoViewModel::openPrivateFolderSheet,
                            onDismissPrivateFolder = videoViewModel::dismissPrivateFolderSheet,
                            onSetupPrivatePin = videoViewModel::setupPrivatePin,
                            onUnlockPrivateFolder = videoViewModel::unlockPrivateFolder,
                            onLockPrivateFolder = videoViewModel::lockPrivateFolder,
                            onMoveToPrivateFolder = videoViewModel::moveToPrivateFolder,
                            onRemoveFromPrivateFolder = videoViewModel::removeFromPrivateFolder,
                        )
                    }

                    composable(SonoraRoutes.VIDEO_PLAYER_SETTINGS) {
                        VideoPlayerSettingsScreen(
                            settings = videoState.playerSettings,
                            bottomPadding = 0.dp,
                            onUpdateSettings = videoViewModel::updatePlayerSettings,
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    composable(SonoraRoutes.VIDEO_PLAYER) {
                        val activeVideo = videoState.activeVideo
                        if (activeVideo != null) {
                            val allPool = videoState.videos + videoState.privateVideos + listOfNotNull(videoState.transientNetworkVideo)
                            val playlistVideos = videoState.activePlaylistUris
                                .mapNotNull { uri -> allPool.firstOrNull { it.uriString == uri } }
                                .ifEmpty { listOf(activeVideo) }
                            VideoPlayerScreen(
                                video = activeVideo,
                                playlist = playlistVideos,
                                savedPositionMs = videoState.playbackPositionsMs[activeVideo.uriString] ?: 0L,
                                initialSpeed = videoState.preferredSpeed,
                                isFavorite = activeVideo.uriString in videoState.favoriteUris,
                                isInPipMode = isInPipMode,
                                playerSettings = videoState.playerSettings,
                                videoPlaylists = videoState.videoPlaylists,
                                isPinnedToHome = activeVideo.uriString in videoState.pinnedUris,
                                onBackClick = { navController.popBackStack() },
                                onSelectVideo = { nextVideo ->
                                    videoViewModel.prepareVideoPlayback(nextVideo, playlistVideos)
                                },
                                onToggleFavorite = { videoViewModel.toggleFavorite(activeVideo.uriString) },
                                onSavePosition = videoViewModel::savePlaybackPosition,
                                onSaveSpeed = videoViewModel::savePreferredSpeed,
                                onPauseMusicPlayback = {
                                    viewModel.pauseIfPlaying()
                                    dualViewModel.pauseBothIfPlaying()
                                },
                                onPlayAsAudio = { v ->
                                    viewModel.playVideoAsAudio(v)
                                    navController.popBackStack()
                                },
                                onOpenEditor = { v ->
                                    videoForEditor = v
                                    navController.navigate(SonoraRoutes.VIDEO_EDITOR)
                                },
                                onOpenVideoToAudio = { v ->
                                    videoForToAudio = v
                                },
                                onTogglePinToHome = { v ->
                                    videoViewModel.togglePinToHome(v.uriString)
                                },
                                onAddVideoToPlaylist = { uri, plId ->
                                    videoViewModel.addVideoToPlaylist(uri, plId)
                                },
                                onDeleteVideo = { v ->
                                    requestMediaDeletion(isVideo = true, uriStrings = listOf(v.uriString))
                                    navController.popBackStack()
                                },
                                onOpenSettings = {
                                    navController.navigate(SonoraRoutes.VIDEO_PLAYER_SETTINGS)
                                },
                                onUpdatePlayerSettings = videoViewModel::updatePlayerSettings,
                                subtitleConfig = videoState.subtitleConfigsByVideo[activeVideo.uriString],
                                onSaveSubtitleConfig = videoViewModel::saveSubtitleConfig,
                                eqSettings = com.example.model.AudioEqualizerSettings(
                                    enabled = state.eqEnabled,
                                    preset = state.selectedEqPreset,
                                    bands = state.customEqBands,
                                    bassBoost = state.bassBoostStrength,
                                ),
                                onToggleEqEnabled = viewModel::setEqEnabled,
                                onSelectEqPreset = viewModel::selectEqPreset,
                                onUpdateEqBand = viewModel::updateEqBand,
                                onUpdateBassBoost = viewModel::updateBassBoost,
                                onResetEq = viewModel::resetEqualizer,
                                hasSeenGestureTutorial = videoState.hasSeenPlayerTutorial,
                                onMarkGestureTutorialSeen = videoViewModel::markPlayerTutorialSeen,
                            )
                        } else {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        }
                    }
                }

                // Bottom Persistent MiniPlayer (only when not dismissed via X) + 4-tab BottomNavBar
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isPlayerScreen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (!state.isMiniPlayerHidden) {
                            state.currentTrack?.let { activeTrack ->
                                SonoraMiniPlayer(
                                    track = activeTrack,
                                    isPlaying = state.isPlaying,
                                    isFavorite = activeTrack.id in state.favoriteTrackIds,
                                    positionSeconds = state.positionSeconds,
                                    onOpenPlayer = {
                                        viewModel.restoreMiniPlayer()
                                        navController.navigate(SonoraRoutes.PLAYER)
                                    },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onToggleFavorite = { viewModel.toggleFavoriteTrack(activeTrack.id) },
                                    onNext = viewModel::skipNext,
                                    onDismissMiniPlayer = viewModel::dismissMiniPlayer,
                                )
                            }
                        }
                        if (!useNavigationRail) {
                            SonoraBottomNavBar(
                                currentRoute = currentRoute,
                                onNavigate = ::navigateTopTab,
                            )
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }

                // Floating Toast Banner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 56.dp),
                ) {
                    SonoraStatusToast(message = state.statusBannerMessage)
                }
            }
        }

        // All Modal Bottom Sheets & Dialogs
        if (state.showNotificationsSheet) {
            NotificationsSheet(
                notifications = state.notifications,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onNotificationClick = { notif ->
                    navController.navigate(notif.targetRoute)
                },
                onDismiss = { viewModel.setNotificationsSheetVisible(false) },
            )
        }

        if (state.showNewPlaylistDialog) {
            NewPlaylistDialog(
                onDismiss = { viewModel.setNewPlaylistDialogVisible(false) },
                onCreate = viewModel::createPlaylist,
            )
        }

        state.trackForOptionsSheet?.let { track ->
            TrackOptionsBottomSheet(
                track = track,
                isFavorite = track.id in state.favoriteTrackIds,
                isDownloaded = track.id in state.downloadedTrackIds,
                onDismiss = { viewModel.openTrackOptions(null) },
                onPlayNow = { viewModel.playTrack(track) },
                onAddToQueue = { viewModel.addTrackToQueue(track) },
                onAddToPlaylist = { viewModel.openAddToPlaylist(track) },
                onToggleFavorite = { viewModel.toggleFavoriteTrack(track.id) },
                onToggleDownload = { viewModel.toggleDownloadTrack(track.id) },
                onViewAlbum = { navController.navigate(SonoraRoutes.albumDetail(track.albumId)) },
                onViewArtist = { navController.navigate(SonoraRoutes.artistDetail(track.artistId)) },
                onShare = {
                    if (!MediaActionsHelper.shareAudioTracks(context, listOf(track))) {
                        viewModel.showBanner("Could not share this track")
                    }
                },
                onEditTags = {
                    navController.navigate(SonoraRoutes.editAudioTags(track.id))
                },
                onHideTrack = { viewModel.hideTrack(track) },
                onDeleteTrack = {
                    val uri = track.mediaUriString
                    if (uri.isNullOrBlank()) {
                        viewModel.showBanner("This audio file cannot be deleted from device")
                    } else {
                        requestMediaDeletion(isVideo = false, uriStrings = listOf(uri))
                    }
                },
            )
        }

        state.trackForAddToPlaylist?.let { track ->
            AddToPlaylistSheet(
                track = track,
                playlists = state.playlists,
                onDismiss = { viewModel.openAddToPlaylist(null) },
                onSelectPlaylist = { playlist -> viewModel.addTrackToPlaylist(track.id, playlist.id) },
                onCreateNewPlaylist = { viewModel.setNewPlaylistDialogVisible(true) },
            )
        }

        if (state.showQueueSheet) {
            state.currentTrack?.let { activeTrack ->
                UpNextQueueSheet(
                    currentTrack = activeTrack,
                    queue = state.queue,
                    onDismiss = { viewModel.setQueueSheetVisible(false) },
                    onSelectTrack = { viewModel.playTrack(it, state.queue) },
                    onRemoveTrack = viewModel::removeFromQueue,
                )
            }
        }

        if (state.showEqualizerSheet) {
            EqualizerSheet(
                selectedPreset = state.selectedEqPreset,
                bands = state.customEqBands,
                onSelectPreset = viewModel::selectEqPreset,
                onBandChange = viewModel::updateEqBand,
                onDismiss = { viewModel.setEqualizerSheetVisible(false) },
                eqEnabled = state.eqEnabled,
                bassBoost = state.bassBoostStrength,
                onToggleEnabled = viewModel::setEqEnabled,
                onBassBoostChange = viewModel::updateBassBoost,
                onReset = viewModel::resetEqualizer,
            )
        }

        if (state.showHiFiSheet) {
            HiFiQualitySheet(
                currentQuality = state.settings.audioQuality,
                spatialAudio = state.settings.spatialAudio,
                onSelectQuality = viewModel::updateAudioQuality,
                onToggleSpatial = { enabled ->
                    viewModel.updateSettings { it.copy(spatialAudio = enabled) }
                },
                onDismiss = { viewModel.setHiFiSheetVisible(false) },
            )
        }

        if (state.showCastSheet) {
            CastDevicesSheet(
                devices = state.outputDevices,
                selectedDeviceId = state.selectedOutputDeviceId,
                onSelectDevice = viewModel::selectOutputDevice,
                onDismiss = { viewModel.setCastSheetVisible(false) },
            )
        }

        if (state.showSleepTimerSheet) {
            SleepTimerSheet(
                currentOption = state.sleepTimerOption,
                onSelectOption = viewModel::selectSleepTimer,
                onDismiss = { viewModel.setSleepTimerSheetVisible(false) },
            )
        }

        if (showSortDialog) {
            SortMediaDialog(
                isVideoTab = currentRoute == SonoraRoutes.VIDEO || currentRoute == SonoraRoutes.VIDEOS,
                audioSortOption = state.audioSortOption,
                videoSortOption = videoState.sortOption,
                onSelectAudioSort = viewModel::setAudioSortOption,
                onSelectVideoSort = videoViewModel::selectSortOption,
                onDismiss = { showSortDialog = false },
            )
        }

        if (showFilterDialog) {
            FilterMediaDialog(
                isVideoTab = currentRoute == SonoraRoutes.VIDEO || currentRoute == SonoraRoutes.VIDEOS,
                audioFilterOption = state.audioFilterOption,
                videoFilterOption = videoState.selectedFilter,
                onSelectAudioFilter = viewModel::setAudioFilterOption,
                onSelectVideoFilter = videoViewModel::selectFilter,
                onDismiss = { showFilterDialog = false },
            )
        }

        if (showBatchPlaylistDialog) {
            BatchAddToPlaylistDialog(
                selectedCount = state.selectedTrackIds.size,
                playlists = state.playlists,
                onSelectPlaylist = { playlist -> viewModel.addSelectedTracksToPlaylist(playlist.id) },
                onCreateNewPlaylist = { viewModel.prepareBatchNewPlaylist() },
                onDismiss = { showBatchPlaylistDialog = false },
            )
        }

        if (showVideoBatchPlaylistDialog) {
            val mappedVideoPlaylists = videoState.videoPlaylists.map { vp ->
                com.example.model.Playlist(
                    id = vp.id,
                    title = vp.title,
                    description = vp.description,
                    trackIds = vp.videoUris,
                    totalDurationLabel = "${vp.videoUris.size} video${if (vp.videoUris.size == 1) "" else "s"}",
                    artwork = com.example.model.ArtworkRef(null, com.example.model.ArtworkPreset.AURORA_WAVE),
                    isCurated = false,
                    isUserCreated = true,
                )
            }
            BatchAddToPlaylistDialog(
                selectedCount = videoState.selectedVideoUris.size,
                playlists = mappedVideoPlaylists,
                onSelectPlaylist = { pl -> videoViewModel.addSelectedVideosToPlaylist(pl.id) },
                onCreateNewPlaylist = { videoViewModel.prepareBatchNewPlaylist() },
                onDismiss = { showVideoBatchPlaylistDialog = false },
                itemLabelSingular = "video",
                itemLabelPlural = "videos",
            )
        }

        videoForToAudio?.let { targetVideo ->
            VideoToAudioSheet(
                video = targetVideo,
                onDismiss = { videoForToAudio = null },
                onExportSuccess = { res ->
                    viewModel.refreshAudioLibrary()
                    viewModel.showBanner("Saved ${res.outputName} to ${res.outputFolderLabel}")
                },
            )
        }

        if (showNetworkStreamSheet) {
            NetworkStreamSheet(
                recentLinks = state.recentNetworkLinks,
                onDismiss = { showNetworkStreamSheet = false },
                onPlayResolvedStream = { resolved ->
                    showNetworkStreamSheet = false
                    if (resolved.resolvedKind == NetworkMediaKind.AUDIO) {
                        viewModel.playNetworkAudio(
                            url = resolved.playableUri,
                            title = resolved.displayTitle,
                            protocol = resolved.protocol,
                        )
                    } else {
                        val streamVideo = NetworkMediaHelper.buildLocalVideo(
                            url = resolved.playableUri,
                            title = resolved.displayTitle,
                            protocol = resolved.protocol,
                            mimeType = resolved.mimeType,
                        )
                        videoViewModel.prepareNetworkVideoPlayback(streamVideo)
                        navController.navigate(SonoraRoutes.VIDEO_PLAYER)
                    }
                },
                onRecordRecentLink = viewModel::recordRecentNetworkLink,
                onRemoveRecentLink = viewModel::removeRecentNetworkLink,
                onClearRecentLinks = viewModel::clearRecentNetworkLinks,
            )
        }

        state.pendingTrackResumeOffer?.let { offer ->
            val timeText = com.example.state.formatDuration(offer.savedPositionSec)
            androidx.compose.material3.AlertDialog(
                onDismissRequest = viewModel::dismissTrackResumeOffer,
                modifier = Modifier.testTag("track_resume_prompt_dialog"),
                title = {
                    Text("Continue Listening?", fontWeight = FontWeight.Bold)
                },
                text = {
                    Text("Resume \"${offer.track.title}\" from $timeText or start from the beginning?")
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { viewModel.confirmTrackResume(resumeFromSaved = true) },
                        modifier = Modifier.testTag("track_resume_continue_button"),
                    ) {
                        Text("Continue ($timeText)", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { viewModel.confirmTrackResume(resumeFromSaved = false) },
                        modifier = Modifier.testTag("track_resume_restart_button"),
                    ) {
                        Text("Start Over")
                    }
                },
            )
        }
    }
    }
}
