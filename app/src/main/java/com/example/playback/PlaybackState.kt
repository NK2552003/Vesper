package com.example.playback

import android.net.Uri
import java.util.Locale
import java.util.UUID

enum class MediaKind {
    VIDEO,
    AUDIO,
    UNKNOWN
}

enum class PlaybackStatus {
    IDLE,
    LOADING,
    READY,
    BUFFERING,
    STOPPED,
    ENDED,
    ERROR
}

enum class PlaybackErrorType {
    UNSUPPORTED_FORMAT,
    FILE_ACCESS,
    NETWORK_ERROR,
    EXPIRED_URL,
    DECODER_ERROR,
    GENERIC
}

enum class SkipDirection {
    BACKWARD,
    FORWARD
}

enum class RepeatMode {
    OFF,
    ONE,
    ALL
}

enum class AspectRatioMode {
    FIT,
    FILL,
    STRETCH,
    RATIO_16_9,
    RATIO_4_3
}

sealed interface GestureHudState {
    data class Brightness(val percent: Int) : GestureHudState
    data class Volume(val percent: Int, val isMuted: Boolean) : GestureHudState
    data class Seek(val targetMs: Long, val deltaSeconds: Int) : GestureHudState
    data class Zoom(val scale: Float) : GestureHudState
    data class AspectRatio(val mode: AspectRatioMode) : GestureHudState
}

val PlaybackSpeedPresets: List<Float> = listOf(
    0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f
)

data class SkipFeedback(
    val direction: SkipDirection,
    val amountSeconds: Int,
    val triggerId: Long = System.nanoTime()
)

data class PlaylistItem(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val title: String,
    val mediaKind: MediaKind,
    val isNetworkStream: Boolean = false,
    val isMissing: Boolean = false
)

data class ExternalSubtitle(
    val uri: Uri,
    val label: String,
    val mimeType: String
)

data class MediaTrackOption(
    val id: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean,
    val isExternal: Boolean = false
)

data class PlaybackProgress(
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L
)

data class PlaybackSnapshot(
    val mediaUri: Uri? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val lyrics: SongLyrics? = null,
    val lyricsOffsetMs: Long = 0L,
    val isVideoMirrored: Boolean = false,
    val mediaKind: MediaKind = MediaKind.UNKNOWN,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val isHdrVideo: Boolean = false,
    val videoCodec: String? = null,
    val videoFrameRate: Float = 0f,
    val audioCodec: String? = null,
    val audioChannels: Int = 0,
    val audioSampleRateHz: Int = 0,
    val isNetworkStream: Boolean = false,
    val isLiveStream: Boolean = false,
    val isSeekable: Boolean = true,
    val isOffline: Boolean = false,
    val isReconnecting: Boolean = false,
    val reconnectAttempt: Int = 0,
    val maxReconnectAttempts: Int = 3,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val playlist: List<PlaylistItem> = emptyList(),
    val queueHistory: List<PlaylistItem> = emptyList(),
    val currentIndex: Int = -1,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val autoplayEnabled: Boolean = true,
    val crossfadeSeconds: Int = 0,
    val gaplessEnabled: Boolean = true,
    val audioTracks: List<MediaTrackOption> = emptyList(),
    val subtitleTracks: List<MediaTrackOption> = emptyList(),
    val subtitlesEnabled: Boolean = true,
    val activeCueTexts: List<String> = emptyList(),
    val externalSubtitles: List<ExternalSubtitle> = emptyList(),
    val subtitleDelayMs: Long = 0L,
    val audioDelayMs: Long = 0L,
    val equalizer: EqualizerState = EqualizerState(),
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingMs: Long? = null,
    val abRepeatStartMs: Long? = null,
    val abRepeatEndMs: Long? = null,
    val errorType: PlaybackErrorType? = null,
    val errorDetail: String? = null
) {
    val hasMedia: Boolean get() = mediaUri != null
    val isAbRepeatLoopActive: Boolean
        get() = abRepeatStartMs != null && abRepeatEndMs != null && abRepeatEndMs > abRepeatStartMs
    val videoQualityBadge: String?
        get() = com.example.data.LibraryLogic.classifyVideoResolution(videoWidth, videoHeight, isHdrVideo)
    val effectiveVolume: Float get() = if (isMuted) 0f else volume
    val canSeek: Boolean
        get() = isSeekable && !isLiveStream && durationMs > 0L && status != PlaybackStatus.ERROR
    val canSkipNext: Boolean
        get() = playlist.isNotEmpty() && (
            repeatMode == RepeatMode.ALL ||
                (isShuffleEnabled && playlist.size > 1) ||
                currentIndex in 0 until playlist.lastIndex
            )
    val canSkipPrevious: Boolean
        get() = playlist.isNotEmpty() && (
            positionMs > PlaylistQueueLogic.PREVIOUS_RESTART_THRESHOLD_MS ||
                repeatMode == RepeatMode.ALL ||
                (isShuffleEnabled && playlist.size > 1) ||
                currentIndex > 0
            )
}

fun formatTimecode(milliseconds: Long): String = PlaylistQueueLogic.formatTimecode(milliseconds)

fun formatSpeedLabel(speed: Float): String = PlaylistQueueLogic.formatSpeedLabel(speed)

fun isNetworkUri(uri: Uri): Boolean {
    val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
    return scheme in setOf("http", "https", "rtsp", "rtmps")
}

fun detectStreamProtocol(url: String): String = PlaylistQueueLogic.detectStreamProtocol(url)
