package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.example.R
import com.example.data.FavoriteMediaEntity
import com.example.data.FavoriteMediaRepository
import com.example.data.LastPlaybackSession
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryMediaFilter
import com.example.data.LibraryQualityFilter
import com.example.data.LibraryRepository
import com.example.data.LibraryScanProgress
import com.example.data.LibrarySortOrder
import com.example.data.LibraryTab
import com.example.data.LibraryViewMode
import com.example.data.MediaHistoryRepository
import com.example.data.RecentMediaEntity
import com.example.data.StreamHistoryRepository
import com.example.data.StreamUrlEntity
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.data.VesperDatabase
import com.example.playback.AspectRatioMode
import com.example.playback.EqualizerPreset
import com.example.playback.GestureHudState
import com.example.playback.MediaKind
import com.example.playback.MediaPlaybackEngine
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.PlaylistItem
import com.example.playback.SkipDirection
import com.example.playback.SkipFeedback
import com.example.playback.SleepTimerOption
import com.example.playback.VesperPlayerHolder
import com.example.ui.components.VesperDockTab
import com.example.widget.VesperMediaWidgetProvider
import com.example.ui.theme.AccentOption
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class ActivePlayerSheet {
    NONE,
    SUBTITLES,
    AUDIO_TRACKS,
    VIDEO_INFO,
    SPEED
}

data class PlayerOverlayState(
    val controlsVisible: Boolean = true,
    val isFullscreen: Boolean = false,
    val isScreenLocked: Boolean = false,
    val lockHintVisible: Boolean = false,
    val isInPipMode: Boolean = false,
    val isScrubbing: Boolean = false,
    val isHoveringControls: Boolean = false,
    val isDragHovering: Boolean = false,
    val isPlaylistVisible: Boolean = false,
    val isQuickSettingsVisible: Boolean = false,
    val activeDockTab: VesperDockTab = VesperDockTab.HOME,
    val isSettingsVisible: Boolean = false,
    val isAboutVisible: Boolean = false,
    val isPlayerMinimized: Boolean = false,
    val activeSheet: ActivePlayerSheet = ActivePlayerSheet.NONE,
    val videoZoomScale: Float = 1f,
    val isLongPressSpeedBoost: Boolean = false,
    val showRemainingTime: Boolean = false,
    val skipFeedback: SkipFeedback? = null,
    val gestureHud: GestureHudState? = null,
    val thumbnailCacheBytes: Long = 0L,
    val storageStatusMessage: String? = null
)

data class LibraryUiState(
    val folders: List<LibraryFolderEntity> = emptyList(),
    val mediaItems: List<LibraryMediaEntity> = emptyList(),
    val activeTab: LibraryTab = LibraryTab.VIDEOS,
    val viewMode: LibraryViewMode = LibraryViewMode.GRID,
    val selectedFolderUri: String? = null,
    val searchQuery: String = "",
    val activeFilter: LibraryMediaFilter = LibraryMediaFilter.ALL,
    val qualityFilter: LibraryQualityFilter = LibraryQualityFilter.ALL,
    val sortOrder: LibrarySortOrder = LibrarySortOrder.NAME_ASC,
    val isScanning: Boolean = false,
    val scanProgress: LibraryScanProgress? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val isLibraryLoaded: Boolean = false
)

data class PlayerUiState(
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val overlay: PlayerOverlayState = PlayerOverlayState(),
    val recentMedia: List<RecentMediaEntity> = emptyList(),
    val streamHistory: List<StreamUrlEntity> = emptyList(),
    val favorites: List<FavoriteMediaEntity> = emptyList(),
    val favoriteUris: Set<String> = emptySet(),
    val preferences: UserPreferences = UserPreferences(),
    val preferencesLoaded: Boolean = false,
    val isInitialRestoreComplete: Boolean = false,
    val library: LibraryUiState = LibraryUiState()
)

class PlayerViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : AndroidViewModel(application) {

    private val database = VesperDatabase.getInstance(application.applicationContext)
    private val historyRepository = MediaHistoryRepository(
        appContext = application.applicationContext,
        dao = database.recentMediaDao()
    )
    private val streamHistoryRepository = StreamHistoryRepository(database.streamUrlDao())
    private val libraryRepository = LibraryRepository(
        appContext = application.applicationContext,
        dao = database.libraryDao()
    )
    private val favoriteRepository = FavoriteMediaRepository(database.favoriteMediaDao())
    private val preferencesRepository = UserPreferencesRepository(application.applicationContext)

    private val latestPrefs = MutableStateFlow(UserPreferences())
    private val initialRestoreComplete = MutableStateFlow(false)

    private val engine = MediaPlaybackEngine(
        appContext = application.applicationContext,
        scope = viewModelScope,
        getSavedResumePositionMs = { uri -> historyRepository.getSavedPositionMs(uri) },
        isResumeEnabled = { latestPrefs.value.resumeEnabled },
        getDefaultSpeed = { latestPrefs.value.defaultSpeed },
        isBackgroundAudioEnabled = { latestPrefs.value.backgroundAudioEnabled },
        onSaveProgress = { uri, title, kind, positionMs, durationMs ->
            snapshotPlaybackToSavedState(uri, isNetworkStream = false, positionMs = positionMs)
            viewModelScope.launch {
                historyRepository.saveProgress(uri, title, kind.name, positionMs, durationMs)
                preferencesRepository.saveLastSession(
                    LastPlaybackSession(
                        uriString = uri.toString(),
                        title = title,
                        mediaKind = kind,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        isNetworkStream = false
                    )
                )
            }
        },
        onMediaOpened = { uri, title, kind, positionMs, durationMs ->
            snapshotPlaybackToSavedState(uri, isNetworkStream = false, positionMs = positionMs)
            viewModelScope.launch {
                historyRepository.recordOpened(uri, title, kind.name, positionMs, durationMs)
                preferencesRepository.saveLastSession(
                    LastPlaybackSession(
                        uriString = uri.toString(),
                        title = title,
                        mediaKind = kind,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        isNetworkStream = false
                    )
                )
            }
        },
        onStreamOpened = { url, title, protocol ->
            snapshotPlaybackToSavedState(Uri.parse(url), isNetworkStream = true, positionMs = 0L)
            viewModelScope.launch {
                streamHistoryRepository.recordStream(url, title, protocol)
            }
        },
        onMediaMissing = { uri ->
            viewModelScope.launch {
                historyRepository.markMissing(uri, isMissing = true)
            }
        }
    )

    val player: Player get() = engine.player
    val playbackProgress: StateFlow<PlaybackProgress> = engine.progress
    val spectrumBands: StateFlow<FloatArray> = VesperPlayerHolder.spectrumProcessor.spectrumBands

