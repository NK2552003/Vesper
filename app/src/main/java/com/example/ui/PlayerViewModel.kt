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
import com.example.data.Album
import com.example.data.Artist
import com.example.data.AudiobookBookmarkEntity
import com.example.data.Genre
import com.example.data.HomeSectionId
import com.example.data.LocalMusicRepository
import com.example.data.MediaHistoryRepository
import com.example.data.MoreContentRepository
import com.example.data.MusicRepository
import com.example.data.MusicStatsSummary
import com.example.data.Playlist
import com.example.data.PodcastEpisodeEntity
import com.example.data.PodcastShowEntity
import com.example.data.RadioStationEntity
import com.example.data.RecentMediaEntity
import com.example.data.RecentSearchEntity
import com.example.data.NowPlayingLayoutStyle
import com.example.data.SmartPlaylistEngine
import com.example.data.SmartPlaylistRule
import com.example.data.StreamHistoryRepository
import com.example.data.StreamUrlEntity
import com.example.data.FollowedArtistEntity
import com.example.data.Track
import com.example.data.TrackDuplicateGroup
import com.example.data.TrackLyricsCacheEntity
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.data.VesperDatabase
import com.example.data.VisualizerStyle
import com.example.playback.AspectRatioMode
import com.example.playback.EqualizerPreset
import com.example.playback.GestureHudState
import com.example.playback.LockScreenLyricsState
import com.example.playback.MediaKind
import com.example.playback.MediaPlaybackEngine
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.PlaylistItem
import com.example.playback.ReverbPreset
import com.example.playback.SkipDirection
import com.example.playback.SkipFeedback
import com.example.playback.SleepTimerOption
import com.example.playback.VesperLockScreenLyricsBridge
import com.example.playback.VesperPlayerHolder
import com.example.ui.components.VesperDockTab
import com.example.widget.VesperMediaWidgetProvider
import com.example.ui.theme.AccentOption
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val musicRepository: MusicRepository = LocalMusicRepository(
        libraryDao = database.libraryDao(),
        favoriteDao = database.favoriteMediaDao(),
        musicDao = database.musicDao(),
        preferencesFlow = preferencesRepository.preferences
    )
    val moreContentRepository: MoreContentRepository = MoreContentRepository(
        appContext = application.applicationContext,
        dao = database.moreContentDao()
    )

    private val latestPrefs = MutableStateFlow(UserPreferences())
    private val initialRestoreComplete = MutableStateFlow(false)

    private val engine: MediaPlaybackEngine = MediaPlaybackEngine(
        appContext = application.applicationContext,
        scope = viewModelScope,
        getSavedResumePositionMs = { uri -> historyRepository.getSavedPositionMs(uri) },
        isResumeEnabled = { latestPrefs.value.resumeEnabled },
        getDefaultSpeed = { latestPrefs.value.defaultSpeed },
        isBackgroundAudioEnabled = { latestPrefs.value.backgroundAudioEnabled },
        onSaveProgress = { uri, title, kind, positionMs, durationMs ->
            snapshotPlaybackToSavedState(uri, isNetworkStream = false, positionMs = positionMs)
            viewModelScope.launch {
                if (!latestPrefs.value.privateSessionEnabled) {
                    historyRepository.saveProgress(uri, title, kind.name, positionMs, durationMs)
                    moreContentRepository.updateEpisodeProgressBySource(uri.toString(), positionMs, durationMs)
                }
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
                if (!latestPrefs.value.privateSessionEnabled) {
                    historyRepository.recordOpened(uri, title, kind.name, positionMs, durationMs)
                    if (kind == MediaKind.AUDIO) {
                        val indexed = uiState.value.library.mediaItems.firstOrNull { it.uriString == uri.toString() }
                        musicRepository.recordTrackPlay(
                            trackUri = uri.toString(),
                            title = indexed?.title?.takeIf { it.isNotBlank() } ?: title,
                            artistName = indexed?.artist.orEmpty(),
                            albumName = indexed?.album.orEmpty(),
                            genreName = indexed?.genre.orEmpty(),
                            durationPlayedMs = durationMs.coerceAtLeast(indexed?.durationMs ?: 0L)
                        )
                    }
                }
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
        },
        onRequestAutoplayNext = { currentUri ->
            val tracks = musicTracks.value
            val currentTrack = tracks.firstOrNull { it.uriString == currentUri.toString() }
            val candidates = if (currentTrack != null) {
                SmartPlaylistEngine.buildSimilarTracks(currentTrack, tracks, limit = 12)
            } else {
                tracks.filterNot { it.uriString == currentUri.toString() }.shuffled().take(12)
            }
            candidates.map { t ->
                PlaylistItem(
                    uri = Uri.parse(t.uriString),
                    title = t.title,
                    mediaKind = MediaKind.AUDIO,
                    isNetworkStream = false
                )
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

    // --- Unified Music Domain StateFlows (Phase 1 Data Layer) ---

    val musicTracks: StateFlow<List<Track>> = musicRepository.tracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val musicArtists: StateFlow<List<Artist>> = musicRepository.artists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val musicAlbums: StateFlow<List<Album>> = musicRepository.albums.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val musicGenres: StateFlow<List<Genre>> = musicRepository.genres.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val musicPlaylists: StateFlow<List<Playlist>> = musicRepository.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val musicStats: StateFlow<MusicStatsSummary> = musicRepository.stats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MusicStatsSummary(
            todayListenedMs = 0L,
            weekListenedMs = 0L,
            monthListenedMs = 0L,
            totalListenedMs = 0L,
            totalPlays = 0,
            currentStreakDays = 0,
            longestStreakDays = 0,
            topTracks = emptyList(),
            topArtists = emptyList(),
            topAlbums = emptyList(),
            topGenres = emptyList()
        )
    )

    val recentSearches: StateFlow<List<RecentSearchEntity>> = musicRepository.recentSearches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val hiddenFolderKeys: StateFlow<Set<String>> = musicRepository.hiddenFolderKeys.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptySet()
    )

    val privateMusicTracks: StateFlow<List<Track>> = musicRepository.privateTracks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val duplicateGroups: StateFlow<List<TrackDuplicateGroup>> = musicTracks
        .map { SmartPlaylistEngine.findDuplicates(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private val _isPrivateVaultUnlocked = MutableStateFlow(false)
    val isPrivateVaultUnlocked: StateFlow<Boolean> = _isPrivateVaultUnlocked

    private val wifiTransferServer = com.example.data.WifiTransferServer(
        context = getApplication<Application>(),
        tracksProvider = { musicTracks.value },
        onFileReceived = { file ->
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.fromFile(file)
                    val retriever = android.media.MediaMetadataRetriever()
                    val title: String
                    val artist: String
                    val album: String
                    val genre: String
                    val year: Int
                    val durationMs: Long
                    try {
                        retriever.setDataSource(file.absolutePath)
                        title = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_TITLE)
                            ?.trim().takeIf { !it.isNullOrBlank() } ?: file.nameWithoutExtension
                        artist = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim().orEmpty()
                        album = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim().orEmpty()
                        genre = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_GENRE)?.trim().orEmpty()
                        year = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_YEAR)?.take(4)?.toIntOrNull() ?: 0
                        durationMs = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                    } finally {
                        runCatching { retriever.release() }
                    }
                    val entity = LibraryMediaEntity(
                        uriString = uri.toString(),
                        folderTreeUri = "vesper_wifi_transfers",
                        title = title,
                        mediaKind = MediaKind.AUDIO.name,
                        durationMs = durationMs,
                        sizeBytes = file.length(),
                        dateModifiedMs = file.lastModified(),
                        width = 0,
                        height = 0,
                        thumbnailPath = null,
                        artist = artist,
                        album = album,
                        albumArtist = artist,
                        genre = genre,
                        year = year,
                        trackNumber = 0,
                        discNumber = 1,
                        bitrateKbps = 0,
                        sampleRateHz = 0,
                        mimeType = "audio/*",
                        dateAddedMs = System.currentTimeMillis()
                    )
                    database.libraryDao().upsertMediaItems(listOf(entity))
                }
            }
        }
    )
    val wifiTransferState: StateFlow<com.example.data.WifiTransferState> = wifiTransferServer.state

    private val _musicDetailStack = MutableStateFlow<List<MusicDetailDestination>>(emptyList())
    val musicDetailStack: StateFlow<List<MusicDetailDestination>> = _musicDetailStack

    private val _undoBanner = MutableStateFlow<UndoBannerState?>(null)
    val undoBanner: StateFlow<UndoBannerState?> = _undoBanner
    private var undoBannerJob: Job? = null

    init {
        com.example.data.VesperCrashLogger.install(getApplication<Application>()) {
            uiState.value.preferences.crashLoggingConsentEnabled
        }
    }

    // --- Phase 3 More Content StateFlows (Podcasts, Internet Radio, Audiobooks, Lyrics Search Cache) ---
    val podcastShows: StateFlow<List<PodcastShowEntity>> = moreContentRepository.podcastShows.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val podcastEpisodes: StateFlow<List<PodcastEpisodeEntity>> = moreContentRepository.allEpisodes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val podcastDownloadProgress: StateFlow<Map<String, Float>> = moreContentRepository.downloadProgressByGuid

    val radioStations: StateFlow<List<RadioStationEntity>> = moreContentRepository.radioStations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val audiobookBookmarks: StateFlow<List<AudiobookBookmarkEntity>> = moreContentRepository.allBookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    val lyricsCache: StateFlow<List<TrackLyricsCacheEntity>> = moreContentRepository.lyricsCache.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    private val _isPodcastLoading = MutableStateFlow(false)
    val isPodcastLoading: StateFlow<Boolean> = _isPodcastLoading

    private val _moreContentStatus = MutableStateFlow<String?>(null)
    val moreContentStatus: StateFlow<String?> = _moreContentStatus

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                latestPrefs.value = prefs
                engine.setCrossfadeSeconds(prefs.crossfadeSeconds)
                engine.setGaplessEnabled(prefs.gaplessPlaybackEnabled)
                engine.setSmoothAudioFadesEnabled(prefs.smoothAudioFadesEnabled)
                engine.setAutoplayEnabled(prefs.autoplaySimilarEnabled)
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
                        subtitle = snap.artist.takeIf { it.isNotBlank() }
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

        // Keep Lock Screen Lyrics bridge synced with live playback, lyrics, artwork cache, and preferences
        viewModelScope.launch {
            combine(
                engine.state,
                preferencesRepository.preferences,
                libraryRepository.allMedia
            ) { snap, prefs, mediaItems ->
                val thumbPath = snap.mediaUri?.toString()?.let { uriStr ->
                    mediaItems.firstOrNull { it.uriString == uriStr }?.thumbnailPath
                }
                LockScreenLyricsState(
                    hasMedia = snap.hasMedia,
                    title = snap.title,
                    artist = snap.artist,
                    album = snap.album,
                    mediaUri = snap.mediaUri,
                    cachedThumbnailPath = thumbPath,
                    mediaKind = snap.mediaKind,
                    lyrics = snap.lyrics,
                    isPlaying = snap.isPlaying,
                    durationMs = snap.durationMs,
                    canSkipPrevious = snap.canSkipPrevious,
                    canSkipNext = snap.canSkipNext,
                    lockScreenLyricsEnabled = prefs.lockScreenLyricsEnabled,
                    lockScreenOledBlack = prefs.lockScreenOledBlack,
                    lockScreenShowControls = prefs.lockScreenShowControls,
                    lyricsFontSizeSp = prefs.lyricsFontSizeSp,
                    themeMode = prefs.themeMode,
                    accentOption = prefs.accentOption
                )
            }.collect { bridgeState ->
                VesperLockScreenLyricsBridge.publish(bridgeState)
                val uriStr = bridgeState.mediaUri?.toString()
                val loadedLyrics = bridgeState.lyrics
                if (!uriStr.isNullOrBlank() && loadedLyrics != null && loadedLyrics.lines.isNotEmpty()) {
                    val plain = loadedLyrics.lines.joinToString("\n") { it.text }
                    moreContentRepository.cacheTrackLyrics(uriStr, plain)
                }
            }
        }

        viewModelScope.launch {
            moreContentRepository.ensureDefaultRadioStations()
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
        _musicDetailStack.value = emptyList()
        overlayState.update {
            it.copy(
                activeDockTab = tab,
                isSettingsVisible = false,
                isAboutVisible = false
            )
        }
    }

    fun openSettings() {
        overlayState.update {
            it.copy(
                isSettingsVisible = true,
                isAboutVisible = false
            )
        }
    }

    fun closeSettings() {
        overlayState.update { it.copy(isSettingsVisible = false) }
    }

    fun openMusicDetail(destination: MusicDetailDestination) {
        overlayState.update { it.copy(isSettingsVisible = false, isAboutVisible = false) }
        _musicDetailStack.update { current ->
            if (current.lastOrNull() == destination) current else current + destination
        }
    }

    fun popMusicDetail(): Boolean {
        val current = _musicDetailStack.value
        if (current.isEmpty()) return false
        _musicDetailStack.value = current.dropLast(1)
        return true
    }

    fun clearMusicDetails() {
        _musicDetailStack.value = emptyList()
    }

    fun dismissUndoBanner() {
        undoBannerJob?.cancel()
        _undoBanner.value = null
    }

    fun triggerUndo() {
        val banner = _undoBanner.value ?: return
        dismissUndoBanner()
        banner.onUndo()
    }

    private fun showUndoBanner(message: String, onUndo: () -> Unit) {
        undoBannerJob?.cancel()
        val banner = UndoBannerState(message = message, onUndo = onUndo)
        _undoBanner.value = banner
        undoBannerJob = viewModelScope.launch {
            delay(4_500L)
            if (_undoBanner.value?.id == banner.id) {
                _undoBanner.value = null
            }
        }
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

    fun setLockScreenLyricsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLockScreenLyricsEnabled(enabled) }
    }

    fun setLockScreenOledBlack(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLockScreenOledBlack(enabled) }
    }

    fun setLockScreenShowControls(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLockScreenShowControls(enabled) }
    }

    fun setLyricsFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { preferencesRepository.setLyricsFontSizeSp(sizeSp) }
    }

    fun setKeepScreenAwakeOnLyrics(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenAwakeOnLyrics(enabled) }
    }

    fun setMinAudioDurationSec(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setMinAudioDurationSec(seconds) }
    }

    fun setMinAudioSizeKb(sizeKb: Int) {
        viewModelScope.launch { preferencesRepository.setMinAudioSizeKb(sizeKb) }
    }

    fun setPrivateSessionEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPrivateSessionEnabled(enabled) }
    }

    fun setHomeSectionOrder(order: List<HomeSectionId>) {
        viewModelScope.launch { preferencesRepository.setHomeSectionOrder(order) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        engine.setCrossfadeSeconds(seconds)
        viewModelScope.launch { preferencesRepository.setCrossfadeSeconds(seconds) }
    }

    fun setGaplessPlaybackEnabled(enabled: Boolean) {
        engine.setGaplessEnabled(enabled)
        viewModelScope.launch { preferencesRepository.setGaplessPlaybackEnabled(enabled) }
    }

    fun setSmoothAudioFadesEnabled(enabled: Boolean) {
        engine.setSmoothAudioFadesEnabled(enabled)
        viewModelScope.launch { preferencesRepository.setSmoothAudioFadesEnabled(enabled) }
    }

    fun setAutoplaySimilarEnabled(enabled: Boolean) {
        engine.setAutoplayEnabled(enabled)
        viewModelScope.launch { preferencesRepository.setAutoplaySimilarEnabled(enabled) }
    }

    fun setNowPlayingLayout(layout: NowPlayingLayoutStyle) {
        viewModelScope.launch { preferencesRepository.setNowPlayingLayout(layout) }
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        viewModelScope.launch { preferencesRepository.setVisualizerStyle(style) }
    }

    fun openArtistFromNowPlaying(artistName: String) {
        val normalized = artistName.trim()
        if (normalized.isEmpty()) return
        val match = musicArtists.value.firstOrNull {
            it.name.equals(normalized, ignoreCase = true)
        }
        val artistId = match?.id ?: com.example.data.MusicIdGenerator.artistId(normalized)
        minimizePlayer()
        openMusicDetail(MusicDetailDestination.Artist(artistId))
    }

    fun openAlbumFromNowPlaying(albumName: String, artistName: String = "") {
        val normalizedAlbum = albumName.trim()
        if (normalizedAlbum.isEmpty()) return
        val match = musicAlbums.value.firstOrNull { album ->
            album.title.equals(normalizedAlbum, ignoreCase = true) &&
                (artistName.isBlank() || album.artistName.equals(artistName.trim(), ignoreCase = true))
        } ?: musicAlbums.value.firstOrNull { it.title.equals(normalizedAlbum, ignoreCase = true) }
        val albumId = match?.id ?: com.example.data.MusicIdGenerator.albumId(normalizedAlbum, artistName)
        minimizePlayer()
        openMusicDetail(MusicDetailDestination.Album(albumId))
    }

    // --- Phase 3 More Content Actions (RSS Podcasts, Internet Radio, Audiobooks) ---

    fun dismissMoreContentStatus() {
        _moreContentStatus.value = null
    }

    fun subscribePodcastFeed(feedUrl: String) {
        viewModelScope.launch {
            _isPodcastLoading.value = true
            _moreContentStatus.value = null
            val res = moreContentRepository.subscribeOrRefreshPodcast(feedUrl)
            _isPodcastLoading.value = false
            res.onSuccess { show ->
                _moreContentStatus.value = "Subscribed to \"${show.title}\""
            }.onFailure { err ->
                _moreContentStatus.value = err.message ?: "Could not load RSS feed"
            }
        }
    }

    fun refreshPodcastFeed(feedUrl: String) {
        viewModelScope.launch {
            _isPodcastLoading.value = true
            val res = moreContentRepository.subscribeOrRefreshPodcast(feedUrl)
            _isPodcastLoading.value = false
            res.onSuccess { show ->
                _moreContentStatus.value = "Refreshed \"${show.title}\""
            }.onFailure { err ->
                _moreContentStatus.value = err.message ?: "Refresh failed"
            }
        }
    }

    fun unsubscribePodcast(feedUrl: String) {
        viewModelScope.launch {
            moreContentRepository.unsubscribePodcast(feedUrl)
            _moreContentStatus.value = "Unsubscribed from podcast"
        }
    }

    fun playPodcastEpisode(episode: PodcastEpisodeEntity) {
        val localFile = episode.localFilePath?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 0L }
        resetOverlaysForPlayback(keepMinimized = false)
        val resumeMs = episode.resumePositionMs.takeIf { it > 1_000L && !episode.isPlayed }
        if (localFile != null) {
            engine.openSingleMedia(
                uri = Uri.fromFile(localFile),
                startPositionOverrideMs = resumeMs,
                autoPlay = true
            )
        } else {
            engine.openStreamUrl(
                rawUrl = episode.audioUrl,
                startPositionOverrideMs = resumeMs,
                autoPlay = true
            )
        }
        showControlsTemporarily()
    }

    fun downloadPodcastEpisode(episode: PodcastEpisodeEntity) {
        viewModelScope.launch {
            val res = moreContentRepository.downloadEpisode(episode)
            res.onSuccess {
                _moreContentStatus.value = "Downloaded \"${episode.title}\" for offline listening"
            }.onFailure { err ->
                _moreContentStatus.value = "Download failed: ${err.message ?: "network error"}"
            }
        }
    }

    fun removePodcastDownload(episode: PodcastEpisodeEntity) {
        viewModelScope.launch {
            moreContentRepository.removeEpisodeDownload(episode)
            _moreContentStatus.value = "Removed offline download"
        }
    }

    fun markPodcastEpisodePlayed(episode: PodcastEpisodeEntity, played: Boolean) {
        viewModelScope.launch {
            moreContentRepository.markEpisodePlayed(episode.guid, played)
        }
    }

    fun addRadioStation(name: String, streamUrl: String, genre: String) {
        viewModelScope.launch {
            val res = moreContentRepository.addCustomRadioStation(name, streamUrl, genre)
            res.onSuccess { station ->
                _moreContentStatus.value = "Added \"${station.name}\""
            }.onFailure { err ->
                _moreContentStatus.value = err.message ?: "Could not add station"
            }
        }
    }

    fun playRadioStation(station: RadioStationEntity) {
        viewModelScope.launch {
            moreContentRepository.markRadioPlayed(station.id)
        }
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openStreamUrl(rawUrl = station.streamUrl, autoPlay = true)
        showControlsTemporarily()
    }

    fun toggleRadioFavorite(station: RadioStationEntity) {
        viewModelScope.launch {
            moreContentRepository.toggleRadioFavorite(station)
        }
    }

    fun deleteRadioStation(station: RadioStationEntity) {
        viewModelScope.launch {
            moreContentRepository.deleteRadioStation(station.id)
            showUndoBanner("Removed \"${station.name}\"") {
                viewModelScope.launch {
                    moreContentRepository.addCustomRadioStation(station.name, station.streamUrl, station.genre)
                }
            }
        }
    }

    fun playAudiobookAt(track: Track, startPositionMs: Long) {
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openSingleMedia(
            uri = Uri.parse(track.uriString),
            startPositionOverrideMs = startPositionMs.coerceAtLeast(0L),
            autoPlay = true
        )
        showControlsTemporarily()
    }

    fun addAudiobookBookmark(trackUri: String, positionMs: Long, label: String, note: String = "") {
        viewModelScope.launch {
            moreContentRepository.addAudiobookBookmark(trackUri, positionMs, label, note)
            _moreContentStatus.value = "Saved bookmark at ${com.example.ui.components.formatTrackTime(positionMs)}"
        }
    }

    fun deleteAudiobookBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            moreContentRepository.deleteAudiobookBookmark(bookmarkId)
        }
    }

    // --- Relational Music Actions (Playlists, Follow, Ratings, Tags, Hidden Folders) ---

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val ordered = if (shuffle) tracks.shuffled() else tracks
        val safeIdx = if (shuffle) 0 else startIndex.coerceIn(0, ordered.lastIndex)
        val queue = ordered.map { track ->
            PlaylistItem(
                uri = Uri.parse(track.uriString),
                title = track.title,
                mediaKind = MediaKind.AUDIO,
                isNetworkStream = false
            )
        }
        resetOverlaysForPlayback(keepMinimized = false)
        engine.openPlaylistItems(queue, startIndex = safeIdx)
        showControlsTemporarily()
    }

    fun createPlaylist(
        name: String,
        description: String = "",
        initialTrackUris: List<String> = emptyList(),
        smartRule: SmartPlaylistRule? = null
    ) {
        viewModelScope.launch {
            musicRepository.createPlaylist(name, description, initialTrackUris, smartRule)
            showLibraryStatus("Created playlist \"${name.trim().ifBlank { "Untitled Playlist" }}\"")
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        viewModelScope.launch {
            musicRepository.renamePlaylist(playlistId, name, description)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            musicRepository.deletePlaylist(playlistId)
            showLibraryStatus("Playlist deleted")
        }
    }

    fun addTracksToPlaylist(playlistId: String, trackUris: List<String>) {
        viewModelScope.launch {
            musicRepository.addTracksToPlaylist(playlistId, trackUris)
            showLibraryStatus("Added to playlist")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackUri: String) {
        viewModelScope.launch {
            val beforeUris = musicRepository.observePlaylistTracks(playlistId).first().map { it.uriString }
            val removedTitle = musicTracks.value.firstOrNull { it.uriString == trackUri }?.title ?: "Track"
            musicRepository.removeTrackFromPlaylist(playlistId, trackUri)
            showUndoBanner("Removed \"$removedTitle\"") {
                viewModelScope.launch {
                    musicRepository.reorderPlaylistTracks(playlistId, beforeUris)
                }
            }
        }
    }

    fun reorderPlaylistTracks(playlistId: String, orderedTrackUris: List<String>) {
        viewModelScope.launch {
            musicRepository.reorderPlaylistTracks(playlistId, orderedTrackUris)
        }
    }

    fun playNextTrack(track: Track) {
        val entry = PlaylistItem(
            uri = Uri.parse(track.uriString),
            title = track.title,
            mediaKind = MediaKind.AUDIO,
            isNetworkStream = false
        )
        val hasActiveQueue = engine.state.value.hasMedia
        engine.playNext(listOf(entry))
        if (!hasActiveQueue) {
            resetOverlaysForPlayback(keepMinimized = false)
            showControlsTemporarily()
        } else {
            showLibraryStatus("Playing \"${track.title}\" next")
        }
    }

    fun addTrackToQueue(track: Track) {
        val uri = Uri.parse(track.uriString)
        val hasActiveQueue = engine.state.value.hasMedia
        engine.openFiles(listOf(uri), append = hasActiveQueue)
        if (!hasActiveQueue) {
            resetOverlaysForPlayback(keepMinimized = false)
            showControlsTemporarily()
        } else {
            showLibraryStatus("Added \"${track.title}\" to queue")
        }
    }

    fun toggleFavoriteForTrack(track: Track) {
        viewModelScope.launch {
            val nowLoved = favoriteRepository.toggleFavorite(
                uriString = track.uriString,
                title = track.title,
                mediaKind = MediaKind.AUDIO.name,
                durationMs = track.durationMs,
                thumbnailPath = track.artworkPath
            )
            showLibraryStatus(
                if (nowLoved) "Loved \"${track.title}\""
                else "Removed \"${track.title}\" from Loved"
            )
        }
    }

    fun deleteTrackFromLibrary(track: Track, deleteUnderlyingFile: Boolean) {
        val entity = uiState.value.library.mediaItems.firstOrNull { it.uriString == track.uriString } ?: return
        deleteLibraryMediaItem(entity, deleteUnderlyingFile)
    }

    fun toggleFollowArtist(artistId: String, artistName: String) {
        viewModelScope.launch {
            val followed = musicRepository.toggleFollowArtist(artistId, artistName)
            showLibraryStatus(if (followed) "Following $artistName" else "Unfollowed $artistName")
        }
    }

    fun setTrackRating(trackUri: String, rating: Int) {
        viewModelScope.launch { musicRepository.setTrackRating(trackUri, rating) }
    }

    fun setTrackCustomTags(trackUri: String, tags: List<String>) {
        viewModelScope.launch { musicRepository.setTrackCustomTags(trackUri, tags) }
    }

    fun setTrackPinned(trackUri: String, pinned: Boolean) {
        viewModelScope.launch { musicRepository.setTrackPinned(trackUri, pinned) }
    }

    fun setTrackPrivate(trackUri: String, isPrivate: Boolean) {
        viewModelScope.launch { musicRepository.setTrackPrivate(trackUri, isPrivate) }
    }

    fun updateTrackMetadata(
        trackUri: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        artworkPath: String?
    ) {
        viewModelScope.launch {
            musicRepository.updateTrackMetadata(trackUri, title, artist, album, genre, year, artworkPath)
            showLibraryStatus("Updated track info")
        }
    }

    fun updateFullTrackTags(
        trackUri: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        rating: Int,
        customTags: List<String>,
        isPinned: Boolean,
        artworkPath: String?
    ) {
        viewModelScope.launch {
            musicRepository.updateTrackMetadata(trackUri, title, artist, album, genre, year, artworkPath)
            musicRepository.setTrackRating(trackUri, rating)
            musicRepository.setTrackCustomTags(trackUri, customTags)
            musicRepository.setTrackPinned(trackUri, isPinned)
            showLibraryStatus("Saved tags for \"$title\"")
        }
    }

    suspend fun copyPickedArtworkToLocalCache(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val app = getApplication<Application>()
            val dir = java.io.File(app.filesDir, "custom_artwork").apply { mkdirs() }
            val outFile = java.io.File(dir, "art_${System.currentTimeMillis()}.jpg")
            app.contentResolver.openInputStream(sourceUri)?.use { input ->
                outFile.outputStream().use { out -> input.copyTo(out) }
            }
            outFile.absolutePath.takeIf { outFile.exists() && outFile.length() > 0L }
        }.getOrNull()
    }

    fun removeTracksFromLibrary(trackUris: List<String>) {
        if (trackUris.isEmpty()) return
        viewModelScope.launch {
            musicRepository.removeTracksFromLibrary(trackUris)
            showLibraryStatus("Removed ${trackUris.size} track(s) from Vesper library")
        }
    }

    fun setTracksPrivate(trackUris: List<String>, isPrivate: Boolean) {
        if (trackUris.isEmpty()) return
        viewModelScope.launch {
            trackUris.forEach { musicRepository.setTrackPrivate(it, isPrivate) }
            showLibraryStatus(
                if (isPrivate) "Moved ${trackUris.size} track(s) to Private Vault"
                else "Restored ${trackUris.size} track(s) to Library"
            )
        }
    }

    fun setPrivateVaultPin(pin: String): Boolean {
        val hash = com.example.data.PrivateVaultSecurity.hashPin(pin)
        if (hash.isBlank()) return false
        viewModelScope.launch {
            preferencesRepository.setPrivateVaultPinHash(hash)
            _isPrivateVaultUnlocked.value = true
            showLibraryStatus("Private Vault PIN saved")
        }
        return true
    }

    fun unlockPrivateVault(pin: String): Boolean {
        val stored = uiState.value.preferences.privateVaultPinHash
        val ok = com.example.data.PrivateVaultSecurity.verifyPin(pin, stored)
        if (ok) _isPrivateVaultUnlocked.value = true
        return ok
    }

    fun lockPrivateVault() {
        _isPrivateVaultUnlocked.value = false
    }

    fun unlockPrivateVaultViaDeviceCredential() {
        _isPrivateVaultUnlocked.value = true
    }

    fun clearPrivateVaultPin() {
        viewModelScope.launch {
            preferencesRepository.setPrivateVaultPinHash("")
            _isPrivateVaultUnlocked.value = false
            showLibraryStatus("Private Vault PIN cleared")
        }
    }

    fun setReducedMotionEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReducedMotionEnabled(enabled) }
    }

    fun setReducedTransparencyEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReducedTransparencyEnabled(enabled) }
    }

    fun setCrashLoggingConsentEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCrashLoggingConsentEnabled(enabled)
            if (!enabled) {
                com.example.data.VesperCrashLogger.clearCrashLog(getApplication())
            }
        }
    }

    fun clearCrashLogFromSettings() {
        com.example.data.VesperCrashLogger.clearCrashLog(getApplication())
        overlayState.update {
            it.copy(storageStatusMessage = "Local crash log cleared")
        }
    }

    fun startWifiTransfer() {
        wifiTransferServer.start()
    }

    fun stopWifiTransfer() {
        wifiTransferServer.stop()
    }

    fun exportBackupJsonToUri(targetUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val app = getApplication<Application>()
                val customPlaylists = musicPlaylists.value.filterNot { it.isSmart }
                val backupPlaylists = customPlaylists.map { pl ->
                    val tracks = musicRepository.observePlaylistTracks(pl.id).first()
                    com.example.data.BackupPlaylistEntry(
                        name = pl.name,
                        description = pl.description,
                        trackUris = tracks.map { it.uriString }
                    )
                }
                val favUris = uiState.value.favoriteUris.toList()
                val followed = musicArtists.value.filter { it.isFollowed }.map {
                    com.example.data.BackupArtistEntry(artistId = it.id, artistName = it.name)
                }
                val overrides = musicTracks.value
                    .filter { it.rating > 0 || it.customTags.isNotEmpty() || it.isPinned }
                    .map {
                        com.example.data.BackupTrackOverride(
                            trackUri = it.uriString,
                            rating = it.rating,
                            customTags = it.customTags,
                            isPinned = it.isPinned
                        )
                    }
                val json = com.example.data.VesperBackupManager.exportBackupJson(
                    playlists = backupPlaylists,
                    favoriteUris = favUris,
                    followedArtists = followed,
                    trackOverrides = overrides
                )
                app.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output file")
                "Backed up ${backupPlaylists.size} playlists & ${favUris.size} favorites"
            }
            overlayState.update {
                it.copy(storageStatusMessage = result.getOrElse { err -> "Backup failed: ${err.localizedMessage}" })
            }
        }
    }

    fun importBackupJsonFromUri(sourceUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val app = getApplication<Application>()
                val raw = app.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read backup file")
                val payload = com.example.data.VesperBackupManager.parseBackupJson(raw)
                    ?: error("Invalid Vesper backup file")

                payload.playlists.forEach { pl ->
                    musicRepository.createPlaylist(
                        name = pl.name,
                        description = pl.description,
                        initialTrackUris = pl.trackUris
                    )
                }
                val trackByUri = musicTracks.value.associateBy { it.uriString }
                payload.favoriteUris.forEach { uri ->
                    val existing = trackByUri[uri]
                    favoriteRepository.setFavorite(
                        uriString = uri,
                        title = existing?.title ?: uri.substringAfterLast('/'),
                        mediaKind = MediaKind.AUDIO.name,
                        durationMs = existing?.durationMs ?: 0L,
                        thumbnailPath = existing?.artworkPath
                    )
                }
                payload.followedArtists.forEach { artist ->
                    database.musicDao().followArtist(
                        FollowedArtistEntity(
                            artistId = artist.artistId,
                            artistName = artist.artistName,
                            followedAtMs = System.currentTimeMillis()
                        )
                    )
                }
                payload.trackOverrides.forEach { ov ->
                    if (ov.rating > 0) musicRepository.setTrackRating(ov.trackUri, ov.rating)
                    if (ov.customTags.isNotEmpty()) musicRepository.setTrackCustomTags(ov.trackUri, ov.customTags)
                    if (ov.isPinned) musicRepository.setTrackPinned(ov.trackUri, true)
                }
                "Restored ${payload.playlists.size} playlists & ${payload.favoriteUris.size} favorites"
            }
            overlayState.update {
                it.copy(storageStatusMessage = result.getOrElse { err -> "Restore failed: ${err.localizedMessage}" })
            }
        }
    }

    fun deleteAllAppDataFromSettings() {
        viewModelScope.launch {
            stopWifiTransfer()
            engine.closeMedia()
            musicRepository.clearAllMusicData()
            historyRepository.clearHistory()
            streamHistoryRepository.clearHistory()
            favoriteRepository.clearAll()
            libraryRepository.clearThumbnailCache()
            com.example.data.VesperCrashLogger.clearCrashLog(getApplication())
            preferencesRepository.clearAllPreferences()
            _isPrivateVaultUnlocked.value = false
            _musicDetailStack.value = emptyList()
            overlayState.update {
                it.copy(
                    thumbnailCacheBytes = 0L,
                    storageStatusMessage = "All Vesper app data cleared"
                )
            }
        }
    }

    fun setFolderHidden(folderKey: String, hidden: Boolean) {
        viewModelScope.launch {
            musicRepository.setFolderHidden(folderKey, hidden)
            showLibraryStatus(if (hidden) "Folder hidden from library" else "Folder restored")
        }
    }

    fun recordRecentSearch(query: String) {
        viewModelScope.launch { musicRepository.recordRecentSearch(query) }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch { musicRepository.deleteRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { musicRepository.clearRecentSearches() }
    }

    fun clearListeningStats() {
        viewModelScope.launch {
            musicRepository.clearListeningHistory()
            showLibraryStatus("Listening history cleared")
        }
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

    fun setReverbPreset(preset: ReverbPreset) {
        engine.setReverbPreset(preset)
    }

    fun setLoudnessNormalization(enabled: Boolean) {
        engine.setLoudnessNormalization(enabled)
    }

    fun adjustLyricsOffsetMs(deltaMs: Long) {
        engine.adjustLyricsOffsetMs(deltaMs)
    }

    fun resetLyricsOffset() {
        engine.setLyricsOffsetMs(0L)
    }

    fun saveEditedLyrics(rawText: String) {
        val uriStr = engine.state.value.mediaUri?.toString()
        engine.saveEditedLyrics(rawText) { saved ->
            if (!uriStr.isNullOrBlank() && saved != null) {
                viewModelScope.launch {
                    val plain = saved.lines.joinToString("\n") { it.text }
                    moreContentRepository.cacheTrackLyrics(uriStr, plain)
                }
            }
        }
    }

    fun playHistoryItem(item: PlaylistItem) {
        overlayState.update { it.copy(videoZoomScale = 1f) }
        engine.playHistoryItem(item)
        showControlsTemporarily()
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
        val snap = engine.state.value
        val item = snap.playlist.getOrNull(index)
        val previousQueue = snap.playlist
        val previousIndex = snap.currentIndex
        engine.removePlaylistItem(index)
        if (item != null && previousQueue.size > 1) {
            showUndoBanner("Removed \"${item.title}\" from Up Next") {
                engine.openPlaylistItems(previousQueue, startIndex = previousIndex.coerceIn(0, previousQueue.lastIndex))
            }
        }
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
        wifiTransferServer.stop()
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
