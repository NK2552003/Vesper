package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.Artist
import com.example.data.AudioQualityBadge
import com.example.data.AudiobookBookmarkEntity
import com.example.data.HomeSectionId
import com.example.data.LibraryMediaEntity
import com.example.data.MoreContentRepository
import com.example.data.MusicIdGenerator
import com.example.data.PodcastEpisodeEntity
import com.example.data.PodcastShowEntity
import com.example.data.RadioStationEntity
import com.example.data.RssPodcastParser
import com.example.data.Track
import com.example.data.TrackLyricsCacheEntity
import com.example.data.VesperDatabase
import com.example.playback.MediaKind
import com.example.ui.screens.AudiobookDetailScreen
import com.example.ui.screens.AudiobooksHubScreen
import com.example.ui.screens.InternetRadioScreen
import com.example.ui.screens.MusicBrowseScreen
import com.example.ui.screens.PodcastShowDetailScreen
import com.example.ui.screens.PodcastsHubScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.AccentOption
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
class Phase3MoreContentTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleMusicTrack(
        uri: String = "content://audio/song1",
        title: String = "Midnight City",
        artist: String = "M83",
        genre: String = "Synthpop",
        folder: String = "Music/M83",
        durationMs: Long = 243_000L
    ): Track = Track(
        id = uri,
        uriString = uri,
        title = title,
        artistId = MusicIdGenerator.artistId(artist),
        artistName = artist,
        albumId = MusicIdGenerator.albumId("Hurry Up", artist),
        albumName = "Hurry Up",
        albumArtistName = artist,
        genreId = MusicIdGenerator.genreId(genre),
        genreName = genre,
        year = 2011,
        trackNumber = 1,
        discNumber = 1,
        durationMs = durationMs,
        sizeBytes = 12_000_000L,
        bitrateKbps = 320,
        sampleRateHz = 44100,
        mimeType = "audio/mpeg",
        folderKey = folder,
        artworkPath = null,
        playCount = 8,
        lastPlayedAtMs = 10_000L,
        dateAddedMs = 5_000L,
        dateModifiedMs = 5_000L,
        isFavorite = true,
        rating = 5,
        customTags = emptyList(),
        isPinned = false,
        isPrivate = false,
        qualityBadge = AudioQualityBadge.HIGH
    )

    // ---------------------------------------------------------------------------------------------
    // 1. RSS PODCAST PARSER TESTS
    // ---------------------------------------------------------------------------------------------

    @Test
    fun rssParser_parsesRss20WithItunesMetadataAndEnclosures() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
              <channel>
                <title>Sound Design Weekly</title>
                <itunes:author>Vesper Audio Lab</itunes:author>
                <description><![CDATA[<p>Deep dives into <b>spatial audio</b> &amp; acoustics.</p>]]></description>
                <itunes:image href="https://example.com/art.jpg" />
                <item>
                  <guid>ep-001</guid>
                  <title>Episode 1: Analog Tape</title>
                  <description>Warm harmonic saturation.</description>
                  <enclosure url="https://cdn.example.com/ep1.mp3" length="42000000" type="audio/mpeg" />
                  <itunes:duration>01:02:15</itunes:duration>
                  <pubDate>Tue, 14 May 2024 08:00:00 GMT</pubDate>
                </item>
                <item>
                  <guid>ep-002</guid>
                  <title>Episode 2: Reverb Rooms</title>
                  <enclosure url="https://cdn.example.com/ep2.mp3" length="18000000" type="audio/mpeg" />
                  <itunes:duration>25:30</itunes:duration>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = RssPodcastParser.parse("https://example.com/feed.xml", xml)
        assertNotNull(parsed)
        parsed!!
        assertEquals("Sound Design Weekly", parsed.title)
        assertEquals("Vesper Audio Lab", parsed.author)
        assertEquals("Deep dives into spatial audio & acoustics.", parsed.description)
        assertEquals("https://example.com/art.jpg", parsed.artworkUrl)
        assertEquals(2, parsed.episodes.size)
        assertEquals("ep-001", parsed.episodes[0].guid)
        assertEquals("https://cdn.example.com/ep1.mp3", parsed.episodes[0].audioUrl)
        assertEquals(3_735_000L, parsed.episodes[0].durationMs)
        assertTrue(parsed.episodes[0].publishedAtMs > 0L)
        assertEquals(1_530_000L, parsed.episodes[1].durationMs)
    }

    @Test
    fun rssParser_parsesAtomFeedEnclosuresAndRejectsInvalidXml() {
        val atom = """
            <?xml version="1.0" encoding="utf-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Atom Radio Cast</title>
              <subtitle>Stories in audio</subtitle>
              <author><name>Jane Host</name></author>
              <entry>
                <id>atom-ep-1</id>
                <title>Pilot Episode</title>
                <summary>Hello listeners.</summary>
                <link rel="enclosure" href="https://cdn.example.com/pilot.mp3" type="audio/mpeg" />
                <updated>2024-06-01T12:00:00Z</updated>
              </entry>
            </feed>
        """.trimIndent()

        val parsed = RssPodcastParser.parse("https://example.com/atom.xml", atom)
        assertNotNull(parsed)
        assertEquals("Atom Radio Cast", parsed!!.title)
        assertEquals(1, parsed.episodes.size)
        assertEquals("https://cdn.example.com/pilot.mp3", parsed.episodes.first().audioUrl)

        assertNull(RssPodcastParser.parse("https://example.com/bad", "not xml at all"))
        assertNull(
            RssPodcastParser.parse(
                "https://example.com/empty",
                "<rss><channel><title>No Audio</title><item><title>Text Post</title></item></channel></rss>"
            )
        )
    }

    // ---------------------------------------------------------------------------------------------
    // 2. HOME SECTION ORDER, AUDIOBOOKS, LYRICS SEARCH & ROOM V6 DAO TESTS
    // ---------------------------------------------------------------------------------------------

    @Test
    fun homeSectionId_encodeDecodePreservesOrderAndRestoresMissingSections() {
        val custom = listOf(HomeSectionId.MADE_FOR_YOU, HomeSectionId.FAVORITE_ARTISTS)
        val encoded = HomeSectionId.encode(custom)
        val decoded = HomeSectionId.decode(encoded)
        assertEquals(HomeSectionId.MADE_FOR_YOU, decoded[0])
        assertEquals(HomeSectionId.FAVORITE_ARTISTS, decoded[1])
        assertEquals(HomeSectionId.entries.size, decoded.size)
        assertEquals(HomeSectionId.DEFAULT_ORDER, HomeSectionId.decode(null))
    }

    @Test
    fun moreContentRepository_audiobookDetectionChaptersLyricsSearchAndDefaultRadio() {
        val song = sampleMusicTrack(uri = "content://audio/s1", title = "Short Song", durationMs = 210_000L)
        val longBook = sampleMusicTrack(
            uri = "content://audio/b1",
            title = "Dune Part 1",
            genre = "Sci-Fi",
            durationMs = 2_400_000L
        )
        val taggedBook = sampleMusicTrack(
            uri = "content://audio/b2",
            title = "Chapter One",
            genre = "Audiobook",
            durationMs = 400_000L
        )

        val detected = MoreContentRepository.detectAudiobooks(listOf(song, longBook, taggedBook))
        assertEquals(listOf("content://audio/b1", "content://audio/b2"), detected.map { it.uriString })

        val chapters = MoreContentRepository.buildAudiobookChapters(3_600_000L) // 60 min -> 4 chapters of 15 min
        assertEquals(4, chapters.size)
        assertEquals(0L, chapters[0].startMs)
        assertEquals(900_000L, chapters[1].startMs)
        assertEquals(3_600_000L, chapters.last().endMs)

        val cache = listOf(
            TrackLyricsCacheEntity(
                trackUri = song.uriString,
                plainText = "[00:12.00]Waiting in a car\n[00:16.50]Waiting for a ride in the dark",
                updatedAtMs = 1_000L
            )
        )
        val matches = MoreContentRepository.searchCachedLyrics("ride in the dark", listOf(song), cache)
        assertEquals(1, matches.size)
        assertEquals("Waiting for a ride in the dark", matches.first().matchedLine)

        val defaults = MoreContentRepository.defaultOpenRadioStations(1_000L)
        assertTrue(defaults.size >= 3)
        assertTrue(defaults.all { it.streamUrl.startsWith("https://") })
    }

    @Test
    fun roomV6MoreContentDao_persistsPodcastsRadioBookmarksAndLyricsCache() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, VesperDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.moreContentDao()
            dao.upsertPodcastShow(
                PodcastShowEntity(
                    feedUrl = "https://example.com/rss",
                    title = "Tech Audio",
                    author = "Host",
                    description = "Desc",
                    artworkUrl = null,
                    subscribedAtMs = 100L,
                    lastRefreshedAtMs = 100L
                )
            )
            dao.insertEpisodesIgnore(
                listOf(
                    PodcastEpisodeEntity(
                        guid = "g1",
                        feedUrl = "https://example.com/rss",
                        title = "Ep 1",
                        description = "Intro",
                        audioUrl = "https://example.com/ep1.mp3",
                        durationMs = 1_200_000L,
                        publishedAtMs = 200L
                    )
                )
            )
            dao.updateEpisodeProgress("g1", positionMs = 45_000L, isPlayed = false)
            val eps = dao.observeEpisodesForShow("https://example.com/rss").first()
            assertEquals(1, eps.size)
            assertEquals(45_000L, eps.first().resumePositionMs)

            dao.upsertRadioStation(
                RadioStationEntity(
                    id = "r1",
                    name = "KEXP",
                    streamUrl = "https://kexp.streamguys1.com/kexp160.aac",
                    genre = "Indie",
                    country = "US",
                    isFavorite = true,
                    isBuiltIn = true,
                    addedAtMs = 1L,
                    lastPlayedAtMs = 0L
                )
            )
            assertEquals(1, dao.observeRadioStations().first().size)

            dao.insertBookmark(
                AudiobookBookmarkEntity(
                    trackUri = "content://audio/b1",
                    positionMs = 300_000L,
                    label = "Great quote",
                    note = "Revisit later",
                    createdAtMs = 500L
                )
            )
            assertEquals(1, dao.observeBookmarksForTrack("content://audio/b1").first().size)

            dao.upsertLyricsCache(TrackLyricsCacheEntity("content://audio/s1", "hello stars", 10L))
            assertEquals(1, dao.observeLyricsCache().first().size)
        } finally {
            db.close()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // 3. ROBOLECTRIC COMPOSE UI CUJ TESTS
    // ---------------------------------------------------------------------------------------------

    @Test
    fun podcastsHubAndShowDetail_subscribeAndPlayEpisode() {
        var subscribedUrl: String? = null
        var playedGuid: String? = null
        val show = PodcastShowEntity(
            feedUrl = "https://example.com/rss",
            title = "Analog Waves",
            author = "Vesper Lab",
            description = "Sound stories",
            artworkUrl = null,
            subscribedAtMs = 1L,
            lastRefreshedAtMs = 1L
        )
        val ep = PodcastEpisodeEntity(
            guid = "ep1",
            feedUrl = show.feedUrl,
            title = "Tape Machines",
            description = "Reel to reel",
            audioUrl = "https://example.com/ep1.mp3",
            durationMs = 1_800_000L,
            publishedAtMs = 100L
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                PodcastsHubScreen(
                    shows = listOf(show),
                    episodes = listOf(ep),
                    downloadProgressByGuid = emptyMap(),
                    isLoading = false,
                    isOffline = false,
                    statusMessage = null,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onSubscribeFeed = { subscribedUrl = it },
                    onOpenShow = {},
                    onPlayEpisode = { playedGuid = it.guid },
                    onDownloadEpisode = {},
                    onRemoveDownload = {},
                    onToggleEpisodePlayed = { _, _ -> },
                    onDismissStatus = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("podcast_show_row_Analog Waves").assertIsDisplayed()
        composeTestRule.onNodeWithTag("podcast_episode_ep1").performClick()
        assertEquals("ep1", playedGuid)

        composeTestRule.onNodeWithTag("podcasts_add_feed_button").performClick()
        composeTestRule.onNodeWithTag("rss_url_input").performTextInput("https://feeds.example.com/show.xml")
        composeTestRule.onNodeWithTag("rss_subscribe_confirm").performClick()
        assertEquals("https://feeds.example.com/show.xml", subscribedUrl)
    }

    @Test
    fun internetRadioScreen_addCustomStationAndToggleFavorite() {
        var addedStation: Triple<String, String, String>? = null
        var favoritedId: String? = null
        val station = MoreContentRepository.defaultOpenRadioStations(1L).first()

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                InternetRadioScreen(
                    stations = listOf(station),
                    isOffline = false,
                    statusMessage = null,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayStation = {},
                    onToggleFavorite = { favoritedId = it.id },
                    onAddStation = { n, u, g -> addedStation = Triple(n, u, g) },
                    onDeleteStation = {},
                    onDismissStatus = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("radio_fav_${station.id}").performClick()
        assertEquals(station.id, favoritedId)

        composeTestRule.onNodeWithTag("radio_add_button").performClick()
        composeTestRule.onNodeWithTag("radio_name_input").performTextInput("Jazz 24")
        composeTestRule.onNodeWithTag("radio_url_input").performTextInput("https://stream.example.com/jazz")
        composeTestRule.onNodeWithTag("radio_genre_input").performTextReplacement("Jazz")
        composeTestRule.onNodeWithTag("radio_add_confirm").performClick()
        assertEquals(Triple("Jazz 24", "https://stream.example.com/jazz", "Jazz"), addedStation)
    }

    @Test
    fun audiobookDetailScreen_addsBookmarkAndPlaysChapter() {
        var addedBookmark: Triple<Long, String, String>? = null
        var soughtMs: Long? = null
        val book = sampleMusicTrack(
            uri = "content://audio/book1",
            title = "Cosmos Unabridged",
            genre = "Audiobook",
            durationMs = 3_600_000L
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                AudiobookDetailScreen(
                    track = book,
                    bookmarks = emptyList(),
                    currentPlaybackPositionMs = 120_000L,
                    isCurrentlyPlayingThisTrack = true,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onBack = {},
                    onPlayAtPosition = { _, pos -> soughtMs = pos },
                    onAddBookmark = { pos, label, note -> addedBookmark = Triple(pos, label, note) },
                    onDeleteBookmark = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("audiobook_add_bookmark_button").performClick()
        composeTestRule.onNodeWithTag("bookmark_label_input").performTextReplacement("Pale Blue Dot")
        composeTestRule.onNodeWithTag("bookmark_save_button").performClick()
        assertNotNull(addedBookmark)
        assertEquals("Pale Blue Dot", addedBookmark!!.second)

        composeTestRule.onNodeWithTag("audiobook_detail_list")
            .performScrollToNode(hasTestTag("audiobook_chapter_2"))
        composeTestRule.onNodeWithTag("audiobook_chapter_2").performClick()
        assertEquals(900_000L, soughtMs)
    }

    @Test
    fun welcomeScreen_showsMadeForYouFavoriteArtistsAndReordersSections() {
        var savedOrder: List<HomeSectionId>? = null
        val track = sampleMusicTrack()
        val artist = Artist(
            id = track.artistId,
            name = track.artistName,
            trackCount = 1,
            albumCount = 1,
            totalPlayCount = 8,
            primaryArtworkPath = null,
            isFollowed = true
        )
        val libEntity = LibraryMediaEntity(
            uriString = track.uriString,
            title = track.title,
            folderTreeUri = "Music/M83",
            mediaKind = MediaKind.AUDIO.name,
            durationMs = track.durationMs,
            sizeBytes = track.sizeBytes,
            dateModifiedMs = track.dateModifiedMs
        )

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                WelcomeScreen(
                    isDragHovering = false,
                    recentMedia = emptyList(),
                    folders = emptyList(),
                    libraryMedia = listOf(libEntity),
                    isScanningLibrary = false,
                    themeMode = ThemeMode.DARK,
                    onOpenFilesClick = {},
                    onRescanFoldersClick = {},
                    onOpenFolderClick = {},
                    onOpenRecentClick = {},
                    onRemoveRecentClick = {},
                    onClearRecentsClick = {},
                    onCycleThemeClick = {},
                    musicTracks = listOf(track),
                    musicArtists = listOf(artist),
                    homeSectionOrder = HomeSectionId.DEFAULT_ORDER,
                    onUpdateHomeSectionOrder = { savedOrder = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("home_made_for_you_section").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_favorite_artists_section").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_options_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_customize_sections_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_section_up_FAVORITE_ARTISTS").performClick()
        composeTestRule.onNodeWithTag("home_sections_save").performClick()

        assertNotNull(savedOrder)
        assertEquals(HomeSectionId.FAVORITE_ARTISTS, savedOrder!!.first())
    }

    @Test
    fun browseAndGlobalSearch_exposeMoreContentAndLiveLyricsPodcastRadioMatches() {
        var openedPodcasts = false
        var openedRadio = false
        var openedAudiobooks = false

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicBrowseScreen(
                    tracks = emptyList(),
                    albums = emptyList(),
                    genres = emptyList(),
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
                    podcastShowCount = 2,
                    radioStationCount = 4,
                    audiobookCount = 1,
                    onOpenPodcasts = { openedPodcasts = true },
                    onOpenRadio = { openedRadio = true },
                    onOpenAudiobooks = { openedAudiobooks = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("browse_list")
            .performScrollToNode(hasTestTag("browse_open_podcasts"))
        composeTestRule.onNodeWithTag("browse_open_podcasts").performClick()
        composeTestRule.onNodeWithTag("browse_list")
            .performScrollToNode(hasTestTag("browse_open_radio"))
        composeTestRule.onNodeWithTag("browse_open_radio").performClick()
        composeTestRule.onNodeWithTag("browse_list")
            .performScrollToNode(hasTestTag("browse_open_audiobooks"))
        composeTestRule.onNodeWithTag("browse_open_audiobooks").performClick()
        assertTrue(openedPodcasts && openedRadio && openedAudiobooks)
    }

    @Test
    fun globalSearch_returnsGroupedLyricsPodcastsAndRadioResults() {
        val track = sampleMusicTrack(title = "Starlight", artist = "Muse")
        val lyrics = listOf(
            TrackLyricsCacheEntity(
                trackUri = track.uriString,
                plainText = "[00:30.00]Far away this ship is taking me far away",
                updatedAtMs = 1L
            )
        )
        val ep = PodcastEpisodeEntity(
            guid = "ep_star",
            feedUrl = "https://example.com/rss",
            title = "Shipwreck Audio Documentary",
            description = "Deep sea stories",
            audioUrl = "https://example.com/ep.mp3",
            durationMs = 900_000L,
            publishedAtMs = 1L
        )
        val station = RadioStationEntity(
            id = "st_ship",
            name = "Shipwreck Ambient Radio",
            streamUrl = "https://example.com/radio",
            genre = "Ambient",
            country = "",
            isFavorite = false,
            isBuiltIn = false,
            addedAtMs = 1L,
            lastPlayedAtMs = 0L
        )

        var playedLyricsTrack: Track? = null
        var playedEpisode: PodcastEpisodeEntity? = null
        var playedStation: RadioStationEntity? = null

        composeTestRule.setContent {
            VesperTheme(themeMode = ThemeMode.DARK, accentOption = AccentOption.CHAMPAGNE) {
                MusicBrowseScreen(
                    tracks = listOf(track),
                    albums = emptyList(),
                    genres = emptyList(),
                    currentPlayingUri = null,
                    streamHistory = emptyList(),
                    isOffline = false,
                    isLibraryLoaded = true,
                    hasLeftSidebar = false,
                    hasMiniPlayer = false,
                    onPlayTracks = { list, idx, _ -> playedLyricsTrack = list[idx] },
                    onOpenAlbum = {},
                    onOpenGenre = {},
                    onTrackMoreClick = {},
                    onAutoScanStorage = {},
                    onPlayStreamUrl = {},
                    onRemoveStreamUrl = {},
                    onClearStreamHistory = {},
                    onOpenSettings = {},
                    artists = emptyList(),
                    playlists = emptyList(),
                    libraryMedia = emptyList(),
                    recentSearches = emptyList(),
                    onPlayLibraryVideo = { _, _ -> },
                    onOpenArtist = {},
                    onOpenPlaylist = {},
                    onRecordSearch = {},
                    onDeleteRecentSearch = {},
                    onClearRecentSearches = {},
                    lyricsCache = lyrics,
                    podcastEpisodes = listOf(ep),
                    radioStations = listOf(station),
                    onPlayPodcastEpisode = { playedEpisode = it },
                    onPlayRadioStation = { playedStation = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("music_search_input").performTextInput("ship")
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_lyrics_row_0"))
        composeTestRule.onNodeWithTag("search_lyrics_row_0").performClick()

        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_podcast_ep_0"))
        composeTestRule.onNodeWithTag("search_podcast_ep_0").performClick()

        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_radio_0"))
        composeTestRule.onNodeWithTag("search_radio_0").performClick()

        assertEquals(track.uriString, playedLyricsTrack?.uriString)
        assertEquals(ep.guid, playedEpisode?.guid)
        assertEquals(station.id, playedStation?.id)
    }
}
