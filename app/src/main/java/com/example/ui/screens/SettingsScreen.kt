package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.NowPlayingLayoutStyle
import com.example.data.SkipLengthPresets
import com.example.data.UserPreferences
import com.example.data.VisualizerStyle
import com.example.playback.EqualizerPreset
import com.example.playback.EqualizerState
import com.example.playback.PlaybackSpeedPresets
import com.example.playback.ReverbPreset
import com.example.playback.SleepTimerOption
import com.example.playback.formatSpeedLabel
import com.example.ui.components.SegmentedToggleOption
import com.example.ui.components.VesperBottomSheetActionRow
import com.example.ui.components.VesperFloatingBackButton
import com.example.ui.components.VesperFloatingReveal
import com.example.ui.components.VesperSegmentedToggleGroup
import com.example.ui.components.VesperTopTitleHeader
import com.example.ui.components.rememberFloatingChromeVisible
import com.example.ui.components.rememberVesperBackdropState
import com.example.ui.components.vesperBackdropSource
import com.example.ui.theme.AccentOption
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import com.example.ui.theme.accentTokensFor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class SettingsStorageSummary(
    val thumbnailCacheBytes: Long = 0L,
    val indexedFolderCount: Int = 0,
    val indexedItemCount: Int = 0,
    val watchHistoryCount: Int = 0,
    val streamHistoryCount: Int = 0
)

