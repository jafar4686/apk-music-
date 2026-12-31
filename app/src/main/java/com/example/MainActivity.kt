package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.service.MusicDownloadService
import com.example.ui.AppScreen
import com.example.ui.MusicViewModel
import com.example.ui.components.AddSongDialog
import com.example.ui.components.AddToPlaylistModal
import com.example.ui.components.CreatePlaylistModal
import com.example.ui.components.EditTrackModal
import com.example.ui.components.FullPlayerModal
import com.example.ui.components.LyricsEditorModal
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PickTracksForPlaylistModal
import com.example.ui.components.SpeedWheelModal
import com.example.ui.components.TelegramFloatingNavBar
import com.example.ui.components.ThemeAtmosphereBackdrop
import com.example.ui.components.TopDownloadBanner
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SongsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val pendingSharedText = MutableStateFlow<String?>(null)
    private val pendingOpenDownloadsTab = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        enableEdgeToEdge()
        consumeIntent(intent)

        setContent {
            val viewModel: MusicViewModel = viewModel()
            val appThemeId by viewModel.appThemeId.collectAsStateWithLifecycle()
            val liquidGlassEnabled by viewModel.liquidGlassEnabled.collectAsStateWithLifecycle()
            val ultraLiteMode by viewModel.ultraLiteMode.collectAsStateWithLifecycle()
            val sharedText by pendingSharedText.collectAsStateWithLifecycle()
            val openDownloads by pendingOpenDownloadsTab.collectAsStateWithLifecycle()

            LaunchedEffect(sharedText) {
                sharedText?.let { text ->
                    viewModel.handleIncomingSharedText(text)
                    pendingSharedText.value = null
                }
            }

            LaunchedEffect(openDownloads) {
                if (openDownloads) {
                    viewModel.navigateTo(AppScreen.DOWNLOADS)
                    pendingOpenDownloadsTab.value = false
                }
            }

            MyApplicationTheme(
                themeId = appThemeId,
                liquidGlassEnabled = liquidGlassEnabled,
                ultraLiteMode = ultraLiteMode
            ) {
                ThemeAtmosphereBackdrop {
                    val context = LocalContext.current

                    var isSplashActive by remember { mutableStateOf(sharedText == null && !openDownloads) }
                    var hasPermissions by remember {
                        val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
                        } else {
                            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                        }
                        mutableStateOf(audioPerm)
                    }

                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestMultiplePermissions(),
                        onResult = { permissions ->
                            val readGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissions[Manifest.permission.READ_MEDIA_AUDIO] == true
                            } else {
                                permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true
                            }
                            if (readGranted) {
                                hasPermissions = true
                                viewModel.scanDeviceAudio()
                            }
                        }
                    )

                    fun requestRequiredPermissions() {
                        val permissionsToRequest = mutableListOf<String>()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
                            }
                        } else {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                        }

                        if (permissionsToRequest.isNotEmpty()) {
                            permissionLauncher.launch(permissionsToRequest.toTypedArray())
                        } else {
                            hasPermissions = true
                            viewModel.scanDeviceAudio()
                        }
                    }

                    AnimatedContent(
                        targetState = isSplashActive,
                        transitionSpec = {
                            fadeIn(tween(320, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(260, easing = FastOutLinearInEasing))
                        },
                        label = "splashToApp"
                    ) { showingSplash ->
                        if (showingSplash) {
                            SplashScreen(
                                onFinished = {
                                    isSplashActive = false
                                    requestRequiredPermissions()
                                }
                            )
                        } else {
                            MainScreenContent(
                                viewModel = viewModel,
                                hasPermissions = hasPermissions,
                                onRequestPermissions = { requestRequiredPermissions() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntent(intent)
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                pendingSharedText.value = shared
            }
        }
        if (intent.getBooleanExtra(MusicDownloadService.EXTRA_OPEN_DOWNLOADS_TAB, false)) {
            pendingOpenDownloadsTab.value = true
        }
    }

    /**
     * Request the highest supported refresh rate (up to 120 Hz) on capable displays.
     */
    private fun enableHighRefreshRate() {
        try {
            val displayManager = getSystemService(DisplayManager::class.java)
            val currentDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
            val modes = currentDisplay.supportedModes
            val bestMode = modes
                .filter {
                    it.physicalWidth == currentDisplay.mode.physicalWidth &&
                        it.physicalHeight == currentDisplay.mode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }

            if (bestMode != null && bestMode.refreshRate >= 90f) {
                val params = window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                window.attributes = params
            }
        } catch (_: Exception) {
        }
    }
}

private fun screenRank(screen: AppScreen): Int = when (screen) {
    AppScreen.SONGS -> 0
    AppScreen.PLAYLISTS -> 1
    AppScreen.SETTINGS -> 1
    AppScreen.THEMES -> 2
    AppScreen.DOWNLOADS -> 2
}

@Composable
fun MainScreenContent(
    viewModel: MusicViewModel,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit
) {
    val appThemeId by viewModel.appThemeId.collectAsStateWithLifecycle()
    val liquidGlassEnabled by viewModel.liquidGlassEnabled.collectAsStateWithLifecycle()
    val ultraLiteMode by viewModel.ultraLiteMode.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val soundSettings by viewModel.soundSettings.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val trackLyrics by viewModel.trackLyrics.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistId.collectAsStateWithLifecycle()
    val playlistModalTrack by viewModel.playlistModalTrack.collectAsStateWithLifecycle()
    val showCreatePlaylistModal by viewModel.showCreatePlaylistModal.collectAsStateWithLifecycle()
    val renamingPlaylist by viewModel.renamingPlaylist.collectAsStateWithLifecycle()
    val showPickTracksModal by viewModel.showPickTracksModal.collectAsStateWithLifecycle()
    val editingLyricsTrack by viewModel.editingLyricsTrack.collectAsStateWithLifecycle()
    val favoriteTrackIds by viewModel.favoriteTrackIds.collectAsStateWithLifecycle()
    val totalPlayCount by viewModel.totalPlayCount.collectAsStateWithLifecycle()
    val downloadTasks by viewModel.downloadTasks.collectAsStateWithLifecycle()
    val downloadSummary by viewModel.downloadSummary.collectAsStateWithLifecycle()
    val downloadPreferences by viewModel.downloadPreferences.collectAsStateWithLifecycle()
    val updateRepoSlug by viewModel.updateRepoSlug.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()
    val pendingInstallPermIntent by viewModel.pendingInstallPermissionRequest.collectAsStateWithLifecycle()
    val showAddSongDialog by viewModel.showAddSongDialog.collectAsStateWithLifecycle()
    val showSpeedWheel by viewModel.showSpeedWheel.collectAsStateWithLifecycle()
    val editingTrack by viewModel.editingTrack.collectAsStateWithLifecycle()
    val sharedUrlDraft by viewModel.sharedUrlDraft.collectAsStateWithLifecycle()
    val snackMessage by viewModel.snackMessage.collectAsStateWithLifecycle()
    val topBanner by viewModel.topBanner.collectAsStateWithLifecycle()

    val selectedPlaylist = remember(playlists, selectedPlaylistId) {
        playlists.firstOrNull { it.id == selectedPlaylistId }
    }
    val hasOverlayModal = showSpeedWheel || editingTrack != null || showAddSongDialog ||
        editingLyricsTrack != null || playlistModalTrack != null ||
        showCreatePlaylistModal || showPickTracksModal

    val snackbarHostState = remember { SnackbarHostState() }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionResult()
    }

    LaunchedEffect(pendingInstallPermIntent) {
        pendingInstallPermIntent?.let { permIntent ->
            viewModel.consumePendingInstallPermissionRequest()
            runCatching {
                installPermissionLauncher.launch(permIntent)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackMessage()
        }
    }

    BackHandler(enabled = hasOverlayModal) {
        when {
            editingLyricsTrack != null -> viewModel.closeEditLyricsModal()
            playlistModalTrack != null -> viewModel.closeAddToPlaylistModal()
            showCreatePlaylistModal -> viewModel.closeCreatePlaylistModal()
            showPickTracksModal -> viewModel.closePickTracksModal()
            showSpeedWheel -> viewModel.closeSpeedWheel()
            editingTrack != null -> viewModel.closeEditTrack()
            showAddSongDialog -> viewModel.closeAddSongDialog()
        }
    }
    BackHandler(enabled = !hasOverlayModal && playbackState.isFullPlayerVisible) {
        viewModel.setFullPlayerVisible(false)
    }
    BackHandler(
        enabled = !hasOverlayModal && !playbackState.isFullPlayerVisible &&
            currentScreen == AppScreen.PLAYLISTS
    ) {
        viewModel.navigateTo(AppScreen.SONGS)
    }
    BackHandler(
        enabled = !hasOverlayModal && !playbackState.isFullPlayerVisible &&
            (currentScreen == AppScreen.DOWNLOADS || currentScreen == AppScreen.THEMES)
    ) {
        viewModel.navigateTo(AppScreen.SETTINGS)
    }
    BackHandler(
        enabled = !hasOverlayModal && !playbackState.isFullPlayerVisible &&
            currentScreen == AppScreen.SETTINGS
    ) {
        viewModel.navigateTo(AppScreen.SONGS)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Silky directional AnimatedContent transitions across screens
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                val forward = screenRank(targetState) >= screenRank(initialState)
                val slideIn = slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetX = { if (forward) it / 4 else -it / 4 }
                ) + fadeIn(animationSpec = tween(220))
                val slideOut = slideOutHorizontally(
                    animationSpec = tween(190, easing = FastOutSlowInEasing),
                    targetOffsetX = { if (forward) -it / 5 else it / 5 }
                ) + fadeOut(animationSpec = tween(160))
                slideIn togetherWith slideOut
            },
            modifier = Modifier.fillMaxSize(),
            label = "mainScreenNav"
        ) { screen ->
            when (screen) {
                AppScreen.SONGS -> {
                    SongsScreen(
                        tracks = tracks,
                        playlists = playlists,
                        currentTrack = playbackState.currentTrack,
                        isPlaying = playbackState.isPlaying,
                        isStopped = playbackState.isStopped,
                        hasPermissions = hasPermissions,
                        favoriteTrackIds = favoriteTrackIds,
                        totalPlayCount = totalPlayCount,
                        playbackSpeed = soundSettings.playbackSpeed,
                        ultraLiteMode = ultraLiteMode,
                        onToggleUltraLite = { viewModel.setUltraLiteMode(!ultraLiteMode) },
                        onOpenSpeedWheel = { viewModel.openSpeedWheel() },
                        onEditTrack = { viewModel.openEditTrack(it) },
                        onOpenPlaylist = { viewModel.openPlaylist(it) },
                        onCreatePlaylist = { viewModel.openCreatePlaylistModal() },
                        onAddToPlaylistClick = { viewModel.openAddToPlaylistModal(it) },
                        onRequestPermissions = onRequestPermissions,
                        onPlayTrack = { tr, list ->
                            viewModel.playTrack(tr, list)
                            viewModel.setFullPlayerVisible(true)
                        },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onStop = { viewModel.stopPlayback() },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onOpenAddSong = { viewModel.openAddSongDialog() },
                        onPickAudioUri = { viewModel.addPickedAudio(it) },
                        onImportTxtUri = { viewModel.importTxtLinks(it) }
                    )
                }

                AppScreen.PLAYLISTS -> {
                    PlaylistsScreen(
                        playlist = selectedPlaylist,
                        allTracks = tracks,
                        currentTrack = playbackState.currentTrack,
                        isPlaying = playbackState.isPlaying,
                        favoriteTrackIds = favoriteTrackIds,
                        onBack = { viewModel.navigateTo(AppScreen.SONGS) },
                        onPlayTrack = { tr, list ->
                            viewModel.playTrack(tr, list)
                            viewModel.setFullPlayerVisible(true)
                        },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onEditTrack = { viewModel.openEditTrack(it) },
                        onAddToPlaylistClick = { viewModel.openAddToPlaylistModal(it) },
                        onRemoveFromPlaylist = { plId, trId ->
                            viewModel.removeTrackFromPlaylist(plId, trId)
                        },
                        onOpenPickTracks = { viewModel.openPickTracksModal() },
                        onRenamePlaylist = { viewModel.openRenamePlaylistModal(it) },
                        onDeletePlaylist = { viewModel.deletePlaylist(it) }
                    )
                }

                AppScreen.DOWNLOADS -> {
                    DownloadsScreen(
                        tasks = downloadTasks,
                        summary = downloadSummary,
                        onOpenAddLink = { viewModel.openAddSongDialog() },
                        onImportTxtUri = { viewModel.importTxtLinks(it) },
                        onPauseTask = { viewModel.pauseDownload(it) },
                        onResumeTask = { viewModel.resumeDownload(it) },
                        onRetryTask = { viewModel.retryDownload(it) },
                        onCancelTask = { viewModel.cancelDownload(it) },
                        onPlayDownloaded = { viewModel.playDownloadedTask(it) },
                        onPauseAll = { viewModel.pauseAllDownloads() },
                        onResumeAll = { viewModel.resumeAllDownloads() },
                        onClearCompleted = { viewModel.clearCompletedDownloads() },
                        onBack = { viewModel.navigateTo(AppScreen.SETTINGS) }
                    )
                }

                AppScreen.THEMES -> {
                    ThemesScreen(
                        selectedThemeId = appThemeId,
                        liquidGlassEnabled = liquidGlassEnabled,
                        ultraLiteMode = ultraLiteMode,
                        onSelectTheme = { viewModel.setAppTheme(it) },
                        onToggleLiquidGlass = { viewModel.setLiquidGlassEnabled(it) },
                        onToggleUltraLite = { viewModel.setUltraLiteMode(it) },
                        onBack = { viewModel.navigateTo(AppScreen.SETTINGS) }
                    )
                }

                AppScreen.SETTINGS -> {
                    SettingsScreen(
                        liquidGlassEnabled = liquidGlassEnabled,
                        ultraLiteMode = ultraLiteMode,
                        autoPlayNext = soundSettings.autoPlayNext,
                        downloadPreferences = downloadPreferences,
                        downloadSummary = downloadSummary,
                        updateRepoSlug = updateRepoSlug,
                        updateState = updateState,
                        updateDownloadState = updateDownloadState,
                        totalPlayCount = totalPlayCount,
                        tracks = tracks,
                        onOpenThemes = { viewModel.navigateTo(AppScreen.THEMES) },
                        onOpenDownloads = { viewModel.navigateTo(AppScreen.DOWNLOADS) },
                        onImportTxtUri = { viewModel.importTxtLinks(it) },
                        onToggleLiquidGlass = { viewModel.setLiquidGlassEnabled(it) },
                        onToggleUltraLite = { viewModel.setUltraLiteMode(it) },
                        onToggleAutoPlayNext = { viewModel.setAutoPlayNext(it) },
                        onSetWifiOnly = { viewModel.setWifiOnlyDownloads(it) },
                        onSetAutoResume = { viewModel.setAutoResumeDownloads(it) },
                        onSetMaxParallel = { viewModel.setMaxParallelDownloads(it) },
                        onSaveExtractorApiUrl = { viewModel.saveExtractorApiUrl(it) },
                        onSaveUpdateRepoSlug = { viewModel.saveUpdateRepoSlug(it) },
                        onCheckForUpdates = { viewModel.checkForUpdates(it) },
                        onStartInAppUpdate = { viewModel.startInAppUpdate(it) },
                        onCancelInAppUpdate = { viewModel.cancelInAppUpdate() },
                        onResetPlayCounts = { viewModel.resetPlayCounts() }
                    )
                }
            }
        }

        // Floating MiniPlayer + Telegram Floating Pill Navigation Bar
        AnimatedVisibility(
            visible = !playbackState.isFullPlayerVisible,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(160)
            ) + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = playbackState.currentTrack != null,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(140))
                ) {
                    if (playbackState.currentTrack != null) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            positionFlow = viewModel.positionState,
                            playbackSpeed = soundSettings.playbackSpeed,
                            onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onStop = { viewModel.stopPlayback() },
                            onNext = { viewModel.next() },
                            onClick = { viewModel.setFullPlayerVisible(true) }
                        )
                    }
                }

                TelegramFloatingNavBar(
                    isSoundSelected = currentScreen == AppScreen.SONGS || currentScreen == AppScreen.PLAYLISTS,
                    downloadBadgeCount = downloadSummary.badgeCount,
                    onSelectSound = { viewModel.navigateTo(AppScreen.SONGS) },
                    onSelectSettings = { viewModel.navigateTo(AppScreen.SETTINGS) }
                )
            }
        }

        // Snackbar positioned above floating nav pill
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (playbackState.currentTrack != null) 168.dp else 94.dp)
        )

        // Floating Dynamic-Island-style Top Download Notification Banner
        TopDownloadBanner(
            banner = topBanner,
            onOpenDownloads = { viewModel.openDownloadsFromBanner() },
            onDismiss = { viewModel.dismissTopBanner() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Smooth Full Player Modal Sheet
        AnimatedVisibility(
            visible = playbackState.isFullPlayerVisible && playbackState.currentTrack != null,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(200)),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(190, easing = FastOutLinearInEasing)
            ) + fadeOut(animationSpec = tween(160))
        ) {
            val curTrack = playbackState.currentTrack
            if (curTrack != null) {
                val isFav = favoriteTrackIds.contains(curTrack.id)
                FullPlayerModal(
                    playbackState = playbackState,
                    positionFlow = viewModel.positionState,
                    playbackSpeed = soundSettings.playbackSpeed,
                    totalPlayCount = totalPlayCount,
                    isFavorite = isFav,
                    trackLyrics = trackLyrics[curTrack.id].orEmpty(),
                    onOpenSpeedWheel = { viewModel.openSpeedWheel() },
                    onEditTrack = { viewModel.openEditTrack(curTrack) },
                    onEditLyrics = { viewModel.openEditLyricsModal(curTrack) },
                    onAddToPlaylist = { viewModel.openAddToPlaylistModal(curTrack) },
                    onTogglePlayPause = { viewModel.togglePlayPause() },
                    onStop = { viewModel.stopPlayback() },
                    onNext = { viewModel.next() },
                    onPrevious = { viewModel.previous() },
                    onSeek = { viewModel.seekTo(it) },
                    onToggleShuffle = { viewModel.toggleShuffle() },
                    onToggleRepeat = { viewModel.toggleRepeat() },
                    onToggleFavorite = { viewModel.toggleFavorite(curTrack.id) },
                    onClose = { viewModel.setFullPlayerVisible(false) }
                )
            }
        }

        // Custom Animated Rotary Speed Wheel Modal (theme-aware)
        SpeedWheelModal(
            visible = showSpeedWheel,
            currentSpeed = soundSettings.playbackSpeed,
            onSelectSpeed = { viewModel.setPlaybackSpeed(it) },
            onDismiss = { viewModel.closeSpeedWheel() }
        )

        // Custom Theme-Aware Edit Track Info Modal
        EditTrackModal(
            track = editingTrack,
            onSave = { trackId, title, artist ->
                viewModel.saveTrackEdit(trackId, title, artist)
            },
            onDismiss = { viewModel.closeEditTrack() }
        )

        // Custom Theme-Aware Multi-Platform Add Song Modal
        if (showAddSongDialog) {
            AddSongDialog(
                initialUrl = sharedUrlDraft,
                onDismiss = { viewModel.closeAddSongDialog() },
                onAdd = { title, artist, url ->
                    viewModel.queueDownloads(listOf(url), title, artist)
                }
            )
        }

        // Custom Theme-Aware Create / Rename Folder Modal
        CreatePlaylistModal(
            visible = showCreatePlaylistModal,
            initialName = renamingPlaylist?.name.orEmpty(),
            isRename = renamingPlaylist != null,
            onConfirm = { name -> viewModel.confirmCreateOrRenamePlaylist(name) },
            onDismiss = { viewModel.closeCreatePlaylistModal() }
        )

        // Custom Theme-Aware Add Song to Folder Modal
        AddToPlaylistModal(
            track = playlistModalTrack,
            playlists = playlists,
            onToggleTrackInPlaylist = { plId, trId ->
                viewModel.toggleTrackInPlaylist(plId, trId)
            },
            onCreatePlaylistAndAdd = { name, trId ->
                viewModel.createPlaylistAndAddTrack(name, trId)
            },
            onDismiss = { viewModel.closeAddToPlaylistModal() }
        )

        // Custom Multi-Select Songs Picker for Current Folder
        PickTracksForPlaylistModal(
            visible = showPickTracksModal,
            playlist = selectedPlaylist,
            allTracks = tracks,
            onToggleTrack = { plId, trId ->
                viewModel.toggleTrackInPlaylist(plId, trId)
            },
            onDismiss = { viewModel.closePickTracksModal() }
        )

        // Custom Lyrics Editor Modal (collects playback position only while open for 120 FPS)
        val livePosMs = if (editingLyricsTrack != null) {
            val posState by viewModel.positionState.collectAsStateWithLifecycle()
            posState.currentPositionMs
        } else {
            0L
        }
        LyricsEditorModal(
            track = editingLyricsTrack,
            initialLyrics = editingLyricsTrack?.let { trackLyrics[it.id].orEmpty() }.orEmpty(),
            currentPositionMs = livePosMs,
            onSave = { trackId, text -> viewModel.saveTrackLyrics(trackId, text) },
            onDismiss = { viewModel.closeEditLyricsModal() }
        )
    }
}
