package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Forward5
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Replay5
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SubtitlesOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.playback.MediaKind
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.SleepTimerOption
import com.example.playback.formatSpeedLabel
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme

/**
 * Screen 5 — Player Controls Overlay:
 * - Top bar: Back, Title (+ quality badge), Playlist, Subtitles, Audio, and More menu
 * - Center: Large Play/Pause with Skip Back / Forward (and Prev/Next when playlist > 1)
 * - Bottom bar: Seek bar with preview time, Elapsed / tappable Remaining time,
 *   Speed chip, Aspect Ratio, Lock, Rotate, PiP, and Fullscreen (plus desktop Volume slider)
 * Zero duplicate controls, zero heavy borders, zero gradients, >= 48.dp touch targets everywhere.
 */
@Composable
fun PlayerControlsOverlay(
    visible: Boolean,
    playback: PlaybackSnapshot,
    skipSeconds: Int,
    isFullscreen: Boolean,
    isPlaylistVisible: Boolean,
    isQuickSettingsVisible: Boolean,
    isPipSupported: Boolean,
    showRemainingTime: Boolean,
    onPlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleRemainingTime: () -> Unit,
    onEnterPip: () -> Unit,
    onLockScreen: () -> Unit,
    onCloseMedia: () -> Unit,
    onTogglePlaylist: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenAudioTracks: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAspectRatio: () -> Unit,
    onHoverControlsChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors

    val replayIcon = when (skipSeconds) {
        5 -> Icons.Rounded.Replay5
        10 -> Icons.Rounded.Replay10
        30 -> Icons.Rounded.Replay30
        else -> Icons.Rounded.FastRewind
    }
    val forwardIcon = when (skipSeconds) {
        5 -> Icons.Rounded.Forward5
        10 -> Icons.Rounded.Forward10
        30 -> Icons.Rounded.Forward30
        else -> Icons.Rounded.FastForward
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompact = maxWidth < 600.dp

        // 1. Top floating bar: Back, Title (+ quality badge), Playlist, Subtitles, Audio, More
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                slideInVertically(tween(VesperMotion.StandardDurationMs)) { -it / 3 },
            exit = fadeOut(tween(VesperMotion.StandardDurationMs)) +
                slideOutVertically(tween(VesperMotion.StandardDurationMs)) { -it / 3 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = spacing.md, vertical = spacing.sm)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                FrostedFloatingSurface(
                    radius = 999.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .hoverObserver(onHoverControlsChanged)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.xs, vertical = spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                        ) {
                            VesperIconButtonWithTooltip(
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_close_media),
                                tooltipText = stringResource(R.string.action_back_home),
                                onClick = onCloseMedia,
                                testTag = "player_close_button"
                            )

                            Text(
                                text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            playback.videoQualityBadge?.let { badge ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.accentContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                        .testTag("video_quality_badge")
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VesperIconButtonWithTooltip(
                                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                contentDescription = stringResource(R.string.cd_playlist),
                                tooltipText = stringResource(R.string.tooltip_playlist),
                                tint = if (isPlaylistVisible) colors.accent else colors.textPrimary,
                                onClick = onTogglePlaylist,
                                testTag = "player_playlist_button"
                            )

                            VesperIconButtonWithTooltip(
                                icon = if (playback.subtitlesEnabled) Icons.Rounded.Subtitles else Icons.Rounded.SubtitlesOff,
                                contentDescription = stringResource(R.string.cd_subtitles),
                                tooltipText = stringResource(R.string.tooltip_subtitles),
                                tint = if (playback.subtitlesEnabled && playback.subtitleTracks.any { it.isSelected }) {
                                    colors.accent
                                } else {
                                    colors.textPrimary
                                },
                                onClick = onOpenSubtitles,
                                testTag = "bar_subtitles_button"
                            )

                            VesperIconButtonWithTooltip(
                                icon = Icons.Rounded.Audiotrack,
                                contentDescription = stringResource(R.string.cd_audio_track),
                                tooltipText = stringResource(R.string.tooltip_audio_tracks),
                                onClick = onOpenAudioTracks,
                                testTag = "bar_audio_tracks_button"
                            )

                            val hasActiveQuickTuning = isQuickSettingsVisible ||
                                playback.subtitleDelayMs != 0L ||
                                playback.audioDelayMs != 0L ||
                                playback.equalizer.enabled ||
                                playback.sleepTimerOption != SleepTimerOption.OFF ||
                                playback.isAbRepeatLoopActive

                            VesperIconButtonWithTooltip(
                                icon = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.cd_quick_settings),
                                tooltipText = stringResource(R.string.quick_settings_title),
                                tint = if (hasActiveQuickTuning) colors.accent else colors.textPrimary,
                                onClick = onOpenQuickSettings,
                                testTag = "player_more_button"
                            )
                        }
                    }
                }
            }
        }

        // 2. Center transport cluster: Prev (when queued), Skip Back, Play/Pause, Skip Forward, Next
        AnimatedVisibility(
            visible = visible && playback.status != PlaybackStatus.LOADING && playback.status != PlaybackStatus.ERROR,
            enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                scaleIn(tween(VesperMotion.StandardDurationMs), initialScale = 0.88f),
            exit = fadeOut(tween(VesperMotion.StandardDurationMs)) +
                scaleOut(tween(VesperMotion.StandardDurationMs), targetScale = 0.88f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.hoverObserver(onHoverControlsChanged),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) spacing.sm else spacing.lg)
            ) {
                if (playback.playlist.size > 1) {
                    CircularIconControl(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous_track),
                        tooltipText = stringResource(R.string.tooltip_previous),
                        enabled = playback.canSkipPrevious,
                        onClick = onPreviousTrack,
                        testTag = "center_previous_button"
                    )
                }

                CircularIconControl(
                    icon = replayIcon,
                    contentDescription = stringResource(R.string.cd_replay_skip),
                    tooltipText = stringResource(R.string.tooltip_replay_format, skipSeconds),
                    onClick = onSkipBack,
                    testTag = "center_skip_back_button"
                )

                CentralPlayPauseButton(
                    isPlaying = playback.isPlaying,
                    onClick = onPlayPause
                )

                CircularIconControl(
                    icon = forwardIcon,
                    contentDescription = stringResource(R.string.cd_forward_skip),
                    tooltipText = stringResource(R.string.tooltip_forward_format, skipSeconds),
                    onClick = onSkipForward,
                    testTag = "center_skip_forward_button"
                )

                if (playback.playlist.size > 1) {
                    CircularIconControl(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tooltipText = stringResource(R.string.tooltip_next),
                        enabled = playback.canSkipNext,
                        onClick = onNextTrack,
                        testTag = "center_next_button"
                    )
                }
            }
        }

        // 3. Bottom floating bar: Seek bar with preview time, elapsed/remaining time,
        //    speed chip, aspect ratio, lock, rotate, PiP, fullscreen (+ volume on wide screens)
        AnimatedVisibility(
            visible = visible && playback.status != PlaybackStatus.ERROR,
            enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                slideInVertically(tween(VesperMotion.StandardDurationMs)) { it / 3 },
            exit = fadeOut(tween(VesperMotion.StandardDurationMs)) +
                slideOutVertically(tween(VesperMotion.StandardDurationMs)) { it / 3 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(if (!isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = spacing.md, vertical = spacing.md)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                FrostedFloatingSurface(
                    radius = spacing.controlBarRadius,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .hoverObserver(onHoverControlsChanged)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isCompact) spacing.md else spacing.lg,
                                vertical = spacing.sm
                            )
                    ) {
                        // Timeline row: Elapsed — Seek bar — Total / Remaining (tappable)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            Text(
                                text = formatTimecode(playback.positionMs),
                                style = VesperTheme.timecodeStyle,
                                color = colors.textPrimary,
                                modifier = Modifier.testTag("current_time_label")
                            )

                            CinematicSeekBar(
                                positionMs = playback.positionMs,
                                bufferedPositionMs = playback.bufferedPositionMs,
                                durationMs = playback.durationMs,
                                enabled = playback.canSeek,
                                onSeek = onSeek,
                                onScrubbingChanged = onScrubbingChanged,
                                modifier = Modifier.weight(1f)
                            )

                            val remainingMs = (playback.durationMs - playback.positionMs).coerceAtLeast(0L)
                            val durationDisplay = if (showRemainingTime && playback.durationMs > 0L) {
                                "-${formatTimecode(remainingMs)}"
                            } else {
                                formatTimecode(playback.durationMs)
                            }
                            val toggleTimeCd = stringResource(R.string.cd_toggle_remaining_time)

                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .semantics { contentDescription = toggleTimeCd }
                                    .clickable(role = Role.Button, onClick = onToggleRemainingTime)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("total_duration_label")
                            ) {
                                Text(
                                    text = durationDisplay,
                                    style = VesperTheme.timecodeStyle,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        // Action row: Speed chip (+ Volume on wide) | Aspect Ratio, Lock, Rotate, PiP, Fullscreen
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs)
                            ) {
                                SpeedChipControl(
                                    speed = playback.playbackSpeed,
                                    onClick = onOpenSpeed
                                )

                                if (!isCompact) {
                                    VolumeControlCluster(
                                        volume = playback.effectiveVolume,
                                        isMuted = playback.isMuted,
                                        sliderWidth = 116.dp,
                                        onToggleMute = onToggleMute,
                                        onVolumeChange = onVolumeChange
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                if (playback.mediaKind != MediaKind.AUDIO) {
                                    VesperIconButtonWithTooltip(
                                        icon = Icons.Rounded.AspectRatio,
                                        contentDescription = stringResource(R.string.cd_aspect_ratio),
                                        tooltipText = stringResource(R.string.tooltip_aspect_ratio),
                                        onClick = onOpenAspectRatio,
                                        testTag = "bar_aspect_ratio_button"
                                    )
                                }

                                VesperIconButtonWithTooltip(
                                    icon = Icons.Rounded.LockOpen,
                                    contentDescription = stringResource(R.string.cd_lock_screen),
                                    tooltipText = stringResource(R.string.tooltip_lock),
                                    onClick = onLockScreen,
                                    testTag = "player_lock_button"
                                )

                                if (playback.mediaKind != MediaKind.AUDIO) {
                                    VesperIconButtonWithTooltip(
                                        icon = Icons.Rounded.ScreenRotation,
                                        contentDescription = stringResource(R.string.cd_rotate_screen),
                                        tooltipText = stringResource(R.string.tooltip_rotate),
                                        onClick = onToggleOrientation,
                                        testTag = "player_rotate_button"
                                    )
                                }

                                if (isPipSupported && playback.mediaKind != MediaKind.AUDIO) {
                                    VesperIconButtonWithTooltip(
                                        icon = Icons.Rounded.PictureInPictureAlt,
                                        contentDescription = stringResource(R.string.cd_pip),
                                        tooltipText = stringResource(R.string.tooltip_pip),
                                        onClick = onEnterPip,
                                        testTag = "player_pip_button"
                                    )
                                }

                                VesperIconButtonWithTooltip(
                                    icon = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = stringResource(
                                        if (isFullscreen) R.string.cd_exit_fullscreen else R.string.cd_enter_fullscreen
                                    ),
                                    tooltipText = stringResource(
                                        if (isFullscreen) R.string.tooltip_exit_fullscreen else R.string.tooltip_enter_fullscreen
                                    ),
                                    onClick = onToggleFullscreen,
                                    testTag = "fullscreen_toggle_button"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedChipControl(
    speed: Float,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    val speedLabel = formatSpeedLabel(speed)
    val isCustom = speed != 1.0f
    val cd = stringResource(R.string.cd_playback_speed)
    val tooltip = stringResource(R.string.tooltip_speed_format, speedLabel)

    TooltipWrapper(tooltipText = tooltip) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(999.dp))
                .semantics { contentDescription = cd }
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 4.dp)
                .testTag("bar_speed_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isCustom) colors.accentContainer else colors.panelElevated)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = stringResource(R.string.speed_format, speedLabel),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCustom) colors.accent else colors.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FrostedFloatingSurface(
    radius: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = VesperTheme.colors
    val shape = RoundedCornerShape(radius)

    Box(
        modifier = modifier
            .shadow(
                elevation = 2.dp,
                shape = shape,
                ambientColor = colors.glassShadow,
                spotColor = colors.glassShadow
            )
            .clip(shape)
            .background(colors.panelTranslucent)
    ) {
        content()
    }
}

@Composable
private fun CentralPlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val colors = VesperTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = VesperMotion.FastDurationMs),
        label = "central_play_scale"
    )
    val cd = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play)
    val tooltipText = stringResource(if (isPlaying) R.string.tooltip_pause else R.string.tooltip_play)

    TooltipWrapper(tooltipText = tooltipText) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(scale)
                .size(VesperTheme.spacing.centralPlaySize)
                .clip(CircleShape)
                .background(colors.accent)
                .testTag("central_play_pause_button")
                .semantics { contentDescription = cd }
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = colors.onAccent),
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(tween(VesperMotion.FastDurationMs)) + scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.8f)) togetherWith
                        (fadeOut(tween(VesperMotion.FastDurationMs)) + scaleOut(tween(VesperMotion.FastDurationMs), targetScale = 0.8f))
                },
                label = "play_pause_icon_transition"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
