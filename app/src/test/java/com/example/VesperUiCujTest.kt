package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryMediaFilter
import com.example.data.LibrarySortOrder
import com.example.data.RecentMediaEntity
import com.example.data.UserPreferences
import android.net.Uri
import com.example.playback.AspectRatioMode
import com.example.playback.EqualizerPreset
import com.example.playback.EqualizerState
import com.example.playback.MediaKind
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.PlaylistItem
import com.example.playback.RepeatMode
import com.example.playback.SleepTimerOption
import com.example.ui.ActivePlayerSheet
import com.example.ui.PlayerOverlayState
import com.example.ui.PlayerUiState
import com.example.ui.components.FirstRunPermissionsSheet
import com.example.ui.components.PlayerControlsOverlay
import com.example.ui.components.PlayerOptionsModalSheet
import com.example.ui.components.PlaylistSidePanel
import com.example.ui.components.QuickSettingsSlideOverPanel
import com.example.ui.components.VesperDockTab
import com.example.ui.components.VesperGlassDock
import com.example.ui.components.VesperGlassSidebar
import com.example.ui.components.VesperMiniPlayerBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingAudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.AccentOption
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VesperUiCujTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `WelcomeScreen displays Continue Watching, folder-wise Folders grid, and Recently Played without duplicate hero`() {
        var openedFolderKey: String? = null
        var cycledTheme = false
        var openedRecentUri: String? = null
        val sampleFolders = listOf(
            LibraryFolderEntity(
                treeUriString = "content://tree/movies",
                displayName = "Movies",
                addedAtMs = 1_000L,
                lastScannedAtMs = 2_000L,
                itemCount = 1
            )
        )
        val sampleLibraryMedia = listOf(
            LibraryMediaEntity(
                uriString = "content://media/1",
                folderTreeUri = "content://tree/movies",
                title = "Alpine 8K HDR",
                mediaKind = MediaKind.VIDEO.name
            )
        )
        val sampleRecents = listOf(
            RecentMediaEntity(
                uriString = "content://video/blade",
                title = "Alpine 8K HDR",
                mediaKind = MediaKind.VIDEO.name,
                lastPositionMs = 45_000L,
                durationMs = 180_000L,
                lastPlayedAtMs = 5_000L
            ),
            RecentMediaEntity(
                uriString = "content://audio/suite",
                title = "Nocturne FLAC",
                mediaKind = MediaKind.AUDIO.name,
                lastPositionMs = 0L,
                durationMs = 240_000L,
                lastPlayedAtMs = 4_000L
            )
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                WelcomeScreen(
                    isDragHovering = false,
                    recentMedia = sampleRecents,
                    folders = sampleFolders,
                    libraryMedia = sampleLibraryMedia,
                    isScanningLibrary = false,
                    themeMode = ThemeMode.DARK,
                    onOpenFilesClick = {},
                    onAddFolderClick = {},
                    onRescanFoldersClick = {},
                    onOpenFolderClick = { openedFolderKey = it },
                    onOpenRecentClick = { openedRecentUri = it.uriString },
                    onRemoveRecentClick = {},
                    onClearRecentsClick = {},
                    onCycleThemeClick = { cycledTheme = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("continue_watching_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("continue_watching_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_folders_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_folder_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_floating_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_mode_toggle_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("recently_played_grid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_open_file_button").assertDoesNotExist()
        composeTestRule.waitForIdle()

        assertEquals("content://video/blade", openedRecentUri)
        assertEquals("content://tree/movies", openedFolderKey)
        assertTrue(cycledTheme)
    }

    @Test
    fun `WelcomeScreen empty folder prompt offers two distinct options (Auto Scan Storage and Choose Folder) plus close button`() {
        var autoScanClicks = 0
        var addFolderClicks = 0

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                WelcomeScreen(
                    isDragHovering = false,
                    recentMedia = emptyList(),
                    folders = emptyList(),
                    libraryMedia = emptyList(),
                    isScanningLibrary = false,
                    themeMode = ThemeMode.DARK,
                    onOpenFilesClick = {},
                    onAddFolderClick = { addFolderClicks++ },
                    onAutoScanStorageClick = { autoScanClicks++ },
                    onRescanFoldersClick = {},
                    onOpenFolderClick = {},
                    onOpenRecentClick = {},
                    onRemoveRecentClick = {},
                    onClearRecentsClick = {},
                    onCycleThemeClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_folders_empty_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_auto_scan_cta").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_add_folder_cta").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, autoScanClicks)
        assertEquals(1, addFolderClicks)

        // Closing the prompt hides the empty folder card cleanly
        composeTestRule.onNodeWithTag("home_folders_dismiss_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_folders_empty_card").assertDoesNotExist()
    }

    @Test
    fun `PlayerControlsOverlay exposes top bar, center transport, bottom bar actions, and Quick Settings trigger with zero duplicates`() {
        var showRemaining by mutableStateOf(false)
        var rotateClicks = 0
        var quickSettingsClicks = 0
        var lockClicks = 0
        val snapshot = PlaybackSnapshot(
            title = "Alpine 8K HDR",
            mediaKind = MediaKind.VIDEO,
            videoWidth = 7680,
            videoHeight = 4320,
            isHdrVideo = true,
            status = PlaybackStatus.READY,
            isPlaying = true,
            positionMs = 60_000L,
            durationMs = 180_000L,
            playbackSpeed = 1.25f
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                PlayerControlsOverlay(
                    visible = true,
                    playback = snapshot,
                    skipSeconds = 10,
                    isFullscreen = false,
                    isPlaylistVisible = false,
                    isQuickSettingsVisible = false,
                    isPipSupported = true,
                    showRemainingTime = showRemaining,
                    onPlayPause = {},
                    onPreviousTrack = {},
                    onNextTrack = {},
                    onSeek = {},
                    onScrubbingChanged = {},
                    onSkipBack = {},
                    onSkipForward = {},
                    onVolumeChange = {},
                    onToggleMute = {},
                    onToggleFullscreen = {},
                    onToggleOrientation = { rotateClicks++ },
                    onToggleRemainingTime = { showRemaining = !showRemaining },
                    onEnterPip = {},
                    onLockScreen = { lockClicks++ },
                    onCloseMedia = {},
                    onTogglePlaylist = {},
                    onOpenQuickSettings = { quickSettingsClicks++ },
                    onOpenSubtitles = {},
                    onOpenAudioTracks = {},
                    onOpenSpeed = {},
                    onOpenAspectRatio = {},
                    onHoverControlsChanged = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Top bar controls
        composeTestRule.onNodeWithTag("player_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_playlist_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bar_subtitles_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bar_audio_tracks_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_more_button").assertIsDisplayed()

        // Center controls
        composeTestRule.onNodeWithTag("central_play_pause_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("center_skip_back_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("center_skip_forward_button").assertIsDisplayed()

        // Bottom bar controls
        composeTestRule.onNodeWithTag("bar_speed_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bar_aspect_ratio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("player_lock_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("player_rotate_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("player_pip_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fullscreen_toggle_button").assertIsDisplayed()

        // Toggle total duration -> remaining time (-02:00)
        composeTestRule.onNodeWithText("03:00").assertIsDisplayed()
        composeTestRule.onNodeWithTag("total_duration_label").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("-02:00").assertIsDisplayed()

        // Quick Settings button opens slide-over panel directly
        composeTestRule.onNodeWithTag("player_more_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, lockClicks)
        assertEquals(1, rotateClicks)
        assertEquals(1, quickSettingsClicks)
    }

    @Test
    fun `QuickSettingsSlideOverPanel controls speed, subtitle and audio delay, equalizer, sleep timer, and A-B repeat`() {
        var snapshot by mutableStateOf(
            PlaybackSnapshot(
                title = "Cinema Master",
                mediaKind = MediaKind.VIDEO,
                status = PlaybackStatus.READY,
                isPlaying = true,
                positionMs = 30_000L,
                durationMs = 300_000L,
                playbackSpeed = 1.0f,
                equalizer = EqualizerState(enabled = false, preset = EqualizerPreset.FLAT)
            )
        )
        var stopClicks = 0
        var dismissed = false

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                QuickSettingsSlideOverPanel(
                    visible = true,
                    playback = snapshot,
                    isFullscreen = false,
                    onDismiss = { dismissed = true },
                    onSelectSpeed = { snapshot = snapshot.copy(playbackSpeed = it) },
                    onSubtitleDelayChange = { snapshot = snapshot.copy(subtitleDelayMs = it) },
                    onAudioDelayChange = { snapshot = snapshot.copy(audioDelayMs = it) },
                    onEqualizerEnabledChange = {
                        snapshot = snapshot.copy(equalizer = snapshot.equalizer.copy(enabled = it))
                    },
                    onSelectEqualizerPreset = {
                        snapshot = snapshot.copy(equalizer = snapshot.equalizer.copy(enabled = true, preset = it))
                    },
                    onEqualizerBandChange = { _, _ -> },
                    onSelectSleepTimer = { snapshot = snapshot.copy(sleepTimerOption = it) },
                    onSetAbPointA = { snapshot = snapshot.copy(abRepeatStartMs = 30_000L) },
                    onSetAbPointB = { snapshot = snapshot.copy(abRepeatEndMs = 90_000L) },
                    onClearAbRepeat = { snapshot = snapshot.copy(abRepeatStartMs = null, abRepeatEndMs = null) },
                    onOpenFiles = {},
                    onStopPlayback = { stopClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_settings_panel").assertIsDisplayed()

        // 1. Speed
        composeTestRule.onNodeWithTag("qs_speed_1.5").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1.5f, snapshot.playbackSpeed, 0.001f)

        // 2. Subtitle delay +100ms
        composeTestRule.onNodeWithTag("qs_subtitle_delay_plus").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(100L, snapshot.subtitleDelayMs)

        // 3. Audio delay -50ms
        composeTestRule.onNodeWithTag("qs_audio_delay_minus").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(-50L, snapshot.audioDelayMs)

        // 4. Equalizer enable + Bass preset
        composeTestRule.onNodeWithTag("qs_eq_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(snapshot.equalizer.enabled)
        composeTestRule.onNodeWithTag("qs_eq_presets_row").performScrollTo()
        composeTestRule.onNodeWithTag("qs_eq_preset_bass").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(EqualizerPreset.BASS, snapshot.equalizer.preset)

        // 5. Sleep timer 30m
        composeTestRule.onNodeWithTag("qs_sleep_options_row").performScrollTo()
        composeTestRule.onNodeWithTag("qs_sleep_min_30").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(SleepTimerOption.MIN_30, snapshot.sleepTimerOption)

        // 6. A-B Repeat Set A -> Set B -> Clear
        composeTestRule.onNodeWithTag("qs_ab_set_a").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(30_000L, snapshot.abRepeatStartMs)
        composeTestRule.onNodeWithTag("qs_ab_set_b").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(90_000L, snapshot.abRepeatEndMs)
        assertTrue(snapshot.isAbRepeatLoopActive)
        composeTestRule.onNodeWithTag("qs_ab_clear").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(null, snapshot.abRepeatStartMs)
        assertEquals(null, snapshot.abRepeatEndMs)

        // 7. Stop playback footer button
        composeTestRule.onNodeWithTag("qs_stop_playback_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, stopClicks)
        assertTrue(dismissed)
    }

    @Test
    fun `VesperGlassDock switches all 4 tabs and fires contextual action orb`() {
        var activeTab by mutableStateOf(VesperDockTab.HOME)
        var orbClicks = 0

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                VesperGlassDock(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    onActionOrbClick = { orbClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dock_tab_library").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VesperDockTab.LIBRARY, activeTab)
        composeTestRule.onNodeWithTag("dock_action_orb").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dock_tab_network").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VesperDockTab.NETWORK, activeTab)
        composeTestRule.onNodeWithTag("dock_action_orb").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dock_tab_settings").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VesperDockTab.SETTINGS, activeTab)
        composeTestRule.onNodeWithTag("dock_action_orb").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dock_tab_home").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VesperDockTab.HOME, activeTab)

        composeTestRule.onNodeWithTag("dock_action_orb").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, orbClicks)
    }

    @Test
    fun `VesperGlassSidebar switches destinations on tablet and desktop viewports`() {
        var activeTab by mutableStateOf(VesperDockTab.HOME)

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.LIGHT, accentOption = AccentOption.SAPPHIRE) {
                VesperGlassSidebar(
                    activeTab = activeTab,
                    expanded = true,
                    onSelectTab = { activeTab = it },
                    onActionOrbClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("vesper_glass_sidebar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dock_tab_network").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(VesperDockTab.NETWORK, activeTab)
    }

    @Test
    fun `LibraryScreen supports Videos-Audio-Folders tabs, Grid-List toggle, filter chips, and context menu`() {
        var addFolderClicked = false
        var addedToPlaylistTitle: String? = null
        var query by mutableStateOf("")
        var activeTab by mutableStateOf(com.example.data.LibraryTab.VIDEOS)
        var viewMode by mutableStateOf(com.example.data.LibraryViewMode.GRID)
        var selectedFolder by mutableStateOf<String?>(null)
        var qualityFilter by mutableStateOf(com.example.data.LibraryQualityFilter.ALL)
        var sort by mutableStateOf(LibrarySortOrder.NAME_ASC)
        var folders by mutableStateOf<List<LibraryFolderEntity>>(emptyList())
        val sampleItems = listOf(
            LibraryMediaEntity(
                uriString = "content://media/1",
                folderTreeUri = "content://tree/movies",
                title = "Alpine 8K Demo",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 900_000L,
                sizeBytes = 500_000_000L,
                dateModifiedMs = 1000L,
                width = 7680,
                height = 4320
            ),
            LibraryMediaEntity(
                uriString = "content://media/2",
                folderTreeUri = "content://tree/movies",
                title = "Nocturne FLAC",
                mediaKind = MediaKind.AUDIO.name,
                durationMs = 360_000L,
                sizeBytes = 42_000_000L,
                dateModifiedMs = 2000L
            )
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                LibraryScreen(
                    folders = folders,
                    mediaItems = if (folders.isEmpty()) emptyList() else sampleItems,
                    activeTab = activeTab,
                    viewMode = viewMode,
                    selectedFolderUri = selectedFolder,
                    searchQuery = query,
                    qualityFilter = qualityFilter,
                    sortOrder = sort,
                    isScanning = false,
                    scanProgress = null,
                    errorMessage = null,
                    statusMessage = null,
                    onTabChange = {
                        activeTab = it
                        selectedFolder = null
                    },
                    onToggleViewMode = {
                        viewMode = if (viewMode == com.example.data.LibraryViewMode.GRID) {
                            com.example.data.LibraryViewMode.LIST
                        } else {
                            com.example.data.LibraryViewMode.GRID
                        }
                    },
                    onSelectFolder = { selectedFolder = it },
                    onSearchQueryChange = { query = it },
                    onQualityFilterChange = { qualityFilter = it },
                    onSortOrderChange = { sort = it },
                    onAddFolderClick = {
                        addFolderClicked = true
                        folders = listOf(
                            LibraryFolderEntity(
                                treeUriString = "content://tree/movies",
                                displayName = "Movies",
                                addedAtMs = 1000L,
                                lastScannedAtMs = 1000L,
                                itemCount = 2
                            )
                        )
                    },
                    onRemoveFolderClick = {},
                    onRescanClick = {},
                    onPlayLibraryItem = { _, _ -> },
                    onAddToPlaylist = { addedToPlaylistTitle = it.title },
                    onDeleteMediaItem = { _, _ -> },
                    onDismissStatus = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Empty state CTA adds folder and reveals Videos grid
        composeTestRule.onNodeWithTag("library_add_folder_cta").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(addFolderClicked)
        composeTestRule.onNodeWithTag("library_media_grid").assertIsDisplayed()

        // Toggle Grid -> List view
        composeTestRule.onNodeWithTag("library_view_toggle_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.LibraryViewMode.LIST, viewMode)
        composeTestRule.onNodeWithTag("library_media_list").assertIsDisplayed()

        // Open context menu via item options button and tap Add to playlist
        composeTestRule.onNodeWithTag("library_item_more_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("library_context_add_playlist").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Alpine 8K Demo", addedToPlaylistTitle)

        // Switch to Audio tab, then Folders tab
        composeTestRule.onNodeWithTag("library_tab_audio").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.LibraryTab.AUDIO, activeTab)

        composeTestRule.onNodeWithTag("library_tab_folders").performClick()
        composeTestRule.waitForIdle()
        assertEquals(com.example.data.LibraryTab.FOLDERS, activeTab)
        composeTestRule.onNodeWithTag("library_folder_card").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("content://tree/movies", selectedFolder)

        // Open sort sheet and choose duration
        composeTestRule.onNodeWithTag("library_sort_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("library_sort_duration_desc").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(LibrarySortOrder.DURATION_DESC, sort)
    }

    @Test
    fun `NetworkScreen validates URLs, detects HLS protocol, displays offline banner, and opens stream`() {
        var playedUrl: String? = null
        val history = listOf(
            com.example.data.StreamUrlEntity(
                url = "https://stream.example.com/live/channel.m3u8",
                title = "channel.m3u8 • stream.example.com",
                protocol = "HLS",
                lastPlayedAtMs = 1_000L
            )
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                com.example.ui.screens.NetworkScreen(
                    streamHistory = history,
                    onPlayUrl = { playedUrl = it },
                    onRemoveUrl = {},
                    onClearHistory = {},
                    isOffline = true
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("network_offline_banner").performScrollTo().assertIsDisplayed()

        // Invalid submission displays error
        composeTestRule.onNodeWithTag("network_open_stream_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_validation_error").performScrollTo().assertIsDisplayed()

        // Typing valid HLS URL shows detected protocol and submits cleanly
        composeTestRule.onNodeWithTag("network_url_input")
            .performScrollTo()
            .performTextInput("https://cdn.example.com/master.m3u8")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("network_detected_protocol").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("network_open_stream_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("https://cdn.example.com/master.m3u8", playedUrl)

        // Tapping history row also plays saved stream
        composeTestRule.onNodeWithTag("network_history_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("https://stream.example.com/live/channel.m3u8", playedUrl)
    }

    @Test
    fun `SettingsScreen updates preferences and opens About screen`() {
        var prefs by mutableStateOf(UserPreferences())
        var aboutOpened = false

        composeTestRule.setContent {
            VesperTheme(themeMode = prefs.themeMode, accentOption = prefs.accentOption) {
                SettingsScreen(
                    preferences = prefs,
                    onBack = {},
                    onDefaultSpeedChange = { prefs = prefs.copy(defaultSpeed = it) },
                    onSkipSecondsChange = { prefs = prefs.copy(skipSeconds = it) },
                    onResumeEnabledChange = { prefs = prefs.copy(resumeEnabled = it) },
                    onBackgroundAudioEnabledChange = { prefs = prefs.copy(backgroundAudioEnabled = it) },
                    onSubtitleStyleChange = { prefs = prefs.copy(subtitleStyle = it) },
                    onSubtitleFontSizeChange = { prefs = prefs.copy(subtitleFontSizeSp = it) },
                    onThemeModeChange = { prefs = prefs.copy(themeMode = it) },
                    onAccentOptionChange = { prefs = prefs.copy(accentOption = it) },
                    onOpenAbout = { aboutOpened = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_skip_30").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_accent_row").performScrollTo()
        composeTestRule.onNodeWithTag("settings_accent_emerald").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_about_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(30, prefs.skipSeconds)
        assertEquals(AccentOption.EMERALD, prefs.accentOption)
        assertTrue(aboutOpened)
    }

    @Test
    fun `AboutScreen displays app version and expands Media3 open-source license`() {
        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                AboutScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("about_version_label").assertIsDisplayed()
        composeTestRule.onNodeWithTag("license_item_media3").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Copyright © The Android Open Source Project", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun `FirstRunPermissionsSheet exposes two options (Auto Scan Storage and Choose Folder), notifications, and dismiss`() {
        var notificationsRequested = 0
        var autoScanClicks = 0
        var chooseFolderClicks = 0
        var dismissClicks = 0
        var notificationsGranted by mutableStateOf(false)

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                FirstRunPermissionsSheet(
                    showNotificationRow = true,
                    notificationsGranted = notificationsGranted,
                    onRequestNotifications = {
                        notificationsRequested++
                        notificationsGranted = true
                    },
                    onAutoScanStorage = { autoScanClicks++ },
                    onChooseFolder = { chooseFolderClicks++ },
                    onDismiss = { dismissClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("first_run_permissions_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_enable_notifications_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, notificationsRequested)
        composeTestRule.onNodeWithTag("onboarding_notifications_granted").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("onboarding_auto_scan_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("onboarding_choose_folder_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("onboarding_skip_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, autoScanClicks)
        assertEquals(1, chooseFolderClicks)
        assertEquals(1, dismissClicks)
    }

    @Test
    fun `PlayerOptionsModalSheet Popover switches Subtitles, Audio, and Video Info tabs and updates subtitle color`() {
        var activeSheet by mutableStateOf(ActivePlayerSheet.SUBTITLES)
        var selectedColor by mutableStateOf(SubtitleColorOption.WHITE)
        var selectedAudioId: String? = null
        val audioTrack = MediaTrackOption(
            id = "aud_0",
            label = "English (5.1)",
            language = "en",
            groupIndex = 0,
            trackIndex = 0,
            isSelected = true
        )
        val snapshot = PlaybackSnapshot(
            mediaUri = Uri.parse("content://media/alpine_8k.mkv"),
            title = "Alpine 8K HDR",
            mediaKind = MediaKind.VIDEO,
            videoWidth = 7680,
            videoHeight = 4320,
            isHdrVideo = true,
            videoCodec = "HEVC / H.265",
            videoFrameRate = 60.0f,
            audioCodec = "AAC",
            audioChannels = 6,
            audioSampleRateHz = 48_000,
            durationMs = 180_000L,
            playbackSpeed = 1.0f,
            audioTracks = listOf(audioTrack)
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                PlayerOptionsModalSheet(
                    activeSheet = activeSheet,
                    playback = snapshot,
                    subtitleFontSizeSp = 18f,
                    subtitleStyle = SubtitleStylePreset.CINEMA,
                    subtitleColor = selectedColor,
                    aspectRatioMode = AspectRatioMode.FIT,
                    usePopover = true,
                    isFullscreen = false,
                    onSelectSheet = { activeSheet = it },
                    onDismiss = { activeSheet = ActivePlayerSheet.NONE },
                    onLoadExternalSubtitle = {},
                    onSelectSubtitleTrack = {},
                    onDisableSubtitles = {},
                    onSubtitleSizeChange = {},
                    onSubtitleColorChange = { selectedColor = it },
                    onSelectAudioTrack = { selectedAudioId = it.id },
                    onSelectSpeed = {},
                    onSelectAspectRatio = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Subtitle tab & color swatch selection
        composeTestRule.onNodeWithTag("track_sheet_popover").assertIsDisplayed()
        composeTestRule.onNodeWithTag("subtitle_color_row").performScrollTo()
        composeTestRule.onNodeWithTag("subtitle_color_cyan").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(SubtitleColorOption.CYAN, selectedColor)

        // Switch to Video Info tab and verify resolution + codec telemetry
        composeTestRule.onNodeWithTag("track_tab_info").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_info_resolution").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("video_info_video_codec").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("HEVC / H.265", substring = true).assertIsDisplayed()

        // Switch to Audio tab and select track (auto-dismisses popover)
        composeTestRule.onNodeWithTag("track_tab_audio").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("audio_track_aud_0").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("aud_0", selectedAudioId)
    }

    @Test
    fun `PlaylistSidePanel displays drag handles and removes queued item cleanly`() {
        var removedIndex = -1
        val queue = listOf(
            PlaylistItem(
                id = "item_1",
                uri = Uri.parse("content://media/1"),
                title = "Opening Sequence",
                mediaKind = MediaKind.VIDEO
            ),
            PlaylistItem(
                id = "item_2",
                uri = Uri.parse("content://media/2"),
                title = "Finale Concerto",
                mediaKind = MediaKind.AUDIO
            )
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                PlaylistSidePanel(
                    playlist = queue,
                    currentIndex = 0,
                    isShuffleEnabled = false,
                    repeatMode = RepeatMode.OFF,
                    isFullscreen = false,
                    onClose = {},
                    onPlayItem = {},
                    onReorderItem = { _, _ -> },
                    onRemoveItem = { removedIndex = it },
                    onAddFiles = {},
                    onAddFolder = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("playlist_side_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("playlist_drag_handle_item_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("playlist_drag_handle_item_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("playlist_remove_item_2").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, removedIndex)
    }

    @Test
    fun `VesperMiniPlayerBar controls Play-Pause, Next, Close, and tap-to-expand`() {
        var expandClicks = 0
        var playPauseClicks = 0
        var nextClicks = 0
        var closeClicks = 0
        val queue = listOf(
            PlaylistItem(id = "a1", uri = Uri.parse("content://audio/1"), title = "Nocturne in E-flat", mediaKind = MediaKind.AUDIO),
            PlaylistItem(id = "a2", uri = Uri.parse("content://audio/2"), title = "Clair de Lune", mediaKind = MediaKind.AUDIO)
        )
        val snapshot = PlaybackSnapshot(
            mediaUri = queue.first().uri,
            title = "Nocturne in E-flat",
            mediaKind = MediaKind.AUDIO,
            status = PlaybackStatus.READY,
            isPlaying = true,
            positionMs = 45_000L,
            durationMs = 240_000L,
            playlist = queue,
            currentIndex = 0
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                VesperMiniPlayerBar(
                    playback = snapshot,
                    cachedThumbnailPath = null,
                    onExpand = { expandClicks++ },
                    onPlayPause = { playPauseClicks++ },
                    onNextTrack = { nextClicks++ },
                    onClose = { closeClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mini_player_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_title", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_player_play_pause_button").performClick()
        composeTestRule.onNodeWithTag("mini_player_next_button").performClick()
        composeTestRule.onNodeWithTag("mini_player_close_button").performClick()
        composeTestRule.onNodeWithTag("mini_player_expand_area").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, playPauseClicks)
        assertEquals(1, nextClicks)
        assertEquals(1, closeClicks)
        assertEquals(1, expandClicks)
    }

    @Test
    fun `NowPlayingAudioScreen renders large artwork, transport controls, EQ shortcut, and minimizes to mini player`() {
        var minimized = false
        var playPauseClicks = 0
        var shuffleClicks = 0
        var repeatClicks = 0
        var quickSettingsClicks = 0
        val queue = listOf(
            PlaylistItem(id = "a1", uri = Uri.parse("content://audio/1"), title = "Moonlight Sonata FLAC", mediaKind = MediaKind.AUDIO),
            PlaylistItem(id = "a2", uri = Uri.parse("content://audio/2"), title = "Gymnopedie No.1", mediaKind = MediaKind.AUDIO)
        )
        val uiState = PlayerUiState(
            playback = PlaybackSnapshot(
                mediaUri = queue.first().uri,
                title = "Moonlight Sonata FLAC",
                mediaKind = MediaKind.AUDIO,
                audioCodec = "FLAC",
                audioChannels = 2,
                audioSampleRateHz = 96_000,
                status = PlaybackStatus.READY,
                isPlaying = true,
                positionMs = 60_000L,
                durationMs = 300_000L,
                playlist = queue,
                currentIndex = 0
            ),
            overlay = PlayerOverlayState()
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                NowPlayingAudioScreen(
                    uiState = uiState,
                    cachedThumbnailPath = null,
                    onMinimize = { minimized = true },
                    onCloseMedia = {},
                    onStop = {},
                    onPlayPause = { playPauseClicks++ },
                    onPreviousTrack = {},
                    onNextTrack = {},
                    onSeek = {},
                    onScrubbingChanged = {},
                    onToggleRemainingTime = {},
                    onToggleShuffle = { shuffleClicks++ },
                    onCycleRepeat = { repeatClicks++ },
                    onOpenFiles = {},
                    onAppendFiles = {},
                    onAppendFolder = {},
                    onTogglePlaylist = {},
                    onDismissPlaylist = {},
                    onPlayPlaylistIndex = {},
                    onReorderPlaylistItem = { _, _ -> },
                    onRemovePlaylistItem = {},
                    onOpenSheet = {},
                    onDismissSheet = {},
                    onLoadSubtitleFile = {},
                    onSelectSubtitleTrack = {},
                    onDisableSubtitles = {},
                    onSubtitleSizeChange = {},
                    onSubtitleColorChange = {},
                    onSelectAudioTrack = {},
                    onSelectSpeed = {},
                    onSelectAspectRatio = {},
                    onToggleQuickSettings = { quickSettingsClicks++ },
                    onDismissQuickSettings = {},
                    onSubtitleDelayChange = {},
                    onAudioDelayChange = {},
                    onEqualizerEnabledChange = {},
                    onSelectEqualizerPreset = {},
                    onEqualizerBandChange = { _, _ -> },
                    onSelectSleepTimer = {},
                    onSetAbPointA = {},
                    onSetAbPointB = {},
                    onClearAbRepeat = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("now_playing_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("now_playing_artwork").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("now_playing_title").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("now_playing_play_pause_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("now_playing_shuffle_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("now_playing_repeat_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("now_playing_eq_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("now_playing_minimize_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, playPauseClicks)
        assertEquals(1, shuffleClicks)
        assertEquals(1, repeatClicks)
        assertEquals(1, quickSettingsClicks)
        assertTrue(minimized)
    }

    @Test
    fun `SettingsScreen renders all 6 grouped sections, segmented toggles, gesture switches, and storage cleanup`() {
        var selectedTheme = ThemeMode.DARK
        var selectedSkip = 10
        var bvGestureEnabled = true
        var clearCacheClicks = 0
        var clearWatchClicks = 0
        var clearStreamClicks = 0
        var aboutClicks = 0

        composeTestRule.setContent {
            VesperTheme(themeMode = selectedTheme, accentOption = AccentOption.CHAMPAGNE) {
                com.example.ui.screens.SettingsScreen(
                    preferences = UserPreferences(
                        themeMode = selectedTheme,
                        skipSeconds = selectedSkip,
                        gestureBrightnessVolumeEnabled = bvGestureEnabled
                    ),
                    onBack = {},
                    onDefaultSpeedChange = {},
                    onSkipSecondsChange = { selectedSkip = it },
                    onResumeEnabledChange = {},
                    onBackgroundAudioEnabledChange = {},
                    onAutoPipEnabledChange = {},
                    onSubtitleStyleChange = {},
                    onSubtitleColorChange = {},
                    onSubtitleFontSizeChange = {},
                    onGestureBrightnessVolumeChange = { bvGestureEnabled = it },
                    onGestureHorizontalSeekChange = {},
                    onGestureDoubleTapSeekChange = {},
                    onGesturePinchZoomChange = {},
                    onGestureLongPress2xChange = {},
                    onThemeModeChange = { selectedTheme = it },
                    onAccentOptionChange = {},
                    storageSummary = com.example.ui.screens.SettingsStorageSummary(
                        thumbnailCacheBytes = 2_457_600L,
                        indexedFolderCount = 3,
                        indexedItemCount = 42,
                        watchHistoryCount = 6,
                        streamHistoryCount = 2
                    ),
                    onClearThumbnailCache = { clearCacheClicks++ },
                    onClearWatchHistory = { clearWatchClicks++ },
                    onClearStreamHistory = { clearStreamClicks++ },
                    onOpenAbout = { aboutClicks++ }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Playback section + segmented skip toggle + scrollable speed row
        composeTestRule.onNodeWithTag("settings_section_playback").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_speed_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_skip_segmented_group").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_skip_15").performScrollTo().performClick()

        // Subtitles section + scrollable style & color rows
        composeTestRule.onNodeWithTag("settings_section_subtitles").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_subtitle_style_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_subtitle_color_row").performScrollTo().assertIsDisplayed()

        // Gestures section
        composeTestRule.onNodeWithTag("settings_section_gestures").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_gesture_bv_switch").performScrollTo().performClick()

        // Appearance section + single-toggle grouped theme segmented bar
        composeTestRule.onNodeWithTag("settings_section_appearance").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_theme_segmented_group").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_theme_light").performScrollTo().performClick()

        // Storage section + cleanup actions
        composeTestRule.onNodeWithTag("settings_section_storage").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_clear_cache_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_clear_watch_history_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_clear_stream_history_button").performScrollTo().performClick()

        // About & Licenses section
        composeTestRule.onNodeWithTag("settings_section_about").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_about_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(15, selectedSkip)
        assertEquals(false, bvGestureEnabled)
        assertEquals(ThemeMode.LIGHT, selectedTheme)
        assertEquals(1, clearCacheClicks)
        assertEquals(1, clearWatchClicks)
        assertEquals(1, clearStreamClicks)
        assertEquals(1, aboutClicks)
    }

    @Test
    fun `LibraryScreen floating header shows Refresh on right and reveals Search bar only after clicking Search icon`() {
        var autoScanClicks = 0
        var searchQuery by mutableStateOf("")

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                com.example.ui.screens.LibraryScreen(
                    folders = emptyList(),
                    mediaItems = emptyList(),
                    activeTab = com.example.data.LibraryTab.VIDEOS,
                    viewMode = com.example.data.LibraryViewMode.GRID,
                    selectedFolderUri = null,
                    searchQuery = searchQuery,
                    qualityFilter = com.example.data.LibraryQualityFilter.ALL,
                    sortOrder = com.example.data.LibrarySortOrder.NAME_ASC,
                    isScanning = false,
                    scanProgress = null,
                    errorMessage = null,
                    statusMessage = null,
                    onTabChange = {},
                    onToggleViewMode = {},
                    onSelectFolder = {},
                    onSearchQueryChange = { searchQuery = it },
                    onQualityFilterChange = {},
                    onSortOrderChange = {},
                    onAddFolderClick = {},
                    onAutoScanStorageClick = { autoScanClicks++ },
                    onRemoveFolderClick = {},
                    onRescanClick = {},
                    onPlayLibraryItem = { _, _ -> },
                    onAddToPlaylist = {},
                    onDeleteMediaItem = { _, _ -> },
                    onDismissStatus = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Floating header & Refresh button always visible on right; search input hidden by default
        composeTestRule.onNodeWithTag("library_floating_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("library_rescan_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("library_search_input").assertDoesNotExist()
        composeTestRule.waitForIdle()
        assertEquals(1, autoScanClicks)

        // Tap Search icon -> animated reveal shows search input
        composeTestRule.onNodeWithTag("library_search_toggle_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("library_search_input").assertIsDisplayed()

        // Tap Close icon on empty search -> smoothly collapses back to icon-only header
        composeTestRule.onNodeWithTag("library_clear_search_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("library_search_input").assertDoesNotExist()
    }
}