    private val overlayState = MutableStateFlow(
        PlayerOverlayState(
            isFullscreen = savedStateHandle.get<Boolean>(KEY_IS_FULLSCREEN) ?: false,
            isPlayerMinimized = savedStateHandle.get<Boolean>(KEY_IS_MINIMIZED) ?: false
        )
    )
    private val libraryControlsState = MutableStateFlow(
        LibraryUiState(
            selectedFolderUri = savedStateHandle.get<String>(KEY_SELECTED_FOLDER)
        )
    )

    private var autoHideJob: Job? = null
    private var skipFeedbackJob: Job? = null
    private var gestureHudJob: Job? = null
    private var lockHintJob: Job? = null
    private var libraryScanJob: Job? = null
    private var mediaObserverDebounceJob: Job? = null
    private var lastAutoSyncAtMs: Long = 0L
    private var lastSkipDirection: SkipDirection? = null
    private var lastSkipTimestampMs: Long = 0L
    private var accumulatedSkipSeconds: Int = 0
    private var speedBeforeLongPressBoost: Float? = null

    private val libraryStateFlow: StateFlow<LibraryUiState> = combine(
        libraryRepository.folders,
        libraryRepository.allMedia,
        libraryControlsState
    ) { folders, items, controls ->
        controls.copy(folders = folders, mediaItems = items, isLibraryLoaded = true)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState()
    )

    private val coreUiState = combine(
        engine.state,
        overlayState,
        historyRepository.recentMedia,
        streamHistoryRepository.streamHistory,
        preferencesRepository.preferences
    ) { playback, overlay, recents, streams, prefs ->
        PlayerUiState(
            playback = playback,
            overlay = overlay,
            recentMedia = recents,
            streamHistory = streams,
            preferences = prefs,
            preferencesLoaded = true
        )
    }