private fun CircularIconControl(
    icon: ImageVector,
    contentDescription: String,
    tooltipText: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    val colors = VesperTheme.colors
    TooltipWrapper(tooltipText = tooltipText) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = colors.panelTranslucent,
            modifier = Modifier
                .size(52.dp)
                .testTag(testTag)
                .semantics { this.contentDescription = contentDescription }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) colors.textPrimary else colors.textMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun VolumeControlCluster(
    volume: Float,
    isMuted: Boolean,
    sliderWidth: Dp,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val colors = VesperTheme.colors
    val volumeIcon = when {
        isMuted || volume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
        volume < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    val sliderCd = stringResource(R.string.cd_volume_slider)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        VesperIconButtonWithTooltip(
            icon = volumeIcon,
            contentDescription = stringResource(if (isMuted) R.string.cd_unmute else R.string.cd_mute),
            tooltipText = stringResource(if (isMuted) R.string.tooltip_unmute else R.string.tooltip_mute),
            tint = if (isMuted) colors.textMuted else colors.textPrimary,
            onClick = onToggleMute,
            testTag = "mute_toggle_button"
        )

        Slider(
            value = volume.coerceIn(0f, 1f),
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.trackBackground
            ),
            modifier = Modifier
                .width(sliderWidth)
                .testTag("volume_slider")
                .semantics { contentDescription = sliderCd }
        )
    }
}

@Composable
fun VesperIconButtonWithTooltip(
    icon: ImageVector,
    contentDescription: String,
    tooltipText: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    tint: Color = VesperTheme.colors.textPrimary
) {
    val effectiveTint = if (enabled) tint else VesperTheme.colors.textMuted
    TooltipWrapper(tooltipText = tooltipText) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = effectiveTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TooltipWrapper(
    tooltipText: String,
    content: @Composable () -> Unit
) {
    val colors = VesperTheme.colors
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above,
            spacingBetweenTooltipAndAnchor = 8.dp
        ),
        tooltip = {
            PlainTooltip(
                containerColor = colors.panelElevated,
                contentColor = colors.textPrimary,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = tooltipText,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        },
        state = rememberTooltipState(),
        content = content
    )
}

private fun Modifier.hoverObserver(
    onHoverChanged: (Boolean) -> Unit
): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            when (event.type) {
                PointerEventType.Enter -> onHoverChanged(true)
                PointerEventType.Exit -> onHoverChanged(false)
                else -> Unit
            }
        }
    }
}
