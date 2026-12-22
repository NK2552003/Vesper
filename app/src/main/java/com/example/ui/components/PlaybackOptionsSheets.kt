package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.playback.AspectRatioMode
import com.example.playback.MediaKind
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackSpeedPresets
import com.example.playback.detectStreamProtocol
import com.example.playback.formatSpeedLabel
import com.example.playback.formatTimecode
import com.example.ui.ActivePlayerSheet
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.SubtitleStylePreset
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Screen 7 — Adaptive Track Sheets:
 * - Compact phones (< 720.dp): Material 3 ModalBottomSheet
 * - Tablets & Desktops (>= 720.dp): Frosted glass floating Popover anchored top-end
 * Supports unified 3-tab switching across Subtitles (with size + color swatches),
 * Audio Tracks, and Video Info, plus dedicated Speed and Aspect Ratio sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerOptionsModalSheet(
    activeSheet: ActivePlayerSheet,
    playback: PlaybackSnapshot,
    subtitleFontSizeSp: Float,
    subtitleStyle: SubtitleStylePreset,
    subtitleColor: SubtitleColorOption,
    aspectRatioMode: AspectRatioMode,
    usePopover: Boolean,
    isFullscreen: Boolean,
    onSelectSheet: (ActivePlayerSheet) -> Unit,
    onDismiss: () -> Unit,
    onLoadExternalSubtitle: () -> Unit,
    onSelectSubtitleTrack: (MediaTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleColorChange: (SubtitleColorOption) -> Unit,
    onSelectAudioTrack: (MediaTrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (usePopover) {
        TrackPopoverOverlay(
            activeSheet = activeSheet,
            isFullscreen = isFullscreen,
            onDismiss = onDismiss,
            modifier = modifier
        ) {
            SheetBodyContent(
                activeSheet = activeSheet,
                playback = playback,
                subtitleFontSizeSp = subtitleFontSizeSp,
                subtitleStyle = subtitleStyle,
                subtitleColor = subtitleColor,
                aspectRatioMode = aspectRatioMode,
                showCloseButton = true,
                onSelectSheet = onSelectSheet,
                onDismiss = onDismiss,
                onLoadExternalSubtitle = onLoadExternalSubtitle,
                onSelectSubtitleTrack = onSelectSubtitleTrack,
                onDisableSubtitles = onDisableSubtitles,
                onSubtitleSizeChange = onSubtitleSizeChange,
                onSubtitleColorChange = onSubtitleColorChange,
                onSelectAudioTrack = onSelectAudioTrack,
                onSelectSpeed = onSelectSpeed,
                onSelectAspectRatio = onSelectAspectRatio
            )
        }
        return
    }

    if (activeSheet == ActivePlayerSheet.NONE) return

    val colors = VesperTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.panel,
        contentColor = colors.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.textMuted.copy(alpha = 0.4f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .testTag("track_bottom_sheet")
        ) {
            SheetBodyContent(
                activeSheet = activeSheet,
                playback = playback,
                subtitleFontSizeSp = subtitleFontSizeSp,
                subtitleStyle = subtitleStyle,
                subtitleColor = subtitleColor,
                aspectRatioMode = aspectRatioMode,
                showCloseButton = false,
                onSelectSheet = onSelectSheet,
                onDismiss = onDismiss,
                onLoadExternalSubtitle = onLoadExternalSubtitle,
                onSelectSubtitleTrack = onSelectSubtitleTrack,
                onDisableSubtitles = onDisableSubtitles,
                onSubtitleSizeChange = onSubtitleSizeChange,
                onSubtitleColorChange = onSubtitleColorChange,
                onSelectAudioTrack = onSelectAudioTrack,
                onSelectSpeed = onSelectSpeed,
                onSelectAspectRatio = onSelectAspectRatio
            )
        }
    }
}

@Composable
private fun TrackPopoverOverlay(
    activeSheet: ActivePlayerSheet,
    isFullscreen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val visible = activeSheet != ActivePlayerSheet.NONE
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("track_popover_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                scaleIn(tween(VesperMotion.StandardDurationMs), initialScale = 0.94f),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)) +
                scaleOut(tween(VesperMotion.FastDurationMs), targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(top = 74.dp, end = spacing.lg, bottom = spacing.lg)
        ) {
            val shape = RoundedCornerShape(spacing.panelRadius)
            Box(
                modifier = Modifier
                    .widthIn(min = 340.dp, max = 420.dp)
                    .heightIn(max = 560.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = shape,
                        ambientColor = colors.glassShadow,
                        spotColor = colors.glassShadow
                    )
                    .clip(shape)
                    .background(colors.panel)
                    .testTag("track_sheet_popover")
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
}

@Composable
private fun SheetBodyContent(
    activeSheet: ActivePlayerSheet,
    playback: PlaybackSnapshot,
    subtitleFontSizeSp: Float,
    subtitleStyle: SubtitleStylePreset,
    subtitleColor: SubtitleColorOption,
    aspectRatioMode: AspectRatioMode,
    showCloseButton: Boolean,
    onSelectSheet: (ActivePlayerSheet) -> Unit,
    onDismiss: () -> Unit,
    onLoadExternalSubtitle: () -> Unit,
    onSelectSubtitleTrack: (MediaTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleColorChange: (SubtitleColorOption) -> Unit,
    onSelectAudioTrack: (MediaTrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAspectRatio: (AspectRatioMode) -> Unit
) {
    val isTrackFamily = activeSheet == ActivePlayerSheet.SUBTITLES ||
        activeSheet == ActivePlayerSheet.AUDIO_TRACKS ||
        activeSheet == ActivePlayerSheet.VIDEO_INFO

    if (isTrackFamily) {
        TrackSheetTabHeader(
            activeSheet = activeSheet,
            showCloseButton = showCloseButton,
            onSelectSheet = onSelectSheet,
            onDismiss = onDismiss
        )
        Spacer(modifier = Modifier.height(VesperTheme.spacing.md))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        when (activeSheet) {
            ActivePlayerSheet.SUBTITLES -> SubtitlesSheetContent(
                subtitleTracks = playback.subtitleTracks,
                subtitlesEnabled = playback.subtitlesEnabled,
                subtitleFontSizeSp = subtitleFontSizeSp,
                subtitleStyle = subtitleStyle,
                subtitleColor = subtitleColor,
                onLoadExternalSubtitle = {
                    onDismiss()
                    onLoadExternalSubtitle()
                },
                onSelectTrack = {
                    onSelectSubtitleTrack(it)
                    onDismiss()
                },
                onDisable = {
                    onDisableSubtitles()
                    onDismiss()
                },
                onSizeChange = onSubtitleSizeChange,
                onColorChange = onSubtitleColorChange
            )

            ActivePlayerSheet.AUDIO_TRACKS -> AudioTracksSheetContent(
                audioTracks = playback.audioTracks,
                onSelectTrack = {
                    onSelectAudioTrack(it)
                    onDismiss()
                }
            )

            ActivePlayerSheet.VIDEO_INFO -> VideoInfoSheetContent(
                playback = playback,
                aspectRatioMode = aspectRatioMode
            )

            ActivePlayerSheet.SPEED -> SpeedSheetContent(
                currentSpeed = playback.playbackSpeed,
                showCloseButton = showCloseButton,
                onDismiss = onDismiss,
                onSelectSpeed = onSelectSpeed
            )

            ActivePlayerSheet.ASPECT_RATIO -> AspectRatioSheetContent(
                currentMode = aspectRatioMode,
                showCloseButton = showCloseButton,
                onDismiss = onDismiss,
                onSelectMode = {
                    onSelectAspectRatio(it)
                    onDismiss()
                }
            )

            ActivePlayerSheet.NONE -> Unit
        }
    }
}

@Composable
private fun TrackSheetTabHeader(
    activeSheet: ActivePlayerSheet,
    showCloseButton: Boolean,
    onSelectSheet: (ActivePlayerSheet) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(999.dp))
                .background(colors.panelElevated)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val tabs = listOf(
                Triple(ActivePlayerSheet.SUBTITLES, stringResource(R.string.track_tab_subtitles), "track_tab_subtitles"),
                Triple(ActivePlayerSheet.AUDIO_TRACKS, stringResource(R.string.track_tab_audio), "track_tab_audio"),
                Triple(ActivePlayerSheet.VIDEO_INFO, stringResource(R.string.track_tab_info), "track_tab_info")
            )
            tabs.forEach { (sheet, label, tag) ->
                val selected = activeSheet == sheet
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) colors.accent else Color.Transparent)
                        .semantics { semanticsSelected = selected }
                        .clickable(role = Role.Tab) { onSelectSheet(sheet) }
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag(tag)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.onAccent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showCloseButton) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("track_popover_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_done),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SubtitlesSheetContent(
    subtitleTracks: List<MediaTrackOption>,
    subtitlesEnabled: Boolean,
    subtitleFontSizeSp: Float,
    subtitleStyle: SubtitleStylePreset,
    subtitleColor: SubtitleColorOption,
    onLoadExternalSubtitle: () -> Unit,
    onSelectTrack: (MediaTrackOption) -> Unit,
    onDisable: () -> Unit,
    onSizeChange: (Float) -> Unit,
    onColorChange: (SubtitleColorOption) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    // Load external .srt / .vtt / .ass file
    FilledTonalButton(
        onClick = onLoadExternalSubtitle,
        shape = RoundedCornerShape(spacing.itemRadius),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = colors.accentContainer,
            contentColor = colors.onAccentContainer
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("load_subtitle_file_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.Subtitles,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.subtitles_load_file),
            style = MaterialTheme.typography.labelLarge
        )
    }

    Spacer(modifier = Modifier.height(spacing.md))

    // Off option
    SelectableOptionRow(
        label = stringResource(R.string.subtitles_off),
        subtitle = null,
        selected = !subtitlesEnabled,
        onClick = onDisable,
        testTag = "subtitle_off_option"
    )

    Spacer(modifier = Modifier.height(spacing.xs))

    if (subtitleTracks.isEmpty()) {
        Text(
            text = stringResource(R.string.subtitles_no_embedded),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(vertical = spacing.sm, horizontal = spacing.xs)
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            subtitleTracks.forEach { track ->
                val badge = if (track.isExternal) stringResource(R.string.subtitles_external_prefix) else track.language
                SelectableOptionRow(
                    label = track.label,
                    subtitle = badge,
                    selected = subtitlesEnabled && track.isSelected,
                    onClick = { onSelectTrack(track) },
                    testTag = "subtitle_track_${track.id}"
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(spacing.lg))

    // Subtitle color swatches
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
            .testTag("subtitle_color_row"),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubtitleColorOption.entries.forEach { option ->
            val selected = option == subtitleColor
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
                    .clickable(role = Role.RadioButton) { onColorChange(option) }
                    .testTag("subtitle_color_${option.name.lowercase()}")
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

    Spacer(modifier = Modifier.height(spacing.md))

    // Subtitle size slider + live preview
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
            text = stringResource(R.string.subtitles_size_format, subtitleFontSizeSp.roundToInt()),
            style = VesperTheme.timecodeStyle,
            color = colors.accent
        )
    }

    Spacer(modifier = Modifier.height(spacing.xs))

    Slider(
        value = subtitleFontSizeSp,
        onValueChange = onSizeChange,
        valueRange = 12f..32f,
        steps = 9,
        colors = SliderDefaults.colors(
            thumbColor = colors.accent,
            activeTrackColor = colors.accent,
            inactiveTrackColor = colors.panelElevated
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subtitle_size_slider")
    )

    Spacer(modifier = Modifier.height(spacing.xs))

    val previewTextColor = if (subtitleColor != SubtitleColorOption.WHITE) {
        subtitleColor.swatchColor
    } else if (subtitleStyle == SubtitleStylePreset.WARM_GOLD) {
        Color(0xFFEAD8B5)
    } else {
        Color(0xFFF5F4F0)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.itemRadius))
            .background(Color(0xFF0E1014))
            .padding(vertical = 14.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Vesper subtitle preview",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = subtitleFontSizeSp.sp,
                lineHeight = (subtitleFontSizeSp * 1.3f).sp,
                fontWeight = if (subtitleStyle == SubtitleStylePreset.HIGH_CONTRAST) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
                shadow = if (subtitleStyle == SubtitleStylePreset.CINEMA) {
                    Shadow(color = Color.Black, blurRadius = 8f)
                } else {
                    null
                }
            ),
            color = previewTextColor,
            modifier = Modifier.testTag("subtitle_live_preview")
        )
    }
}

@Composable
private fun AudioTracksSheetContent(
    audioTracks: List<MediaTrackOption>,
    onSelectTrack: (MediaTrackOption) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    if (audioTracks.isEmpty()) {
        Text(
            text = stringResource(R.string.audio_tracks_none),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(vertical = spacing.md)
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            audioTracks.forEach { track ->
                SelectableOptionRow(
                    label = track.label,
                    subtitle = track.language,
                    selected = track.isSelected,
                    onClick = { onSelectTrack(track) },
                    testTag = "audio_track_${track.id}"
                )
            }
        }
    }
}

@Composable
private fun VideoInfoSheetContent(
    playback: PlaybackSnapshot,
    aspectRatioMode: AspectRatioMode
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val unavailable = stringResource(R.string.video_info_unavailable)

    val sourceValue = if (playback.isNetworkStream) {
        detectStreamProtocol(playback.mediaUri?.toString().orEmpty())
    } else {
        stringResource(R.string.video_info_source_local)
    }

    val resolutionValue = if (playback.videoWidth > 0 && playback.videoHeight > 0) {
        val dims = "${playback.videoWidth} × ${playback.videoHeight}"
        val badge = playback.videoQualityBadge
        if (badge != null) "$dims • $badge" else dims
    } else if (playback.mediaKind == MediaKind.AUDIO) {
        stringResource(R.string.library_filter_audio)
    } else {
        unavailable
    }

    val videoCodecValue = buildList {
        playback.videoCodec?.let { add(it) }
        if (playback.videoFrameRate > 0f) {
            add("${playback.videoFrameRate.roundToInt()} fps")
        }
    }.joinToString(" • ").ifBlank { unavailable }

    val audioCodecValue = buildList {
        playback.audioCodec?.let { add(it) }
        if (playback.audioChannels > 0) add("${playback.audioChannels} ch")
        if (playback.audioSampleRateHz > 0) {
            add("${String.format("%.1f", playback.audioSampleRateHz / 1000f)} kHz")
        }
    }.joinToString(" • ").ifBlank { unavailable }

    val aspectLabel = when (aspectRatioMode) {
        AspectRatioMode.FIT -> stringResource(R.string.aspect_fit)
        AspectRatioMode.FILL -> stringResource(R.string.aspect_fill)
        AspectRatioMode.STRETCH -> stringResource(R.string.aspect_stretch)
        AspectRatioMode.RATIO_16_9 -> stringResource(R.string.aspect_16_9)
        AspectRatioMode.RATIO_4_3 -> stringResource(R.string.aspect_4_3)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_info_content"),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Text(
            text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = spacing.xs)
        )

        InfoKeyValueRow(
            label = stringResource(R.string.video_info_source),
            value = sourceValue,
            testTag = "video_info_source"
        )
        if (playback.mediaKind != MediaKind.AUDIO) {
            InfoKeyValueRow(
                label = stringResource(R.string.video_info_resolution),
                value = resolutionValue,
                testTag = "video_info_resolution"
            )
            InfoKeyValueRow(
                label = stringResource(R.string.video_info_video_codec),
                value = videoCodecValue,
                testTag = "video_info_video_codec"
            )
        }
        InfoKeyValueRow(
            label = stringResource(R.string.video_info_audio_codec),
            value = audioCodecValue,
            testTag = "video_info_audio_codec"
        )
        InfoKeyValueRow(
            label = stringResource(R.string.video_info_duration),
            value = if (playback.durationMs > 0L) formatTimecode(playback.durationMs) else unavailable,
            testTag = "video_info_duration"
        )
        InfoKeyValueRow(
            label = stringResource(R.string.video_info_speed),
            value = stringResource(R.string.speed_format, formatSpeedLabel(playback.playbackSpeed)),
            testTag = "video_info_speed"
        )
        if (playback.mediaKind != MediaKind.AUDIO) {
            InfoKeyValueRow(
                label = stringResource(R.string.video_info_aspect),
                value = aspectLabel,
                testTag = "video_info_aspect"
            )
        }
    }
}

@Composable
private fun InfoKeyValueRow(
    label: String,
    value: String,
    testTag: String
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.itemRadius))
            .background(colors.panelElevated)
            .padding(horizontal = spacing.md, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.width(spacing.sm))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SpeedSheetContent(
    currentSpeed: Float,
    showCloseButton: Boolean,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.speed_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.speed_format, formatSpeedLabel(currentSpeed)),
                style = VesperTheme.timecodeStyle,
                color = colors.accent
            )
            if (showCloseButton) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_done),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(spacing.md))

    Slider(
        value = currentSpeed,
        onValueChange = { raw ->
            val snapped = (raw * 4f).roundToInt() / 4f
            onSelectSpeed(snapped.coerceIn(0.25f, 2.0f))
        },
        valueRange = 0.25f..2.0f,
        steps = 6,
        colors = SliderDefaults.colors(
            thumbColor = colors.accent,
            activeTrackColor = colors.accent,
            inactiveTrackColor = colors.panelElevated
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("speed_slider")
    )

    Spacer(modifier = Modifier.height(spacing.md))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaybackSpeedPresets.forEach { preset ->
            val selected = abs(currentSpeed - preset) < 0.02f
            Surface(
                onClick = { onSelectSpeed(preset) },
                shape = RoundedCornerShape(spacing.itemRadius),
                color = if (selected) colors.accent else colors.panelElevated,
                contentColor = if (selected) colors.onAccent else colors.textPrimary,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("speed_preset_${formatSpeedLabel(preset)}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.speed_format, formatSpeedLabel(preset)),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun AspectRatioSheetContent(
    currentMode: AspectRatioMode,
    showCloseButton: Boolean,
    onDismiss: () -> Unit,
    onSelectMode: (AspectRatioMode) -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.aspect_ratio_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary
        )
        if (showCloseButton) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_done),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(spacing.md))

    val options = listOf(
        AspectRatioMode.FIT to stringResource(R.string.aspect_fit),
        AspectRatioMode.FILL to stringResource(R.string.aspect_fill),
        AspectRatioMode.STRETCH to stringResource(R.string.aspect_stretch),
        AspectRatioMode.RATIO_16_9 to stringResource(R.string.aspect_16_9),
        AspectRatioMode.RATIO_4_3 to stringResource(R.string.aspect_4_3)
    )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        options.forEach { (mode, label) ->
            SelectableOptionRow(
                label = label,
                subtitle = null,
                selected = mode == currentMode,
                onClick = { onSelectMode(mode) },
                testTag = "aspect_ratio_${mode.name.lowercase()}"
            )
        }
    }
}

@Composable
private fun SelectableOptionRow(
    label: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spacing.itemRadius))
            .background(if (selected) colors.accentContainer else colors.panelElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) colors.onAccentContainer else colors.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }
        }

        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
