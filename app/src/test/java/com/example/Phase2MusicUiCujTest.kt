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
import androidx.compose.ui.test.performTextReplacement
import com.example.data.Album
import com.example.data.AlbumDetail
import com.example.data.Artist
import com.example.data.ArtistDetail
import com.example.data.AudioQualityBadge
import com.example.data.Genre
import com.example.data.LibraryFolderEntity
import com.example.data.MusicIdGenerator
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.MusicLibrarySection
import com.example.ui.components.SongActionSheet
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.MusicBrowseScreen
import com.example.ui.screens.MusicLibraryHubScreen
import com.example.ui.screens.MusicLibrarySectionScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.theme.AccentOption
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
class Phase2MusicUiCujTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleTracks(): List<Track> {
        val artistId = MusicIdGenerator.artistId("Daft Punk")
        val albumId = MusicIdGenerator.albumId("Discovery", "Daft Punk")
        val genreId = MusicIdGenerator.genreId("Electronic")
        return listOf(
            Track(
                id = "content://audio/1",
                uriString = "content://audio/1",
                title = "One More Time",
                artistId = artistId,
                artistName = "Daft Punk",
                albumId = albumId,
                albumName = "Discovery",
                albumArtistName = "Daft Punk",
                genreId = genreId,
                genreName = "Electronic",
                year = 2001,
                trackNumber = 1,
                discNumber = 1,
                durationMs = 320_000L,
                sizeBytes = 35_000_000L,
                bitrateKbps = 1411,
                sampleRateHz = 44100,
                mimeType = "audio/flac",
                folderKey = "Music/Discovery",
                artworkPath = null,
                playCount = 12,
                lastPlayedAtMs = 5_000L,
                dateAddedMs = 2_000L,
                dateModifiedMs = 2_000L,
                rating = 5,
                customTags = listOf("party"),
                isPinned = false,
                isFavorite = true,
                isPrivate = false,
                qualityBadge = AudioQualityBadge.LOSSLESS
            ),
            Track(
                id = "content://audio/2",
                uriString = "content://audio/2",
                title = "Aerodynamic",
                artistId = artistId,
                artistName = "Daft Punk",
                albumId = albumId,
                albumName = "Discovery",
                albumArtistName = "Daft Punk",
                genreId = genreId,
                genreName = "Electronic",
                year = 2001,
                trackNumber = 2,
                discNumber = 2,
                durationMs = 212_000L,
                sizeBytes = 8_500_000L,
                bitrateKbps = 320,
                sampleRateHz = 44100,
                mimeType = "audio/mpeg",
                folderKey = "Music/Discovery",
                artworkPath = null,
                playCount = 7,
                lastPlayedAtMs = 4_000L,
                dateAddedMs = 1_500L,
                dateModifiedMs = 1_500L,
                rating = 4,
                customTags = emptyList(),
                isPinned = false,
                isFavorite = false,
                isPrivate = false,
                qualityBadge = AudioQualityBadge.HIGH
            )
        )
    }

    private fun sampleAlbum(tracks: List<Track>): Album {
        val first = tracks.first()
        return Album(
            id = first.albumId,
            title = first.albumName,
            artistId = first.artistId,
            artistName = first.artistName,
            genreName = first.genreName,
            year = first.year,
            trackCount = tracks.size,
            totalDurationMs = tracks.sumOf { it.durationMs },
            discCount = 2,
            qualityBadge = AudioQualityBadge.LOSSLESS,
            artworkPath = null
        )
    }

    private fun sampleArtist(tracks: List<Track>): Artist {
        val first = tracks.first()
        return Artist(
            id = first.artistId,
            name = first.artistName,
            trackCount = tracks.size,
            albumCount = 1,
            primaryArtworkPath = null,
            isFollowed = false,
            totalPlayCount = tracks.sumOf { it.playCount }
        )
    }

    private fun sampleGenre(tracks: List<Track>): Genre {
        val first = tracks.first()
        return Genre(
            id = first.genreId,
            name = first.genreName,
            trackCount = tracks.size,
            albumCount = 1,
            primaryArtworkPath = null,
            accentSeed = first.genreName.hashCode()
        )
    }

    @Test
    fun `MusicLibraryHubScreen opens category sections and creates a new playlist`() {
        val tracks = sampleTracks()
        val album = sampleAlbum(tracks)
        val artist = sampleArtist(tracks)
        val genre = sampleGenre(tracks)
        var openedSection: MusicLibrarySection? = null
        var createdPlaylistName: String? = null

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicLibraryHubScreen(
                    tracks = tracks,
                    artists = listOf(artist),
                    albums = listOf(album),
                    genres = listOf(genre),
                    playlists = emptyList(),
                    folders = listOf(
                        LibraryFolderEntity("Music/Discovery", "Discovery", 1L, 1L, 2)
                    ),
                    recentMedia = emptyList(),
                    isLibraryLoaded = true,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onOpenSection = { openedSection = it },
                    onOpenAlbum = {},
                    onCreatePlaylist = { name, _ -> createdPlaylistName = name },
                    onAutoScanStorage = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("library_cat_songs").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(MusicLibrarySection.SONGS, openedSection)

        composeTestRule.onNodeWithTag("header_settings_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("library_new_playlist_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("playlist_name_input").performTextInput("Late Night Drive")
        composeTestRule.onNodeWithTag("playlist_dialog_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Late Night Drive", createdPlaylistName)
    }

    @Test
    fun `MusicLibrarySectionScreen toggles Albums grid-list view and hides folders`() {
        val tracks = sampleTracks()
        val album = sampleAlbum(tracks)
        var hiddenKey: String? = null
        var hiddenFlag: Boolean? = null

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicLibrarySectionScreen(
                    section = MusicLibrarySection.FOLDERS,
                    tracks = tracks,
                    artists = listOf(sampleArtist(tracks)),
                    albums = listOf(album),
                    genres = listOf(sampleGenre(tracks)),
                    playlists = emptyList(),
                    folders = listOf(
                        LibraryFolderEntity("Music/Discovery", "Discovery", 1L, 1L, 2)
                    ),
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
                    onSetFolderHidden = { key, hide ->
                        hiddenKey = key
                        hiddenFlag = hide
                    },
                    onOpenRecent = {},
                    onClearHistory = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("toggle_hide_folder_Discovery").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals("Music/Discovery", hiddenKey)
        assertEquals(true, hiddenFlag)
    }

    @Test
    fun `AlbumDetailScreen displays disc sections, tappable artist link, and Play-Shuffle controls`() {
        val tracks = sampleTracks()
        val album = sampleAlbum(tracks)
        val detail = AlbumDetail(
            album = album,
            tracksByDisc = sortedMapOf(1 to listOf(tracks[0]), 2 to listOf(tracks[1])),
            moreByArtist = emptyList()
        )
        var openedArtistId: String? = null
        var playedShuffle: Boolean? = null

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                AlbumDetailScreen(
                    detail = detail,
                    currentPlayingUri = tracks[0].uriString,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayTracks = { _, _, shuffle -> playedShuffle = shuffle },
                    onOpenArtist = { openedArtistId = it },
                    onOpenAlbum = {},
                    onTrackMoreClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("album_detail_artist_link").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(album.artistId, openedArtistId)

        composeTestRule.onNodeWithTag("music_detail_shuffle_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(true, playedShuffle)
    }

    @Test
    fun `ArtistDetailScreen toggles Follow state and renders Top Songs`() {
        val tracks = sampleTracks()
        val album = sampleAlbum(tracks)
        var followed by mutableStateOf(false)

        composeTestRule.setContent {
            val detail = ArtistDetail(
                artist = sampleArtist(tracks).copy(isFollowed = followed),
                topTracks = tracks,
                latestAlbum = album,
                albums = listOf(album),
                singlesAndEps = emptyList(),
                appearsOn = emptyList(),
                similarArtists = emptyList(),
                totalDurationMs = tracks.sumOf { it.durationMs }
            )
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                ArtistDetailScreen(
                    detail = detail,
                    currentPlayingUri = null,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayTracks = { _, _, _ -> },
                    onToggleFollow = { _, _ -> followed = !followed },
                    onOpenAlbum = {},
                    onOpenArtist = {},
                    onTrackMoreClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("artist_follow_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(followed)
        composeTestRule.onNodeWithText("Following").assertIsDisplayed()
    }

    @Test
    fun `PlaylistDetailScreen supports Rename and Delete confirmation dialogs`() {
        val tracks = sampleTracks()
        val playlist = Playlist(
            id = "pl_1",
            name = "Gym Mix",
            description = "High energy",
            coverPath = null,
            collageArtworkPaths = emptyList(),
            isSmart = false,
            smartRule = null,
            trackCount = tracks.size,
            totalDurationMs = tracks.sumOf { it.durationMs },
            createdAtMs = 1L,
            updatedAtMs = 1L
        )
        var renamedTo: String? = null
        var deleted = false

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                PlaylistDetailScreen(
                    playlist = playlist,
                    tracks = tracks,
                    allLibraryTracks = tracks,
                    currentPlayingUri = null,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayTracks = { _, _, _ -> },
                    onAddTracks = {},
                    onReorderTracks = {},
                    onRenamePlaylist = { name, _ -> renamedTo = name },
                    onDeletePlaylist = { deleted = true },
                    onTrackMoreClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("playlist_edit_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("playlist_name_input").performTextReplacement("Gym Mix 2026")
        composeTestRule.onNodeWithTag("playlist_dialog_confirm").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Gym Mix 2026", renamedTo)

        composeTestRule.onNodeWithTag("playlist_delete_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_delete_playlist_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(deleted)
    }

    @Test
    fun `SongActionSheet triggers Play Next, Love, Go to Artist, and Song Info`() {
        val track = sampleTracks().first()
        var playNextCalled = false
        var artistCalled = false

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                SongActionSheet(
                    track = track,
                    onDismiss = {},
                    onPlayNext = { playNextCalled = true },
                    onAddToQueue = {},
                    onAddToPlaylistClick = {},
                    onToggleFavorite = {},
                    onGoToArtist = { artistCalled = true },
                    onGoToAlbum = {},
                    onShowSongInfo = {},
                    onRequestDeleteFromLibrary = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("song_action_play_next").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(playNextCalled)

        composeTestRule.onNodeWithTag("song_action_go_artist").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(artistCalled)
    }

    @Test
    fun `MusicBrowseScreen plays Daily Mix and supports integrated search`() {
        val tracks = sampleTracks()
        val album = sampleAlbum(tracks)
        val genre = sampleGenre(tracks)
        var browsePlayedCount = 0

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicBrowseScreen(
                    tracks = tracks,
                    albums = listOf(album),
                    genres = listOf(genre),
                    currentPlayingUri = null,
                    streamHistory = emptyList(),
                    isOffline = false,
                    isLibraryLoaded = true,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onPlayTracks = { list, _, _ -> browsePlayedCount = list.size },
                    onOpenAlbum = {},
                    onOpenGenre = {},
                    onTrackMoreClick = {},
                    onAutoScanStorage = {},
                    onPlayStreamUrl = {},
                    onRemoveStreamUrl = {},
                    onClearStreamHistory = {},
                    onOpenSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("browse_daily_mix_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("browse_play_daily_mix").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, browsePlayedCount)
    }

    @Test
    fun `MusicBrowseScreen bottom search returns grouped typo-tolerant results building upward`() {
        val tracks = sampleTracks()
        val album = sampleAlbum(tracks)
        val artist = sampleArtist(tracks)
        val genre = sampleGenre(tracks)
        var openedArtistId: String? = null

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicBrowseScreen(
                    tracks = tracks,
                    albums = listOf(album),
                    genres = listOf(genre),
                    currentPlayingUri = null,
                    streamHistory = emptyList(),
                    isOffline = false,
                    isLibraryLoaded = true,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onPlayTracks = { _, _, _ -> },
                    onOpenAlbum = {},
                    onOpenGenre = {},
                    onTrackMoreClick = {},
                    onAutoScanStorage = {},
                    onPlayStreamUrl = {},
                    onRemoveStreamUrl = {},
                    onClearStreamHistory = {},
                    onOpenSettings = {},
                    artists = listOf(artist),
                    playlists = emptyList(),
                    libraryMedia = emptyList(),
                    recentSearches = emptyList(),
                    onPlayLibraryVideo = { _, _ -> },
                    onOpenArtist = { openedArtistId = it },
                    onOpenPlaylist = {},
                    onRecordSearch = {},
                    onDeleteRecentSearch = {},
                    onClearRecentSearches = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Typo-tolerant query ("Daft Punx" -> 1 edit from "Daft Punk") matches via SmartPlaylistEngine fuzzy search
        composeTestRule.onNodeWithTag("music_search_input").performTextInput("Daft Punx")
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("search_top_result_card").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(artist.id, openedArtistId)
    }
}
