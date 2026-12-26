package com.example.playback

import android.net.Uri
import com.example.ui.theme.AccentOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Lightweight, process-wide state bridge connecting active playback & lyrics preferences
 * with [com.example.playback.VesperPlaybackService] and
 * [com.example.ui.screens.LockScreenLyricsActivity] without requiring special overlay permissions.
 */
data class LockScreenLyricsState(
    val hasMedia: Boolean = false,
    val title: String = "",
    val artist: String? = null,
    val album: String = "",
    val mediaUri: Uri? = null,
    val cachedThumbnailPath: String? = null,
    val mediaKind: MediaKind = MediaKind.AUDIO,
    val lyrics: SongLyrics? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val canSkipPrevious: Boolean = false,
    val canSkipNext: Boolean = false,
    val lockScreenLyricsEnabled: Boolean = false,
    val lockScreenOledBlack: Boolean = false,
    val lockScreenShowControls: Boolean = true,
    val lyricsFontSizeSp: Float = 23f,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentOption: AccentOption = AccentOption.CHAMPAGNE
)

object VesperLockScreenLyricsBridge {
    private val _state = MutableStateFlow(LockScreenLyricsState())
    val state: StateFlow<LockScreenLyricsState> = _state.asStateFlow()

    fun update(transform: (LockScreenLyricsState) -> LockScreenLyricsState) {
        _state.update(transform)
    }

    fun publish(newState: LockScreenLyricsState) {
        _state.value = newState
    }
}
