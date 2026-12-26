package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.AudioQualityBadge
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryMediaFilter
import com.example.data.LibrarySortOrder
import com.example.data.ListeningEventEntity
import com.example.data.LocalMusicRepository
import com.example.data.M3uPlaylistCodec
import com.example.data.MusicIdGenerator
import com.example.data.SmartPlaylistEngine
import com.example.data.SmartPlaylistRule
import com.example.data.SmartPlaylistRuleType
import com.example.data.UserPreferences
import com.example.data.VesperDatabase
import com.example.playback.MediaKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MusicDataLayerTest {

    private lateinit var context: Context
    private lateinit var database: VesperDatabase
    private lateinit var prefsFlow: MutableStateFlow<UserPreferences>
    private lateinit var repository: LocalMusicRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, VesperDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefsFlow = MutableStateFlow(UserPreferences())
        repository = LocalMusicRepository(
            libraryDao = database.libraryDao(),
            favoriteDao = database.favoriteMediaDao(),
            musicDao = database.musicDao(),
            preferencesFlow = prefsFlow
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `MIGRATION_4_5 upgrades v4 SQLite database without losing existing rows and unlocks v5 music tables`() = runBlocking {
        val dbName = "vesper_migration_4_5_test.db"
        val dbFile: File = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        // Create a real Room v4 schema on disk and populate legacy rows
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.version = 4
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS recent_media (
                uriString TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                mediaKind TEXT NOT NULL,
                lastPositionMs INTEGER NOT NULL,
                durationMs INTEGER NOT NULL,
                lastPlayedAtMs INTEGER NOT NULL,
                isMissing INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS stream_urls (
                url TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                protocol TEXT NOT NULL,
                lastPlayedAtMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS library_folders (
                treeUriString TEXT NOT NULL PRIMARY KEY,
                displayName TEXT NOT NULL,
                addedAtMs INTEGER NOT NULL,
                lastScannedAtMs INTEGER NOT NULL,
                itemCount INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS library_media (
                uriString TEXT NOT NULL PRIMARY KEY,
                folderTreeUri TEXT NOT NULL,
                title TEXT NOT NULL,
                mediaKind TEXT NOT NULL,
                durationMs INTEGER NOT NULL,
                sizeBytes INTEGER NOT NULL,
                dateModifiedMs INTEGER NOT NULL,
                width INTEGER NOT NULL,
                height INTEGER NOT NULL,
                thumbnailPath TEXT
            )
            """.trimIndent()
        )
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_library_media_folderTreeUri ON library_media(folderTreeUri)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_library_media_title ON library_media(title)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS index_library_media_dateModifiedMs ON library_media(dateModifiedMs)")
        sqlite.execSQL(
            """
            CREATE TABLE IF NOT EXISTS favorite_media (
                uriString TEXT NOT NULL PRIMARY KEY,
                title TEXT NOT NULL,
                mediaKind TEXT NOT NULL,
                durationMs INTEGER NOT NULL,
                thumbnailPath TEXT,
                addedAtMs INTEGER NOT NULL
            )
            """.trimIndent()
        )
        sqlite.execSQL(
            "INSERT INTO library_folders VALUES ('storage::Music', 'Music', 1000, 2000, 1)"
        )
        sqlite.execSQL(
            "INSERT INTO library_media VALUES ('content://audio/legacy1', 'storage::Music', 'Legacy Song', 'AUDIO', 210000, 5242880, 3000, 0, 0, NULL)"
        )
        sqlite.execSQL(
            "INSERT INTO favorite_media VALUES ('content://audio/legacy1', 'Legacy Song', 'AUDIO', 210000, NULL, 4000)"
        )
        sqlite.close()

        // Open with Room v6 + MIGRATION_4_5 + MIGRATION_5_6 and verify legacy data + new tables
        val migratedDb = Room.databaseBuilder(context, VesperDatabase::class.java, dbName)
            .openHelperFactory(FrameworkSQLiteOpenHelperFactory())
            .addMigrations(VesperDatabase.MIGRATION_4_5, VesperDatabase.MIGRATION_5_6)
            .allowMainThreadQueries()
            .build()
        try {
            val folders = migratedDb.libraryDao().getAllFolders()
            assertEquals(1, folders.size)
            assertEquals("Music", folders.first().displayName)
            assertFalse(folders.first().isHidden)

            val media = migratedDb.libraryDao().observeAllMedia().first()
            assertEquals(1, media.size)
            assertEquals("Legacy Song", media.first().title)
            assertEquals(0, media.first().playCount)
            assertEquals(1, media.first().discNumber)

            val favs = migratedDb.favoriteMediaDao().observeFavorites().first()
            assertEquals(1, favs.size)

            // Confirm v5 music tables are writable
            migratedDb.musicDao().recordVerificationPlaylistCheck()
            assertEquals(1, migratedDb.musicDao().observePlaylists().first().size)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    private suspend fun com.example.data.MusicDao.recordVerificationPlaylistCheck() {
        upsertPlaylist(
            com.example.data.PlaylistEntity(
                id = "pl::migrated",
                name = "Migrated Mix",
                createdAtMs = 10L,
                updatedAtMs = 10L
            )
        )
    }

    @Test
    fun `LocalMusicRepository groups artists, albums, discs, genres, and honors hidden folders and duration-size filters`() = runBlocking {
        seedSampleLibrary()

        val tracks = repository.tracks.first()
        assertEquals(5, tracks.size)
        assertTrue(tracks.first { it.title == "Midnight Pulse" }.qualityBadge == AudioQualityBadge.HI_RES)

        val artists = repository.artists.first()
        assertEquals(2, artists.size)
        val aurora = artists.first { it.name == "Aurora Waves" }
        assertEquals(3, aurora.trackCount)
        assertEquals(2, aurora.albumCount)

        val albums = repository.albums.first()
        assertEquals(3, albums.size)
        val nightAlbum = albums.first { it.title == "Neon Horizons" }
        assertEquals(2, nightAlbum.discCount)
        assertEquals(AudioQualityBadge.HI_RES, nightAlbum.qualityBadge)

        val albumDetail = repository.observeAlbumDetail(nightAlbum.id).first()
        assertNotNull(albumDetail)
        assertEquals(listOf(1, 2), albumDetail!!.tracksByDisc.keys.toList())
        assertEquals(1, albumDetail.moreByArtist.size)

        val artistDetail = repository.observeArtistDetail(aurora.id).first()
        assertNotNull(artistDetail)
        assertEquals(3, artistDetail!!.topTracks.size)
        assertEquals(1, artistDetail.similarArtists.size) // Both artists share Synthwave genre

        val genreDetail = repository.observeGenreDetail(MusicIdGenerator.genreId("Synthwave")).first()
        assertNotNull(genreDetail)
        assertEquals(4, genreDetail!!.tracks.size)

        // Hide a folder and verify its tracks disappear from audio views
        repository.setFolderHidden("storage::Music/Singles", true)
        assertEquals(4, repository.tracks.first().size)
        repository.setFolderHidden("storage::Music/Singles", false)
        assertEquals(5, repository.tracks.first().size)

        // Filter out short clips (< 60s) and verify short interlude is excluded
        prefsFlow.value = UserPreferences(minAudioDurationSec = 60, minAudioSizeKb = 100)
        val filteredTracks = repository.tracks.first()
        assertEquals(4, filteredTracks.size)
        assertFalse(filteredTracks.any { it.title == "Brief Interlude" })
    }

    @Test
    fun `LocalMusicRepository supports full playlist CRUD, reorder, auto-collage, follow artist, ratings, and play stats`() = runBlocking {
        seedSampleLibrary()

        val plId = repository.createPlaylist(
            name = "Late Night Drive",
            description = "Warm analog synths",
            initialTrackUris = listOf("content://audio/1", "content://audio/2")
        )
        repository.addTracksToPlaylist(plId, listOf("content://audio/3", "content://audio/1")) // Dedupes /1
        var plTracks = repository.observePlaylistTracks(plId).first()
        assertEquals(listOf("content://audio/1", "content://audio/2", "content://audio/3"), plTracks.map { it.uriString })

        // Auto-collage collects distinct artwork paths
        val createdPlaylist = repository.playlists.first().first { it.id == plId }
        assertEquals(listOf("/tmp/art1.jpg", "/tmp/art2.jpg"), createdPlaylist.collageArtworkPaths)

        // Reorder and remove
        repository.reorderPlaylistTracks(plId, listOf("content://audio/3", "content://audio/1", "content://audio/2"))
        plTracks = repository.observePlaylistTracks(plId).first()
        assertEquals(listOf("content://audio/3", "content://audio/1", "content://audio/2"), plTracks.map { it.uriString })

        repository.removeTrackFromPlaylist(plId, "content://audio/1")
        assertEquals(2, repository.observePlaylistTracks(plId).first().size)

        repository.renamePlaylist(plId, "Midnight Cruise", "Updated description")
        assertEquals("Midnight Cruise", repository.playlists.first().first { it.id == plId }.name)

        // Follow artist toggles & sorts followed artists first
        val auroraId = MusicIdGenerator.artistId("Aurora Waves")
        assertTrue(repository.toggleFollowArtist(auroraId, "Aurora Waves"))
        assertTrue(repository.artists.first().first { it.id == auroraId }.isFollowed)
        assertFalse(repository.toggleFollowArtist(auroraId, "Aurora Waves"))

        // Ratings, custom tags, metadata edits, and play recording
        repository.setTrackRating("content://audio/1", 5)
        repository.setTrackCustomTags("content://audio/1", listOf("night", "workout"))
        repository.recordTrackPlay(
            trackUri = "content://audio/1",
            title = "Midnight Pulse",
            artistName = "Aurora Waves",
            albumName = "Neon Horizons",
            genreName = "Synthwave",
            durationPlayedMs = 240_000L
        )
        val updatedTrack = repository.tracks.first().first { it.uriString == "content://audio/1" }
        assertEquals(5, updatedTrack.rating)
        assertEquals(listOf("night", "workout"), updatedTrack.customTags)
        assertEquals(11, updatedTrack.playCount) // 10 initial + 1 recorded

        // Delete playlist cascades cleanly
        repository.deletePlaylist(plId)
        assertFalse(repository.playlists.first().any { it.id == plId })
    }

    @Test
    fun `SmartPlaylistEngine evaluates smart rules, discovery mixes, duplicates, stats streaks, and fuzzy search`() = runBlocking {
        seedSampleLibrary()
        val tracks = repository.tracks.first()
        val artists = repository.artists.first()
        val albums = repository.albums.first()
        val playlists = repository.playlists.first()
        val genres = repository.genres.first()

        // Smart rule: Most played
        val mostPlayed = SmartPlaylistEngine.evaluateRule(
            SmartPlaylistRule(SmartPlaylistRuleType.MOST_PLAYED, minNumber = 2, limit = 10),
            tracks
        )
        assertEquals("Midnight Pulse", mostPlayed.first().title)

        // Smart rule: Year range
        val modern = SmartPlaylistEngine.evaluateRule(
            SmartPlaylistRule(SmartPlaylistRuleType.BY_YEAR_RANGE, minNumber = 2024, maxNumber = 2026),
            tracks
        )
        assertTrue(modern.all { it.year in 2024..2026 })

        // Play Similar prioritizes same artist & genre
        val seed = tracks.first { it.uriString == "content://audio/1" }
        val similar = SmartPlaylistEngine.buildSimilarTracks(seed, tracks, limit = 3)
        assertEquals(3, similar.size)
        assertEquals("Aurora Waves", similar.first().artistName)

        // Daily Mix & Mood Mixes
        val daily = SmartPlaylistEngine.buildDailyMix(tracks, daySeed = 42L, limit = 4)
        assertNotNull(daily)
        assertEquals(4, daily!!.tracks.size)
        val moods = SmartPlaylistEngine.buildMoodMixes(tracks)
        assertTrue(moods.any { it.title.contains("Synthwave") })

        // Duplicate Finder catches matching title/artist/duration
        val dupTrack = seed.copy(id = "content://audio/dup", uriString = "content://audio/dup", bitrateKbps = 128, sizeBytes = 4_000_000L)
        val dupGroups = SmartPlaylistEngine.findDuplicates(tracks + dupTrack)
        assertEquals(1, dupGroups.size)
        assertEquals(4_000_000L, dupGroups.first().reclaimableBytes)

        // Stats & consecutive 3-day listening streak
        val dayMs = 24L * 60L * 60L * 1000L
        val nowMs = 1_760_000_000_000L
        val auroraId = MusicIdGenerator.artistId("Aurora Waves")
        val neonAlbumId = MusicIdGenerator.albumId("Neon Horizons", "Aurora Waves")
        val events = listOf(
            ListeningEventEntity(
                id = 1,
                trackUri = "content://audio/1",
                trackTitle = "Midnight Pulse",
                artistId = auroraId,
                artistName = "Aurora Waves",
                albumId = neonAlbumId,
                albumName = "Neon Horizons",
                genreName = "Synthwave",
                playedAtMs = nowMs - 2 * dayMs,
                listenedMs = 240_000L
            ),
            ListeningEventEntity(
                id = 2,
                trackUri = "content://audio/2",
                trackTitle = "Solar Drift",
                artistId = auroraId,
                artistName = "Aurora Waves",
                albumId = neonAlbumId,
                albumName = "Neon Horizons",
                genreName = "Synthwave",
                playedAtMs = nowMs - 1 * dayMs,
                listenedMs = 200_000L
            ),
            ListeningEventEntity(
                id = 3,
                trackUri = "content://audio/1",
                trackTitle = "Midnight Pulse",
                artistId = auroraId,
                artistName = "Aurora Waves",
                albumId = neonAlbumId,
                albumName = "Neon Horizons",
                genreName = "Synthwave",
                playedAtMs = nowMs - 1_000L,
                listenedMs = 240_000L
            )
        )
        val stats = SmartPlaylistEngine.computeStats(events, tracks, artists, albums, nowMs = nowMs)
        assertEquals(3, stats.currentStreakDays)
        assertEquals(3, stats.longestStreakDays)
        assertEquals(680_000L, stats.totalListenedMs)
        assertEquals("Midnight Pulse", stats.topTracks.first().first.title)

        // Fuzzy Search tolerates a typo ("Midnght Pulze" -> "Midnight Pulse")
        val search = SmartPlaylistEngine.search(
            query = "Midnght Pulze",
            tracks = tracks,
            artists = artists,
            albums = albums,
            playlists = playlists,
            genres = genres
        )
        assertEquals("Midnight Pulse", search.topTrack?.title)
    }

    @Test
    fun `M3uPlaylistCodec exports and re-imports tracks by URI and filename fallback and PLAY_COUNT_DESC sorts correctly`() = runBlocking {
        seedSampleLibrary()
        val tracks = repository.tracks.first()

        val exported = M3uPlaylistCodec.exportToM3u("Studio Mix", tracks.take(2))
        assertTrue(exported.startsWith("#EXTM3U"))
        assertTrue(exported.contains("#PLAYLIST:Studio Mix"))

        // Round-trip exact URI import
        val (_, parsedExact) = repository.importPlaylistFromM3u(exported, fallbackName = "Fallback")
        assertEquals("Studio Mix", parsedExact.name)
        assertEquals(2, parsedExact.matchedTrackUris.size)
        assertTrue(parsedExact.unmatchedEntries.isEmpty())

        // Fallback matching via #EXTINF title when path differs
        val externalM3u = """
            #EXTM3U
            #PLAYLIST:External Export
            #EXTINF:240,Aurora Waves - Midnight Pulse
            /sdcard/OtherFolder/midnight_pulse_copy.flac
            /sdcard/OtherFolder/nonexistent_track.mp3
        """.trimIndent()
        val parsedFallback = M3uPlaylistCodec.parseM3u(externalM3u, tracks)
        assertEquals(listOf("content://audio/1"), parsedFallback.matchedTrackUris)
        assertEquals(1, parsedFallback.unmatchedEntries.size)

        // Verify LibraryLogic PLAY_COUNT_DESC sort order
        val entities = database.libraryDao().observeAllMedia().first()
        val sortedByPlays = LibraryLogic.filterAndSort(
            items = entities,
            query = "",
            filter = LibraryMediaFilter.AUDIO,
            sortOrder = LibrarySortOrder.PLAY_COUNT_DESC
        )
        assertEquals("Midnight Pulse", sortedByPlays.first().title)
    }

    private suspend fun seedSampleLibrary() {
        val dao = database.libraryDao()
        dao.upsertFolder(LibraryFolderEntity("storage::Music/Albums", "Albums", 1_000L, 2_000L, 4))
        dao.upsertFolder(LibraryFolderEntity("storage::Music/Singles", "Singles", 1_000L, 2_000L, 1))
        dao.upsertMediaItems(
            listOf(
                LibraryMediaEntity(
                    uriString = "content://audio/1",
                    folderTreeUri = "storage::Music/Albums",
                    title = "Midnight Pulse",
                    mediaKind = MediaKind.AUDIO.name,
                    durationMs = 240_000L,
                    sizeBytes = 32_000_000L,
                    dateModifiedMs = 5_000L,
                    thumbnailPath = "/tmp/art1.jpg",
                    artist = "Aurora Waves",
                    album = "Neon Horizons",
                    albumArtist = "Aurora Waves",
                    genre = "Synthwave",
                    year = 2025,
                    trackNumber = 1,
                    discNumber = 1,
                    bitrateKbps = 2116,
                    sampleRateHz = 96_000,
                    mimeType = "audio/flac",
                    playCount = 10,
                    lastPlayedAtMs = 9_000L,
                    dateAddedMs = 5_000L,
                    rating = 5
                ),
                LibraryMediaEntity(
                    uriString = "content://audio/2",
                    folderTreeUri = "storage::Music/Albums",
                    title = "Solar Drift",
                    mediaKind = MediaKind.AUDIO.name,
                    durationMs = 210_000L,
                    sizeBytes = 9_500_000L,
                    dateModifiedMs = 4_000L,
                    thumbnailPath = "/tmp/art1.jpg",
                    artist = "Aurora Waves",
                    album = "Neon Horizons",
                    albumArtist = "Aurora Waves",
                    genre = "Synthwave",
                    year = 2025,
                    trackNumber = 1,
                    discNumber = 2,
                    bitrateKbps = 320,
                    mimeType = "audio/mpeg",
                    playCount = 4,
                    lastPlayedAtMs = 8_000L,
                    dateAddedMs = 4_000L
                ),
                LibraryMediaEntity(
                    uriString = "content://audio/3",
                    folderTreeUri = "storage::Music/Singles",
                    title = "Glass Echo",
                    mediaKind = MediaKind.AUDIO.name,
                    durationMs = 195_000L,
                    sizeBytes = 7_500_000L,
                    dateModifiedMs = 3_000L,
                    thumbnailPath = "/tmp/art2.jpg",
                    artist = "Aurora Waves",
                    album = "Single Sessions",
                    albumArtist = "Aurora Waves",
                    genre = "Synthwave",
                    year = 2024,
                    trackNumber = 1,
                    discNumber = 1,
                    bitrateKbps = 256,
                    mimeType = "audio/mp4",
                    playCount = 2,
                    lastPlayedAtMs = 7_000L,
                    dateAddedMs = 3_000L
                ),
                LibraryMediaEntity(
                    uriString = "content://audio/4",
                    folderTreeUri = "storage::Music/Albums",
                    title = "Velvet Skyline",
                    mediaKind = MediaKind.AUDIO.name,
                    durationMs = 260_000L,
                    sizeBytes = 10_200_000L,
                    dateModifiedMs = 6_000L,
                    thumbnailPath = "/tmp/art3.jpg",
                    artist = "Kairo Noir",
                    album = "After Hours",
                    albumArtist = "Kairo Noir",
                    genre = "Synthwave",
                    year = 2023,
                    trackNumber = 2,
                    discNumber = 1,
                    bitrateKbps = 320,
                    mimeType = "audio/mpeg",
                    playCount = 6,
                    lastPlayedAtMs = 8_500L,
                    dateAddedMs = 6_000L
                ),
                LibraryMediaEntity(
                    uriString = "content://audio/5",
                    folderTreeUri = "storage::Music/Albums",
                    title = "Brief Interlude",
                    mediaKind = MediaKind.AUDIO.name,
                    durationMs = 22_000L,
                    sizeBytes = 420_000L,
                    dateModifiedMs = 2_000L,
                    artist = "Kairo Noir",
                    album = "After Hours",
                    albumArtist = "Kairo Noir",
                    genre = "Ambient",
                    year = 2023,
                    trackNumber = 1,
                    discNumber = 1,
                    bitrateKbps = 192,
                    mimeType = "audio/mpeg",
                    playCount = 0,
                    dateAddedMs = 2_000L
                ),
                // Video entry must be ignored by MusicRepository
                LibraryMediaEntity(
                    uriString = "content://video/1",
                    folderTreeUri = "storage::Music/Albums",
                    title = "Concert 4K.mp4",
                    mediaKind = MediaKind.VIDEO.name,
                    durationMs = 600_000L,
                    sizeBytes = 500_000_000L,
                    dateModifiedMs = 7_000L,
                    width = 3840,
                    height = 2160
                )
            )
        )
    }
}
