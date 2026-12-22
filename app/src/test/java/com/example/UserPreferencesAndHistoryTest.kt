package com.example

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.MediaHistoryRepository
import com.example.data.StreamHistoryRepository
import com.example.data.UserPreferencesRepository
import com.example.data.VesperDatabase
import com.example.playback.AspectRatioMode
import com.example.playback.MediaKind
import com.example.ui.theme.AccentOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserPreferencesAndHistoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var db: VesperDatabase
    private lateinit var dsScope: CoroutineScope

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VesperDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    }

    @After
    fun tearDown() {
        db.close()
        dsScope.cancel()
    }

    @Test
    fun `UserPreferencesRepository persists all settings and clamps invalid values`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = dsScope,
            produceFile = { File(tempFolder.newFolder(), "vesper_test.preferences_pb") }
        )
        val repo = UserPreferencesRepository(dataStore)

        // Verify defaults
        val initial = repo.preferences.first()
        assertEquals(ThemeMode.DARK, initial.themeMode)
        assertEquals(AccentOption.CHAMPAGNE, initial.accentOption)
        assertEquals(1.0f, initial.defaultSpeed, 0.001f)
        assertEquals(10, initial.skipSeconds)
        assertTrue(initial.resumeEnabled)
        assertTrue(initial.backgroundAudioEnabled)

        // Persist updated settings
        repo.setThemeMode(ThemeMode.LIGHT)
        repo.setAccentOption(AccentOption.EMERALD)
        repo.setDefaultSpeed(1.5f)
        repo.setSkipSeconds(30)
        repo.setResumeEnabled(false)
        repo.setBackgroundAudioEnabled(false)
        repo.setSubtitleStyle(SubtitleStylePreset.HIGH_CONTRAST)
        repo.setSubtitleFontSizeSp(24f)
        repo.setAspectRatioMode(AspectRatioMode.RATIO_16_9)

        val updated = repo.preferences.first()
        assertEquals(ThemeMode.LIGHT, updated.themeMode)
        assertEquals(AccentOption.EMERALD, updated.accentOption)
        assertEquals(1.5f, updated.defaultSpeed, 0.001f)
        assertEquals(30, updated.skipSeconds)
        assertFalse(updated.resumeEnabled)
        assertFalse(updated.backgroundAudioEnabled)
        assertEquals(SubtitleStylePreset.HIGH_CONTRAST, updated.subtitleStyle)
        assertEquals(24f, updated.subtitleFontSizeSp, 0.01f)
        assertEquals(AspectRatioMode.RATIO_16_9, updated.aspectRatioMode)

        // Verify clamping & invalid preset fallback
        repo.setDefaultSpeed(9.9f)
        repo.setSubtitleFontSizeSp(99f)
        repo.setSkipSeconds(999)
        val clamped = repo.preferences.first()
        assertEquals(2.0f, clamped.defaultSpeed, 0.001f)
        assertEquals(32f, clamped.subtitleFontSizeSp, 0.01f)
        assertEquals(10, clamped.skipSeconds)
    }

    @Test
    fun `MediaHistoryRepository saves progress, resets near-end resume, and marks missing files`() = runTest {
        val repo = MediaHistoryRepository(context, db.recentMediaDao())
        val uri = Uri.parse("content://vesper/movie.mkv")

        repo.recordOpened(uri, "Feature.mkv", MediaKind.VIDEO.name, 0L, 120_000L)
        repo.saveProgress(uri, "Feature.mkv", MediaKind.VIDEO.name, 42_000L, 120_000L)
        assertEquals(42_000L, repo.getSavedPositionMs(uri))

        // Near end (within 4s) should resume cleanly from 0
        repo.saveProgress(uri, "Feature.mkv", MediaKind.VIDEO.name, 118_500L, 120_000L)
        assertEquals(0L, repo.getSavedPositionMs(uri))

        // Mark missing & verify persisted flag
        repo.markMissing(uri, isMissing = true)
        val recents = repo.recentMedia.first()
        assertEquals(1, recents.size)
        assertTrue(recents.first().isMissing)

        // Clear all history
        repo.clearHistory()
        assertTrue(repo.recentMedia.first().isEmpty())
    }

    @Test
    fun `StreamHistoryRepository records, deduplicates, removes, and clears stream URLs`() = runTest {
        val repo = StreamHistoryRepository(db.streamUrlDao())
        val hlsUrl = "https://example.com/live/master.m3u8"
        val rtspUrl = "rtsp://10.0.0.5:554/cam"

        repo.recordStream(hlsUrl, "Master Live", "HLS")
        repo.recordStream(rtspUrl, "Studio Cam", "RTSP")
        repo.recordStream(hlsUrl, "Master Live Updated", "HLS")

        val entries = repo.streamHistory.first()
        assertEquals(2, entries.size)
        assertEquals("Master Live Updated", entries.first { it.url == hlsUrl }.title)

        repo.removeStream(rtspUrl)
        assertEquals(1, repo.streamHistory.first().size)

        repo.clearHistory()
        assertTrue(repo.streamHistory.first().isEmpty())
    }
}
