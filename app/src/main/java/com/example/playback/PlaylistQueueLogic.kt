package com.example.playback

import java.util.Locale
import kotlin.math.max
import kotlin.random.Random

/**
 * Pure, deterministic playback, playlist queue, URL validation, and formatting logic.
 * Isolated from Android framework classes so every edge case is directly unit-testable.
 */
object PlaylistQueueLogic {

    const val RESUME_END_THRESHOLD_MS: Long = 4_000L
    const val PREVIOUS_RESTART_THRESHOLD_MS: Long = 3_000L
    const val MIN_SPEED: Float = 0.25f
    const val MAX_SPEED: Float = 2.0f

    data class QueueMutationResult(
        val playlist: List<PlaylistItem>,
        val currentIndex: Int,
        val shouldReloadCurrent: Boolean = false,
        val becameEmpty: Boolean = false
    )

    fun reorder(
        playlist: List<PlaylistItem>,
        currentIndex: Int,
        fromIndex: Int,
        toIndex: Int
    ): QueueMutationResult? {
        if (fromIndex !in playlist.indices || toIndex !in playlist.indices || fromIndex == toIndex) {
            return null
        }
        val mutable = playlist.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)

        val newCurrentIndex = when {
            currentIndex == fromIndex -> toIndex
            fromIndex < currentIndex && toIndex >= currentIndex -> currentIndex - 1
            fromIndex > currentIndex && toIndex <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        return QueueMutationResult(playlist = mutable, currentIndex = newCurrentIndex)
    }

    fun removeAt(
        playlist: List<PlaylistItem>,
        currentIndex: Int,
        index: Int
    ): QueueMutationResult? {
        if (index !in playlist.indices) return null
        val wasCurrent = index == currentIndex
        val mutable = playlist.toMutableList()
        mutable.removeAt(index)

        if (mutable.isEmpty()) {
            return QueueMutationResult(
                playlist = emptyList(),
                currentIndex = -1,
                shouldReloadCurrent = false,
                becameEmpty = true
            )
        }

        val adjustedIndex = when {
            wasCurrent -> index.coerceAtMost(mutable.lastIndex)
            index < currentIndex -> currentIndex - 1
            else -> currentIndex
        }
        return QueueMutationResult(
            playlist = mutable,
            currentIndex = adjustedIndex,
            shouldReloadCurrent = wasCurrent,
            becameEmpty = false
        )
    }

    fun computeNextIndex(
        playlistSize: Int,
        currentIndex: Int,
        isShuffleEnabled: Boolean,
        repeatMode: RepeatMode,
        manualTrigger: Boolean,
        random: Random = Random.Default
    ): Int? {
        if (playlistSize <= 0) return null
        if (playlistSize == 1) {
            return if (repeatMode == RepeatMode.ALL) 0 else null
        }

        if (isShuffleEnabled) {
            val candidates = (0 until playlistSize).filter { it != currentIndex }
            return if (candidates.isEmpty()) null else candidates[random.nextInt(candidates.size)]
        }

        val candidate = currentIndex + 1
        return when {
            candidate in 0 until playlistSize -> candidate
            repeatMode == RepeatMode.ALL -> 0
            manualTrigger && repeatMode == RepeatMode.ONE -> 0
            else -> null
        }
    }

    fun computePreviousIndex(
        playlistSize: Int,
        currentIndex: Int,
        isShuffleEnabled: Boolean,
        repeatMode: RepeatMode,
        shuffleHistory: MutableList<Int>
    ): Int? {
        if (playlistSize <= 0) return null
        return when {
            isShuffleEnabled && shuffleHistory.isNotEmpty() -> {
                shuffleHistory.removeAt(shuffleHistory.lastIndex).coerceIn(0, playlistSize - 1)
            }
            currentIndex > 0 -> currentIndex - 1
            repeatMode == RepeatMode.ALL -> playlistSize - 1
            else -> null
        }
    }

    fun computeEffectiveResumePositionMs(savedPositionMs: Long, durationMs: Long): Long {
        if (savedPositionMs <= 0L) return 0L
        if (durationMs > 0L && savedPositionMs >= (durationMs - RESUME_END_THRESHOLD_MS)) {
            return 0L
        }
        return savedPositionMs.coerceAtLeast(0L)
    }

