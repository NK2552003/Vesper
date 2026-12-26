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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.BuildConfig
import com.example.R
import com.example.data.SkipLengthPresets
import com.example.data.UserPreferences
import com.example.playback.PlaybackSpeedPresets
import com.example.playback.formatSpeedLabel
import com.example.ui.components.SegmentedToggleOption
import com.example.ui.components.VesperFloatingGlassHeader
import com.example.ui.components.VesperSegmentedToggleGroup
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
    onSubtitleStyleChange: (SubtitleStylePreset) -> Unit,
    onSubtitleColorChange: (SubtitleColorOption) -> Unit = {},
    onSubtitleFontSizeChange: (Float) -> Unit,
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
    val isHeaderScrolled by remember {
        derivedStateOf { settingsScrollState.value > 12 }
    }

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
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(80.dp)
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

                // Live subtitle style & color preview on dark cinema stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(spacing.itemRadius))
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

            // 3. Gestures Section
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
                        shape = RoundedCornerShape(spacing.itemRadius),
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

            // Clearance above the floating iOS 27 Glass Dock + optional Mini Player bar
            Spacer(modifier = Modifier.height(if (hasMiniPlayer) 184.dp else 104.dp))
        }

        // Compact top header (clean with sub-heading at top, floating blur pill when scrolled)
        VesperFloatingGlassHeader(
            title = stringResource(R.string.settings_title),
            subtitle = stringResource(R.string.settings_subtitle),
            isScrolled = isHeaderScrolled,
            backdropState = backdropState,
            maxWidth = 760.dp,
            leading = if (showBackButton) {
                {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back_home),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else null,
            headerTestTag = "settings_floating_header",
            modifier = Modifier.align(Alignment.TopCenter)
        )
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
    val spacing = VesperTheme.spacing
    val interactionSource = remember(testTag) { MutableInteractionSource() }
    val shape = RoundedCornerShape(spacing.chipRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics { semanticsSelected = selected }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .heightIn(min = 34.dp)
                .clip(shape)
                .background(if (selected) colors.accent else colors.panelElevated)
                .indication(interactionSource, ripple(bounded = true, color = colors.accent))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onAccent else colors.textPrimary,
                maxLines = 1
            )
        }
    }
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
