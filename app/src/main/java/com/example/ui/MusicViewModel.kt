package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.example.AppContainer
import com.example.BuildConfig
import com.example.model.AppUpdateDownloadState
import com.example.model.DownloadPreferences
import com.example.model.DownloadStatus
import com.example.model.DownloadSummary
import com.example.model.DownloadTask
import com.example.model.MusicPlaylist
import com.example.model.PlaybackPositionState
import com.example.model.PlaybackState
import com.example.model.SoundSettings
import com.example.model.TopDownloadBannerState
import com.example.model.Track
import com.example.service.PlaybackControllerBridge
import com.example.service.PlaybackManager
import com.example.ui.theme.AppThemeId
import com.example.update.AppReleaseInfo
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInstaller
import com.example.update.AppUpdateUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    SONGS,
    PLAYLISTS,
    DOWNLOADS,
    THEMES,
    SETTINGS
}

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val container = AppContainer.get(application)
    private val repository = container.musicRepository
    private val orchestrator = container.downloadOrchestrator
    private val updateChecker = AppUpdateChecker()
    private val updateInstaller = AppUpdateInstaller(application)

    private val playbackManager = PlaybackManager(
        context = application,
        onTrackPlayStarted = { track ->
            repository.recordTrackPlay(track.id)
        },
        onPlaybackMessage = { message ->
            _snackMessage.value = message
        }
    )

    val isDarkMode: StateFlow<Boolean> = repository.isDarkMode
    val appThemeId: StateFlow<AppThemeId> = repository.appThemeId
    val liquidGlassEnabled: StateFlow<Boolean> = repository.liquidGlassEnabled
    val ultraLiteMode: StateFlow<Boolean> = repository.ultraLiteMode
    val tracks: StateFlow<List<Track>> = repository.tracks
    val playlists: StateFlow<List<MusicPlaylist>> = repository.playlists
    val trackLyrics: StateFlow<Map<String, String>> = repository.trackLyrics
    val favoriteTrackIds: StateFlow<Set<String>> = repository.favoriteTrackIds
    val totalPlayCount: StateFlow<Int> = repository.totalPlayCount
    val playbackState: StateFlow<PlaybackState> = playbackManager.playbackState
    val positionState: StateFlow<PlaybackPositionState> = playbackManager.positionState
    val soundSettings: StateFlow<SoundSettings> = playbackManager.soundSettings

    val downloadTasks: StateFlow<List<DownloadTask>> = orchestrator.tasks
    val downloadSummary: StateFlow<DownloadSummary> = orchestrator.summary
    val downloadPreferences: StateFlow<DownloadPreferences> = orchestrator.preferences
    val updateRepoSlug: StateFlow<String> = repository.updateRepoSlug

    private val _updateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val _updateDownloadState = MutableStateFlow<AppUpdateDownloadState>(AppUpdateDownloadState.Idle)
    val updateDownloadState: StateFlow<AppUpdateDownloadState> = _updateDownloadState.asStateFlow()

    private val _pendingInstallPermissionRequest = MutableStateFlow<Intent?>(null)
    val pendingInstallPermissionRequest: StateFlow<Intent?> = _pendingInstallPermissionRequest.asStateFlow()

    private var pendingUpdateRelease: AppReleaseInfo? = null
    private var updateDownloadJob: Job? = null

    private val _currentScreen = MutableStateFlow(AppScreen.SONGS)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedPlaylistId = MutableStateFlow<String?>(null)
    val selectedPlaylistId: StateFlow<String?> = _selectedPlaylistId.asStateFlow()

    private val _playlistModalTrack = MutableStateFlow<Track?>(null)
    val playlistModalTrack: StateFlow<Track?> = _playlistModalTrack.asStateFlow()

    private val _showCreatePlaylistModal = MutableStateFlow(false)
    val showCreatePlaylistModal: StateFlow<Boolean> = _showCreatePlaylistModal.asStateFlow()

    private val _renamingPlaylist = MutableStateFlow<MusicPlaylist?>(null)
    val renamingPlaylist: StateFlow<MusicPlaylist?> = _renamingPlaylist.asStateFlow()

    private val _showPickTracksModal = MutableStateFlow(false)
    val showPickTracksModal: StateFlow<Boolean> = _showPickTracksModal.asStateFlow()

    private val _editingLyricsTrack = MutableStateFlow<Track?>(null)
    val editingLyricsTrack: StateFlow<Track?> = _editingLyricsTrack.asStateFlow()

    private val _showAddSongDialog = MutableStateFlow(false)
    val showAddSongDialog: StateFlow<Boolean> = _showAddSongDialog.asStateFlow()

    private val _showSpeedWheel = MutableStateFlow(false)
    val showSpeedWheel: StateFlow<Boolean> = _showSpeedWheel.asStateFlow()

    private val _editingTrack = MutableStateFlow<Track?>(null)
    val editingTrack: StateFlow<Track?> = _editingTrack.asStateFlow()

    private val _sharedUrlDraft = MutableStateFlow("")
    val sharedUrlDraft: StateFlow<String> = _sharedUrlDraft.asStateFlow()

    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    private val _topBanner = MutableStateFlow<TopDownloadBannerState?>(null)
    val topBanner: StateFlow<TopDownloadBannerState?> = _topBanner.asStateFlow()

    private var bannerAutoDismissJob: Job? = null
    private var previousCompletedCount: Int = -1
    private var previousActiveCount: Int = 0
    private var bannerCounter: Long = 0L

    init {
        playbackManager.setPlaybackSpeed(repository.playbackSpeed.value)
        playbackManager.setAutoPlayNext(repository.autoPlayNext.value)

        PlaybackControllerBridge.onPlay = { playbackManager.playIfPaused() }
        PlaybackControllerBridge.onPause = { playbackManager.pauseIfPlaying() }
        PlaybackControllerBridge.onTogglePlayPause = { togglePlayPause() }
        PlaybackControllerBridge.onNext = { next() }
        PlaybackControllerBridge.onPrevious = { previous() }
        PlaybackControllerBridge.onSeekTo = { pos -> seekTo(pos) }
        PlaybackControllerBridge.onStop = { stopPlayback() }

        viewModelScope.launch {
            repository.initializeLibrary()
        }

        viewModelScope.launch {
            repository.tracks.collect { updated ->
                playbackManager.syncTracksMetadata(updated)
            }
        }

        viewModelScope.launch {
            container.backgroundMessage.collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _snackMessage.value = msg
                    container.clearBackgroundMessage()
                }
            }
        }

        // Drive floating top download banner from live queue updates
        viewModelScope.launch {
            orchestrator.tasks.collect { tasks ->
                val summary = orchestrator.summary.value
                val completedNow = tasks.count { it.status == DownloadStatus.COMPLETED }
                val activeNow = summary.activeCount

                if (previousCompletedCount == -1) {
                    previousCompletedCount = completedNow
                    previousActiveCount = activeNow
                    return@collect
                }

                // A task just completed
                if (completedNow > previousCompletedCount) {
                    val latestDone = tasks
                        .filter { it.status == DownloadStatus.COMPLETED }
                        .maxByOrNull { it.updatedAtMs }
                    showTopBanner(
                        title = "Download Complete",
                        subtitle = latestDone?.title?.let { "$it • Tap to view list" }
                            ?: "Tap to open Downloads",
                        progressFraction = 1f,
                        isCompleted = true,
                        badgeCount = summary.badgeCount,
                        autoDismissMs = 5500L
                    )
                } else if (activeNow > 0 && _currentScreen.value != AppScreen.DOWNLOADS &&
                    (_topBanner.value != null && !_topBanner.value!!.isCompleted && !_topBanner.value!!.isError)
                ) {
                    // Keep visible banner smoothly synced with live progress
                    val activeTasks = tasks.filter {
                        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.RESOLVING
                    }
                    val avgProgress = if (activeTasks.isNotEmpty()) {
                        activeTasks.map { it.progressFraction }.average().toFloat().coerceIn(0f, 1f)
                    } else null
                    val leadTitle = activeTasks.firstOrNull()?.title ?: "Downloading Queue"
                    _topBanner.value = _topBanner.value?.copy(
                        title = if (activeTasks.size > 1) {
                            "Downloading ${activeTasks.size} songs..."
                        } else {
                            "Downloading: $leadTitle"
                        },
                        subtitle = "Tap to open Downloads & manage queue",
                        progressFraction = avgProgress,
                        badgeCount = summary.badgeCount
                    )
                } else if (activeNow == 0 && previousActiveCount > 0 && summary.waitingCount > 0 &&
                    _currentScreen.value != AppScreen.DOWNLOADS
                ) {
                    showTopBanner(
                        title = "Paused — Offline Mode",
                        subtitle = "${summary.waitingCount} saved • Auto-resumes when online",
                        progressFraction = null,
                        isCompleted = false,
                        badgeCount = summary.waitingCount,
                        autoDismissMs = 6000L
                    )
                }

                previousCompletedCount = completedNow
                previousActiveCount = activeNow
            }
        }
    }

    private fun showTopBanner(
        title: String,
        subtitle: String,
        progressFraction: Float? = null,
        isCompleted: Boolean = false,
        isError: Boolean = false,
        badgeCount: Int = 0,
        autoDismissMs: Long = 5200L
    ) {
        bannerCounter++
        _topBanner.value = TopDownloadBannerState(
            id = bannerCounter,
            title = title,
            subtitle = subtitle,
            progressFraction = progressFraction,
            isCompleted = isCompleted,
            isError = isError,
            badgeCount = badgeCount
        )
        bannerAutoDismissJob?.cancel()
        if (autoDismissMs > 0L) {
            bannerAutoDismissJob = viewModelScope.launch {
                delay(autoDismissMs)
                _topBanner.value = null
            }
        }
    }

    fun dismissTopBanner() {
        bannerAutoDismissJob?.cancel()
        _topBanner.value = null
    }

    fun openDownloadsFromBanner() {
        dismissTopBanner()
        _currentScreen.value = AppScreen.DOWNLOADS
    }

    fun scanDeviceAudio() {
        viewModelScope.launch {
            val count = repository.scanDeviceAudio()
            if (count > 0) {
                _snackMessage.value = "Found $count audio tracks on device"
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.DOWNLOADS) {
            dismissTopBanner()
        }
        _currentScreen.value = screen
    }

    fun setDarkMode(enabled: Boolean) {
        repository.setDarkMode(enabled)
    }

    fun setAppTheme(themeId: AppThemeId) {
        repository.setAppTheme(themeId)
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        repository.setLiquidGlassEnabled(enabled)
    }

    fun setUltraLiteMode(enabled: Boolean) {
        repository.setUltraLiteMode(enabled)
        _snackMessage.value = if (enabled) {
            "Ultra-Smooth Anti-Lag Mode ON"
        } else {
            "Full Visual Effects ON"
        }
    }

    fun openSpeedWheel() {
        _showSpeedWheel.value = true
    }

    fun closeSpeedWheel() {
        _showSpeedWheel.value = false
    }

    fun openEditTrack(track: Track) {
        _editingTrack.value = track
    }

    fun closeEditTrack() {
        _editingTrack.value = null
    }

    fun saveTrackEdit(trackId: String, newTitle: String, newArtist: String) {
        repository.updateTrackMetadata(trackId, newTitle, newArtist)
        _editingTrack.value = null
        _snackMessage.value = "Updated \"$newTitle\""
    }

    fun openPlaylist(playlistId: String) {
        _selectedPlaylistId.value = playlistId
        _currentScreen.value = AppScreen.PLAYLISTS
    }

    fun openCreatePlaylistModal() {
        _renamingPlaylist.value = null
        _showCreatePlaylistModal.value = true
    }

    fun openRenamePlaylistModal(playlist: MusicPlaylist) {
        _renamingPlaylist.value = playlist
        _showCreatePlaylistModal.value = true
    }

    fun closeCreatePlaylistModal() {
        _showCreatePlaylistModal.value = false
        _renamingPlaylist.value = null
    }

    fun confirmCreateOrRenamePlaylist(name: String) {
        val renaming = _renamingPlaylist.value
        if (renaming != null) {
            repository.renamePlaylist(renaming.id, name)
            _snackMessage.value = "Renamed folder to \"$name\""
        } else {
            val created = repository.createPlaylist(name)
            if (created != null) {
                _snackMessage.value = "Created folder \"${created.name}\""
            }
        }
        closeCreatePlaylistModal()
    }

    fun deletePlaylist(playlistId: String) {
        repository.deletePlaylist(playlistId)
        if (_selectedPlaylistId.value == playlistId) {
            _selectedPlaylistId.value = null
            _currentScreen.value = AppScreen.SONGS
        }
        _snackMessage.value = "Deleted folder"
    }

    fun openAddToPlaylistModal(track: Track) {
        _playlistModalTrack.value = track
    }

    fun closeAddToPlaylistModal() {
        _playlistModalTrack.value = null
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: String) {
        repository.toggleTrackInPlaylist(playlistId, trackId)
    }

    fun createPlaylistAndAddTrack(name: String, trackId: String) {
        val created = repository.createPlaylist(name) ?: return
        repository.addTrackToPlaylist(created.id, trackId)
        _snackMessage.value = "Added to \"${created.name}\""
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        repository.removeTrackFromPlaylist(playlistId, trackId)
        _snackMessage.value = "Removed song from folder"
    }

    fun openPickTracksModal() {
        _showPickTracksModal.value = true
    }

    fun closePickTracksModal() {
        _showPickTracksModal.value = false
    }

    fun openEditLyricsModal(track: Track) {
        _editingLyricsTrack.value = track
    }

    fun closeEditLyricsModal() {
        _editingLyricsTrack.value = null
    }

    fun saveTrackLyrics(trackId: String, lyrics: String) {
        repository.saveTrackLyrics(trackId, lyrics)
        _editingLyricsTrack.value = null
        _snackMessage.value = if (lyrics.isBlank()) "Cleared lyrics" else "Saved lyrics"
    }

    fun setAutoPlayNext(enabled: Boolean) {
        repository.setAutoPlayNext(enabled)
        playbackManager.setAutoPlayNext(enabled)
    }

    fun playTrack(track: Track, queue: List<Track> = tracks.value) {
        playbackManager.playTrack(track, queue)
    }

    fun playDownloadedTask(task: DownloadTask) {
        val target = task.addedTrackId?.let { id -> tracks.value.firstOrNull { it.id == id } }
            ?: task.localFilePath?.let { path ->
                tracks.value.firstOrNull { it.uriString.endsWith(path.substringAfterLast('/')) }
            }
        if (target != null) {
            playTrack(target, tracks.value)
            playbackManager.setFullPlayerVisible(true)
        } else {
            _snackMessage.value = "Track file is not ready yet"
        }
    }

    fun togglePlayPause() {
        val current = playbackState.value.currentTrack
        if (current == null) {
            val first = tracks.value.firstOrNull()
            if (first != null) {
                playTrack(first, tracks.value)
            }
        } else {
            playbackManager.togglePlayPause()
        }
    }

    fun stopPlayback() {
        playbackManager.stop()
    }

    fun next() {
        playbackManager.next()
    }

    fun previous() {
        playbackManager.previous()
    }

    fun seekTo(positionMs: Long) {
        playbackManager.seekTo(positionMs)
    }

    fun setPlaybackSpeed(speed: Float) {
        repository.setPlaybackSpeed(speed)
        playbackManager.setPlaybackSpeed(speed)
    }

    fun toggleShuffle() {
        playbackManager.toggleShuffle()
    }

    fun toggleRepeat() {
        playbackManager.toggleRepeat()
    }

    fun setFullPlayerVisible(visible: Boolean) {
        playbackManager.setFullPlayerVisible(visible)
    }

    fun toggleFavorite(trackId: String) {
        repository.toggleFavorite(trackId)
    }

    fun openAddSongDialog(prefillUrl: String = "") {
        _sharedUrlDraft.value = prefillUrl
        _showAddSongDialog.value = true
    }

    fun closeAddSongDialog() {
        _showAddSongDialog.value = false
        _sharedUrlDraft.value = ""
    }

    fun handleIncomingSharedText(text: String) {
        if (text.isNotBlank()) {
            _currentScreen.value = AppScreen.DOWNLOADS
            openAddSongDialog(prefillUrl = text)
        }
    }

    fun queueDownloads(urls: List<String>, title: String, artist: String) {
        closeAddSongDialog()
        if (urls.isEmpty()) {
            _snackMessage.value = "Please enter a valid Instagram or audio link"
            return
        }
        var queued = 0
        urls.forEach { url ->
            val created = orchestrator.enqueueLink(
                rawUrl = url,
                title = if (urls.size == 1) title else "",
                artist = if (urls.size == 1) artist else ""
            )
            if (created != null) queued++
        }
        if (queued > 0) {
            showTopBanner(
                title = if (queued == 1) "Added 1 song to downloads" else "Added $queued songs to downloads",
                subtitle = "Offline resumable • Tap to open queue",
                progressFraction = 0.05f,
                badgeCount = orchestrator.summary.value.badgeCount.coerceAtLeast(queued),
                autoDismissMs = 7000L
            )
        } else {
            _snackMessage.value = "No valid http:// or https:// links found"
        }
    }

    /**
     * Reads a user-selected .txt file containing song links (one per line or inside text),
     * extracts every valid http/https URL, enqueues them all in parallel, and pops down
     * the floating top download notification banner.
     */
    fun importTxtLinks(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val fileName = resolveDisplayName(uri) ?: "links.txt"
                val content = try {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        .orEmpty()
                } catch (_: Exception) {
                    return@withContext Triple(fileName, emptyList<String>(), true)
                }
                val urlRegex = Regex("""https?://[^\s"'<>]+""")
                val links = urlRegex.findAll(content)
                    .map { it.value.trimEnd('.', ',', ';', ')', ']') }
                    .distinct()
                    .toList()
                Triple(fileName, links, false)
            }

            val (fileName, links, failedRead) = result
            if (failedRead) {
                showTopBanner(
                    title = "Couldn't read file",
                    subtitle = fileName,
                    isError = true,
                    autoDismissMs = 4500L
                )
                return@launch
            }
            if (links.isEmpty()) {
                showTopBanner(
                    title = "No links found in TXT",
                    subtitle = "$fileName had no http:// or https:// URLs",
                    isError = true,
                    autoDismissMs = 4500L
                )
                return@launch
            }

            var queued = 0
            links.forEach { link ->
                if (orchestrator.enqueueLink(rawUrl = link, title = "", artist = "") != null) {
                    queued++
                }
            }

            if (queued > 0) {
                showTopBanner(
                    title = "Queued $queued links from TXT",
                    subtitle = "$fileName • Tap to open Downloads",
                    progressFraction = 0.04f,
                    badgeCount = orchestrator.summary.value.badgeCount.coerceAtLeast(queued),
                    autoDismissMs = 8000L
                )
            } else {
                _snackMessage.value = "Could not queue links from $fileName"
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun pauseDownload(taskId: String) = orchestrator.pauseTask(taskId)
    fun resumeDownload(taskId: String) = orchestrator.resumeTask(taskId)
    fun retryDownload(taskId: String) = orchestrator.retryTask(taskId)
    fun cancelDownload(taskId: String) = orchestrator.cancelAndRemoveTask(taskId)
    fun pauseAllDownloads() = orchestrator.pauseAll()
    fun resumeAllDownloads() = orchestrator.resumeAll()
    fun clearCompletedDownloads() = orchestrator.clearCompleted()

    fun setWifiOnlyDownloads(enabled: Boolean) {
        orchestrator.updatePreferences { it.copy(wifiOnly = enabled) }
    }

    fun setAutoResumeDownloads(enabled: Boolean) {
        orchestrator.updatePreferences { it.copy(autoResumeOnReconnect = enabled) }
    }

    fun setMaxParallelDownloads(limit: Int) {
        orchestrator.updatePreferences { it.copy(maxParallelDownloads = limit) }
        _snackMessage.value = "Simultaneous downloads set to $limit"
    }

    fun saveExtractorApiUrl(url: String) {
        orchestrator.updatePreferences { it.copy(customExtractorApiUrl = url.trim()) }
        _snackMessage.value = if (url.isBlank()) {
            "Cleared custom Instagram extractor URL"
        } else {
            "Saved Instagram extractor endpoint"
        }
    }

    fun saveUpdateRepoSlug(rawRepo: String) {
        val normalized = AppUpdateChecker.normalizeRepoSlug(rawRepo)
        if (normalized == null) {
            _snackMessage.value = "Enter a valid GitHub repo (owner/repo)"
            return
        }
        repository.setUpdateRepoSlug(normalized)
        _snackMessage.value = "Update source saved: $normalized"
    }

    fun checkForUpdates(rawRepo: String = updateRepoSlug.value) {
        val normalized = AppUpdateChecker.normalizeRepoSlug(rawRepo)
        if (normalized != null) {
            repository.setUpdateRepoSlug(normalized)
        }
        viewModelScope.launch {
            _updateState.value = AppUpdateUiState.Checking
            _updateDownloadState.value = AppUpdateDownloadState.Idle
            _updateState.value = updateChecker.checkLatestRelease(
                rawRepoInput = rawRepo,
                currentVersionName = BuildConfig.VERSION_NAME
            )
        }
    }

    fun startInAppUpdate(release: AppReleaseInfo) {
        val apkUrl = release.apkDownloadUrl
        if (apkUrl.isNullOrBlank()) {
            _updateDownloadState.value = AppUpdateDownloadState.Error("No APK asset attached to this release.")
            return
        }
        pendingUpdateRelease = release
        if (!updateInstaller.canInstallPackages()) {
            _updateDownloadState.value = AppUpdateDownloadState.PermissionRequired
            _pendingInstallPermissionRequest.value = updateInstaller.buildInstallPermissionIntent()
            return
        }
        beginApkDownload(release)
    }

    fun consumePendingInstallPermissionRequest() {
        _pendingInstallPermissionRequest.value = null
    }

    fun onInstallPermissionResult() {
        val release = pendingUpdateRelease ?: return
        if (updateInstaller.canInstallPackages()) {
            beginApkDownload(release)
        } else {
            _updateDownloadState.value = AppUpdateDownloadState.PermissionRequired
            _snackMessage.value = "Allow install permission to download & apply the update."
        }
    }

    fun cancelInAppUpdate() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _updateDownloadState.value = AppUpdateDownloadState.Idle
    }

    private fun beginApkDownload(release: AppReleaseInfo) {
        val apkUrl = release.apkDownloadUrl ?: return
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            val result = updateInstaller.downloadAndPrepareApk(
                apkUrl = apkUrl,
                expectedSizeBytes = release.apkSizeBytes,
                onProgress = { state -> _updateDownloadState.value = state }
            )
            result.onSuccess { file ->
                _updateDownloadState.value = AppUpdateDownloadState.Installing
                val launched = updateInstaller.launchApkInstaller(file)
                if (!launched) {
                    _updateDownloadState.value = AppUpdateDownloadState.Error(
                        "Downloaded APK, but could not launch the installer automatically."
                    )
                }
            }.onFailure { err ->
                _updateDownloadState.value = AppUpdateDownloadState.Error(
                    err.message ?: "Failed to download update."
                )
            }
        }
    }

    fun addPickedAudio(uri: Uri) {
        val added = repository.addPickedAudioUri(uri)
        playTrack(added, tracks.value)
        _snackMessage.value = "Added \"${added.title}\""
    }

    fun resetPlayCounts() {
        repository.resetPlayCounts()
        _snackMessage.value = "Play counters reset"
    }

    fun clearSnackMessage() {
        _snackMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        PlaybackControllerBridge.onPlay = null
        PlaybackControllerBridge.onPause = null
        PlaybackControllerBridge.onTogglePlayPause = null
        PlaybackControllerBridge.onNext = null
        PlaybackControllerBridge.onPrevious = null
        PlaybackControllerBridge.onSeekTo = null
        PlaybackControllerBridge.onStop = null
        playbackManager.release()
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