    const val SKIP_ACCUMULATION_WINDOW_MS: Long = 850L
    const val SEEK_LOCK_WINDOW_MS: Long = 1_200L

    fun clampSeekPositionMs(targetMs: Long, durationMs: Long): Long {
        return if (durationMs > 0L) {
            targetMs.coerceIn(0L, durationMs)
        } else {
            max(0L, targetMs)
        }
    }

    /**
     * Computes the target position for consecutive double-tap / skip button presses.
     * When a pending seek target is still active within [SKIP_ACCUMULATION_WINDOW_MS],
     * new deltas accumulate onto the pending target rather than reading a stale player position.
     */
    fun accumulateSkipPosition(
        currentPlayerPositionMs: Long,
        pendingSeekTargetMs: Long?,
        pendingSeekExpiresAtMs: Long,
        nowMs: Long,
        deltaMs: Long,
        durationMs: Long
    ): Long {
        val base = if (pendingSeekTargetMs != null && nowMs <= pendingSeekExpiresAtMs) {
            pendingSeekTargetMs
        } else {
            currentPlayerPositionMs.coerceAtLeast(0L)
        }
        return clampSeekPositionMs(base + deltaMs, durationMs)
    }

    /**
     * Suppresses post-seek progress bar snap-back while ExoPlayer is asynchronously seeking
     * to a keyframe. Returns [pendingSeekTargetMs] until either the lock window expires or
     * ExoPlayer's reported position arrives within [toleranceMs] of the target.
     */
    fun resolveEffectivePositionMs(
        playerPositionMs: Long,
        pendingSeekTargetMs: Long?,
        pendingSeekExpiresAtMs: Long,
        nowMs: Long,
        toleranceMs: Long = 900L
    ): Long {
        val safePos = playerPositionMs.coerceAtLeast(0L)
        val target = pendingSeekTargetMs ?: return safePos
        if (nowMs > pendingSeekExpiresAtMs) return safePos
        return if (kotlin.math.abs(safePos - target) <= toleranceMs) safePos else target
    }

    fun isExpiredHttpStatusCode(responseCode: Int): Boolean {
        return responseCode == 401 || responseCode == 403 || responseCode == 404 || responseCode == 410
    }

    fun clampSpeed(speed: Float): Float = speed.coerceIn(MIN_SPEED, MAX_SPEED)

    fun isValidNetworkStreamUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.length <= 8 || trimmed.any { it.isWhitespace() }) return false
        val lower = trimmed.lowercase(Locale.US)
        val hasScheme = lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtsp://") ||
            lower.startsWith("rtmps://")
        if (!hasScheme) return false
        val hostPart = trimmed.substringAfter("://").substringBefore('/').substringBefore('?')
        return hostPart.isNotBlank() && !hostPart.startsWith(".")
    }

    fun nextRepeatMode(current: RepeatMode): RepeatMode = when (current) {
        RepeatMode.OFF -> RepeatMode.ALL
        RepeatMode.ALL -> RepeatMode.ONE
        RepeatMode.ONE -> RepeatMode.OFF
    }

    fun detectStreamProtocol(url: String): String {
        val lower = url.trim().lowercase(Locale.US)
        return when {
            lower.startsWith("rtsp://") || lower.startsWith("rtmps://") -> "RTSP"
            lower.contains(".m3u8") -> "HLS"
            lower.startsWith("https://") -> "HTTPS"
            lower.startsWith("http://") -> "HTTP"
            else -> "STREAM"
        }
    }

    fun formatTimecode(milliseconds: Long): String {
        val safeMs = max(0L, milliseconds)
        val totalSeconds = safeMs / 1000L
        val seconds = totalSeconds % 60L
        val minutes = (totalSeconds / 60L) % 60L
        val hours = totalSeconds / 3600L

        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatSpeedLabel(speed: Float): String {
        val clamped = clampSpeed(speed)
        return when {
            clamped == 1.0f -> "1"
            clamped == 2.0f -> "2"
            (clamped * 100f).toInt() % 10 == 0 -> String.format(Locale.US, "%.1f", clamped)
            else -> String.format(Locale.US, "%.2f", clamped)
        }
    }
}
