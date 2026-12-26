package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.playback.AspectRatioMode
import com.example.playback.MediaKind
import com.example.playback.PlaylistQueueLogic
import com.example.ui.theme.AccentOption
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vesperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vesper_preferences"
)

val SkipLengthPresets: List<Int> = listOf(5, 10, 15, 30)

enum class HomeSectionId(val label: String) {
    CONTINUE_WATCHING("Continue Watching"),
    MADE_FOR_YOU("Made For You"),
    FAVORITE_ARTISTS("Favorite Artists"),
    LOVED_AND_QUICK_HUB("Loved & Quick Actions"),
    FOLDERS("Folders"),
    RECENTLY_ADDED("Recently Added");

    companion object {
        val DEFAULT_ORDER: List<HomeSectionId> = entries.toList()

        fun decode(raw: String?): List<HomeSectionId> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .distinct()
            val missing = entries.filterNot { it in parsed }
            return parsed + missing
        }

        fun encode(order: List<HomeSectionId>): String = order.distinct().joinToString(",") { it.name }
    }
}

enum class NowPlayingLayoutStyle(val label: String) {
    VINYL("Vinyl Deck"),
    CLASSIC("Artwork"),
    MINIMAL("Minimal")
}

enum class VisualizerStyle(val label: String) {
    BARS("Studio Bars"),
    WAVE("Waveform"),
    PULSE("Ambient Pulse"),
    OFF("Off")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentOption: AccentOption = AccentOption.CHAMPAGNE,
    val defaultSpeed: Float = 1.0f,
    val skipSeconds: Int = 10,
    val resumeEnabled: Boolean = true,
    val backgroundAudioEnabled: Boolean = true,
    val autoPipEnabled: Boolean = true,
    val subtitleFontSizeSp: Float = 18f,
    val subtitleStyle: SubtitleStylePreset = SubtitleStylePreset.MINIMAL,
    val subtitleColor: SubtitleColorOption = SubtitleColorOption.WHITE,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val gestureBrightnessVolumeEnabled: Boolean = true,
    val gestureHorizontalSeekEnabled: Boolean = true,
    val gestureDoubleTapSeekEnabled: Boolean = true,
    val gesturePinchZoomEnabled: Boolean = true,
    val gestureLongPress2xEnabled: Boolean = true,
    val autoRotateVideoEnabled: Boolean = true,
    val homeMediaFilter: LibraryMediaFilter = LibraryMediaFilter.ALL,
    val hasCompletedOnboarding: Boolean = false,
    val lockScreenLyricsEnabled: Boolean = false,
    val lockScreenOledBlack: Boolean = false,
    val lockScreenShowControls: Boolean = true,
    val lyricsFontSizeSp: Float = 23f,
    val keepScreenAwakeOnLyrics: Boolean = false,
    val minAudioDurationSec: Int = 0,
    val minAudioSizeKb: Int = 0,
    val privateSessionEnabled: Boolean = false,
    val homeSectionOrder: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER,
    val crossfadeSeconds: Int = 0,
    val gaplessPlaybackEnabled: Boolean = true,
    val smoothAudioFadesEnabled: Boolean = true,
    val autoplaySimilarEnabled: Boolean = true,
    val nowPlayingLayout: NowPlayingLayoutStyle = NowPlayingLayoutStyle.VINYL,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.BARS,
    val privateVaultPinHash: String = "",
    val reducedMotionEnabled: Boolean = false,
    val reducedTransparencyEnabled: Boolean = false,
    val crashLoggingConsentEnabled: Boolean = false
)

data class LastPlaybackSession(
    val uriString: String,
    val title: String,
    val mediaKind: MediaKind,
    val positionMs: Long,
    val durationMs: Long,
    val isNetworkStream: Boolean
)

class UserPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(appContext: Context) : this(appContext.applicationContext.vesperDataStore)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SKIP_SECONDS = intPreferencesKey("skip_seconds")
        val RESUME_ENABLED = booleanPreferencesKey("resume_enabled")
        val BACKGROUND_AUDIO_ENABLED = booleanPreferencesKey("background_audio_enabled")
        val AUTO_PIP_ENABLED = booleanPreferencesKey("auto_pip_enabled")
        val SUBTITLE_FONT_SIZE_SP = floatPreferencesKey("subtitle_font_size_sp")
        val SUBTITLE_STYLE = stringPreferencesKey("subtitle_style")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val ASPECT_RATIO_MODE = stringPreferencesKey("aspect_ratio_mode")
        val GESTURE_BRIGHTNESS_VOLUME = booleanPreferencesKey("gesture_brightness_volume")
        val GESTURE_HORIZONTAL_SEEK = booleanPreferencesKey("gesture_horizontal_seek")
        val GESTURE_DOUBLE_TAP_SEEK = booleanPreferencesKey("gesture_double_tap_seek")
        val GESTURE_PINCH_ZOOM = booleanPreferencesKey("gesture_pinch_zoom")
        val GESTURE_LONG_PRESS_2X = booleanPreferencesKey("gesture_long_press_2x")
        val AUTO_ROTATE_VIDEO = booleanPreferencesKey("auto_rotate_video")
        val HOME_MEDIA_FILTER = stringPreferencesKey("home_media_filter")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val LOCK_SCREEN_LYRICS_ENABLED = booleanPreferencesKey("lock_screen_lyrics_enabled")
        val LOCK_SCREEN_OLED_BLACK = booleanPreferencesKey("lock_screen_oled_black")
        val LOCK_SCREEN_SHOW_CONTROLS = booleanPreferencesKey("lock_screen_show_controls")
        val LYRICS_FONT_SIZE_SP = floatPreferencesKey("lyrics_font_size_sp")
        val KEEP_SCREEN_AWAKE_ON_LYRICS = booleanPreferencesKey("keep_screen_awake_on_lyrics")
        val MIN_AUDIO_DURATION_SEC = intPreferencesKey("min_audio_duration_sec")
        val MIN_AUDIO_SIZE_KB = intPreferencesKey("min_audio_size_kb")
        val PRIVATE_SESSION_ENABLED = booleanPreferencesKey("private_session_enabled")
        val HOME_SECTION_ORDER = stringPreferencesKey("home_section_order")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val GAPLESS_PLAYBACK_ENABLED = booleanPreferencesKey("gapless_playback_enabled")
        val SMOOTH_AUDIO_FADES_ENABLED = booleanPreferencesKey("smooth_audio_fades_enabled")
        val AUTOPLAY_SIMILAR_ENABLED = booleanPreferencesKey("autoplay_similar_enabled")
        val NOW_PLAYING_LAYOUT = stringPreferencesKey("now_playing_layout")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val PRIVATE_VAULT_PIN_HASH = stringPreferencesKey("private_vault_pin_hash")
        val REDUCED_MOTION_ENABLED = booleanPreferencesKey("reduced_motion_enabled")
        val REDUCED_TRANSPARENCY_ENABLED = booleanPreferencesKey("reduced_transparency_enabled")
        val CRASH_LOGGING_CONSENT = booleanPreferencesKey("crash_logging_consent")
        val LAST_SESSION_URI = stringPreferencesKey("last_session_uri")
        val LAST_SESSION_TITLE = stringPreferencesKey("last_session_title")
        val LAST_SESSION_KIND = stringPreferencesKey("last_session_kind")
        val LAST_SESSION_POSITION_MS = longPreferencesKey("last_session_position_ms")
        val LAST_SESSION_DURATION_MS = longPreferencesKey("last_session_duration_ms")
        val LAST_SESSION_IS_NETWORK = booleanPreferencesKey("last_session_is_network")
    }

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { raw ->
            ThemeMode.entries.firstOrNull { it.name == raw }
        } ?: ThemeMode.DARK

        val accent = prefs[Keys.ACCENT_OPTION]?.let { raw ->
            AccentOption.entries.firstOrNull { it.name == raw }
        } ?: AccentOption.CHAMPAGNE

        val defaultSpeed = PlaylistQueueLogic.clampSpeed(prefs[Keys.DEFAULT_SPEED] ?: 1.0f)
        val skipSeconds = (prefs[Keys.SKIP_SECONDS] ?: 10).takeIf { it in SkipLengthPresets } ?: 10
        val resumeEnabled = prefs[Keys.RESUME_ENABLED] ?: true
        val backgroundAudio = prefs[Keys.BACKGROUND_AUDIO_ENABLED] ?: true
        val autoPipEnabled = prefs[Keys.AUTO_PIP_ENABLED] ?: true
        val subtitleSize = (prefs[Keys.SUBTITLE_FONT_SIZE_SP] ?: 18f).coerceIn(12f, 32f)

        val subtitleStyle = prefs[Keys.SUBTITLE_STYLE]?.let { raw ->
            SubtitleStylePreset.entries.firstOrNull { it.name == raw }
        } ?: SubtitleStylePreset.MINIMAL

        val subtitleColor = prefs[Keys.SUBTITLE_COLOR]?.let { raw ->
            SubtitleColorOption.entries.firstOrNull { it.name == raw }
        } ?: SubtitleColorOption.WHITE

        val aspect = prefs[Keys.ASPECT_RATIO_MODE]?.let { raw ->
            AspectRatioMode.entries.firstOrNull { it.name == raw }
        } ?: AspectRatioMode.FIT

        val gestureBrightnessVolume = prefs[Keys.GESTURE_BRIGHTNESS_VOLUME] ?: true
        val gestureHorizontalSeek = prefs[Keys.GESTURE_HORIZONTAL_SEEK] ?: true
        val gestureDoubleTapSeek = prefs[Keys.GESTURE_DOUBLE_TAP_SEEK] ?: true
        val gesturePinchZoom = prefs[Keys.GESTURE_PINCH_ZOOM] ?: true
        val gestureLongPress2x = prefs[Keys.GESTURE_LONG_PRESS_2X] ?: true
        val autoRotateVideo = prefs[Keys.AUTO_ROTATE_VIDEO] ?: true
        val homeMediaFilter = prefs[Keys.HOME_MEDIA_FILTER]?.let { raw ->
            LibraryMediaFilter.entries.firstOrNull { it.name == raw }
        } ?: LibraryMediaFilter.ALL
        val hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        val lockScreenLyricsEnabled = prefs[Keys.LOCK_SCREEN_LYRICS_ENABLED] ?: false
        val lockScreenOledBlack = prefs[Keys.LOCK_SCREEN_OLED_BLACK] ?: false
        val lockScreenShowControls = prefs[Keys.LOCK_SCREEN_SHOW_CONTROLS] ?: true
        val lyricsFontSizeSp = (prefs[Keys.LYRICS_FONT_SIZE_SP] ?: 23f).coerceIn(18f, 30f)
        val keepScreenAwakeOnLyrics = prefs[Keys.KEEP_SCREEN_AWAKE_ON_LYRICS] ?: false
        val minAudioDurationSec = (prefs[Keys.MIN_AUDIO_DURATION_SEC] ?: 0).coerceIn(0, 600)
        val minAudioSizeKb = (prefs[Keys.MIN_AUDIO_SIZE_KB] ?: 0).coerceIn(0, 10_240)
        val privateSessionEnabled = prefs[Keys.PRIVATE_SESSION_ENABLED] ?: false
        val homeSectionOrder = HomeSectionId.decode(prefs[Keys.HOME_SECTION_ORDER])
        val crossfadeSeconds = (prefs[Keys.CROSSFADE_SECONDS] ?: 0).coerceIn(0, 12)
        val gaplessPlaybackEnabled = prefs[Keys.GAPLESS_PLAYBACK_ENABLED] ?: true
        val smoothAudioFadesEnabled = prefs[Keys.SMOOTH_AUDIO_FADES_ENABLED] ?: true
        val autoplaySimilarEnabled = prefs[Keys.AUTOPLAY_SIMILAR_ENABLED] ?: true
        val nowPlayingLayout = prefs[Keys.NOW_PLAYING_LAYOUT]?.let { raw ->
            NowPlayingLayoutStyle.entries.firstOrNull { it.name == raw }
        } ?: NowPlayingLayoutStyle.VINYL
        val visualizerStyle = prefs[Keys.VISUALIZER_STYLE]?.let { raw ->
            VisualizerStyle.entries.firstOrNull { it.name == raw }
        } ?: VisualizerStyle.BARS
        val privateVaultPinHash = prefs[Keys.PRIVATE_VAULT_PIN_HASH].orEmpty()
        val reducedMotionEnabled = prefs[Keys.REDUCED_MOTION_ENABLED] ?: false
        val reducedTransparencyEnabled = prefs[Keys.REDUCED_TRANSPARENCY_ENABLED] ?: false
        val crashLoggingConsentEnabled = prefs[Keys.CRASH_LOGGING_CONSENT] ?: false

        UserPreferences(
            themeMode = theme,
            accentOption = accent,
            defaultSpeed = defaultSpeed,
            skipSeconds = skipSeconds,
            resumeEnabled = resumeEnabled,
            backgroundAudioEnabled = backgroundAudio,
            autoPipEnabled = autoPipEnabled,
            subtitleFontSizeSp = subtitleSize,
            subtitleStyle = subtitleStyle,
            subtitleColor = subtitleColor,
            aspectRatioMode = aspect,
            gestureBrightnessVolumeEnabled = gestureBrightnessVolume,
            gestureHorizontalSeekEnabled = gestureHorizontalSeek,
            gestureDoubleTapSeekEnabled = gestureDoubleTapSeek,
            gesturePinchZoomEnabled = gesturePinchZoom,
            gestureLongPress2xEnabled = gestureLongPress2x,
            autoRotateVideoEnabled = autoRotateVideo,
            homeMediaFilter = homeMediaFilter,
            hasCompletedOnboarding = hasCompletedOnboarding,
            lockScreenLyricsEnabled = lockScreenLyricsEnabled,
            lockScreenOledBlack = lockScreenOledBlack,
            lockScreenShowControls = lockScreenShowControls,
            lyricsFontSizeSp = lyricsFontSizeSp,
            keepScreenAwakeOnLyrics = keepScreenAwakeOnLyrics,
            minAudioDurationSec = minAudioDurationSec,
            minAudioSizeKb = minAudioSizeKb,
            privateSessionEnabled = privateSessionEnabled,
            homeSectionOrder = homeSectionOrder,
            crossfadeSeconds = crossfadeSeconds,
            gaplessPlaybackEnabled = gaplessPlaybackEnabled,
            smoothAudioFadesEnabled = smoothAudioFadesEnabled,
            autoplaySimilarEnabled = autoplaySimilarEnabled,
            nowPlayingLayout = nowPlayingLayout,
            visualizerStyle = visualizerStyle,
            privateVaultPinHash = privateVaultPinHash,
            reducedMotionEnabled = reducedMotionEnabled,
            reducedTransparencyEnabled = reducedTransparencyEnabled,
            crashLoggingConsentEnabled = crashLoggingConsentEnabled
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentOption(option: AccentOption) {
        dataStore.edit { it[Keys.ACCENT_OPTION] = option.name }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        dataStore.edit { it[Keys.DEFAULT_SPEED] = PlaylistQueueLogic.clampSpeed(speed) }
    }

    suspend fun setSkipSeconds(seconds: Int) {
        val valid = seconds.takeIf { it in SkipLengthPresets } ?: 10
        dataStore.edit { it[Keys.SKIP_SECONDS] = valid }
    }

    suspend fun setResumeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.RESUME_ENABLED] = enabled }
    }

    suspend fun setBackgroundAudioEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BACKGROUND_AUDIO_ENABLED] = enabled }
    }

    suspend fun setAutoPipEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_PIP_ENABLED] = enabled }
    }

    suspend fun setSubtitleFontSizeSp(sizeSp: Float) {
        dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE_SP] = sizeSp.coerceIn(12f, 32f) }
    }

    suspend fun setSubtitleStyle(style: SubtitleStylePreset) {
        dataStore.edit { it[Keys.SUBTITLE_STYLE] = style.name }
    }

    suspend fun setSubtitleColor(color: SubtitleColorOption) {
        dataStore.edit { it[Keys.SUBTITLE_COLOR] = color.name }
    }

    suspend fun setAspectRatioMode(mode: AspectRatioMode) {
        dataStore.edit { it[Keys.ASPECT_RATIO_MODE] = mode.name }
    }

    suspend fun setGestureBrightnessVolumeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GESTURE_BRIGHTNESS_VOLUME] = enabled }
    }

    suspend fun setGestureHorizontalSeekEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GESTURE_HORIZONTAL_SEEK] = enabled }
    }

    suspend fun setGestureDoubleTapSeekEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GESTURE_DOUBLE_TAP_SEEK] = enabled }
    }

    suspend fun setGesturePinchZoomEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GESTURE_PINCH_ZOOM] = enabled }
    }

    suspend fun setGestureLongPress2xEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GESTURE_LONG_PRESS_2X] = enabled }
    }

    suspend fun setAutoRotateVideoEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_ROTATE_VIDEO] = enabled }
    }

    suspend fun setHomeMediaFilter(filter: LibraryMediaFilter) {
        dataStore.edit { it[Keys.HOME_MEDIA_FILTER] = filter.name }
    }

    suspend fun setLockScreenLyricsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCK_SCREEN_LYRICS_ENABLED] = enabled }
    }

    suspend fun setLockScreenOledBlack(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCK_SCREEN_OLED_BLACK] = enabled }
    }

    suspend fun setLockScreenShowControls(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCK_SCREEN_SHOW_CONTROLS] = enabled }
    }

    suspend fun setLyricsFontSizeSp(sizeSp: Float) {
        dataStore.edit { it[Keys.LYRICS_FONT_SIZE_SP] = sizeSp.coerceIn(18f, 30f) }
    }

    suspend fun setKeepScreenAwakeOnLyrics(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_AWAKE_ON_LYRICS] = enabled }
    }

    suspend fun setMinAudioDurationSec(seconds: Int) {
        dataStore.edit { it[Keys.MIN_AUDIO_DURATION_SEC] = seconds.coerceIn(0, 600) }
    }

    suspend fun setMinAudioSizeKb(sizeKb: Int) {
        dataStore.edit { it[Keys.MIN_AUDIO_SIZE_KB] = sizeKb.coerceIn(0, 10_240) }
    }

    suspend fun setPrivateSessionEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.PRIVATE_SESSION_ENABLED] = enabled }
    }

    suspend fun setHomeSectionOrder(order: List<HomeSectionId>) {
        dataStore.edit { it[Keys.HOME_SECTION_ORDER] = HomeSectionId.encode(order) }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        dataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    }

    suspend fun setGaplessPlaybackEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.GAPLESS_PLAYBACK_ENABLED] = enabled }
    }

    suspend fun setSmoothAudioFadesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SMOOTH_AUDIO_FADES_ENABLED] = enabled }
    }

    suspend fun setAutoplaySimilarEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTOPLAY_SIMILAR_ENABLED] = enabled }
    }

    suspend fun setNowPlayingLayout(layout: NowPlayingLayoutStyle) {
        dataStore.edit { it[Keys.NOW_PLAYING_LAYOUT] = layout.name }
    }

    suspend fun setVisualizerStyle(style: VisualizerStyle) {
        dataStore.edit { it[Keys.VISUALIZER_STYLE] = style.name }
    }

    suspend fun setPrivateVaultPinHash(hash: String) {
        dataStore.edit { it[Keys.PRIVATE_VAULT_PIN_HASH] = hash }
    }

    suspend fun setReducedMotionEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_MOTION_ENABLED] = enabled }
    }

    suspend fun setReducedTransparencyEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_TRANSPARENCY_ENABLED] = enabled }
    }

    suspend fun setCrashLoggingConsentEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CRASH_LOGGING_CONSENT] = enabled }
    }

    suspend fun clearAllPreferences() {
        dataStore.edit { it.clear() }
    }

    val lastSession: Flow<LastPlaybackSession?> = dataStore.data.map { prefs ->
        val uri = prefs[Keys.LAST_SESSION_URI]?.takeIf { it.isNotBlank() } ?: return@map null
        val title = prefs[Keys.LAST_SESSION_TITLE].orEmpty()
        val kind = prefs[Keys.LAST_SESSION_KIND]?.let { raw ->
            MediaKind.entries.firstOrNull { it.name == raw }
        } ?: MediaKind.UNKNOWN
        val positionMs = (prefs[Keys.LAST_SESSION_POSITION_MS] ?: 0L).coerceAtLeast(0L)
        val durationMs = (prefs[Keys.LAST_SESSION_DURATION_MS] ?: 0L).coerceAtLeast(0L)
        val isNetwork = prefs[Keys.LAST_SESSION_IS_NETWORK] ?: false
        LastPlaybackSession(
            uriString = uri,
            title = title,
            mediaKind = kind,
            positionMs = positionMs,
            durationMs = durationMs,
            isNetworkStream = isNetwork
        )
    }

    suspend fun saveLastSession(session: LastPlaybackSession) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_SESSION_URI] = session.uriString
            prefs[Keys.LAST_SESSION_TITLE] = session.title
            prefs[Keys.LAST_SESSION_KIND] = session.mediaKind.name
            prefs[Keys.LAST_SESSION_POSITION_MS] = session.positionMs.coerceAtLeast(0L)
            prefs[Keys.LAST_SESSION_DURATION_MS] = session.durationMs.coerceAtLeast(0L)
            prefs[Keys.LAST_SESSION_IS_NETWORK] = session.isNetworkStream
        }
    }

    suspend fun clearLastSession() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SESSION_URI)
            prefs.remove(Keys.LAST_SESSION_TITLE)
            prefs.remove(Keys.LAST_SESSION_KIND)
            prefs.remove(Keys.LAST_SESSION_POSITION_MS)
            prefs.remove(Keys.LAST_SESSION_DURATION_MS)
            prefs.remove(Keys.LAST_SESSION_IS_NETWORK)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }
}
