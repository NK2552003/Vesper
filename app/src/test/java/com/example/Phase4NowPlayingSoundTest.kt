package com.example

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.AudioQualityBadge
import com.example.data.MusicIdGenerator
import com.example.data.NowPlayingLayoutStyle
import com.example.data.Track
import com.example.data.UserPreferences
import com.example.data.VisualizerStyle
import com.example.playback.EqualizerPreset
import com.example.playback.EqualizerState
import com.example.playback.LyricLine
import com.example.playback.LyricsEngine
import com.example.playback.MediaKind
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaylistItem
import com.example.playback.ReverbPreset
import com.example.playback.SleepTimerOption
import com.example.playback.SongLyrics
import com.example.playback.VesperShareCardGenerator
import com.example.ui.MusicLibrarySection
import com.example.ui.PlayerUiState
import com.example.ui.components.DrivingModeOverlay
import com.example.ui.components.LyricsEditorDialog
import com.example.ui.screens.MusicLibraryHubScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.NowPlayingAudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AccentOption
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase4NowPlayingSoundTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleTrack(
        uri: String = "content://audio/midnight",
        title: String = "Midnight Drive",
        artist: String = "The Midnight",
        album: String = "Endless Summer"
    ): Track = Track(
        id = uri,
        uriString = uri,
        title = title,
        artistId = MusicIdGenerator.artistId(artist),
        artistName = artist,
        albumId = MusicIdGenerator.albumId(album, artist),
        albumName = album,
        albumArtistName = artist,
        genreId = MusicIdGenerator.genreId("Synthwave"),
        genreName = "Synthwave",
        year = 2016,
        trackNumber = 1,
        discNumber = 1,
        durationMs = 240_000L,
        sizeBytes = 9_600_000L,
        bitrateKbps = 320,
        sampleRateHz = 44100,
        mimeType = "audio/mpeg",
        folderKey = "Music/Synthwave",
        artworkPath = null,
        playCount = 12,
        lastPlayedAtMs = 50_000L,
        dateAddedMs = 20_000L,
        dateModifiedMs = 20_000L,
        isFavorite = true,
        rating = 5,
        customTags = emptyList(),
        isPinned = false,
        isPrivate = false,
        qualityBadge = AudioQualityBadge.HIGH
    )

    private fun sampleNowPlayingState(): PlayerUiState {
        val currentItem = PlaylistItem(
            id = "track-1",
            uri = Uri.parse("content://audio/midnight"),
            title = "Midnight Drive",
            mediaKind = MediaKind.AUDIO
        )
        val historyItem = PlaylistItem(
            id = "track-0",
            uri = Uri.parse("content://audio/sunset"),
            title = "Sunset Boulevard",
            mediaKind = MediaKind.AUDIO
        )
        val lyrics = SongLyrics(
            lines = listOf(
                LyricLine(5_000L, "Neon lights along the coast"),
                LyricLine(12_000L, "Chasing echoes in the dark")
            ),
            isSynced = true,
            sourceLabel = "LRC"
        )
        return PlayerUiState(
            playback = PlaybackSnapshot(
                mediaUri = currentItem.uri,
                title = currentItem.title,
                artist = "The Midnight",
                album = "Endless Summer",
                mediaKind = MediaKind.AUDIO,
                isPlaying = true,
                positionMs = 6_000L,
                durationMs = 240_000L,
                playlist = listOf(currentItem),
                currentIndex = 0,
                queueHistory = listOf(historyItem),
                lyrics = lyrics,
                lyricsOffsetMs = 0L,
                autoplayEnabled = true
            ),
            preferences = UserPreferences(
                nowPlayingLayout = NowPlayingLayoutStyle.VINYL,
                visualizerStyle = VisualizerStyle.BARS
            )
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 1. UNIT TESTS: DSP DEFAULTS, LYRICS OFFSET / SERIALIZATION & SHARE CARD RENDERING
    // ---------------------------------------------------------------------------------------------

    @Test
    fun equalizerAndPreferences_haveExpectedPhase4Defaults() {
        val eq = EqualizerState()
        assertEquals(ReverbPreset.NONE, eq.reverbPreset)
        assertFalse(eq.loudnessNormalizationEnabled)

        val prefs = UserPreferences()
        assertEquals(0, prefs.crossfadeSeconds)
        assertTrue(prefs.gaplessPlaybackEnabled)
        assertTrue(prefs.smoothAudioFadesEnabled)
        assertTrue(prefs.autoplaySimilarEnabled)
        assertEquals(NowPlayingLayoutStyle.VINYL, prefs.nowPlayingLayout)
        assertEquals(VisualizerStyle.BARS, prefs.visualizerStyle)
    }

    @Test
    fun lyricsEngine_formatsTimestampsSerializesLrcAndAppliesOffset() {
        assertEquals("[01:05.50]", LyricsEngine.formatTimestamp(65_500L))

        val lyrics = SongLyrics(
            lines = listOf(
                LyricLine(1_000L, "First line"),
                LyricLine(4_500L, "Second line")
            ),
            isSynced = true,
            sourceLabel = "Custom"
        )
        val serialized = LyricsEngine.serializeToLrc(lyrics)
        assertTrue(serialized.contains("[00:01.00]First line"))
        assertTrue(serialized.contains("[00:04.50]Second line"))

        val shifted = LyricsEngine.applyOffset(lyrics, offsetMs = -2_000L)
        assertEquals(0L, shifted.lines[0].timeMs) // clamped to >= 0
        assertEquals(2_500L, shifted.lines[1].timeMs)
    }

    @Test
    fun shareCardGenerator_renders1080x1350BitmapsForSongAndLyricCards() {
        val songCard = VesperShareCardGenerator.renderShareCardBitmap(
            title = "Midnight Drive",
            artist = "The Midnight",
            album = "Endless Summer"
        )
        assertNotNull(songCard)
        assertEquals(VesperShareCardGenerator.CARD_WIDTH, songCard.width)
        assertEquals(VesperShareCardGenerator.CARD_HEIGHT, songCard.height)
        songCard.recycle()

        val lyricCard = VesperShareCardGenerator.renderShareCardBitmap(
            title = "Midnight Drive",
            artist = "The Midnight",
            album = "Endless Summer",
            lyricLines = listOf("Neon lights along the coast", "Chasing echoes in the dark")
        )
        assertNotNull(lyricCard)
        assertEquals(VesperShareCardGenerator.CARD_WIDTH, lyricCard.width)
        assertEquals(VesperShareCardGenerator.CARD_HEIGHT, lyricCard.height)
        lyricCard.recycle()
    }

    // ---------------------------------------------------------------------------------------------
    // 2. REGRESSION FIXES: NETWORK HEADER BACK BUTTON & LIBRARY HUB CLEANUP
    // ---------------------------------------------------------------------------------------------

    @Test
    fun networkScreen_withOnBack_rendersIntegratedBackButtonWithoutOverlap() {
        var backClicked = false
        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                NetworkScreen(
                    streamHistory = emptyList(),
                    onPlayUrl = {},
                    onRemoveUrl = {},
                    onClearHistory = {},
                    onBack = { backClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("browse_network_back_button")
            .assertIsDisplayed()
            .performClick()
        assertTrue(backClicked)
    }

    @Test
    fun musicLibraryHub_omitsDownloadsAndRedundantRecentlyAddedRows() {
        val track = sampleTrack()
        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicLibraryHubScreen(
                    tracks = listOf(track),
                    artists = emptyList(),
                    albums = emptyList(),
                    genres = emptyList(),
                    playlists = emptyList(),
                    folders = emptyList(),
                    recentMedia = emptyList(),
                    isLibraryLoaded = true,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onOpenSection = {},
                    onOpenAlbum = {},
                    onCreatePlaylist = { _, _ -> },
                    onAutoScanStorage = {},
                    onOpenSettings = {}
                )
            }
        }

        assertEquals(8, MusicLibrarySection.entries.size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("library_cat_downloads").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("library_cat_recently_added").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("library_cat_playlists").assertIsDisplayed()
        composeTestRule.onNodeWithTag("library_cat_songs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("library_cat_folders").assertIsDisplayed()
    }

    // ---------------------------------------------------------------------------------------------
    // 3. DRIVING MODE OVERLAY & INLINE LYRICS EDITOR CUJs
    // ---------------------------------------------------------------------------------------------

    @Test
    fun drivingModeOverlay_triggersAllLargeTransportAndExitControls() {
        var playPause = 0
        var prev = 0
        var next = 0
        var fav = 0
        var exited = 0

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                DrivingModeOverlay(
                    title = "Midnight Drive",
                    artist = "The Midnight",
                    isPlaying = true,
                    isFavorite = false,
                    canSkipPrevious = true,
                    canSkipNext = true,
                    progressFlow = MutableStateFlow(PlaybackProgress(30_000L, 60_000L, 240_000L)),
                    onTogglePlayPause = { playPause++ },
                    onPrevious = { prev++ },
                    onNext = { next++ },
                    onToggleFavorite = { fav++ },
                    onExitDrivingMode = { exited++ }
                )
            }
        }

        composeTestRule.onNodeWithTag("driving_mode_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("driving_mode_prev").performClick()
        composeTestRule.onNodeWithTag("driving_mode_play_pause").performClick()
        composeTestRule.onNodeWithTag("driving_mode_next").performClick()
        composeTestRule.onNodeWithTag("driving_mode_favorite").performClick()
        composeTestRule.onNodeWithTag("driving_mode_exit_button").performClick()

        assertEquals(1, prev)
        assertEquals(1, playPause)
        assertEquals(1, next)
        assertEquals(1, fav)
        assertEquals(1, exited)
    }

    @Test
    fun lyricsEditorDialog_insertsTimestampAndSavesEditedLyrics() {
        var savedText: String? = null
        val initial = SongLyrics(
            lines = listOf(LyricLine(5_000L, "Original line")),
            isSynced = true,
            sourceLabel = "LRC"
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                LyricsEditorDialog(
                    initialLyrics = initial,
                    currentPositionMs = 12_340L,
                    onDismiss = {},
                    onSave = { savedText = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("lyrics_editor_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lyrics_editor_input")
            .performTextReplacement("[00:05.00]Updated verse")
        composeTestRule.onNodeWithTag("lyrics_editor_insert_timestamp").performClick()
        composeTestRule.onNodeWithTag("lyrics_editor_save").performClick()

        assertNotNull(savedText)
        assertTrue(savedText.orEmpty().contains("Updated verse"))
        assertTrue(savedText.orEmpty().contains("[00:12.34]"))
    }

    // ---------------------------------------------------------------------------------------------
    // 4. NOW PLAYING PRO CUJs: ARTIST/ALBUM LINKS, DRIVING MODE, QUEUE HISTORY & LYRICS OFFSET
    // ---------------------------------------------------------------------------------------------

    @Test
    fun nowPlayingPro_triggersArtistAlbumLinksQueueHistoryAutoplayAndLyricsOffset() {
        var openedArtist: String? = null
        var openedAlbum: Pair<String, String>? = null
        var autoplayToggledTo: Boolean? = null
        var playedHistory: PlaylistItem? = null
        var offsetDelta = 0L

        val state = sampleNowPlayingState()

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                NowPlayingAudioScreen(
                    uiState = state,
                    cachedThumbnailPath = null,
                    onMinimize = {},
                    onCloseMedia = {},
                    onStop = {},
                    onPlayPause = {},
                    onPreviousTrack = {},
                    onNextTrack = {},
                    onSeek = {},
                    onScrubbingChanged = {},
                    onToggleRemainingTime = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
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
                    onToggleQuickSettings = {},
                    onDismissQuickSettings = {},
                    onSubtitleDelayChange = {},
                    onAudioDelayChange = {},
                    onEqualizerEnabledChange = {},
                    onSelectEqualizerPreset = {},
                    onEqualizerBandChange = { _, _ -> },
                    onSelectSleepTimer = {},
                    onSetAbPointA = {},
                    onSetAbPointB = {},
                    onClearAbRepeat = {},
                    progressFlow = MutableStateFlow(PlaybackProgress(6_000L, 60_000L, 240_000L)),
                    onToggleAutoplay = { autoplayToggledTo = it },
                    onPlayHistoryItem = { playedHistory = it },
                    onAdjustLyricsOffset = { offsetDelta += it },
                    onNavigateToArtist = { openedArtist = it },
                    onNavigateToAlbum = { album, artist -> openedAlbum = album to artist }
                )
            }
        }

        // Bottom More Options sheet exposes Go to Album & Driving Mode (top header is non-tappable)
        composeTestRule.onNodeWithTag("now_playing_more_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("now_playing_go_to_album_button").performClick()
        assertEquals("Endless Summer" to "The Midnight", openedAlbum)

        composeTestRule.onNodeWithTag("now_playing_artist_link").performClick()
        assertEquals("The Midnight", openedArtist)

        // Open Driving Mode from bottom More Options sheet and close it
        composeTestRule.onNodeWithTag("now_playing_more_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("now_playing_driving_mode_button").performClick()
        composeTestRule.onNodeWithTag("driving_mode_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("driving_mode_exit_button").performClick()

        // Switch to Queue tab -> toggle Autoplay & switch to History
        composeTestRule.onNodeWithTag("now_playing_inline_queue_button").performClick()
        composeTestRule.onNodeWithTag("queue_autoplay_toggle").performClick()
        assertEquals(false, autoplayToggledTo)

        composeTestRule.onNodeWithTag("queue_tab_history").performClick()
        composeTestRule.onNodeWithTag("queue_history_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("queue_history_item_0").performClick()
        assertEquals("Sunset Boulevard", playedHistory?.title)

        // Switch to Lyrics tab -> adjust offset by +250ms
        composeTestRule.onNodeWithTag("now_playing_lyrics_button").performClick()
        composeTestRule.onNodeWithTag("lyrics_offset_plus").performClick()
        assertEquals(250L, offsetDelta)
    }

    // ---------------------------------------------------------------------------------------------
    // 5. SETTINGS SOUND & AUDIO SECTION CUJ
    // ---------------------------------------------------------------------------------------------

    @Test
    fun settingsScreen_soundAndAudioControlsInvokeCallbacks() {
        var eqEnabled: Boolean? = null
        var selectedEq: EqualizerPreset? = null
        var selectedReverb: ReverbPreset? = null
        var normEnabled: Boolean? = null
        var gaplessChanged: Boolean? = null
        var smoothFadesChanged: Boolean? = null
        var autoplayChanged: Boolean? = null
        var sleepTimerChanged: SleepTimerOption? = null
        var layoutChanged: NowPlayingLayoutStyle? = null
        var visualizerChanged: VisualizerStyle? = null

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                SettingsScreen(
                    preferences = UserPreferences(),
                    onBack = {},
                    onDefaultSpeedChange = {},
                    onSkipSecondsChange = {},
                    onResumeEnabledChange = {},
                    onBackgroundAudioEnabledChange = {},
                    equalizer = EqualizerState(enabled = false, reverbPreset = ReverbPreset.NONE),
                    sleepTimerOption = SleepTimerOption.OFF,
                    onEqualizerEnabledChange = { eqEnabled = it },
                    onSelectEqualizerPreset = { selectedEq = it },
                    onSelectReverbPreset = { selectedReverb = it },
                    onLoudnessNormalizationChange = { normEnabled = it },
                    onGaplessPlaybackChange = { gaplessChanged = it },
                    onSmoothAudioFadesChange = { smoothFadesChanged = it },
                    onAutoplaySimilarChange = { autoplayChanged = it },
                    onSelectSleepTimer = { sleepTimerChanged = it },
                    onNowPlayingLayoutChange = { layoutChanged = it },
                    onVisualizerStyleChange = { visualizerChanged = it },
                    onSubtitleStyleChange = {},
                    onSubtitleFontSizeChange = {},
                    onThemeModeChange = {},
                    onAccentOptionChange = {},
                    onOpenAbout = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_eq_switch").performScrollTo().performClick()
        assertEquals(true, eqEnabled)

        composeTestRule.onNodeWithTag("settings_eq_presets_row").performScrollTo()
        composeTestRule.onNodeWithTag("settings_eq_preset_bass").performScrollTo().performClick()
        assertEquals(EqualizerPreset.BASS, selectedEq)

        composeTestRule.onNodeWithTag("settings_reverb_row").performScrollTo()
        composeTestRule.onNodeWithTag("settings_reverb_medium_hall").performScrollTo().performClick()
        assertEquals(ReverbPreset.MEDIUM_HALL, selectedReverb)

        composeTestRule.onNodeWithTag("settings_loudness_norm_switch").performScrollTo().performClick()
        assertEquals(true, normEnabled)

        composeTestRule.onNodeWithTag("settings_gapless_switch").performScrollTo().performClick()
        assertEquals(false, gaplessChanged)

        composeTestRule.onNodeWithTag("settings_smooth_fades_switch").performScrollTo().performClick()
        assertEquals(false, smoothFadesChanged)

        composeTestRule.onNodeWithTag("settings_autoplay_switch").performScrollTo().performClick()
        assertEquals(false, autoplayChanged)

        composeTestRule.onNodeWithTag("settings_sleep_timer_row").performScrollTo()
        composeTestRule.onNodeWithTag("settings_sleep_min_30").performScrollTo().performClick()
        assertEquals(SleepTimerOption.MIN_30, sleepTimerChanged)

        composeTestRule.onNodeWithTag("settings_np_layout_row").performScrollTo()
        composeTestRule.onNodeWithTag("settings_np_layout_classic").performScrollTo().performClick()
        assertEquals(NowPlayingLayoutStyle.CLASSIC, layoutChanged)

        composeTestRule.onNodeWithTag("settings_visualizer_row").performScrollTo()
        composeTestRule.onNodeWithTag("settings_visualizer_wave").performScrollTo().performClick()
        assertEquals(VisualizerStyle.WAVE, visualizerChanged)
    }
}
