package com.example

import android.net.Uri
import com.example.playback.MediaKind
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.PlaylistItem
import com.example.playback.PlaylistQueueLogic
import com.example.playback.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaylistAndPlaybackLogicTest {

    private fun samplePlaylist(count: Int): List<PlaylistItem> = (0 until count).map { idx ->
        PlaylistItem(
            id = "item_$idx",
            uri = Uri.parse("content://vesper/media/$idx.mp4"),
            title = "Clip $idx",
            mediaKind = MediaKind.VIDEO
        )
    }

    @Test
    fun `reorder moves active item and updates currentIndex accurately`() {
        val list = samplePlaylist(4)
        val result = PlaylistQueueLogic.reorder(list, currentIndex = 1, fromIndex = 1, toIndex = 3)
        assertNotNull(result)
        assertEquals(3, result!!.currentIndex)
        assertEquals(listOf("item_0", "item_2", "item_3", "item_1"), result.playlist.map { it.id })
    }

    @Test
    fun `reorder moves item across currentIndex and shifts index cleanly`() {
        val list = samplePlaylist(4)
        val movedAfter = PlaylistQueueLogic.reorder(list, currentIndex = 2, fromIndex = 0, toIndex = 3)
        assertEquals(1, movedAfter!!.currentIndex)

        val movedBefore = PlaylistQueueLogic.reorder(list, currentIndex = 1, fromIndex = 3, toIndex = 0)
        assertEquals(2, movedBefore!!.currentIndex)
    }

    @Test
    fun `removeAt adjusts active index and signals reload or empty`() {
        val list = samplePlaylist(3)

        // Removing item before current shifts currentIndex down without reloading
        val removedBefore = PlaylistQueueLogic.removeAt(list, currentIndex = 2, index = 0)!!
        assertEquals(1, removedBefore.currentIndex)
        assertFalse(removedBefore.shouldReloadCurrent)
        assertFalse(removedBefore.becameEmpty)

        // Removing active item triggers reload at clamped index
        val removedActive = PlaylistQueueLogic.removeAt(list, currentIndex = 2, index = 2)!!
        assertEquals(1, removedActive.currentIndex)
        assertTrue(removedActive.shouldReloadCurrent)
        assertFalse(removedActive.becameEmpty)

        // Removing last remaining item marks queue empty
        val removedOnly = PlaylistQueueLogic.removeAt(samplePlaylist(1), currentIndex = 0, index = 0)!!
        assertTrue(removedOnly.becameEmpty)
        assertEquals(-1, removedOnly.currentIndex)
    }

    @Test
    fun `computeNextIndex respects repeat OFF, ONE, ALL and shuffle`() {
        // Sequential advance
        assertEquals(1, PlaylistQueueLogic.computeNextIndex(3, 0, false, RepeatMode.OFF, manualTrigger = false))
        assertNull(PlaylistQueueLogic.computeNextIndex(3, 2, false, RepeatMode.OFF, manualTrigger = false))

        // Repeat ALL wraps around
        assertEquals(0, PlaylistQueueLogic.computeNextIndex(3, 2, false, RepeatMode.ALL, manualTrigger = false))
        assertEquals(0, PlaylistQueueLogic.computeNextIndex(1, 0, false, RepeatMode.ALL, manualTrigger = false))

        // Manual next on Repeat ONE at end wraps to 0
        assertEquals(0, PlaylistQueueLogic.computeNextIndex(3, 2, false, RepeatMode.ONE, manualTrigger = true))
        assertNull(PlaylistQueueLogic.computeNextIndex(3, 2, false, RepeatMode.ONE, manualTrigger = false))

        // Shuffle never picks the same index when multiple items exist
        val shuffled = PlaylistQueueLogic.computeNextIndex(
            playlistSize = 4,
            currentIndex = 2,
            isShuffleEnabled = true,
            repeatMode = RepeatMode.OFF,
            manualTrigger = true,
            random = Random(42)
        )
        assertNotNull(shuffled)
        assertNotEquals(2, shuffled)
    }

    @Test
    fun `computePreviousIndex pops shuffle history and wraps under Repeat ALL`() {
        val history = mutableListOf(0, 3)
        assertEquals(3, PlaylistQueueLogic.computePreviousIndex(4, 1, true, RepeatMode.OFF, history))
        assertEquals(listOf(0), history)

        assertEquals(3, PlaylistQueueLogic.computePreviousIndex(4, 0, false, RepeatMode.ALL, mutableListOf()))
        assertNull(PlaylistQueueLogic.computePreviousIndex(4, 0, false, RepeatMode.OFF, mutableListOf()))
    }

    @Test
    fun `resume position resets near end of video and clamps negatives`() {
        assertEquals(45_000L, PlaylistQueueLogic.computeEffectiveResumePositionMs(45_000L, 120_000L))
        assertEquals(0L, PlaylistQueueLogic.computeEffectiveResumePositionMs(118_000L, 120_000L))
        assertEquals(0L, PlaylistQueueLogic.computeEffectiveResumePositionMs(-500L, 120_000L))
    }

    @Test
    fun `seek clamping, speed clamping, and locale-safe formatting handle edge cases`() {
        assertEquals(0L, PlaylistQueueLogic.clampSeekPositionMs(-10_000L, 60_000L))
        assertEquals(60_000L, PlaylistQueueLogic.clampSeekPositionMs(99_000L, 60_000L))
        assertEquals(15_000L, PlaylistQueueLogic.clampSeekPositionMs(15_000L, 0L))

        assertEquals(0.25f, PlaylistQueueLogic.clampSpeed(0.05f), 0.001f)
        assertEquals(2.0f, PlaylistQueueLogic.clampSpeed(4.5f), 0.001f)

        assertEquals("00:00", PlaylistQueueLogic.formatTimecode(-1_000L))
        assertEquals("05:09", PlaylistQueueLogic.formatTimecode(309_000L))
        // Large 26-hour recording edge case
        assertEquals("26:01:05", PlaylistQueueLogic.formatTimecode((26 * 3600L + 65L) * 1000L))

        assertEquals("1", PlaylistQueueLogic.formatSpeedLabel(1.0f))
        assertEquals("1.5", PlaylistQueueLogic.formatSpeedLabel(1.5f))
        assertEquals("0.25", PlaylistQueueLogic.formatSpeedLabel(0.25f))
        assertEquals("2", PlaylistQueueLogic.formatSpeedLabel(2.0f))
    }

    @Test
    fun `stream URL validation and protocol detection reject malformed links`() {
        assertTrue(PlaylistQueueLogic.isValidNetworkStreamUrl("https://stream.example.com/live/index.m3u8"))
        assertTrue(PlaylistQueueLogic.isValidNetworkStreamUrl("rtsp://192.168.1.10:554/stream1"))
        assertTrue(PlaylistQueueLogic.isValidNetworkStreamUrl("http://cdn.example.org/video.mp4"))

        assertFalse(PlaylistQueueLogic.isValidNetworkStreamUrl("ftp://example.com/movie.mp4"))
        assertFalse(PlaylistQueueLogic.isValidNetworkStreamUrl("https://"))
        assertFalse(PlaylistQueueLogic.isValidNetworkStreamUrl("https://bad url.com/a.m3u8"))
        assertFalse(PlaylistQueueLogic.isValidNetworkStreamUrl("not-a-url"))

        assertEquals("HLS", PlaylistQueueLogic.detectStreamProtocol("https://demo.org/master.m3u8?token=1"))
        assertEquals("RTSP", PlaylistQueueLogic.detectStreamProtocol("rtsp://cam.local/live"))
        assertEquals("HTTPS", PlaylistQueueLogic.detectStreamProtocol("https://demo.org/clip.mp4"))
        assertEquals("HTTP", PlaylistQueueLogic.detectStreamProtocol("http://demo.org/clip.mp4"))
    }

    @Test
    fun `PlaybackSnapshot derived transport flags reflect muted and error states`() {
        val snap = PlaybackSnapshot(
            mediaUri = Uri.parse("content://vesper/1.mp4"),
            status = PlaybackStatus.READY,
            durationMs = 60_000L,
            volume = 0.8f,
            isMuted = true,
            playlist = samplePlaylist(2),
            currentIndex = 0
        )
        assertTrue(snap.hasMedia)
        assertTrue(snap.canSeek)
        assertTrue(snap.canSkipNext)
        assertFalse(snap.canSkipPrevious)
        assertEquals(0f, snap.effectiveVolume, 0.001f)

        val errored = snap.copy(status = PlaybackStatus.ERROR)
        assertFalse(errored.canSeek)

        val live = snap.copy(isLiveStream = true, isSeekable = false, durationMs = 0L)
        assertFalse(live.canSeek)
    }

    @Test
    fun `accumulateSkipPosition chains rapid double-tap skips and clamps bounds`() {
        val duration = 120_000L
        // First tap at 30s -> 40s
        val first = PlaylistQueueLogic.accumulateSkipPosition(
            currentPlayerPositionMs = 30_000L,
            pendingSeekTargetMs = null,
            pendingSeekExpiresAtMs = 0L,
            nowMs = 1_000L,
            deltaMs = 10_000L,
            durationMs = duration
        )
        assertEquals(40_000L, first)

        // Rapid second tap before player seeks -> accumulates from 40s to 50s
        val second = PlaylistQueueLogic.accumulateSkipPosition(
            currentPlayerPositionMs = 30_000L,
            pendingSeekTargetMs = first,
            pendingSeekExpiresAtMs = 2_400L,
            nowMs = 1_300L,
            deltaMs = 10_000L,
            durationMs = duration
        )
        assertEquals(50_000L, second)

        // Rapid third tap -> accumulates to 60s
        val third = PlaylistQueueLogic.accumulateSkipPosition(
            currentPlayerPositionMs = 30_000L,
            pendingSeekTargetMs = second,
            pendingSeekExpiresAtMs = 2_700L,
            nowMs = 1_600L,
            deltaMs = 10_000L,
            durationMs = duration
        )
        assertEquals(60_000L, third)

        // Clamps to duration and 0
        val clampedHigh = PlaylistQueueLogic.accumulateSkipPosition(
            currentPlayerPositionMs = 115_000L,
            pendingSeekTargetMs = null,
            pendingSeekExpiresAtMs = 0L,
            nowMs = 5_000L,
            deltaMs = 30_000L,
            durationMs = duration
        )
        assertEquals(duration, clampedHigh)

        val clampedLow = PlaylistQueueLogic.accumulateSkipPosition(
            currentPlayerPositionMs = 5_000L,
            pendingSeekTargetMs = null,
            pendingSeekExpiresAtMs = 0L,
            nowMs = 5_000L,
            deltaMs = -10_000L,
            durationMs = duration
        )
        assertEquals(0L, clampedLow)
    }

    @Test
    fun `resolveEffectivePositionMs suppresses post-seek snap-back until player catches up or lock expires`() {
        // Player still reporting old position (10s) right after user sought to 45s -> holds 45s
        assertEquals(
            45_000L,
            PlaylistQueueLogic.resolveEffectivePositionMs(
                playerPositionMs = 10_000L,
                pendingSeekTargetMs = 45_000L,
                pendingSeekExpiresAtMs = 2_000L,
                nowMs = 1_200L
            )
        )

        // Player arrives within tolerance (45.2s) -> adopts actual player position smoothly
        assertEquals(
            45_200L,
            PlaylistQueueLogic.resolveEffectivePositionMs(
                playerPositionMs = 45_200L,
                pendingSeekTargetMs = 45_000L,
                pendingSeekExpiresAtMs = 2_000L,
                nowMs = 1_400L
            )
        )

        // Lock window expired -> falls back to player position
        assertEquals(
            43_000L,
            PlaylistQueueLogic.resolveEffectivePositionMs(
                playerPositionMs = 43_000L,
                pendingSeekTargetMs = 45_000L,
                pendingSeekExpiresAtMs = 2_000L,
                nowMs = 2_500L
            )
        )
    }

    @Test
    fun `isExpiredHttpStatusCode identifies expired or revoked stream responses`() {
        assertTrue(PlaylistQueueLogic.isExpiredHttpStatusCode(401))
        assertTrue(PlaylistQueueLogic.isExpiredHttpStatusCode(403))
        assertTrue(PlaylistQueueLogic.isExpiredHttpStatusCode(404))
        assertTrue(PlaylistQueueLogic.isExpiredHttpStatusCode(410))
        assertFalse(PlaylistQueueLogic.isExpiredHttpStatusCode(200))
        assertFalse(PlaylistQueueLogic.isExpiredHttpStatusCode(500))
        assertFalse(PlaylistQueueLogic.isExpiredHttpStatusCode(503))
    }
}
