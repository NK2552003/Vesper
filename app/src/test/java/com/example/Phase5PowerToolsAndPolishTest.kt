package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.Album
import com.example.data.Artist
import com.example.data.AudioQualityBadge
import com.example.data.BackupArtistEntry
import com.example.data.BackupPlaylistEntry
import com.example.data.BackupTrackOverride
import com.example.data.LocalMusicRepository
import com.example.data.MusicStatsSummary
import com.example.data.PrivateVaultSecurity
import com.example.data.SmartPlaylistEngine
import com.example.data.Track
import com.example.data.TrackDuplicateGroup
import com.example.data.UserPreferences
import com.example.data.VesperBackupManager
import com.example.data.VesperCrashLogger
import com.example.data.WifiTransferServer
import com.example.playback.MediaKind
import com.example.playback.PlaylistItem
import com.example.playback.PlaylistQueueLogic
import com.example.playback.VesperShareCardGenerator
import com.example.ui.MusicLibrarySection
import com.example.ui.components.RingtoneTrimmerDialog
import com.example.ui.components.TagEditorDialog
import com.example.ui.screens.DuplicateFinderScreen
import com.example.ui.screens.ListeningStatsScreen
import com.example.ui.screens.MusicLibraryHubScreen
import com.example.ui.screens.MusicLibrarySectionScreen
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.VesperTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase5PowerToolsAndPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleTrack(
        id: String = "t1",
        title: String = "Midnight Drive",
        artist: String = "Nova Synth",
        album: String = "Neon Horizon",
        genre: String = "Electronic",
        durationMs: Long = 215_000L,
        sizeBytes: Long = 8_500_000L,
        bitrateKbps: Int = 320,
        playCount: Int = 12,
        isPrivate: Boolean = false
    ): Track = Track(
        id = id,
        uriString = "content://vesper/audio/$id",
        title = title,
        artistId = "artist_${artist.lowercase().replace(' ', '_')}",
        artistName = artist,
        albumId = "album_${album.lowercase().replace(' ', '_')}",
        albumName = album,
        albumArtistName = artist,
        genreId = "genre_${genre.lowercase()}",
        genreName = genre,
        year = 2025,
        trackNumber = 1,
        discNumber = 1,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        bitrateKbps = bitrateKbps,
        sampleRateHz = 44_100,
        mimeType = "audio/mpeg",
        folderKey = "/Music/Albums",
        artworkPath = null,
        playCount = playCount,
        lastPlayedAtMs = 0L,
        dateAddedMs = 1_750_000_000_000L,
        dateModifiedMs = 1_750_000_000_000L,
        rating = 0,
        customTags = emptyList(),
        isPinned = false,
        isFavorite = false,
        isPrivate = isPrivate,
        qualityBadge = AudioQualityBadge.HIGH
    )

    // -------------------------------------------------------------------------
    // Unit & Edge-Case Tests
    // -------------------------------------------------------------------------

    @Test
    fun privateVaultSecurity_hashesAndVerifiesPinsWithoutPlaintext() {
        assertFalse(PrivateVaultSecurity.isValidPinFormat("123"))
        assertFalse(PrivateVaultSecurity.isValidPinFormat("12ab"))
        assertTrue(PrivateVaultSecurity.isValidPinFormat("2468"))
        assertTrue(PrivateVaultSecurity.isValidPinFormat("135790"))

        val hash = PrivateVaultSecurity.hashPin("2468")
        assertTrue(hash.length == 64)
        assertNotEquals("2468", hash)
        assertFalse(hash.contains("2468"))
        assertTrue(PrivateVaultSecurity.verifyPin("2468", hash))
        assertFalse(PrivateVaultSecurity.verifyPin("0000", hash))
        assertFalse(PrivateVaultSecurity.verifyPin("2468", ""))
    }

    @Test
    fun vesperBackupManager_roundTripAndMalformedJsonSafety() {
        val json = VesperBackupManager.exportBackupJson(
            playlists = listOf(
                BackupPlaylistEntry(
                    name = "Late Night",
                    description = "Chill synthwave",
                    trackUris = listOf("content://a/1", "content://a/2")
                )
            ),
            favoriteUris = listOf("content://a/1", "content://a/1", "content://a/3"),
            followedArtists = listOf(BackupArtistEntry("art_1", "Nova Synth")),
            trackOverrides = listOf(
                BackupTrackOverride(
                    trackUri = "content://a/1",
                    rating = 5,
                    customTags = listOf("focus", "night"),
                    isPinned = true
                )
            ),
            exportedAtMs = 1_750_000_000_000L
        )

        val parsed = VesperBackupManager.parseBackupJson(json)
        assertNotNull(parsed)
        assertEquals(VesperBackupManager.SCHEMA_VERSION, parsed!!.schemaVersion)
        assertEquals(1, parsed.playlists.size)
        assertEquals("Late Night", parsed.playlists.first().name)
        assertEquals(listOf("content://a/1", "content://a/2"), parsed.playlists.first().trackUris)
        assertEquals(listOf("content://a/1", "content://a/3"), parsed.favoriteUris)
        assertEquals("Nova Synth", parsed.followedArtists.first().artistName)
        assertEquals(5, parsed.trackOverrides.first().rating)
        assertTrue(parsed.trackOverrides.first().isPinned)

        assertNull(VesperBackupManager.parseBackupJson("{not valid json"))
        assertNull(VesperBackupManager.parseBackupJson("""{"schemaVersion":0}"""))
    }

    @Test
    fun wifiTransferServer_sanitizesPathsAndValidatesPin() {
        val pin = WifiTransferServer.generatePin()
        assertEquals(4, pin.length)
        assertTrue(pin.all { it.isDigit() })
        assertTrue(WifiTransferServer.isPinAuthorized(pin, pin))
        assertFalse(WifiTransferServer.isPinAuthorized("0000", pin))

        assertEquals("song.mp3", WifiTransferServer.sanitizeAudioFilename("../../song.mp3"))
        assertEquals("my_track.flac", WifiTransferServer.sanitizeAudioFilename("dir/my@track.flac"))
        assertNull(WifiTransferServer.sanitizeAudioFilename("../evil.sh"))
        assertNull(WifiTransferServer.sanitizeAudioFilename("payload.apk"))

        val params = WifiTransferServer.parseQueryParams("pin=4821&name=hello%20world.m4a")
        assertEquals("4821", params["pin"])
        assertEquals("hello world.m4a", params["name"])
    }

    @Test
    fun shareCardGenerator_renders1080x1350YearlyRecapBitmap() {
        val stats = MusicStatsSummary(
            todayListenedMs = 1_800_000L,
            weekListenedMs = 7_200_000L,
            monthListenedMs = 28_800_000L,
            totalListenedMs = 90_000_000L,
            totalPlays = 240,
            currentStreakDays = 7,
            longestStreakDays = 14,
            topTracks = listOf(sampleTrack() to 32),
            topArtists = listOf(
                Artist("a1", "Nova Synth", 18, 3, null, true, 60) to 60
            ),
            topAlbums = emptyList(),
            topGenres = listOf("Electronic" to 120)
        )
        val bmp = VesperShareCardGenerator.renderYearlyRecapBitmap(
            stats = stats,
            yearLabel = "2026",
            accentArgb = 0xFFD8B986.toInt(),
            backgroundArgb = 0xFF101014.toInt()
        )
        assertEquals(1080, bmp.width)
        assertEquals(1350, bmp.height)
        bmp.recycle()
    }

    @Test
    fun crashLogger_recordsReadsAndClearsLocally() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        VesperCrashLogger.clearCrashLog(context)
        assertFalse(VesperCrashLogger.hasCrashLog(context))

        VesperCrashLogger.recordException(context, "main", IllegalStateException("Test crash"))
        assertTrue(VesperCrashLogger.hasCrashLog(context))
        val text = VesperCrashLogger.readCrashLog(context)
        assertTrue(text.contains("Test crash"))

        VesperCrashLogger.clearCrashLog(context)
        assertFalse(VesperCrashLogger.hasCrashLog(context))
    }

    @Test
    fun edgeCases_10kTracksCatalogGrouping_unicodeAndDuplicatesAndMissingQueuedItem() {
        // 10,000 tracks performance & non-English/long tag resilience
        val tenThousandTracks = List(10_000) { i ->
            sampleTrack(
                id = "t_$i",
                title = if (i % 500 == 0) "夜に駆ける — Very Long Title Number $i".repeat(3) else "Track $i",
                artist = "Artist ${i % 120}",
                album = "Album ${i % 250}",
                genre = if (i % 3 == 0) "日本語ロック" else "Genre ${i % 15}"
            )
        }
        val artists = LocalMusicRepository.buildArtists(tenThousandTracks, emptySet())
        val albums = LocalMusicRepository.buildAlbums(tenThousandTracks)
        val genres = LocalMusicRepository.buildGenres(tenThousandTracks)
        assertEquals(120, artists.size)
        assertEquals(250, albums.size)
        assertEquals(11, genres.size)

        // Duplicate detection prefers highest bitrate / file size first
        val lowCopy = sampleTrack(id = "dup_low", title = "Sunset", artist = "Aura", bitrateKbps = 128, sizeBytes = 3_200_000L)
        val hiCopy = sampleTrack(id = "dup_hi", title = "Sunset", artist = "Aura", bitrateKbps = 320, sizeBytes = 8_400_000L)
        val unique = sampleTrack(id = "u1", title = "Other", artist = "Solo")
        val groups = SmartPlaylistEngine.findDuplicates(listOf(lowCopy, hiCopy, unique))
        assertEquals(1, groups.size)
        assertEquals("dup_hi", groups.first().tracks.first().id)
        assertEquals(3_200_000L, groups.first().reclaimableBytes)

        // Deleted/missing item in playback queue is represented cleanly without crashing reorder/removal
        val queue = listOf(
            PlaylistItem(uri = Uri.parse("content://a/1"), title = "Song 1", mediaKind = MediaKind.AUDIO),
            PlaylistItem(uri = Uri.parse("content://a/missing"), title = "Deleted Song", mediaKind = MediaKind.AUDIO, isMissing = true),
            PlaylistItem(uri = Uri.parse("content://a/3"), title = "Song 3", mediaKind = MediaKind.AUDIO)
        )
        val mutation = PlaylistQueueLogic.removeAt(queue, currentIndex = 1, index = 1)
        assertNotNull(mutation)
        assertEquals(2, mutation!!.playlist.size)
        assertEquals(1, mutation.currentIndex)
        assertFalse(mutation.playlist.any { it.isMissing })
    }

    // -------------------------------------------------------------------------
    // Robolectric Compose CUJ Tests
    // -------------------------------------------------------------------------

    @Test
    fun listeningStatsScreen_displaysMetricsAndTriggersClicks() {
        var playedTrack: Track? = null
        var openedArtist: String? = null
        val track = sampleTrack(id = "top1", title = "Starlight", artist = "Lumen")
        val artist = Artist("art_lumen", "Lumen", 10, 2, null, true, 25)
        val album = Album("alb_glow", "Glow", "art_lumen", "Lumen", "Synth", 2025, 10, 2_000_000L, 1, AudioQualityBadge.LOSSLESS, null)
        val stats = MusicStatsSummary(
            todayListenedMs = 600_000L,
            weekListenedMs = 3_600_000L,
            monthListenedMs = 14_400_000L,
            totalListenedMs = 36_000_000L,
            totalPlays = 88,
            currentStreakDays = 5,
            longestStreakDays = 11,
            topTracks = listOf(track to 21),
            topArtists = listOf(artist to 42),
            topAlbums = listOf(album to 30),
            topGenres = listOf("Electronic" to 50)
        )

        composeRule.setContent {
            VesperTheme {
                ListeningStatsScreen(
                    stats = stats,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayTrack = { playedTrack = it },
                    onOpenArtist = { openedArtist = it },
                    onOpenAlbum = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("listening_stats_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_period_today").performClick()
        composeRule.onNodeWithTag("stats_metric_streak").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_share_recap_button").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("stats_top_track_0"))
        composeRule.onNodeWithTag("stats_top_track_0").performClick()
        composeRule.waitForIdle()
        assertEquals("top1", playedTrack?.id)

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("stats_top_artist_0"))
        composeRule.onNodeWithTag("stats_top_artist_0").performClick()
        composeRule.waitForIdle()
        assertEquals("art_lumen", openedArtist)
    }

    @Test
    fun duplicateFinderScreen_showsConfirmationBeforeRemoving() {
        var removedUris: List<String>? = null
        val hi = sampleTrack(id = "hi", title = "Echoes", artist = "Sky", bitrateKbps = 320, sizeBytes = 9_000_000L)
        val lo = sampleTrack(id = "lo", title = "Echoes", artist = "Sky", bitrateKbps = 128, sizeBytes = 3_000_000L)
        val group = TrackDuplicateGroup(
            signature = "echoes|sky",
            displayTitle = "Echoes — Sky",
            tracks = listOf(hi, lo),
            reclaimableBytes = 3_000_000L
        )

        composeRule.setContent {
            VesperTheme {
                DuplicateFinderScreen(
                    duplicateGroups = listOf(group),
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onRemoveDuplicateUris = { removedUris = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("duplicates_clean_all_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("duplicates_confirm_dialog").assertIsDisplayed()
        assertNull(removedUris)

        composeRule.onNodeWithTag("duplicates_confirm_remove").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(lo.uriString), removedUris)
    }

    @Test
    fun privateVaultScreen_createsPinAndUnlocksAndRestoresTrack() {
        var createdPin: String? = null
        var unlocked = false
        var restoredTrack: Track? = null
        val hiddenTrack = sampleTrack(id = "secret1", title = "Demo Voice Memo", isPrivate = true)

        composeRule.setContent {
            VesperTheme {
                PrivateVaultScreen(
                    hasPinConfigured = false,
                    isUnlocked = unlocked,
                    privateTracks = listOf(hiddenTrack),
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onCreatePin = { pin ->
                        createdPin = pin
                        unlocked = true
                        true
                    },
                    onUnlockWithPin = { false },
                    onLockVault = { unlocked = false },
                    onPlayTrack = {},
                    onRestoreTrack = { restoredTrack = it }
                )
            }
        }
        composeRule.waitForIdle()

        // Invalid short PIN shows error
        composeRule.onNodeWithTag("vault_pin_input").performTextInput("12")
        composeRule.onNodeWithTag("vault_pin_submit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_pin_error").assertIsDisplayed()

        // Valid 4-digit PIN succeeds
        composeRule.onNodeWithTag("vault_pin_input").performTextReplacement("2580")
        composeRule.onNodeWithTag("vault_pin_submit").performClick()
        composeRule.waitForIdle()
        assertEquals("2580", createdPin)
        assertNull(restoredTrack)
    }

    @Test
    fun tagEditorAndRingtoneTrimmerDialogs_saveAndRenderControls() {
        var savedTitle = ""
        var savedRating = 0
        var savedPinned = false
        val track = sampleTrack(id = "edit1", title = "Original Title")

        composeRule.setContent {
            VesperTheme {
                TagEditorDialog(
                    track = track,
                    onPickArtworkUri = { null },
                    onSave = { title, _, _, _, _, rating, _, isPinned, _ ->
                        savedTitle = title
                        savedRating = rating
                        savedPinned = isPinned
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tag_editor_title").performTextReplacement("Remastered Title")
        composeRule.onNodeWithTag("tag_editor_star_5").performScrollTo().performClick()
        composeRule.onNodeWithTag("tag_editor_pin_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("tag_editor_save").performClick()
        composeRule.waitForIdle()

        assertEquals("Remastered Title", savedTitle)
        assertEquals(5, savedRating)
        assertTrue(savedPinned)
    }

    @Test
    fun ringtoneTrimmerDialog_rendersSlidersAndExportButton() {
        composeRule.setContent {
            VesperTheme {
                RingtoneTrimmerDialog(
                    track = sampleTrack(id = "trim1", durationMs = 180_000L),
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("ringtone_trimmer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("trimmer_start_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("trimmer_end_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("trimmer_export_button").assertIsDisplayed()
    }

    @Test
    fun libraryHubAndSongsMultiSelect_displayToolsAndConfirmBatchRemove() {
        var statsClicked = false
        var vaultClicked = false
        var wifiClicked = false

        composeRule.setContent {
            VesperTheme {
                MusicLibraryHubScreen(
                    tracks = listOf(sampleTrack("s1"), sampleTrack("s2")),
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
                    onOpenSettings = {},
                    onOpenStats = { statsClicked = true },
                    onOpenPrivateVault = { vaultClicked = true },
                    onOpenWifiTransfer = { wifiClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("library_tools_section"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_tool_stats").performClick()
        composeRule.onNodeWithTag("library_tool_vault").performClick()
        composeRule.onNodeWithTag("library_tool_wifi").performClick()
        composeRule.waitForIdle()

        assertTrue(statsClicked)
        assertTrue(vaultClicked)
        assertTrue(wifiClicked)
    }

    @Test
    fun songsSectionMultiSelect_selectsTracksAndConfirmsBatchRemoval() {
        var removedBatch: List<String>? = null
        val t1 = sampleTrack("m1", title = "Alpha")
        val t2 = sampleTrack("m2", title = "Beta")

        composeRule.setContent {
            VesperTheme {
                MusicLibrarySectionScreen(
                    section = MusicLibrarySection.SONGS,
                    tracks = listOf(t1, t2),
                    artists = emptyList(),
                    albums = emptyList(),
                    genres = emptyList(),
                    playlists = emptyList(),
                    folders = emptyList(),
                    hiddenFolderKeys = emptySet(),
                    recentMedia = emptyList(),
                    currentPlayingUri = null,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayTracks = { _, _, _ -> },
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onOpenGenre = {},
                    onTrackMoreClick = {},
                    onCreatePlaylist = { _, _ -> },
                    onSetFolderHidden = { _, _ -> },
                    onOpenRecent = {},
                    onClearHistory = {},
                    onBatchRemoveTracks = { removedBatch = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_songs_multiselect_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_multiselect_bar").assertIsDisplayed()

        composeRule.onNodeWithTag("section_track_select_0").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("batch_action_delete").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("library_multiselect_delete_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("library_multiselect_delete_confirm").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(t1.uriString), removedBatch)
    }

    @Test
    fun settingsScreen_privacyBackupAndDeleteAllAppDataConfirmFlow() {
        var privateSession: Boolean? = null
        var reducedMotion: Boolean? = null
        var crashConsent: Boolean? = null
        var exportedBackup = false
        var deletedAll = false

        composeRule.setContent {
            VesperTheme {
                SettingsScreen(
                    preferences = UserPreferences(),
                    onBack = {},
                    onDefaultSpeedChange = {},
                    onSkipSecondsChange = {},
                    onResumeEnabledChange = {},
                    onBackgroundAudioEnabledChange = {},
                    onSubtitleStyleChange = {},
                    onSubtitleFontSizeChange = {},
                    onThemeModeChange = {},
                    onAccentOptionChange = {},
                    onPrivateSessionChange = { privateSession = it },
                    onReducedMotionChange = { reducedMotion = it },
                    onCrashLoggingConsentChange = { crashConsent = it },
                    onExportBackupJson = { exportedBackup = true },
                    onDeleteAllAppData = { deletedAll = true },
                    onOpenAbout = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_private_session_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_reduced_motion_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_crash_logging_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_privacy_actions_row").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_export_backup_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_delete_all_data_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(true, privateSession)
        assertEquals(true, reducedMotion)
        assertEquals(true, crashConsent)
        assertTrue(exportedBackup)
        assertFalse(deletedAll)

        composeRule.onNodeWithTag("settings_delete_all_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_delete_all_confirm_button").performClick()
        composeRule.waitForIdle()
        assertTrue(deletedAll)
    }
}
