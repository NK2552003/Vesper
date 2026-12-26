package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.playback.EqualizerPreset
import com.example.playback.EqualizerState
import com.example.playback.MediaKind
import com.example.playback.PlaybackSnapshot
import com.example.playback.ReverbPreset
import com.example.playback.SleepTimerOption
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlin.math.roundToInt

/**
 * Quick Settings Slide-Over Panel:
 * Clean M3 side sheet exposing advanced playback tuning without duplicating main bar controls:
 * 1. Subtitle delay (-5.0s to +5.0s)
 * 2. Audio delay (-2000ms to +2000ms)
 * 3. 5-band Audio Equalizer + presets
 * 4. Sleep timer (with smooth 10s volume fade-out & End of Track)
 * 5. A–B Repeat loop markers
 */
@Composable
fun QuickSettingsSlideOverPanel(
    visible: Boolean,
    playback: PlaybackSnapshot,
    isFullscreen: Boolean,
    onDismiss: () -> Unit,
    onSubtitleDelayChange: (Long) -> Unit,
    onAudioDelayChange: (Long) -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onSelectEqualizerPreset: (EqualizerPreset) -> Unit,
    onEqualizerBandChange: (Int, Float) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onSetAbPointA: () -> Unit,
    onSetAbPointB: () -> Unit,
    onClearAbRepeat: () -> Unit,
    onStopPlayback: () -> Unit,
    modifier: Modifier = Modifier,
    onBassBoostChange: (Int) -> Unit = {},
    onVirtualizerChange: (Int) -> Unit = {},
    onSelectReverbPreset: (ReverbPreset) -> Unit = {},
    onLoudnessNormalizationChange: (Boolean) -> Unit = {},
    onToggleVideoMirror: (() -> Unit)? = null,
    onCaptureScreenshot: (() -> Unit)? = null,
    onPlayAsAudio: (() -> Unit)? = null,
    onShareMedia: (() -> Unit)? = null
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    BackHandler(enabled = visible) {
        onDismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Translucent scrim to dismiss panel on outside tap
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("quick_settings_scrim")
            )
        }

        // Slide-over frosted glass panel from the end edge
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(VesperMotion.EmphasizedDurationMs)) { it } +
                fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = slideOutHorizontally(tween(VesperMotion.StandardDurationMs)) { it } +
                fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .widthIn(min = 296.dp, max = 368.dp)
                .fillMaxWidth(0.88f)
        ) {
            val panelShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(panelShape)
                    .background(colors.panel.copy(alpha = 0.95f))
                    .testTag("quick_settings_panel")
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (!isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
                        .padding(horizontal = spacing.md, vertical = spacing.md)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.quick_settings_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("quick_settings_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_done),
                                tint = colors.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.xs))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.md)
                    ) {
                        // 0. Pro Video Tools (Mirror, Screenshot, Play as Audio, Share Media)
                        if (
                            playback.mediaKind != MediaKind.AUDIO &&
                            (onToggleVideoMirror != null || onCaptureScreenshot != null || onPlayAsAudio != null || onShareMedia != null)
                        ) {
                            QuickSettingsSectionCard(
                                icon = Icons.Rounded.Tune,
                                title = stringResource(R.string.qs_pro_video_tools)
                            ) {
                                if (onToggleVideoMirror != null || onCaptureScreenshot != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (onToggleVideoMirror != null) {
                                            FilledTonalButton(
                                                onClick = onToggleVideoMirror,
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = if (playback.isVideoMirrored) colors.accent else colors.panelElevated,
                                                    contentColor = if (playback.isVideoMirrored) colors.onAccent else colors.textPrimary
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("qs_video_mirror_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flip,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.qs_mirror_video),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (onCaptureScreenshot != null) {
                                            FilledTonalButton(
                                                onClick = {
                                                    onDismiss()
                                                    onCaptureScreenshot()
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = colors.panelElevated,
                                                    contentColor = colors.textPrimary
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("qs_video_screenshot_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PhotoCamera,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.qs_screenshot),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                if (onPlayAsAudio != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onPlayAsAudio()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colors.accentContainer,
                                            contentColor = colors.onAccentContainer
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("qs_play_as_audio_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Headphones,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.qs_play_as_audio),
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (onShareMedia != null) {
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onShareMedia()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colors.panelElevated,
                                            contentColor = colors.textPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("qs_share_media_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.qs_share_media),
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // 1. Subtitle Delay (-5.0s to +5.0s, 100ms steps)
                        QuickSettingsSectionCard(
                            icon = Icons.Rounded.Subtitles,
                            title = stringResource(R.string.qs_subtitle_delay),
                            trailing = {
                                if (playback.subtitleDelayMs != 0L) {
                                    TextButton(
                                        onClick = { onSubtitleDelayChange(0L) },
                                        modifier = Modifier.testTag("qs_subtitle_delay_reset")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.qs_reset),
                                            color = colors.accent,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        ) {
                            DelayStepperRow(
                                readout = stringResource(
                                    R.string.qs_delay_seconds_format,
                                    playback.subtitleDelayMs / 1000f
                                ),
                                onDecrease = { onSubtitleDelayChange(playback.subtitleDelayMs - 100L) },
                                onIncrease = { onSubtitleDelayChange(playback.subtitleDelayMs + 100L) },
                                decreaseTag = "qs_subtitle_delay_minus",
                                increaseTag = "qs_subtitle_delay_plus",
                                readoutTag = "qs_subtitle_delay_value"
                            )
                        }

                        // 3. Audio Delay (-2000ms to +2000ms, 50ms steps)
                        QuickSettingsSectionCard(
                            icon = Icons.Rounded.GraphicEq,
                            title = stringResource(R.string.qs_audio_delay),
                            trailing = {
                                if (playback.audioDelayMs != 0L) {
                                    TextButton(
                                        onClick = { onAudioDelayChange(0L) },
                                        modifier = Modifier.testTag("qs_audio_delay_reset")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.qs_reset),
                                            color = colors.accent,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        ) {
                            DelayStepperRow(
                                readout = stringResource(R.string.qs_delay_ms_format, playback.audioDelayMs.toInt()),
                                onDecrease = { onAudioDelayChange(playback.audioDelayMs - 50L) },
                                onIncrease = { onAudioDelayChange(playback.audioDelayMs + 50L) },
                                decreaseTag = "qs_audio_delay_minus",
                                increaseTag = "qs_audio_delay_plus",
                                readoutTag = "qs_audio_delay_value"
                            )
                        }

                        // 4. 5-Band Equalizer
                        QuickSettingsSectionCard(
                            icon = Icons.Rounded.Equalizer,
                            title = stringResource(R.string.qs_equalizer),
                            trailing = {
                                Switch(
                                    checked = playback.equalizer.enabled,
                                    onCheckedChange = onEqualizerEnabledChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.onAccent,
                                        checkedTrackColor = colors.accent
                                    ),
                                    modifier = Modifier.testTag("qs_eq_toggle")
                                )
                            }
                        ) {
                            val presets = listOf(
                                EqualizerPreset.FLAT to stringResource(R.string.qs_eq_preset_flat),
                                EqualizerPreset.CINEMA to stringResource(R.string.qs_eq_preset_cinema),
                                EqualizerPreset.VOICE to stringResource(R.string.qs_eq_preset_voice),
                                EqualizerPreset.BASS to stringResource(R.string.qs_eq_preset_bass),
                                EqualizerPreset.ACOUSTIC to stringResource(R.string.qs_eq_preset_acoustic),
                                EqualizerPreset.NIGHT to stringResource(R.string.qs_eq_preset_night)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("qs_eq_presets_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                presets.forEach { (preset, label) ->
                                    QuickChoicePill(
                                        label = label,
                                        selected = playback.equalizer.enabled && playback.equalizer.preset == preset,
                                        onClick = { onSelectEqualizerPreset(preset) },
                                        testTag = "qs_eq_preset_${preset.name.lowercase()}"
                                    )
                                }
                            }

                            VesperSectionReveal(visible = playback.equalizer.enabled) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = spacing.xs)
                                ) {
                                    EqualizerState.BAND_LABELS.forEachIndexed { idx, freq ->
                                        val db = playback.equalizer.bandLevelsDb.getOrElse(idx) { 0f }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = freq,
                                                style = VesperTheme.timecodeStyle,
                                                color = colors.textSecondary,
                                                modifier = Modifier.width(46.dp)
                                            )
                                            Slider(
                                                value = db,
                                                onValueChange = { onEqualizerBandChange(idx, it) },
                                                valueRange = EqualizerState.MIN_DB..EqualizerState.MAX_DB,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = colors.accent,
                                                    activeTrackColor = colors.accent,
                                                    inactiveTrackColor = colors.trackBackground
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("qs_eq_band_$idx")
                                            )
                                            Text(
                                                text = "${if (db >= 0f) "+" else ""}${db.roundToInt()}",
                                                style = VesperTheme.timecodeStyle,
                                                color = colors.textPrimary,
                                                modifier = Modifier.width(30.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Bass Boost (0..1000 -> 0..100%)
                                    val bassPct = (playback.equalizer.bassBoostStrength / 10f).roundToInt().coerceIn(0, 100)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.qs_bass_boost),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            modifier = Modifier.width(74.dp)
                                        )
                                        Slider(
                                            value = playback.equalizer.bassBoostStrength.toFloat(),
                                            onValueChange = { onBassBoostChange(it.roundToInt()) },
                                            valueRange = 0f..1000f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = colors.accent,
                                                activeTrackColor = colors.accent,
                                                inactiveTrackColor = colors.trackBackground
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("qs_bass_boost_slider")
                                        )
                                        Text(
                                            text = "$bassPct%",
                                            style = VesperTheme.timecodeStyle,
                                            color = colors.textPrimary,
                                            modifier = Modifier.width(36.dp)
                                        )
                                    }

                                    // 3D Surround Virtualizer (0..1000 -> 0..100%)
                                    val virtPct = (playback.equalizer.virtualizerStrength / 10f).roundToInt().coerceIn(0, 100)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.qs_virtualizer),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            modifier = Modifier.width(74.dp)
                                        )
                                        Slider(
                                            value = playback.equalizer.virtualizerStrength.toFloat(),
                                            onValueChange = { onVirtualizerChange(it.roundToInt()) },
                                            valueRange = 0f..1000f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = colors.accent,
                                                activeTrackColor = colors.accent,
                                                inactiveTrackColor = colors.trackBackground
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("qs_virtualizer_slider")
                                        )
                                        Text(
                                            text = "$virtPct%",
                                            style = VesperTheme.timecodeStyle,
                                            color = colors.textPrimary,
                                            modifier = Modifier.width(36.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Reverb Preset Selector (always accessible even when 5-band EQ is off)
                            Text(
                                text = stringResource(R.string.qs_reverb_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("qs_reverb_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ReverbPreset.entries.forEach { reverb ->
                                    QuickChoicePill(
                                        label = reverb.label,
                                        selected = playback.equalizer.reverbPreset == reverb,
                                        onClick = { onSelectReverbPreset(reverb) },
                                        testTag = "qs_reverb_${reverb.name.lowercase()}"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Volume Normalization (LoudnessEnhancer)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.qs_loudness_norm_title),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.qs_loudness_norm_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                                Switch(
                                    checked = playback.equalizer.loudnessNormalizationEnabled,
                                    onCheckedChange = onLoudnessNormalizationChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.onAccent,
                                        checkedTrackColor = colors.accent
                                    ),
                                    modifier = Modifier.testTag("qs_loudness_norm_switch")
                                )
                            }
                        }

                        // 5. Sleep Timer (with smooth volume fade-out)
                        QuickSettingsSectionCard(
                            icon = Icons.Rounded.Bedtime,
                            title = stringResource(R.string.qs_sleep_timer),
                            trailing = {
                                when {
                                    playback.sleepTimerOption == SleepTimerOption.END_OF_MEDIA -> {
                                        Text(
                                            text = stringResource(R.string.qs_sleep_end_active),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accent
                                        )
                                    }
                                    playback.sleepTimerRemainingMs != null -> {
                                        Text(
                                            text = stringResource(
                                                R.string.qs_sleep_remaining_format,
                                                formatTimecode(playback.sleepTimerRemainingMs)
                                            ),
                                            style = VesperTheme.timecodeStyle,
                                            color = colors.accent,
                                            modifier = Modifier.testTag("qs_sleep_countdown")
                                        )
                                    }
                                }
                            }
                        ) {
                            val sleepOptions = listOf(
                                SleepTimerOption.OFF to stringResource(R.string.qs_sleep_off),
                                SleepTimerOption.MIN_15 to stringResource(R.string.qs_sleep_15m),
                                SleepTimerOption.MIN_30 to stringResource(R.string.qs_sleep_30m),
                                SleepTimerOption.MIN_45 to stringResource(R.string.qs_sleep_45m),
                                SleepTimerOption.MIN_60 to stringResource(R.string.qs_sleep_60m),
                                SleepTimerOption.END_OF_MEDIA to stringResource(R.string.qs_sleep_end_of_media)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("qs_sleep_options_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                sleepOptions.forEach { (option, label) ->
                                    QuickChoicePill(
                                        label = label,
                                        selected = playback.sleepTimerOption == option,
                                        onClick = { onSelectSleepTimer(option) },
                                        testTag = "qs_sleep_${option.name.lowercase()}"
                                    )
                                }
                            }
                        }

                        // 6. A–B Repeat
                        QuickSettingsSectionCard(
                            icon = Icons.Rounded.Repeat,
                            title = stringResource(R.string.qs_ab_repeat)
                        ) {
                            val statusText = when {
                                playback.abRepeatStartMs != null && playback.abRepeatEndMs != null ->
                                    stringResource(
                                        R.string.qs_ab_active_format,
                                        formatTimecode(playback.abRepeatStartMs),
                                        formatTimecode(playback.abRepeatEndMs)
                                    )
                                playback.abRepeatStartMs != null ->
                                    stringResource(
                                        R.string.qs_ab_point_a_only_format,
                                        formatTimecode(playback.abRepeatStartMs)
                                    )
                                else -> stringResource(R.string.qs_ab_inactive_hint)
                            }

                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (playback.isAbRepeatLoopActive) colors.accent else colors.textSecondary,
                                modifier = Modifier.testTag("qs_ab_status")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onSetAbPointA,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (playback.abRepeatStartMs != null) colors.accentContainer else colors.panelElevated,
                                        contentColor = if (playback.abRepeatStartMs != null) colors.accent else colors.textPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("qs_ab_set_a")
                                ) {
                                    Text(text = stringResource(R.string.qs_set_a), style = MaterialTheme.typography.labelLarge)
                                }

                                FilledTonalButton(
                                    onClick = onSetAbPointB,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (playback.abRepeatEndMs != null) colors.accentContainer else colors.panelElevated,
                                        contentColor = if (playback.abRepeatEndMs != null) colors.accent else colors.textPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("qs_ab_set_b")
                                ) {
                                    Text(text = stringResource(R.string.qs_set_b), style = MaterialTheme.typography.labelLarge)
                                }

                                if (playback.abRepeatStartMs != null || playback.abRepeatEndMs != null) {
                                    FilledTonalButton(
                                        onClick = onClearAbRepeat,
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = colors.panelElevated,
                                            contentColor = colors.textSecondary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("qs_ab_clear")
                                    ) {
                                        Text(text = stringResource(R.string.qs_clear_ab), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        // Compact stop playback action
                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                onStopPlayback()
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.panelElevated,
                                contentColor = colors.textPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = spacing.xs, bottom = spacing.md)
                                .heightIn(min = 48.dp)
                                .testTag("qs_stop_playback_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.more_stop_playback), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSettingsSectionCard(
    icon: ImageVector,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Surface(
        color = colors.panel.copy(alpha = 0.84f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                }
                trailing?.invoke()
            }

            content()
        }
    }
}

@Composable
private fun DelayStepperRow(
    readout: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseTag: String,
    increaseTag: String,
    readoutTag: String
) {
    val colors = VesperTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            color = colors.panelElevated,
            shape = RoundedCornerShape(999.dp)
        ) {
            IconButton(
                onClick = onDecrease,
                modifier = Modifier.testTag(decreaseTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.cd_decrease_delay),
                    tint = colors.textPrimary
                )
            }
        }

        Text(
            text = readout,
            style = VesperTheme.timecodeStyle,
            color = colors.textPrimary,
            modifier = Modifier.testTag(readoutTag)
        )

        Surface(
            color = colors.panelElevated,
            shape = RoundedCornerShape(999.dp)
        ) {
            IconButton(
                onClick = onIncrease,
                modifier = Modifier.testTag(increaseTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.cd_increase_delay),
                    tint = colors.textPrimary
                )
            }
        }
    }
}

@Composable
private fun QuickChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    VesperFilterPill(
        label = label,
        selected = selected,
        onClick = onClick,
        testTag = testTag
    )
}