/**
 * Screen 10 — Minimal borderless Settings screen persisted locally via Jetpack DataStore.
 * Organized into 6 grouped sections:
 * 1. Playback (default speed, skip length segmented toggle, resume, background audio, auto-PiP)
 * 2. Subtitles (style strip, color swatches, size slider, live preview)
 * 3. Gestures (brightness/volume, horizontal seek, double-tap skip, pinch zoom, hold 2x)
 * 4. Appearance (System/Dark/Light segmented toggle group + luxury accent swatches)
 * 5. Storage (live cache/index/history breakdown + real cleanup actions)
 * 6. About & Licenses (app version, privacy statement, open-source license attributions)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onSkipSecondsChange: (Int) -> Unit,
    onResumeEnabledChange: (Boolean) -> Unit,
    onBackgroundAudioEnabledChange: (Boolean) -> Unit,
    onAutoPipEnabledChange: (Boolean) -> Unit = {},
    onAutoRotateVideoChange: (Boolean) -> Unit = {},
    equalizer: EqualizerState = EqualizerState(),
    sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    onEqualizerEnabledChange: (Boolean) -> Unit = {},
    onSelectEqualizerPreset: (EqualizerPreset) -> Unit = {},
    onSelectReverbPreset: (ReverbPreset) -> Unit = {},
    onLoudnessNormalizationChange: (Boolean) -> Unit = {},
    onCrossfadeSecondsChange: (Int) -> Unit = {},
    onGaplessPlaybackChange: (Boolean) -> Unit = {},
    onSmoothAudioFadesChange: (Boolean) -> Unit = {},
    onAutoplaySimilarChange: (Boolean) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit = {},
    onNowPlayingLayoutChange: (NowPlayingLayoutStyle) -> Unit = {},
    onVisualizerStyleChange: (VisualizerStyle) -> Unit = {},
    onSubtitleStyleChange: (SubtitleStylePreset) -> Unit,
    onSubtitleColorChange: (SubtitleColorOption) -> Unit = {},
    onSubtitleFontSizeChange: (Float) -> Unit,
    onLockScreenLyricsEnabledChange: (Boolean) -> Unit = {},
    onLockScreenOledBlackChange: (Boolean) -> Unit = {},
    onLockScreenShowControlsChange: (Boolean) -> Unit = {},
    onLyricsFontSizeChange: (Float) -> Unit = {},
    onKeepScreenAwakeOnLyricsChange: (Boolean) -> Unit = {},
    onPreviewLockScreenLyrics: () -> Unit = {},
    onGestureBrightnessVolumeChange: (Boolean) -> Unit = {},
    onGestureHorizontalSeekChange: (Boolean) -> Unit = {},
    onGestureDoubleTapSeekChange: (Boolean) -> Unit = {},
    onGesturePinchZoomChange: (Boolean) -> Unit = {},
    onGestureLongPress2xChange: (Boolean) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentOptionChange: (AccentOption) -> Unit,
    storageSummary: SettingsStorageSummary = SettingsStorageSummary(),
    onClearThumbnailCache: () -> Unit = {},
    onClearWatchHistory: () -> Unit = {},
    onClearStreamHistory: () -> Unit = {},
    storageStatusMessage: String? = null,
    onDismissStorageStatus: () -> Unit = {},
    onPrivateSessionChange: (Boolean) -> Unit = {},
    onReducedMotionChange: (Boolean) -> Unit = {},
    onReducedTransparencyChange: (Boolean) -> Unit = {},
    onCrashLoggingConsentChange: (Boolean) -> Unit = {},
    onExportBackupJson: () -> Unit = {},
    onImportBackupJson: () -> Unit = {},
    onOpenWifiTransfer: () -> Unit = {},
    onClearCrashLog: () -> Unit = {},
    onDeleteAllAppData: () -> Unit = {},
    isPipSupported: Boolean = true,
    onOpenAbout: () -> Unit,
    showBackButton: Boolean = false,
    handleBack: Boolean = true,
    hasMiniPlayer: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    val settingsScrollState = rememberScrollState()
    val backdropState = rememberVesperBackdropState()
    val backButtonVisible by rememberFloatingChromeVisible(settingsScrollState)
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = handleBack, onBack = onBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("settings_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .vesperBackdropSource(backdropState)
                .verticalScroll(settingsScrollState)
                .padding(horizontal = spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionSpacing)
        ) {
            // Pure non-tappable Apple-style top title header
            VesperTopTitleHeader(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle),
                maxWidth = 760.dp,
                horizontalPadding = 0.dp,
                headerTestTag = "settings_floating_header"
            )

            // 1. Playback Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_playback),
                sectionTestTag = "settings_section_playback"
            ) {
                // Default Speed (single-line left-to-right scrollable chip strip)
                Text(
                    text = stringResource(R.string.settings_default_speed),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_speed_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlaybackSpeedPresets.forEach { preset ->
                        val selected = abs(preferences.defaultSpeed - preset) < 0.02f
                        SelectionChip(
                            label = stringResource(R.string.speed_format, formatSpeedLabel(preset)),
                            selected = selected,
                            onClick = { onDefaultSpeedChange(preset) },
                            testTag = "settings_speed_${formatSpeedLabel(preset)}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // Skip Length (single-toggle grouped segmented bar)
                Text(
                    text = stringResource(R.string.settings_skip_length),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                VesperSegmentedToggleGroup(
                    options = SkipLengthPresets.map { secs ->
                        SegmentedToggleOption(
                            value = secs,
                            label = stringResource(R.string.settings_skip_seconds_format, secs),
                            testTag = "settings_skip_$secs"
                        )
                    },
                    selectedValue = preferences.skipSeconds,
                    onSelect = onSkipSecondsChange,
                    modifier = Modifier.testTag("settings_skip_segmented_group")
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_resume_title),
                    subtitle = stringResource(R.string.settings_resume_subtitle),
                    checked = preferences.resumeEnabled,
                    onCheckedChange = onResumeEnabledChange,
                    testTag = "settings_resume_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_background_audio_title),
                    subtitle = stringResource(R.string.settings_background_audio_subtitle),
                    checked = preferences.backgroundAudioEnabled,
                    onCheckedChange = onBackgroundAudioEnabledChange,
                    testTag = "settings_background_audio_switch"
                )

                if (isPipSupported) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    ToggleSettingRow(
                        title = stringResource(R.string.settings_auto_pip_title),
                        subtitle = stringResource(R.string.settings_auto_pip_subtitle),
                        checked = preferences.autoPipEnabled,
                        onCheckedChange = onAutoPipEnabledChange,
                        testTag = "settings_auto_pip_switch"
                    )
                }

                Spacer(modifier = Modifier.height(spacing.md))
                ToggleSettingRow(
                    title = stringResource(R.string.settings_auto_rotate_video),
                    subtitle = stringResource(R.string.settings_auto_rotate_video_desc),
                    checked = preferences.autoRotateVideoEnabled,
                    onCheckedChange = onAutoRotateVideoChange,
                    testTag = "settings_auto_rotate_switch"
                )
            }

            // 1B. Sound & Audio Section (Equalizer, Reverb, Normalization, Crossfade, Gapless, Sleep Timer & Stage)
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_sound_audio),
                sectionTestTag = "settings_section_sound_audio"
            ) {
                ToggleSettingRow(
                    title = stringResource(R.string.qs_equalizer),
                    subtitle = if (equalizer.enabled) equalizer.preset.name.lowercase().replaceFirstChar { it.uppercase() } else stringResource(R.string.settings_crossfade_off),
                    checked = equalizer.enabled,
                    onCheckedChange = onEqualizerEnabledChange,
                    testTag = "settings_eq_switch"
                )

                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_eq_presets_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val eqPresets = listOf(
                        EqualizerPreset.FLAT to stringResource(R.string.qs_eq_preset_flat),
                        EqualizerPreset.CINEMA to stringResource(R.string.qs_eq_preset_cinema),
                        EqualizerPreset.VOICE to stringResource(R.string.qs_eq_preset_voice),
                        EqualizerPreset.BASS to stringResource(R.string.qs_eq_preset_bass),
                        EqualizerPreset.ACOUSTIC to stringResource(R.string.qs_eq_preset_acoustic),
                        EqualizerPreset.NIGHT to stringResource(R.string.qs_eq_preset_night)
                    )
                    eqPresets.forEach { (preset, label) ->
                        SelectionChip(
                            label = label,
                            selected = equalizer.enabled && equalizer.preset == preset,
                            onClick = { onSelectEqualizerPreset(preset) },
                            testTag = "settings_eq_preset_${preset.name.lowercase()}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                Text(
                    text = stringResource(R.string.qs_reverb_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_reverb_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReverbPreset.entries.forEach { preset ->
                        SelectionChip(
                            label = preset.label,
                            selected = equalizer.reverbPreset == preset,
                            onClick = { onSelectReverbPreset(preset) },
                            testTag = "settings_reverb_${preset.name.lowercase()}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                ToggleSettingRow(
                    title = stringResource(R.string.qs_loudness_norm_title),
                    subtitle = stringResource(R.string.qs_loudness_norm_subtitle),
                    checked = equalizer.loudnessNormalizationEnabled,
                    onCheckedChange = onLoudnessNormalizationChange,
                    testTag = "settings_loudness_norm_switch"
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_crossfade_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (preferences.crossfadeSeconds <= 0) {
                            stringResource(R.string.settings_crossfade_off)
                        } else {
                            stringResource(R.string.settings_crossfade_seconds_format, preferences.crossfadeSeconds)
                        },
                        style = VesperTheme.timecodeStyle,
                        color = colors.accent,
                        modifier = Modifier.testTag("settings_crossfade_value")
                    )
                }
                Slider(
                    value = preferences.crossfadeSeconds.toFloat(),
                    onValueChange = { onCrossfadeSecondsChange(it.roundToInt().coerceIn(0, 12)) },
                    valueRange = 0f..12f,
                    steps = 11,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.panelElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_crossfade_slider")
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_gapless_title),
                    subtitle = stringResource(R.string.settings_gapless_subtitle),
                    checked = preferences.gaplessPlaybackEnabled,
                    onCheckedChange = onGaplessPlaybackChange,
                    testTag = "settings_gapless_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_smooth_fades_title),
                    subtitle = stringResource(R.string.settings_smooth_fades_subtitle),
                    checked = preferences.smoothAudioFadesEnabled,
                    onCheckedChange = onSmoothAudioFadesChange,
                    testTag = "settings_smooth_fades_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_autoplay_title),
                    subtitle = stringResource(R.string.settings_autoplay_subtitle),
                    checked = preferences.autoplaySimilarEnabled,
                    onCheckedChange = onAutoplaySimilarChange,
                    testTag = "settings_autoplay_switch"
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                Text(
                    text = stringResource(R.string.settings_sleep_timer_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_sleep_timer_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sleepOptions = listOf(
                        SleepTimerOption.OFF to stringResource(R.string.qs_sleep_off),
                        SleepTimerOption.MIN_15 to stringResource(R.string.qs_sleep_15m),
                        SleepTimerOption.MIN_30 to stringResource(R.string.qs_sleep_30m),
                        SleepTimerOption.MIN_45 to stringResource(R.string.qs_sleep_45m),
                        SleepTimerOption.MIN_60 to stringResource(R.string.qs_sleep_60m),
                        SleepTimerOption.END_OF_MEDIA to stringResource(R.string.qs_sleep_end_of_media)
                    )
                    sleepOptions.forEach { (option, label) ->
                        SelectionChip(
                            label = label,
                            selected = sleepTimerOption == option,
                            onClick = { onSelectSleepTimer(option) },
                            testTag = "settings_sleep_${option.name.lowercase()}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                Text(
                    text = stringResource(R.string.settings_now_playing_layout_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_np_layout_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NowPlayingLayoutStyle.entries.forEach { layout ->
                        SelectionChip(
                            label = layout.label,
                            selected = preferences.nowPlayingLayout == layout,
                            onClick = { onNowPlayingLayoutChange(layout) },
                            testTag = "settings_np_layout_${layout.name.lowercase()}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                Text(
                    text = stringResource(R.string.settings_visualizer_style_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_visualizer_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VisualizerStyle.entries.forEach { style ->
                        SelectionChip(
                            label = style.label,
                            selected = preferences.visualizerStyle == style,
                            onClick = { onVisualizerStyleChange(style) },
                            testTag = "settings_visualizer_${style.name.lowercase()}"
                        )
                    }
                }
            }

            // 2. Subtitles Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_subtitles),
                sectionTestTag = "settings_section_subtitles"
            ) {
                Text(
                    text = stringResource(R.string.settings_subtitle_style),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_subtitle_style_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val styles = listOf(
                        SubtitleStylePreset.MINIMAL to stringResource(R.string.subtitle_style_minimal),
                        SubtitleStylePreset.CINEMA to stringResource(R.string.subtitle_style_cinema),
                        SubtitleStylePreset.HIGH_CONTRAST to stringResource(R.string.subtitle_style_high_contrast),
                        SubtitleStylePreset.WARM_GOLD to stringResource(R.string.subtitle_style_warm_gold)
                    )
                    styles.forEach { (preset, label) ->
                        SelectionChip(
                            label = label,
                            selected = preferences.subtitleStyle == preset,
                            onClick = { onSubtitleStyleChange(preset) },
                            testTag = "settings_sub_style_${preset.name.lowercase()}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // Subtitle text color swatches (single-line horizontal scroll)
                Text(
                    text = stringResource(R.string.subtitles_color_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_subtitle_color_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubtitleColorOption.entries.forEach { option ->
                        val selected = preferences.subtitleColor == option
                        val colorLabel = when (option) {
                            SubtitleColorOption.WHITE -> stringResource(R.string.subtitle_color_white)
                            SubtitleColorOption.CHAMPAGNE -> stringResource(R.string.subtitle_color_champagne)
                            SubtitleColorOption.YELLOW -> stringResource(R.string.subtitle_color_yellow)
                            SubtitleColorOption.CYAN -> stringResource(R.string.subtitle_color_cyan)
                            SubtitleColorOption.MINT -> stringResource(R.string.subtitle_color_mint)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.accentContainer else Color.Transparent)
                                .semantics {
                                    contentDescription = colorLabel
                                    semanticsSelected = selected
                                }
                                .clickable(role = Role.RadioButton) { onSubtitleColorChange(option) }
                                .testTag("settings_sub_color_${option.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(option.swatchColor)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF14110B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.subtitles_size_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.subtitles_size_format, preferences.subtitleFontSizeSp.roundToInt()),
                        style = VesperTheme.timecodeStyle,
                        color = colors.accent
                    )
                }

                Slider(
                    value = preferences.subtitleFontSizeSp,
                    onValueChange = onSubtitleFontSizeChange,
                    valueRange = 12f..32f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = colors.panelElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(spacing.xs))

                // Live subtitle style & color preview on dark cinema stage (24dp outer - 16dp pad = 8dp concentric)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.videoStageBackground)
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SubtitlePreviewBadge(
                        style = preferences.subtitleStyle,
                        subtitleColor = preferences.subtitleColor,
                        fontSizeSp = preferences.subtitleFontSizeSp
                    )
                }
            }

            // 3. Lyrics & Lock Screen Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_lyrics),
                sectionTestTag = "settings_section_lyrics"
            ) {
                ToggleSettingRow(
                    title = stringResource(R.string.settings_lock_screen_lyrics_title),
                    subtitle = stringResource(R.string.settings_lock_screen_lyrics_subtitle),
                    checked = preferences.lockScreenLyricsEnabled,
                    onCheckedChange = onLockScreenLyricsEnabledChange,
                    testTag = "settings_lock_screen_lyrics_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_lock_screen_oled_title),
                    subtitle = stringResource(R.string.settings_lock_screen_oled_subtitle),
                    checked = preferences.lockScreenOledBlack,
                    onCheckedChange = onLockScreenOledBlackChange,
                    testTag = "settings_lock_screen_oled_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_lock_screen_controls_title),
                    subtitle = stringResource(R.string.settings_lock_screen_controls_subtitle),
                    checked = preferences.lockScreenShowControls,
                    onCheckedChange = onLockScreenShowControlsChange,
                    testTag = "settings_lock_screen_controls_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_keep_awake_lyrics_title),
                    subtitle = stringResource(R.string.settings_keep_awake_lyrics_subtitle),
                    checked = preferences.keepScreenAwakeOnLyrics,
                    onCheckedChange = onKeepScreenAwakeOnLyricsChange,
                    testTag = "settings_keep_awake_lyrics_switch"
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                Text(
                    text = stringResource(R.string.settings_lyrics_size_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))
                val lyricSizePresets = listOf(
                    20f to stringResource(R.string.settings_lyrics_size_compact),
                    23f to stringResource(R.string.settings_lyrics_size_standard),
                    27f to stringResource(R.string.settings_lyrics_size_large)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_lyrics_size_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    lyricSizePresets.forEach { (sizeSp, label) ->
                        SelectionChip(
                            label = label,
                            selected = abs(preferences.lyricsFontSizeSp - sizeSp) < 1.5f,
                            onClick = { onLyricsFontSizeChange(sizeSp) },
                            testTag = "settings_lyrics_size_${sizeSp.roundToInt()}"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))

                StorageActionPill(
                    label = stringResource(R.string.settings_preview_lock_screen_lyrics),
                    icon = Icons.Rounded.Lock,
                    onClick = onPreviewLockScreenLyrics,
                    testTag = "settings_preview_lock_screen_lyrics"
                )
            }

            // 4. Gestures Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_gestures),
                sectionTestTag = "settings_section_gestures"
            ) {
                ToggleSettingRow(
                    title = stringResource(R.string.settings_gesture_bv_title),
                    subtitle = stringResource(R.string.settings_gesture_bv_subtitle),
                    checked = preferences.gestureBrightnessVolumeEnabled,
                    onCheckedChange = onGestureBrightnessVolumeChange,
                    testTag = "settings_gesture_bv_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_gesture_seek_title),
                    subtitle = stringResource(R.string.settings_gesture_seek_subtitle),
                    checked = preferences.gestureHorizontalSeekEnabled,
                    onCheckedChange = onGestureHorizontalSeekChange,
                    testTag = "settings_gesture_seek_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_gesture_double_tap_title),
                    subtitle = stringResource(R.string.settings_gesture_double_tap_subtitle),
                    checked = preferences.gestureDoubleTapSeekEnabled,
                    onCheckedChange = onGestureDoubleTapSeekChange,
                    testTag = "settings_gesture_double_tap_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_gesture_pinch_title),
                    subtitle = stringResource(R.string.settings_gesture_pinch_subtitle),
                    checked = preferences.gesturePinchZoomEnabled,
                    onCheckedChange = onGesturePinchZoomChange,
                    testTag = "settings_gesture_pinch_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_gesture_long_press_title),
                    subtitle = stringResource(R.string.settings_gesture_long_press_subtitle),
                    checked = preferences.gestureLongPress2xEnabled,
                    onCheckedChange = onGestureLongPress2xChange,
                    testTag = "settings_gesture_long_press_switch"
                )
            }

            // 4. Appearance Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_appearance),
                sectionTestTag = "settings_section_appearance"
            ) {
                Text(
                    text = stringResource(R.string.settings_theme_mode),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                // Single-toggle grouped segmented bar: System | Dark | Light
                VesperSegmentedToggleGroup(
                    options = listOf(
                        SegmentedToggleOption(
                            value = ThemeMode.SYSTEM,
                            label = stringResource(R.string.theme_system),
                            testTag = "settings_theme_system"
                        ),
                        SegmentedToggleOption(
                            value = ThemeMode.DARK,
                            label = stringResource(R.string.theme_dark),
                            testTag = "settings_theme_dark"
                        ),
                        SegmentedToggleOption(
                            value = ThemeMode.LIGHT,
                            label = stringResource(R.string.theme_light),
                            testTag = "settings_theme_light"
                        )
                    ),
                    selectedValue = preferences.themeMode,
                    onSelect = onThemeModeChange,
                    modifier = Modifier.testTag("settings_theme_segmented_group")
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                Text(
                    text = stringResource(R.string.settings_accent_color),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(spacing.sm))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_accent_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val accents = listOf(
                        AccentOption.CHAMPAGNE to stringResource(R.string.accent_champagne),
                        AccentOption.PLATINUM to stringResource(R.string.accent_platinum),
                        AccentOption.EMERALD to stringResource(R.string.accent_emerald),
                        AccentOption.TERRACOTTA to stringResource(R.string.accent_terracotta),
                        AccentOption.SAPPHIRE to stringResource(R.string.accent_sapphire)
                    )
                    accents.forEach { (option, name) ->
                        val tokens = accentTokensFor(option, colors.isDark)
                        val selected = preferences.accentOption == option
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.accentContainer else Color.Transparent)
                                .clickable(role = Role.RadioButton) { onAccentOptionChange(option) }
                                .semantics {
                                    contentDescription = name
                                    semanticsSelected = selected
                                }
                                .testTag("settings_accent_${option.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accent)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = tokens.onAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Storage Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_storage),
                sectionTestTag = "settings_section_storage"
            ) {
                AnimatedVisibility(
                    visible = !storageStatusMessage.isNullOrBlank(),
                    enter = expandVertically(tween(VesperMotion.FastDurationMs)) + fadeIn(tween(VesperMotion.FastDurationMs)),
                    exit = shrinkVertically(tween(VesperMotion.FastDurationMs)) + fadeOut(tween(VesperMotion.FastDurationMs))
                ) {
                    Surface(
                        color = colors.accentContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = spacing.md)
                            .testTag("settings_storage_status_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = spacing.md, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = storageStatusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onAccentContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissStorageStatus) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_dismiss),
                                    tint = colors.onAccentContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                StorageMetricRow(
                    icon = Icons.Rounded.Storage,
                    label = stringResource(R.string.settings_storage_cache_title),
                    value = formatStorageSize(storageSummary.thumbnailCacheBytes),
                    valueTestTag = "settings_storage_cache_size"
                )

                HorizontalDivider(
                    color = colors.panelElevated,
                    modifier = Modifier.padding(vertical = spacing.sm)
                )

                StorageMetricRow(
                    icon = Icons.Rounded.CleaningServices,
                    label = stringResource(R.string.settings_storage_indexed_title),
                    value = stringResource(
                        R.string.settings_storage_indexed_format,
                        storageSummary.indexedFolderCount,
                        storageSummary.indexedItemCount
                    ),
                    valueTestTag = "settings_storage_indexed_value"
                )

                HorizontalDivider(
                    color = colors.panelElevated,
                    modifier = Modifier.padding(vertical = spacing.sm)
                )

                StorageMetricRow(
                    icon = Icons.Rounded.History,
                    label = stringResource(R.string.settings_storage_history_title),
                    value = stringResource(
                        R.string.settings_storage_history_format,
                        storageSummary.watchHistoryCount,
                        storageSummary.streamHistoryCount
                    ),
                    valueTestTag = "settings_storage_history_value"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                // Horizontally scrollable cleanup action pills (single row, never wraps)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_storage_actions_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_clear_cache),
                        icon = Icons.Rounded.CleaningServices,
                        onClick = onClearThumbnailCache,
                        testTag = "settings_clear_cache_button"
                    )
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_clear_watch_history),
                        icon = Icons.Rounded.DeleteOutline,
                        onClick = onClearWatchHistory,
                        testTag = "settings_clear_watch_history_button"
                    )
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_clear_stream_history),
                        icon = Icons.Rounded.DeleteOutline,
                        onClick = onClearStreamHistory,
                        testTag = "settings_clear_stream_history_button"
                    )
                }
            }

            // 5B. Privacy, Backup & Accessibility Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_privacy_backup),
                sectionTestTag = "settings_section_privacy_backup"
            ) {
                ToggleSettingRow(
                    title = stringResource(R.string.settings_private_session_title),
                    subtitle = stringResource(R.string.settings_private_session_subtitle),
                    checked = preferences.privateSessionEnabled,
                    onCheckedChange = onPrivateSessionChange,
                    testTag = "settings_private_session_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_reduced_motion_title),
                    subtitle = stringResource(R.string.settings_reduced_motion_subtitle),
                    checked = preferences.reducedMotionEnabled,
                    onCheckedChange = onReducedMotionChange,
                    testTag = "settings_reduced_motion_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_reduced_transparency_title),
                    subtitle = stringResource(R.string.settings_reduced_transparency_subtitle),
                    checked = preferences.reducedTransparencyEnabled,
                    onCheckedChange = onReducedTransparencyChange,
                    testTag = "settings_reduced_transparency_switch"
                )

                Spacer(modifier = Modifier.height(spacing.md))

                ToggleSettingRow(
                    title = stringResource(R.string.settings_crash_logging_title),
                    subtitle = stringResource(R.string.settings_crash_logging_subtitle),
                    checked = preferences.crashLoggingConsentEnabled,
                    onCheckedChange = onCrashLoggingConsentChange,
                    testTag = "settings_crash_logging_switch"
                )

                Spacer(modifier = Modifier.height(spacing.lg))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("settings_privacy_actions_row"),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_export_backup),
                        icon = Icons.Rounded.Backup,
                        onClick = onExportBackupJson,
                        testTag = "settings_export_backup_button"
                    )
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_import_backup),
                        icon = Icons.Rounded.Download,
                        onClick = onImportBackupJson,
                        testTag = "settings_import_backup_button"
                    )
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_wifi_transfer),
                        icon = Icons.Rounded.Wifi,
                        onClick = onOpenWifiTransfer,
                        testTag = "settings_wifi_transfer_button"
                    )
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_clear_crash_log),
                        icon = Icons.Rounded.CleaningServices,
                        onClick = onClearCrashLog,
                        testTag = "settings_clear_crash_log_button"
                    )
                    StorageActionPill(
                        label = stringResource(R.string.settings_action_delete_all_data),
                        icon = Icons.Rounded.DeleteOutline,
                        onClick = { showDeleteAllConfirm = true },
                        testTag = "settings_delete_all_data_button"
                    )
                }
            }

            // 6. About & Licenses Section
            SettingsSectionCard(
                title = stringResource(R.string.settings_section_about_licenses),
                sectionTestTag = "settings_section_about"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(spacing.itemRadius))
                        .clickable(role = Role.Button, onClick = onOpenAbout)
                        .padding(vertical = spacing.xs)
                        .testTag("settings_about_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.about_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.accentContainer)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.settings_version_badge_format,
                                            BuildConfig.VERSION_NAME
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onAccentContainer
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.settings_licenses_row_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Generous bottom clearance above the floating circular back button and safe area
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(if (hasMiniPlayer) 184.dp else 104.dp)
            )
        }

        // Separate floating circular back button at bottom-left styled to match the Glass Dock
        if (showBackButton) {
            VesperFloatingReveal(
                visible = backButtonVisible,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(
                        start = spacing.screenMargin,
                        bottom = if (hasMiniPlayer) 88.dp else 16.dp
                    )
            ) {
                VesperFloatingBackButton(
                    onClick = onBack,
                    backdropState = backdropState,
                    testTag = "settings_back_button"
                )
            }
        }

        if (showDeleteAllConfirm) {
            ModalBottomSheet(
                onDismissRequest = { showDeleteAllConfirm = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = colors.panel,
                contentColor = colors.textPrimary,
                modifier = Modifier.testTag("settings_delete_all_confirm_dialog")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.screenMargin, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_delete_all_confirm_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_delete_all_confirm_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.settings_action_delete_all_data),
                        destructive = true,
                        onClick = {
                            showDeleteAllConfirm = false
                            onDeleteAllAppData()
                        },
                        testTag = "settings_delete_all_confirm_button"
                    )
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.Close,
                        label = stringResource(R.string.action_cancel),
                        onClick = { showDeleteAllConfirm = false }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    sectionTestTag: String,
    content: @Composable () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
        modifier = Modifier.testTag(sectionTestTag)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.accent,
            modifier = Modifier
                .padding(horizontal = spacing.xs)
                .semantics { heading() }
        )
        Surface(
            color = colors.panel,
            shape = RoundedCornerShape(spacing.panelRadius),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.cardPadding)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SelectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    com.example.ui.components.VesperFilterPill(
        label = label,
        selected = selected,
        onClick = onClick,
        testTag = testTag,
        unselectedContainerColor = colors.panelElevated,
        showUnselectedBorder = false
    )
}

@Composable
private fun StorageMetricRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueTestTag: String
) {
    val colors = VesperTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = VesperTheme.timecodeStyle,
            color = colors.textSecondary,
            maxLines = 1,
            modifier = Modifier.testTag(valueTestTag)
        )
    }
}

@Composable
private fun StorageActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    val interactionSource = remember(testTag) { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(shape)
                .background(colors.panelElevated)
                .indication(interactionSource, ripple(bounded = true, color = colors.accent))
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.panelElevated,
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SubtitlePreviewBadge(
    style: SubtitleStylePreset,
    subtitleColor: SubtitleColorOption,
    fontSizeSp: Float
) {
    val bgColor = when (style) {
        SubtitleStylePreset.MINIMAL -> Color(0xBD0C0C0E)
        SubtitleStylePreset.CINEMA -> Color.Transparent
        SubtitleStylePreset.HIGH_CONTRAST -> Color(0xFF000000)
        SubtitleStylePreset.WARM_GOLD -> Color(0xEB0C0C0E)
    }
    val textColor = when {
        subtitleColor != SubtitleColorOption.WHITE -> subtitleColor.swatchColor
        style == SubtitleStylePreset.WARM_GOLD -> Color(0xFFEAD8B5)
        else -> Color(0xFFF5F4F0)
    }
    val shadow = if (style == SubtitleStylePreset.CINEMA) {
        Shadow(color = Color.Black, blurRadius = 8f)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Vesper subtitle preview",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.3f).sp,
                fontWeight = if (style == SubtitleStylePreset.HIGH_CONTRAST) FontWeight.Bold else FontWeight.Medium,
                shadow = shadow
            ),
            color = textColor
        )
    }
}

fun formatStorageSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe < 1024L -> "$safe B"
        safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
        safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    }
}
