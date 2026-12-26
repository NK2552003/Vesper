package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.LibraryFolderEntity
import com.example.data.LibraryLogic
import com.example.data.LibraryMediaEntity
import com.example.data.LibraryMediaFilter
import com.example.data.LibrarySortOrder
import com.example.data.VesperDatabase
import com.example.playback.MediaKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LibraryFeatureTest {

    private lateinit var database: VesperDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            VesperDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `filterAndSort supports search query, media kind filter, and all sort orders`() {
        val items = listOf(
            LibraryMediaEntity(
                uriString = "u1",
                folderTreeUri = "f1",
                title = "Canyon 8K",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 90_000L,
                sizeBytes = 900_000_000L,
                dateModifiedMs = 1_000L
            ),
            LibraryMediaEntity(
                uriString = "u2",
                folderTreeUri = "f1",
                title = "Ambient Suite",
                mediaKind = MediaKind.AUDIO.name,
                durationMs = 300_000L,
                sizeBytes = 40_000_000L,
                dateModifiedMs = 3_000L
            ),
            LibraryMediaEntity(
                uriString = "u3",
                folderTreeUri = "f1",
                title = "Baltic 4K",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 180_000L,
                sizeBytes = 450_000_000L,
                dateModifiedMs = 2_000L
            )
        )

        val asc = LibraryLogic.filterAndSort(items, "", LibraryMediaFilter.ALL, LibrarySortOrder.NAME_ASC)
        assertEquals(listOf("Ambient Suite", "Baltic 4K", "Canyon 8K"), asc.map { it.title })

        val desc = LibraryLogic.filterAndSort(items, "", LibraryMediaFilter.ALL, LibrarySortOrder.NAME_DESC)
        assertEquals(listOf("Canyon 8K", "Baltic 4K", "Ambient Suite"), desc.map { it.title })

        val newest = LibraryLogic.filterAndSort(items, "", LibraryMediaFilter.ALL, LibrarySortOrder.DATE_NEWEST)
        assertEquals(listOf("Ambient Suite", "Baltic 4K", "Canyon 8K"), newest.map { it.title })

        val longest = LibraryLogic.filterAndSort(items, "", LibraryMediaFilter.ALL, LibrarySortOrder.DURATION_DESC)
        assertEquals(listOf("Ambient Suite", "Baltic 4K", "Canyon 8K"), longest.map { it.title })

        val largest = LibraryLogic.filterAndSort(items, "", LibraryMediaFilter.ALL, LibrarySortOrder.SIZE_DESC)
        assertEquals(listOf("Canyon 8K", "Baltic 4K", "Ambient Suite"), largest.map { it.title })

        val videoOnly = LibraryLogic.filterAndSort(items, "4k", LibraryMediaFilter.VIDEO, LibrarySortOrder.NAME_ASC)
        assertEquals(listOf("Baltic 4K"), videoOnly.map { it.title })

        val audioOnly = LibraryLogic.filterAndSort(items, "", LibraryMediaFilter.AUDIO, LibrarySortOrder.NAME_ASC)
        assertEquals(listOf("Ambient Suite"), audioOnly.map { it.title })
    }

    @Test
    fun `filterAndSortForTab filters by Videos-Audio-Folders tabs and quality or duration chips`() {
        val items = listOf(
            LibraryMediaEntity(
                uriString = "u1",
                folderTreeUri = "f_movies",
                title = "Alpine 8K Feature",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 900_000L,
                width = 7680,
                height = 4320
            ),
            LibraryMediaEntity(
                uriString = "u2",
                folderTreeUri = "f_clips",
                title = "City 1080p Clip",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 90_000L,
                width = 1920,
                height = 1080
            ),
            LibraryMediaEntity(
                uriString = "u3",
                folderTreeUri = "f_music",
                title = "Symphony FLAC",
                mediaKind = MediaKind.AUDIO.name,
                durationMs = 420_000L
            )
        )

        val uhdVideos = LibraryLogic.filterAndSortForTab(
            items = items,
            tab = com.example.data.LibraryTab.VIDEOS,
            selectedFolderUri = null,
            query = "",
            qualityFilter = com.example.data.LibraryQualityFilter.ULTRA_HD,
            sortOrder = LibrarySortOrder.NAME_ASC
        )
        assertEquals(listOf("Alpine 8K Feature"), uhdVideos.map { it.title })

        val hdVideos = LibraryLogic.filterAndSortForTab(
            items = items,
            tab = com.example.data.LibraryTab.VIDEOS,
            selectedFolderUri = null,
            query = "",
            qualityFilter = com.example.data.LibraryQualityFilter.HD,
            sortOrder = LibrarySortOrder.NAME_ASC
        )
        assertEquals(listOf("City 1080p Clip"), hdVideos.map { it.title })

        val longAudio = LibraryLogic.filterAndSortForTab(
            items = items,
            tab = com.example.data.LibraryTab.AUDIO,
            selectedFolderUri = null,
            query = "",
            qualityFilter = com.example.data.LibraryQualityFilter.LONG,
            sortOrder = LibrarySortOrder.NAME_ASC
        )
        assertEquals(listOf("Symphony FLAC"), longAudio.map { it.title })

        val folderDrillDown = LibraryLogic.filterAndSortForTab(
            items = items,
            tab = com.example.data.LibraryTab.FOLDERS,
            selectedFolderUri = "f_clips",
            query = "",
            qualityFilter = com.example.data.LibraryQualityFilter.ALL,
            sortOrder = LibrarySortOrder.NAME_ASC
        )
        assertEquals(listOf("City 1080p Clip"), folderDrillDown.map { it.title })
    }

    @Test
    fun `buildFolderGroups organizes nested SAF subfolders folder-wise and drills down cleanly`() {
        val rootTree = "content://com.android.externalstorage.documents/tree/primary%3AMovies"
        val folders = listOf(
            LibraryFolderEntity(
                treeUriString = rootTree,
                displayName = "Movies",
                addedAtMs = 1_000L,
                lastScannedAtMs = 2_000L,
                itemCount = 3
            )
        )
        val items = listOf(
            LibraryMediaEntity(
                uriString = "content://com.android.externalstorage.documents/tree/primary%3AMovies/document/primary%3AMovies%2FAction%2FHeat.mp4",
                folderTreeUri = rootTree,
                title = "Heat.mp4",
                mediaKind = MediaKind.VIDEO.name
            ),
            LibraryMediaEntity(
                uriString = "content://com.android.externalstorage.documents/tree/primary%3AMovies/document/primary%3AMovies%2FSciFi%2FDune.mkv",
                folderTreeUri = rootTree,
                title = "Dune.mkv",
                mediaKind = MediaKind.VIDEO.name
            ),
            LibraryMediaEntity(
                uriString = "content://com.android.externalstorage.documents/tree/primary%3AMovies/document/primary%3AMovies%2FTrailer.mp4",
                folderTreeUri = rootTree,
                title = "Trailer.mp4",
                mediaKind = MediaKind.VIDEO.name
            )
        )

        val groups = LibraryLogic.buildFolderGroups(folders, items)
        assertEquals(listOf("Action", "Movies", "SciFi"), groups.map { it.displayName })

        val sciFiBucket = groups.first { it.displayName == "SciFi" }.bucketKey
        val sciFiItems = LibraryLogic.filterAndSortForTab(
            items = items,
            tab = com.example.data.LibraryTab.FOLDERS,
            selectedFolderUri = sciFiBucket,
            query = "",
            qualityFilter = com.example.data.LibraryQualityFilter.ALL,
            sortOrder = LibrarySortOrder.NAME_ASC
        )
        assertEquals(listOf("Dune.mkv"), sciFiItems.map { it.title })
    }

    @Test
    fun `classifyVideoResolution and formatFileSize return expected labels for 8K, 4K HDR, and HD`() {
        assertEquals("8K", LibraryLogic.classifyVideoResolution(7680, 4320, isHdr = false))
        assertEquals("8K HDR", LibraryLogic.classifyVideoResolution(7680, 4320, isHdr = true))
        assertEquals("4K HDR", LibraryLogic.classifyVideoResolution(3840, 2160, isHdr = true))
        assertEquals("2K", LibraryLogic.classifyVideoResolution(2560, 1440, isHdr = false))
        assertEquals("1080p", LibraryLogic.classifyVideoResolution(1920, 1080, isHdr = false))
        assertEquals("720p", LibraryLogic.classifyVideoResolution(1280, 720, isHdr = false))
        assertEquals("480p", LibraryLogic.classifyVideoResolution(854, 480, isHdr = false))
        assertNull(LibraryLogic.classifyVideoResolution(0, 0, isHdr = false))

        assertEquals("2.00 GB", LibraryLogic.formatFileSize(2L * 1024L * 1024L * 1024L))
        assertEquals("12.5 MB", LibraryLogic.formatFileSize((12.5 * 1024 * 1024).toLong()))
        assertEquals("512 KB", LibraryLogic.formatFileSize(512L * 1024L))
        assertEquals("", LibraryLogic.formatFileSize(0L))
    }

    @Test
    fun `LibraryDao persists folders and indexed media and cleans up on folder removal`() = runBlocking {
        val dao = database.libraryDao()
        val folder = LibraryFolderEntity(
            treeUriString = "content://tree/cinema",
            displayName = "Cinema",
            addedAtMs = 1_000L,
            lastScannedAtMs = 2_000L,
            itemCount = 2
        )
        val media = listOf(
            LibraryMediaEntity(
                uriString = "content://doc/1",
                folderTreeUri = folder.treeUriString,
                title = "Dune 4K",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 9_000_000L,
                sizeBytes = 4_500_000_000L,
                dateModifiedMs = 1_500L,
                width = 3840,
                height = 2160
            ),
            LibraryMediaEntity(
                uriString = "content://doc/2",
                folderTreeUri = folder.treeUriString,
                title = "Arrival 8K",
                mediaKind = MediaKind.VIDEO.name,
                durationMs = 7_000_000L,
                sizeBytes = 8_200_000_000L,
                dateModifiedMs = 1_800L,
                width = 7680,
                height = 4320
            )
        )

        dao.upsertFolder(folder)
        dao.upsertMediaItems(media)

        assertEquals(1, dao.observeFolders().first().size)
        val observedMedia = dao.observeAllMedia().first()
        assertEquals(listOf("Arrival 8K", "Dune 4K"), observedMedia.map { it.title })

        dao.deleteMediaForFolder(folder.treeUriString)
        dao.deleteFolder(folder.treeUriString)

        assertEquals(0, dao.observeFolders().first().size)
        assertEquals(0, dao.observeAllMedia().first().size)
    }

    @Test
    fun `isVoiceNoteOrSystemAudio excludes voice notes, call recordings, and system tones while keeping music and podcasts`() {
        // Excluded voice notes & messaging audio
        org.junit.Assert.assertTrue(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/202651",
                fileName = "PTT-20261224-WA0001.opus",
                durationMs = 14_000L
            )
        )
        org.junit.Assert.assertTrue(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Telegram/Telegram Audio",
                fileName = "audio_2026.ogg",
                durationMs = 22_000L
            )
        )
        org.junit.Assert.assertTrue(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Recordings/Call Recordings",
                fileName = "Call_20261224.m4a",
                durationMs = 120_000L
            )
        )
        org.junit.Assert.assertTrue(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Downloads",
                fileName = "memo.amr",
                durationMs = 45_000L
            )
        )
        org.junit.Assert.assertTrue(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Ringtones",
                fileName = "chime.mp3",
                durationMs = 5_000L,
                isRingtone = true
            )
        )
        org.junit.Assert.assertTrue(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Voice Recorder",
                fileName = "note.m4a",
                durationMs = 90_000L,
                isRecording = true
            )
        )

        // Preserved user music, audiobooks, and podcasts
        org.junit.Assert.assertFalse(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Music/Classical",
                fileName = "Nocturne.flac",
                durationMs = 240_000L
            )
        )
        org.junit.Assert.assertFalse(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Music/Opus",
                fileName = "Intro.opus",
                durationMs = 18_000L
            )
        )
        org.junit.Assert.assertFalse(
            LibraryLogic.isVoiceNoteOrSystemAudio(
                folderPath = "Podcasts/Tech",
                fileName = "Episode_42.mp3",
                durationMs = 3_600_000L
            )
        )
    }

    @Test
    fun `buildFolderTreeLevel groups nested subfolders hierarchically and supports media filter and parent navigation`() {
        val prefix = com.example.data.LibraryRepository.STORAGE_BUCKET_PREFIX
        val waVideoUri = "${prefix}Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Video"
        val waAudioUri = "${prefix}Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Business Audio"
        val moviesUri = "${prefix}Movies/SciFi"
        val folders = listOf(
            LibraryFolderEntity(waVideoUri, "WhatsApp Business Video", 1L, 2L, 1),
            LibraryFolderEntity(waAudioUri, "WhatsApp Business Audio", 1L, 2L, 1),
            LibraryFolderEntity(moviesUri, "SciFi", 1L, 2L, 1)
        )
        val items = listOf(
            LibraryMediaEntity(
                uriString = "content://wa/vid1",
                folderTreeUri = waVideoUri,
                title = "Demo.mp4",
                mediaKind = MediaKind.VIDEO.name
            ),
            LibraryMediaEntity(
                uriString = "content://wa/aud1",
                folderTreeUri = waAudioUri,
                title = "Track.mp3",
                mediaKind = MediaKind.AUDIO.name
            ),
            LibraryMediaEntity(
                uriString = "content://movies/dune",
                folderTreeUri = moviesUri,
                title = "Dune.mkv",
                mediaKind = MediaKind.VIDEO.name
            )
        )

        val rootAll = LibraryLogic.buildFolderTreeLevel(folders, items, parentBucketKey = null, mediaFilter = LibraryMediaFilter.ALL)
        assertEquals(listOf("Movies", "WhatsApp Business"), rootAll.subfolders.map { it.displayName })
        val waNode = rootAll.subfolders.first { it.displayName == "WhatsApp Business" }
        assertEquals(2, waNode.itemCount)
        assertEquals(2, waNode.subfolderCount)

        // Drilling into WhatsApp Business reveals its subfolders
        val waChildren = LibraryLogic.buildFolderTreeLevel(folders, items, parentBucketKey = waNode.bucketKey, mediaFilter = LibraryMediaFilter.ALL)
        assertEquals(listOf("WhatsApp Business Audio", "WhatsApp Business Video"), waChildren.subfolders.map { it.displayName })

        // Videos Only filter hides Audio subfolder
        val waVideosOnly = LibraryLogic.buildFolderTreeLevel(folders, items, parentBucketKey = waNode.bucketKey, mediaFilter = LibraryMediaFilter.VIDEO)
        assertEquals(listOf("WhatsApp Business Video"), waVideosOnly.subfolders.map { it.displayName })

        // Parent back navigation goes WhatsApp Business Video -> WhatsApp Business -> root (null)
        val childKey = waVideosOnly.subfolders.first().bucketKey
        assertEquals(waNode.bucketKey, LibraryLogic.parentTreeBucketKey(childKey))
        assertNull(LibraryLogic.parentTreeBucketKey(waNode.bucketKey))
    }

    @Test
    fun `FavoriteMediaDao toggles and observes Loved media items cleanly`() = runBlocking {
        val repo = com.example.data.FavoriteMediaRepository(database.favoriteMediaDao())
        val added = repo.toggleFavorite("content://song/1", "Nocturne", MediaKind.AUDIO.name, 240_000L)
        org.junit.Assert.assertTrue(added)
        assertEquals(listOf("Nocturne"), repo.favorites.first().map { it.title })

        val removed = repo.toggleFavorite("content://song/1", "Nocturne", MediaKind.AUDIO.name, 240_000L)
        org.junit.Assert.assertFalse(removed)
        assertEquals(0, repo.favorites.first().size)
    }

    @Test
    fun `LyricsEngine parses synced LRC with multi-timestamps, offset, and finds active line index`() {
        val rawLrc = """
            [ti:Moonlight]
            [offset:+500]
            [00:10.00][00:40.00]Chorus line shines
            [00:20.50]Second verse drifts softly
        """.trimIndent()

        val parsed = requireNotNull(
            com.example.playback.LyricsEngine.parseLrc(rawLrc, sourceLabel = "Sidecar .lrc")
        )
        org.junit.Assert.assertTrue(parsed.isSynced)
        assertEquals(3, parsed.lines.size)
        assertEquals(10_500L, parsed.lines[0].timeMs)
        assertEquals("Chorus line shines", parsed.lines[0].text)
        assertEquals(21_000L, parsed.lines[1].timeMs)
        assertEquals(40_500L, parsed.lines[2].timeMs)

        assertEquals(-1, com.example.playback.LyricsEngine.findActiveLineIndex(parsed.lines, 5_000L))
        assertEquals(0, com.example.playback.LyricsEngine.findActiveLineIndex(parsed.lines, 15_000L))
        assertEquals(1, com.example.playback.LyricsEngine.findActiveLineIndex(parsed.lines, 25_000L))
        assertEquals(2, com.example.playback.LyricsEngine.findActiveLineIndex(parsed.lines, 42_000L))
    }
}