    val uiState: StateFlow<PlayerUiState> = combine(
        coreUiState,
        libraryStateFlow,
        favoriteRepository.favorites,
        initialRestoreComplete
    ) { core, library, favorites, restoreDone ->
        core.copy(
            library = library,
            favorites = favorites,
            favoriteUris = favorites.map { it.uriString }.toSet(),
            isInitialRestoreComplete = restoreDone
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlayerUiState()
    )

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                latestPrefs.value = prefs
            }
        }

        viewModelScope.launch {
            val initialRecents = historyRepository.recentMedia.first()
            if (initialRecents.isNotEmpty()) {
                historyRepository.refreshAvailability(initialRecents)
            }
        }

        // Quietly refresh media storage on launch & auto-observe MediaStore for newly added files
        viewModelScope.launch {
            refreshStorageStats()
            val savedFolders = libraryRepository.folders.first()
            if (libraryRepository.hasMediaReadPermission()) {
                autoScanStorage(silent = true)
            } else if (savedFolders.isNotEmpty()) {
                rescanLibrary()
            }
        }

        // Automatically detect newly downloaded / recorded videos & music via MediaStore ContentObserver
        viewModelScope.launch {
            libraryRepository.observeDeviceMediaChanges().collect {
                if (!libraryRepository.hasMediaReadPermission()) return@collect
                mediaObserverDebounceJob?.cancel()
                mediaObserverDebounceJob = viewModelScope.launch {
                    delay(1_500L)
                    autoScanStorage(silent = true)
                }
            }
        }

        // Restore playback cleanly across process death (video, audio, or stream) or relaunch audio Mini Player
        // Gates splash pre-draw until complete so app never flashes empty state -> home -> old file.
        viewModelScope.launch {
            try {
                val savedUriStr = savedStateHandle.get<String>(KEY_MEDIA_URI)
                val savedPosMs = savedStateHandle.get<Long>(KEY_POSITION_MS) ?: 0L
                val savedIsStream = savedStateHandle.get<Boolean>(KEY_IS_STREAM) ?: false

                if (!savedUriStr.isNullOrBlank() && !engine.state.value.hasMedia) {
                    if (savedIsStream) {
                        engine.openStreamUrl(
                            rawUrl = savedUriStr,
                            startPositionOverrideMs = savedPosMs.takeIf { it > 1_000L },
                            autoPlay = false
                        )
                        return@launch
                    } else {
                        val uri = Uri.parse(savedUriStr)
                        if (historyRepository.isUriAccessible(uri)) {
                            engine.openSingleMedia(
                                uri = uri,
                                startPositionOverrideMs = savedPosMs.takeIf { it > 1_000L },
                                autoPlay = false
                            )
                            return@launch
                        }
                    }
                }

                val prefs = preferencesRepository.preferences.first()
                val lastSession = preferencesRepository.lastSession.first()
                if (
                    prefs.resumeEnabled &&
                    lastSession != null &&
                    !lastSession.isNetworkStream &&
                    lastSession.mediaKind == MediaKind.AUDIO &&
                    !engine.state.value.hasMedia
                ) {
                    val uri = Uri.parse(lastSession.uriString)
                    if (historyRepository.isUriAccessible(uri)) {
                        overlayState.update { it.copy(isPlayerMinimized = true) }
                        savedStateHandle[KEY_IS_MINIMIZED] = true
                        engine.openSingleMedia(
                            uri = uri,
                            startPositionOverrideMs = lastSession.positionMs.takeIf { it > 1_000L },
                            autoPlay = false
                        )
                    }
                }
            } finally {
                initialRestoreComplete.value = true
            }
        }

        // Keep home-screen widget heart state synced with Room Favorites
        viewModelScope.launch {
            combine(engine.state, favoriteRepository.favorites) { snap, favs ->
                snap to favs.any { it.uriString == snap.mediaUri?.toString() }
            }.collect { (snap, isFav) ->
                if (snap.hasMedia) {
                    VesperMediaWidgetProvider.publishState(
                        context = getApplication(),
                        mediaUri = snap.mediaUri,
                        title = snap.title,
                        subtitle = snap.artist?.takeIf { it.isNotBlank() }
                            ?: if (snap.isPlaying) "Playing" else "Paused",
                        mediaKind = snap.mediaKind,
                        isPlaying = snap.isPlaying,
                        positionMs = engine.currentPositionMs(),
                        durationMs = snap.durationMs,
                        isFavorite = isFav
                    )
                }
            }
        }

        viewModelScope.launch {
            engine.state.collect { snapshot ->
                val overlay = overlayState.value
                if (!snapshot.hasMedia) {
                    cancelAutoHide()
                    speedBeforeLongPressBoost = null
                    overlayState.update {
                        it.copy(
                            controlsVisible = true,
                            isFullscreen = false,
                            isScreenLocked = false,
                            lockHintVisible = false,
                            isPlaylistVisible = false,
                            isQuickSettingsVisible = false,
                            isPlayerMinimized = false,
                            activeSheet = ActivePlayerSheet.NONE,
                            videoZoomScale = 1f,
                            isLongPressSpeedBoost = false,
                            skipFeedback = null,
                            gestureHud = null
                        )
                    }
                } else if (
                    snapshot.isPlaying &&
                    !overlay.isScrubbing &&
                    !overlay.isHoveringControls &&
                    !overlay.isScreenLocked &&
                    !overlay.isQuickSettingsVisible &&
                    overlay.activeSheet == ActivePlayerSheet.NONE
                ) {
                    scheduleAutoHide()
                } else if (
                    !overlay.isScreenLocked && (
                        !snapshot.isPlaying ||
                            snapshot.status == PlaybackStatus.ERROR ||
                            snapshot.status == PlaybackStatus.STOPPED ||
                            snapshot.status == PlaybackStatus.ENDED
                        )
                ) {
                    cancelAutoHide()
                    overlayState.update { it.copy(controlsVisible = true) }
                }
            }
        }
    }

    // --- Navigation, Dock & Media Library ---

    fun selectDockTab(tab: VesperDockTab) {
        overlayState.update {
            it.copy(
                activeDockTab = tab,
                isSettingsVisible = tab == VesperDockTab.SETTINGS,
                isAboutVisible = false
            )
        }
    }

    fun openSettings() {
        selectDockTab(VesperDockTab.SETTINGS)
    }

    fun closeSettings() {
        selectDockTab(VesperDockTab.HOME)
    }

    fun openAbout() {
        overlayState.update { it.copy(isAboutVisible = true) }
    }

    fun closeAbout() {
        overlayState.update { it.copy(isAboutVisible = false) }
    }

    /**
     * Minimizes active audio playback into the floating Mini Player bar so the user
     * can continue browsing Home, Library, Network, and Settings uninterrupted.
     */
    fun minimizePlayer() {
        if (!engine.state.value.hasMedia) return
        cancelAutoHide()
        savedStateHandle[KEY_IS_MINIMIZED] = true
        savedStateHandle[KEY_IS_FULLSCREEN] = false
        overlayState.update {
            it.copy(
                isPlayerMinimized = true,
                isFullscreen = false,
                isPlaylistVisible = false,
                isQuickSettingsVisible = false,
                activeSheet = ActivePlayerSheet.NONE
            )
        }
    }

    fun expandMiniPlayer() {
        if (!engine.state.value.hasMedia) return
        savedStateHandle[KEY_IS_MINIMIZED] = false
        overlayState.update {
            it.copy(
                isPlayerMinimized = false,
                isSettingsVisible = false,
                isAboutVisible = false,
                controlsVisible = true
            )
        }
        showControlsTemporarily()
    }

    /**
     * Immediately auto-scans accessible device storage, organizing discovered videos and music
     * folder-wise on Home (filtering out voice notes, call recordings, and system tones).
     */
    fun autoScanStorage(silent: Boolean = false) {
        if (!silent) {
            viewModelScope.launch { preferencesRepository.setOnboardingCompleted(true) }
        }
        if (libraryControlsState.value.isScanning) return
        lastAutoSyncAtMs = System.currentTimeMillis()
        libraryScanJob?.cancel()
        libraryScanJob = viewModelScope.launch {
            libraryControlsState.update {
                it.copy(
                    isScanning = true,
                    errorMessage = null,
                    statusMessage = if (silent) it.statusMessage else null,
                    scanProgress = LibraryScanProgress()
                )
            }
            try {
                val result = libraryRepository.autoScanStorage { progress ->
                    libraryControlsState.update { it.copy(scanProgress = progress) }
                }
                if (!silent) {
                    val app = getApplication<Application>()
                    val message = when {
                        result.foundItems > 0 -> app.getString(
                            R.string.auto_scan_found_format,
                            result.foundItems,
                            result.folderCount.coerceAtLeast(1)
                        )
                        result.scopedStorageLimited -> app.getString(R.string.auto_scan_scoped_notice)
                        else -> app.getString(R.string.library_folder_no_media)
                    }
                    showLibraryStatus(message, durationMs = if (result.scopedStorageLimited) 5_500L else 3_200L)
                }
            } catch (e: Exception) {
                if (!silent) {
                    libraryControlsState.update {
                        it.copy(errorMessage = e.localizedMessage ?: "Couldn't auto-scan device storage.")
                    }
                }
            } finally {
                libraryControlsState.update { it.copy(isScanning = false, scanProgress = null) }
            }
        }
    }

    fun onMediaPermissionDenied() {
        completeOnboarding()
        showLibraryStatus(
            getApplication<Application>().getString(R.string.auto_scan_permission_denied),
            durationMs = 5_000L
        )
    }

    fun addLibraryFolder(treeUri: Uri) {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted(true) }
        libraryScanJob?.cancel()
        libraryScanJob = viewModelScope.launch {
            libraryControlsState.update {
                it.copy(
                    isScanning = true,
                    errorMessage = null,
                    scanProgress = LibraryScanProgress()
                )
            }
            try {
                libraryRepository.addAndScanFolder(treeUri) { progress ->
                    libraryControlsState.update { it.copy(scanProgress = progress) }
                }
            } catch (e: Exception) {
                libraryControlsState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Couldn't scan the selected folder.")
                }
            } finally {
                libraryControlsState.update { it.copy(isScanning = false, scanProgress = null) }
            }
        }
    }

    fun removeLibraryFolder(treeUriString: String) {
        viewModelScope.launch {
            libraryRepository.removeFolder(treeUriString)
            libraryControlsState.update { state ->
                if (state.selectedFolderUri == treeUriString) state.copy(selectedFolderUri = null) else state
            }
        }
    }

    fun rescanLibrary() {
        if (libraryControlsState.value.isScanning) return
        libraryScanJob?.cancel()
        libraryScanJob = viewModelScope.launch {
            libraryControlsState.update {
                it.copy(
                    isScanning = true,
                    errorMessage = null,
                    scanProgress = LibraryScanProgress()
                )
            }
            try {
                libraryRepository.rescanAllFolders { progress ->
                    libraryControlsState.update { it.copy(scanProgress = progress) }
                }
            } catch (e: Exception) {
                libraryControlsState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Couldn't refresh library folders.")
                }
            } finally {
                libraryControlsState.update { it.copy(isScanning = false, scanProgress = null) }
            }
        }
    }

    fun setLibraryTab(tab: LibraryTab) {
        libraryControlsState.update {
            it.copy(
                activeTab = tab,
                selectedFolderUri = if (tab != LibraryTab.FOLDERS) null else it.selectedFolderUri,
                qualityFilter = LibraryQualityFilter.ALL
            )
        }
    }

    fun toggleLibraryViewMode() {
        libraryControlsState.update {
            val next = when (it.viewMode) {
                LibraryViewMode.GRID -> LibraryViewMode.LIST
                LibraryViewMode.LIST -> LibraryViewMode.TILES
                LibraryViewMode.TILES -> LibraryViewMode.GRID
            }
            it.copy(viewMode = next)
        }
    }

    fun setLibraryViewMode(mode: LibraryViewMode) {
        libraryControlsState.update {
            if (it.viewMode == mode) it else it.copy(viewMode = mode)
        }
    }

    fun selectLibraryFolder(treeUri: String?) {
        savedStateHandle[KEY_SELECTED_FOLDER] = treeUri
        libraryControlsState.update {
            it.copy(
                selectedFolderUri = treeUri,
                searchQuery = if (treeUri == null) "" else it.searchQuery,
                qualityFilter = if (treeUri == null) LibraryQualityFilter.ALL else it.qualityFilter
            )
        }
    }

    fun navigateFolderUp() {
        val current = libraryControlsState.value.selectedFolderUri
        val parent = LibraryLogic.parentTreeBucketKey(current)
        selectLibraryFolder(parent)
    }

    fun openFolderFromHome(bucketKey: String) {
        savedStateHandle[KEY_SELECTED_FOLDER] = bucketKey
        libraryControlsState.update {
            it.copy(
                activeTab = LibraryTab.FOLDERS,
                selectedFolderUri = bucketKey,
                searchQuery = "",
                qualityFilter = LibraryQualityFilter.ALL
            )
        }
        selectDockTab(VesperDockTab.HOME)
    }

    fun setHomeMediaFilter(filter: LibraryMediaFilter) {
        viewModelScope.launch { preferencesRepository.setHomeMediaFilter(filter) }
    }

    fun setAutoRotateVideoEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoRotateVideoEnabled(enabled) }
    }

    // --- Loved / Favorites (Lark / Apple Music style) ---

    fun toggleFavoriteForCurrent() {
        val snap = engine.state.value
        val uri = snap.mediaUri ?: return
        viewModelScope.launch {
            val nowLoved = favoriteRepository.toggleFavorite(
                uriString = uri.toString(),
                title = snap.title.ifBlank { getApplication<Application>().getString(R.string.untitled_media) },
                mediaKind = snap.mediaKind.name,
                durationMs = snap.durationMs,
                thumbnailPath = uiState.value.library.mediaItems
                    .firstOrNull { it.uriString == uri.toString() }?.thumbnailPath
            )
            showLibraryStatus(
                if (nowLoved) "Added \"${snap.title}\" to Loved"
                else "Removed \"${snap.title}\" from Loved"
            )
        }
    }

    fun toggleFavoriteForLibraryItem(item: LibraryMediaEntity) {
        viewModelScope.launch {
            val kind = MediaKind.entries.firstOrNull { it.name == item.mediaKind } ?: MediaKind.VIDEO
            val nowLoved = favoriteRepository.toggleFavorite(
                uriString = item.uriString,
                title = item.title,
                mediaKind = kind.name,
                durationMs = item.durationMs,
                thumbnailPath = item.thumbnailPath
            )
            showLibraryStatus(
                if (nowLoved) "Loved \"${item.title}\""
                else "Removed \"${item.title}\" from Loved"
            )
        }
    }

    fun playFavorites() {
        val favs = uiState.value.favorites
        if (favs.isEmpty()) return
        val queue = favs.map { fav ->
            PlaylistItem(
                uri = Uri.parse(fav.uriString),
                title = fav.title,
                mediaKind = MediaKind.entries.firstOrNull { it.name == fav.mediaKind } ?: MediaKind.AUDIO,
                isNetworkStream = false
            )
        }
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openPlaylistItems(queue, startIndex = 0)
        showControlsTemporarily()
    }

    fun shuffleAllMusic() {
        val audioItems = uiState.value.library.mediaItems
            .filter { it.mediaKind == MediaKind.AUDIO.name }
            .shuffled()
        if (audioItems.isEmpty()) {
            showLibraryStatus("No audio files indexed yet")
            return
        }
        val queue = audioItems.map { item ->
            PlaylistItem(
                uri = Uri.parse(item.uriString),
                title = item.title,
                mediaKind = MediaKind.AUDIO,
                isNetworkStream = false
            )
        }
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openPlaylistItems(queue, startIndex = 0)
        if (!engine.state.value.isShuffleEnabled) {
            engine.toggleShuffle()
        }
        showControlsTemporarily()
    }

    fun playNextLibraryItem(item: LibraryMediaEntity) {
        val kind = MediaKind.entries.firstOrNull { it.name == item.mediaKind } ?: MediaKind.VIDEO
        val entry = PlaylistItem(
            uri = Uri.parse(item.uriString),
            title = item.title,
            mediaKind = kind,
            isNetworkStream = false
        )
        val hasActiveQueue = engine.state.value.hasMedia
        engine.playNext(listOf(entry))
        if (!hasActiveQueue) {
            resetOverlaysForPlayback(keepMinimized = false)
            showControlsTemporarily()
        } else {
            showLibraryStatus("Playing \"${item.title}\" next")
        }
    }

    fun showTransientStatus(message: String) {
        showLibraryStatus(message)
    }

    fun setLibrarySearchQuery(query: String) {
        libraryControlsState.update { it.copy(searchQuery = query) }
    }

    fun setLibraryFilter(filter: LibraryMediaFilter) {
        libraryControlsState.update { it.copy(activeFilter = filter) }
    }

    fun setLibraryQualityFilter(filter: LibraryQualityFilter) {
        libraryControlsState.update { it.copy(qualityFilter = filter) }
    }

    fun setLibrarySortOrder(order: LibrarySortOrder) {
        libraryControlsState.update { it.copy(sortOrder = order) }
    }

    private fun resetOverlaysForPlayback(keepMinimized: Boolean = false) {
        overlayState.update {
            it.copy(
                isSettingsVisible = false,
                isAboutVisible = false,
                isQuickSettingsVisible = false,
                isPlaylistVisible = false,
                activeSheet = ActivePlayerSheet.NONE,
                isScreenLocked = false,
                lockHintVisible = false,
                isPlayerMinimized = if (keepMinimized) it.isPlayerMinimized else false,
                videoZoomScale = 1f
            )
        }
    }

    fun addLibraryItemToPlaylist(item: LibraryMediaEntity) {
        val uri = Uri.parse(item.uriString)
        val hasActiveQueue = engine.state.value.hasMedia
        engine.openFiles(listOf(uri), append = hasActiveQueue)
        if (!hasActiveQueue) {
            resetOverlaysForPlayback(keepMinimized = false)
            showControlsTemporarily()
        } else {
            showLibraryStatus("Added \"${item.title}\" to playlist")
        }
    }

    fun deleteLibraryMediaItem(item: LibraryMediaEntity, deleteUnderlyingFile: Boolean) {
        viewModelScope.launch {
            val fileDeleted = libraryRepository.deleteMediaItem(item, deleteUnderlyingFile)
            val msg = when {
                deleteUnderlyingFile && fileDeleted -> "Deleted \"${item.title}\""
                deleteUnderlyingFile && !fileDeleted -> "Removed from library (file is read-only)"
                else -> "Removed \"${item.title}\" from library"
            }
            showLibraryStatus(msg)
        }
    }

    fun dismissLibraryStatus() {
        libraryControlsState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun showLibraryStatus(message: String, durationMs: Long = 2_800L) {
        libraryControlsState.update { it.copy(statusMessage = message) }
        viewModelScope.launch {
            delay(durationMs)
            libraryControlsState.update { state ->
                if (state.statusMessage == message) state.copy(statusMessage = null) else state
            }
        }
    }

    fun playLibraryItem(items: List<LibraryMediaEntity>, index: Int) {
        if (items.isEmpty() || index !in items.indices) return
        val queue = items.map { entity ->
            PlaylistItem(
                uri = Uri.parse(entity.uriString),
                title = entity.title,
                mediaKind = MediaKind.entries.firstOrNull { it.name == entity.mediaKind } ?: MediaKind.VIDEO,
                isNetworkStream = false
            )
        }
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openPlaylistItems(queue, startIndex = index)
        showControlsTemporarily()
    }

    // --- File, Folder, Stream, and History Actions ---

    fun openMedia(uri: Uri) {
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openSingleMedia(uri)
        showControlsTemporarily()
    }

    fun openFiles(uris: List<Uri>, append: Boolean = false) {
        if (uris.isEmpty()) return
        resetOverlaysForPlayback(keepMinimized = append)
        engine.openFiles(uris, append = append)
        showControlsTemporarily()
    }

    fun openFolder(treeUri: Uri, append: Boolean = false) {
        resetOverlaysForPlayback(keepMinimized = append)
        engine.openFolder(treeUri, append = append)
        showControlsTemporarily()
    }

    fun openStreamUrl(url: String) {
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openStreamUrl(url)
        showControlsTemporarily()
    }

    fun removeStreamHistory(url: String) {
        viewModelScope.launch { streamHistoryRepository.removeStream(url) }
    }

    fun clearStreamHistory() {
        viewModelScope.launch { streamHistoryRepository.clearHistory() }
    }

    fun openRecentItem(item: RecentMediaEntity) {
        val uri = Uri.parse(item.uriString)
        resetOverlaysForPlayback(keepMinimized = false)
        viewModelScope.launch {
            val accessible = historyRepository.isUriAccessible(uri)
            if (!accessible) {
                historyRepository.markMissing(uri, isMissing = true)
            }
            engine.openSingleMedia(uri)
            showControlsTemporarily()
        }
    }

    fun removeRecentItem(uriString: String) {
        viewModelScope.launch { historyRepository.removeRecent(uriString) }
    }

    fun clearRecentHistory() {
        viewModelScope.launch { historyRepository.clearHistory() }
    }

    fun refreshRecentAvailability() {
        viewModelScope.launch {
            val items = uiState.value.recentMedia
            if (items.isNotEmpty()) historyRepository.refreshAvailability(items)
        }
    }

    // --- Playlist Actions ---

    fun togglePlaylist() {
        overlayState.update { current ->
            val nextVisible = !current.isPlaylistVisible
            current.copy(
                isPlaylistVisible = nextVisible,
                isQuickSettingsVisible = if (nextVisible) false else current.isQuickSettingsVisible,
                activeSheet = if (nextVisible) ActivePlayerSheet.NONE else current.activeSheet
            )
        }
        showControlsTemporarily()
    }

    fun dismissPlaylist() {
        overlayState.update { it.copy(isPlaylistVisible = false) }
        scheduleAutoHide()
    }

    // --- Screen 6 Quick Settings Panel ---

    fun toggleQuickSettings() {
        val nextVisible = !overlayState.value.isQuickSettingsVisible
        overlayState.update { current ->
            current.copy(
                isQuickSettingsVisible = nextVisible,
                isPlaylistVisible = if (nextVisible) false else current.isPlaylistVisible,
                activeSheet = if (nextVisible) ActivePlayerSheet.NONE else current.activeSheet,
                controlsVisible = true
            )
        }
        if (nextVisible) {
            cancelAutoHide()
        } else {
            scheduleAutoHide()
        }
    }

    fun dismissQuickSettings() {
        if (!overlayState.value.isQuickSettingsVisible) return
        overlayState.update { it.copy(isQuickSettingsVisible = false) }
        scheduleAutoHide()
    }

    fun setSubtitleDelayMs(delayMs: Long) {
        engine.setSubtitleDelayMs(delayMs)
    }

    fun setAudioDelayMs(delayMs: Long) {
        engine.setAudioDelayMs(delayMs)
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        engine.setEqualizerEnabled(enabled)
    }

    fun selectEqualizerPreset(preset: EqualizerPreset) {
        engine.selectEqualizerPreset(preset)
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelDb: Float) {
        engine.setEqualizerBandLevel(bandIndex, levelDb)
    }

    fun setBassBoostStrength(strength: Int) {
        engine.setBassBoostStrength(strength)
    }

    fun setVirtualizerStrength(strength: Int) {
        engine.setVirtualizerStrength(strength)
    }

    fun toggleVideoMirror() {
        engine.toggleVideoMirror()
        showControlsTemporarily()
    }

    fun switchVideoToAudioMode() {
        engine.switchToAudioMode()
        savedStateHandle[KEY_IS_FULLSCREEN] = false
        overlayState.update {
            it.copy(
                isFullscreen = false,
                isQuickSettingsVisible = false,
                isPlayerMinimized = false,
                controlsVisible = true
            )
        }
    }

    fun loadExternalLyrics(uri: Uri) {
        engine.loadExternalLyrics(uri)
    }

    fun setSleepTimer(option: SleepTimerOption) {
        engine.setSleepTimer(option)
    }

    fun setAbRepeatPointA() {
        engine.setAbRepeatPointA()
    }

    fun setAbRepeatPointB() {
        engine.setAbRepeatPointB()
    }

    fun clearAbRepeat() {
        engine.clearAbRepeat()
    }

    fun playPlaylistIndex(index: Int) {
        overlayState.update { it.copy(videoZoomScale = 1f) }
        engine.playAtIndex(index)
        showControlsTemporarily()
    }

    fun reorderPlaylistItem(fromIndex: Int, toIndex: Int) {
        engine.reorderPlaylistItem(fromIndex, toIndex)
    }

    fun removePlaylistItem(index: Int) {
        engine.removePlaylistItem(index)
    }

    fun nextTrack() {
        overlayState.update { it.copy(videoZoomScale = 1f) }
        engine.next()
        showControlsTemporarily()
    }

    fun previousTrack() {
        overlayState.update { it.copy(videoZoomScale = 1f) }
        engine.previous()
        showControlsTemporarily()
    }

    fun toggleShuffle() {
        engine.toggleShuffle()
        showControlsTemporarily()
    }

    fun cycleRepeatMode() {
        engine.cycleRepeatMode()
        showControlsTemporarily()
    }

    // --- Transport, Seek, Volume, Speed, Gestures, Lock, PiP ---

    fun togglePlayPause() {
        engine.togglePlayPause()
        showControlsTemporarily()
    }

    fun stopPlayback() {
        engine.stopPlayback()
        cancelAutoHide()
        overlayState.update { it.copy(controlsVisible = true) }
    }

    fun closeMedia() {
        engine.closeMedia()
        clearPlaybackSavedState()
        viewModelScope.launch { preferencesRepository.clearLastSession() }
        cancelAutoHide()
        overlayState.update {
            it.copy(
                controlsVisible = true,
                isFullscreen = false,
                isScreenLocked = false,
                lockHintVisible = false,
                isPlaylistVisible = false,
                isQuickSettingsVisible = false,
                isPlayerMinimized = false,
                activeSheet = ActivePlayerSheet.NONE,
                videoZoomScale = 1f,
                skipFeedback = null,
                gestureHud = null
            )
        }
        refreshRecentAvailability()
    }

    fun retry() {
        engine.retry()
        showControlsTemporarily()
    }

    fun seekTo(positionMs: Long) {
        engine.seekTo(positionMs)
        val snap = engine.state.value
        snap.mediaUri?.let { uri ->
            snapshotPlaybackToSavedState(uri, snap.isNetworkStream, positionMs)
        }
        showControlsTemporarily()
    }

    fun skipBackward() {
        val snap = engine.state.value
        if (!snap.hasMedia || !snap.canSeek) return
        val secs = latestPrefs.value.skipSeconds
        val targetMs = engine.skipBy(-(secs * 1_000L))
        snap.mediaUri?.let { snapshotPlaybackToSavedState(it, snap.isNetworkStream, targetMs) }
        triggerSkipFeedback(SkipDirection.BACKWARD, secs)
        showControlsTemporarily()
    }

    fun skipForward() {
        val snap = engine.state.value
        if (!snap.hasMedia || !snap.canSeek) return
        val secs = latestPrefs.value.skipSeconds
        val targetMs = engine.skipBy(secs * 1_000L)
        snap.mediaUri?.let { snapshotPlaybackToSavedState(it, snap.isNetworkStream, targetMs) }
        triggerSkipFeedback(SkipDirection.FORWARD, secs)
        showControlsTemporarily()
    }

    fun setVolume(volume: Float, showHud: Boolean = false) {
        engine.setVolume(volume)
        if (showHud) {
            val snap = engine.state.value
            showGestureHudTemporarily(
                GestureHudState.Volume(
                    percent = (snap.effectiveVolume * 100f).roundToInt(),
                    isMuted = snap.isMuted
                )
            )
        }
        showControlsTemporarily()
    }

    fun adjustVolumeStep(delta: Float) {
        engine.adjustVolume(delta)
        val snap = engine.state.value
        showGestureHudTemporarily(
            GestureHudState.Volume(
                percent = (snap.effectiveVolume * 100f).roundToInt(),
                isMuted = snap.isMuted
            )
        )
        showControlsTemporarily()
    }

    fun toggleMute() {
        engine.toggleMute()
        val snap = engine.state.value
        showGestureHudTemporarily(
            GestureHudState.Volume(
                percent = (snap.effectiveVolume * 100f).roundToInt(),
                isMuted = snap.isMuted
            )
        )
        showControlsTemporarily()
    }

    fun onBrightnessGestureChanged(brightness: Float) {
        showGestureHudTemporarily(
            GestureHudState.Brightness(percent = (brightness.coerceIn(0f, 1f) * 100f).roundToInt())
        )
    }

    fun onSeekGesturePreview(targetMs: Long, deltaSeconds: Int) {
        gestureHudJob?.cancel()
        overlayState.update {
            it.copy(gestureHud = GestureHudState.Seek(targetMs = targetMs, deltaSeconds = deltaSeconds))
        }
    }

    fun onSeekGestureCommitted(targetMs: Long) {
        engine.seekTo(targetMs)
        clearGestureHudSoon()
    }

    fun onSeekGestureCancelled() {
        clearGestureHudSoon()
    }

    fun onZoomGestureChanged(newScale: Float) {
        val clamped = newScale.coerceIn(1f, 3f)
        overlayState.update { it.copy(videoZoomScale = clamped) }
        showGestureHudTemporarily(GestureHudState.Zoom(scale = clamped))
    }

    fun toggleScreenLock() {
        val nextLocked = !overlayState.value.isScreenLocked
        cancelAutoHide()
        overlayState.update {
            it.copy(
                isScreenLocked = nextLocked,
                controlsVisible = !nextLocked,
                lockHintVisible = nextLocked,
                isPlaylistVisible = if (nextLocked) false else it.isPlaylistVisible,
                isQuickSettingsVisible = if (nextLocked) false else it.isQuickSettingsVisible,
                activeSheet = if (nextLocked) ActivePlayerSheet.NONE else it.activeSheet
            )
        }
        if (nextLocked) {
            scheduleHideLockHint()
        } else {
            showControlsTemporarily()
        }
    }

    fun onPipModeChanged(inPip: Boolean) {
        overlayState.update { current ->
            current.copy(
                isInPipMode = inPip,
                controlsVisible = if (inPip) false else current.controlsVisible,
                isPlaylistVisible = if (inPip) false else current.isPlaylistVisible,
                isQuickSettingsVisible = if (inPip) false else current.isQuickSettingsVisible,
                activeSheet = if (inPip) ActivePlayerSheet.NONE else current.activeSheet
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        speedBeforeLongPressBoost = null
        overlayState.update { it.copy(isLongPressSpeedBoost = false) }
        engine.setPlaybackSpeed(speed)
        showControlsTemporarily()
    }

    fun startLongPressSpeedBoost() {
        val overlay = overlayState.value
        val snapshot = engine.state.value
        if (overlay.isScreenLocked || overlay.isInPipMode || !snapshot.hasMedia || !snapshot.isPlaying) return
        if (overlay.isLongPressSpeedBoost) return
        speedBeforeLongPressBoost = snapshot.playbackSpeed
        if (snapshot.playbackSpeed < 2.0f) {
            engine.setPlaybackSpeed(2.0f)
        }
        overlayState.update { it.copy(isLongPressSpeedBoost = true) }
    }

    fun endLongPressSpeedBoost() {
        val previous = speedBeforeLongPressBoost
        speedBeforeLongPressBoost = null
        if (overlayState.value.isLongPressSpeedBoost) {
            overlayState.update { it.copy(isLongPressSpeedBoost = false) }
        }
        if (previous != null) {
            engine.setPlaybackSpeed(previous)
        }
    }

    fun toggleRemainingTimeDisplay() {
        overlayState.update { it.copy(showRemainingTime = !it.showRemainingTime) }
        showControlsTemporarily()
    }

    // --- Subtitles, Audio Tracks, Aspect Ratio ---

    fun openSheet(sheet: ActivePlayerSheet) {
        cancelAutoHide()
        overlayState.update {
            it.copy(
                activeSheet = sheet,
                isQuickSettingsVisible = false,
                controlsVisible = true
            )
        }
    }

    fun dismissSheet() {
        overlayState.update { it.copy(activeSheet = ActivePlayerSheet.NONE) }
        scheduleAutoHide()
    }

    fun loadExternalSubtitle(uri: Uri) {
        engine.loadExternalSubtitle(uri)
        showControlsTemporarily()
    }

    fun selectSubtitleTrack(option: MediaTrackOption) {
        engine.selectSubtitleTrack(option)
        showControlsTemporarily()
    }

    fun disableSubtitles() {
        engine.disableSubtitles()
        showControlsTemporarily()
    }

    fun selectAudioTrack(option: MediaTrackOption) {
        engine.selectAudioTrack(option)
        showControlsTemporarily()
    }

    fun setAspectRatioMode(mode: AspectRatioMode) {
        overlayState.update { it.copy(videoZoomScale = 1f) }
        viewModelScope.launch { preferencesRepository.setAspectRatioMode(mode) }
        showControlsTemporarily()
    }

    fun cycleAspectRatioMode() {
        val order = listOf(
            AspectRatioMode.FIT,
            AspectRatioMode.FILL,
            AspectRatioMode.RATIO_16_9,
            AspectRatioMode.RATIO_4_3,
            AspectRatioMode.STRETCH
        )
        val current = latestPrefs.value.aspectRatioMode
        val next = order[(order.indexOf(current) + 1) % order.size]
        setAspectRatioMode(next)
        showGestureHudTemporarily(GestureHudState.AspectRatio(next))
    }

    // --- Settings Persistence ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun cycleThemeMode() {
        val next = when (latestPrefs.value.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
            ThemeMode.SYSTEM -> ThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setAccentOption(option: AccentOption) {
        viewModelScope.launch { preferencesRepository.setAccentOption(option) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch { preferencesRepository.setDefaultSpeed(speed) }
    }

    fun setSkipSeconds(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setSkipSeconds(seconds) }
    }

    fun setResumeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setResumeEnabled(enabled) }
    }

    fun setBackgroundAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBackgroundAudioEnabled(enabled) }
    }

    fun setAutoPipEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoPipEnabled(enabled) }
    }

    fun setSubtitleFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setSubtitleFontSizeSp(sizeSp) }
    }

    fun setSubtitleStyle(style: SubtitleStylePreset) {
        viewModelScope.launch { preferencesRepository.setSubtitleStyle(style) }
    }

    fun setSubtitleColor(color: SubtitleColorOption) {
        viewModelScope.launch { preferencesRepository.setSubtitleColor(color) }
    }

    fun setGestureBrightnessVolumeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureBrightnessVolumeEnabled(enabled) }
    }

    fun setGestureHorizontalSeekEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureHorizontalSeekEnabled(enabled) }
    }

    fun setGestureDoubleTapSeekEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureDoubleTapSeekEnabled(enabled) }
    }

    fun setGesturePinchZoomEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGesturePinchZoomEnabled(enabled) }
    }

    fun setGestureLongPress2xEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGestureLongPress2xEnabled(enabled) }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val bytes = libraryRepository.calculateThumbnailCacheBytes()
            overlayState.update { it.copy(thumbnailCacheBytes = bytes) }
        }
    }

    fun clearThumbnailCache() {
        viewModelScope.launch {
            libraryRepository.clearThumbnailCache()
            val remaining = libraryRepository.calculateThumbnailCacheBytes()
            overlayState.update {
                it.copy(
                    thumbnailCacheBytes = remaining,
                    storageStatusMessage = getApplication<Application>().getString(R.string.settings_storage_cache_cleared)
                )
            }
        }
    }

    fun clearWatchHistoryFromSettings() {
        viewModelScope.launch {
            historyRepository.clearHistory()
            preferencesRepository.clearLastSession()
            overlayState.update {
                it.copy(
                    storageStatusMessage = getApplication<Application>().getString(R.string.settings_storage_watch_cleared)
                )
            }
        }
    }

    fun clearStreamHistoryFromSettings() {
        viewModelScope.launch {
            streamHistoryRepository.clearHistory()
            overlayState.update {
                it.copy(
                    storageStatusMessage = getApplication<Application>().getString(R.string.settings_storage_streams_cleared)
                )
            }
        }
    }

    fun dismissStorageStatus() {
        overlayState.update { it.copy(storageStatusMessage = null) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted(true) }
    }

    // --- Fullscreen, Controls Auto-Hide, Hover & Drag ---

    fun toggleFullscreen() {
        val nextFullscreen = !overlayState.value.isFullscreen
        savedStateHandle[KEY_IS_FULLSCREEN] = nextFullscreen
        overlayState.update { it.copy(isFullscreen = nextFullscreen) }
        showControlsTemporarily()
    }

    fun exitFullscreen() {
        if (overlayState.value.isFullscreen) {
            savedStateHandle[KEY_IS_FULLSCREEN] = false
            overlayState.update { it.copy(isFullscreen = false) }
            showControlsTemporarily()
        }
    }

    fun onVideoSurfaceTap() {
        val current = overlayState.value
        if (current.isScreenLocked) {
            overlayState.update { it.copy(lockHintVisible = !it.lockHintVisible) }
            if (overlayState.value.lockHintVisible) {
                scheduleHideLockHint()
            }
            return
        }
        if (current.isQuickSettingsVisible) {
            dismissQuickSettings()
            return
        }
        if (current.activeSheet != ActivePlayerSheet.NONE) {
            dismissSheet()
            return
        }
        if (current.controlsVisible && engine.state.value.isPlaying) {
            cancelAutoHide()
            overlayState.update { it.copy(controlsVisible = false) }
        } else {
            showControlsTemporarily()
        }
    }

    fun onPointerMovement() {
        if (overlayState.value.isScreenLocked || overlayState.value.isInPipMode) return
        showControlsTemporarily()
    }

    fun onControlsHoverChanged(isHovering: Boolean) {
        overlayState.update { it.copy(isHoveringControls = isHovering) }
        if (isHovering) {
            cancelAutoHide()
            overlayState.update { it.copy(controlsVisible = true) }
        } else {
            scheduleAutoHide()
        }
    }

    fun onScrubbingChanged(isScrubbing: Boolean) {
        overlayState.update { it.copy(isScrubbing = isScrubbing) }
        if (isScrubbing) {
            cancelAutoHide()
            overlayState.update { it.copy(controlsVisible = true) }
        } else {
            scheduleAutoHide()
        }
    }

    fun onDragHoverChanged(isHovering: Boolean) {
        overlayState.update { it.copy(isDragHovering = isHovering) }
    }

    fun onAppForegrounded() {
        engine.onAppForegrounded()
        val now = System.currentTimeMillis()
        if (libraryRepository.hasMediaReadPermission() && now - lastAutoSyncAtMs >= FOREGROUND_RESYNC_COOLDOWN_MS) {
            autoScanStorage(silent = true)
        }
    }

    fun onAppBackgrounded(inPictureInPicture: Boolean) {
        val snap = engine.state.value
        snap.mediaUri?.let { uri ->
            snapshotPlaybackToSavedState(
                uri = uri,
                isNetworkStream = snap.isNetworkStream,
                positionMs = engine.currentPositionMs()
            )
        }
        engine.onAppBackgrounded(inPictureInPicture)
    }

    private fun snapshotPlaybackToSavedState(uri: Uri, isNetworkStream: Boolean, positionMs: Long) {
        savedStateHandle[KEY_MEDIA_URI] = uri.toString()
        savedStateHandle[KEY_IS_STREAM] = isNetworkStream
        savedStateHandle[KEY_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }

    private fun clearPlaybackSavedState() {
        savedStateHandle.remove<String>(KEY_MEDIA_URI)
        savedStateHandle.remove<Boolean>(KEY_IS_STREAM)
        savedStateHandle.remove<Long>(KEY_POSITION_MS)
        savedStateHandle[KEY_IS_FULLSCREEN] = false
        savedStateHandle[KEY_IS_MINIMIZED] = false
    }

    private fun showControlsTemporarily() {
        if (overlayState.value.isScreenLocked || overlayState.value.isInPipMode) return
        overlayState.update { it.copy(controlsVisible = true) }
        scheduleAutoHide()
    }

    private fun scheduleAutoHide() {
        cancelAutoHide()
        val snapshot = engine.state.value
        val overlay = overlayState.value
        if (
            !snapshot.hasMedia ||
            !snapshot.isPlaying ||
            overlay.isScrubbing ||
            overlay.isHoveringControls ||
            overlay.isScreenLocked ||
            overlay.isQuickSettingsVisible ||
            overlay.activeSheet != ActivePlayerSheet.NONE
        ) {
            return
        }
        autoHideJob = viewModelScope.launch {
            delay(VesperMotion.ControlsAutoHideDelayMs)
            val latestPlayback = engine.state.value
            val latestOverlay = overlayState.value
            if (
                latestPlayback.isPlaying &&
                !latestOverlay.isScrubbing &&
                !latestOverlay.isHoveringControls &&
                !latestOverlay.isScreenLocked &&
                !latestOverlay.isQuickSettingsVisible &&
                latestOverlay.activeSheet == ActivePlayerSheet.NONE
            ) {
                overlayState.update { it.copy(controlsVisible = false) }
            }
        }
    }

    private fun scheduleHideLockHint() {
        lockHintJob?.cancel()
        lockHintJob = viewModelScope.launch {
            delay(VesperMotion.ControlsAutoHideDelayMs)
            overlayState.update { it.copy(lockHintVisible = false) }
        }
    }

    private fun cancelAutoHide() {
        autoHideJob?.cancel()
        autoHideJob = null
    }

    private fun triggerSkipFeedback(direction: SkipDirection, seconds: Int) {
        val now = System.currentTimeMillis()
        if (lastSkipDirection == direction && (now - lastSkipTimestampMs) <= SKIP_ACCUMULATION_WINDOW_MS) {
            accumulatedSkipSeconds += seconds
        } else {
            accumulatedSkipSeconds = seconds
        }
        lastSkipDirection = direction
        lastSkipTimestampMs = now

        skipFeedbackJob?.cancel()
        overlayState.update {
            it.copy(
                skipFeedback = SkipFeedback(
                    direction = direction,
                    amountSeconds = accumulatedSkipSeconds
                )
            )
        }
        skipFeedbackJob = viewModelScope.launch {
            delay(VesperMotion.SkipFeedbackDurationMs)
            lastSkipDirection = null
            accumulatedSkipSeconds = 0
            overlayState.update { it.copy(skipFeedback = null) }
        }
    }

    private fun showGestureHudTemporarily(hud: GestureHudState) {
        gestureHudJob?.cancel()
        overlayState.update { it.copy(gestureHud = hud) }
        gestureHudJob = viewModelScope.launch {
            delay(VesperMotion.VolumeHudDurationMs)
            overlayState.update { it.copy(gestureHud = null) }
        }
    }

    private fun clearGestureHudSoon() {
        gestureHudJob?.cancel()
        gestureHudJob = viewModelScope.launch {
            delay(350L)
            overlayState.update { it.copy(gestureHud = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelAutoHide()
        skipFeedbackJob?.cancel()
        gestureHudJob?.cancel()
        lockHintJob?.cancel()
        libraryScanJob?.cancel()
        mediaObserverDebounceJob?.cancel()
        engine.detachListener()
    }

    companion object {
        private const val KEY_MEDIA_URI = "saved_media_uri"
        private const val KEY_IS_STREAM = "saved_media_is_stream"
        private const val KEY_POSITION_MS = "saved_media_position_ms"
        private const val KEY_IS_FULLSCREEN = "saved_is_fullscreen"
        private const val KEY_IS_MINIMIZED = "saved_is_minimized"
        private const val KEY_SELECTED_FOLDER = "saved_selected_folder"
        private const val SKIP_ACCUMULATION_WINDOW_MS = 850L
        private const val FOREGROUND_RESYNC_COOLDOWN_MS = 8_000L
    }
}
