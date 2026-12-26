package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.playback.MediaKind
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaybackStatus
import com.example.playback.SleepTimerOption
import com.example.playback.formatSpeedLabel
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val OverlayForeground = Color.White
private val OverlaySecondary = Color(0xD9FFFFFF)
private val OverlayDisabled = Color(0x66FFFFFF)
private val OverlayTextShadow = Shadow(
    color = Color(0xCC000000),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f
)

/**
 * Clean transparent VLC-style Player Controls Overlay:
 * - Zero opaque boxes, zero dark bars, zero solid circles obstructing the video
 * - Crisp white icons and shadowed typography directly over the video frame
 * - Top bar: Back, Title (+ subtle quality tag), Playlist, Subtitles, Audio, Quick Settings
 * - Center: Clean transparent Play/Pause + Skip Back/Forward (+ Prev/Next when queued)
 * - Bottom: Seek bar, Elapsed / Remaining time, Speed chip, 1-tap Aspect Ratio cycle,
 *   Lock, Rotate, PiP, and Fullscreen (+ Volume slider on wide screens)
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
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<PlaybackProgress>? = null
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors
    val fallbackProgressFlow = remember {
        MutableStateFlow(
            PlaybackProgress(
                positionMs = playback.positionMs,
                bufferedPositionMs = playback.bufferedPositionMs,
                durationMs = playback.durationMs
            )
        )
    }
    androidx.compose.runtime.LaunchedEffect(
        progressFlow,
        playback.positionMs,
        playback.bufferedPositionMs,
        playback.durationMs
    ) {
        if (progressFlow == null) {
            fallbackProgressFlow.tryEmit(
                PlaybackProgress(
                    positionMs = playback.positionMs,
                    bufferedPositionMs = playback.bufferedPositionMs,
                    durationMs = playback.durationMs
                )
            )
        }
    }
    val effectiveProgressFlow = progressFlow ?: fallbackProgressFlow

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

        // 1. Top bar — completely transparent over video
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = spacing.sm, vertical = spacing.xs)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .hoverObserver(onHoverControlsChanged)
                        .padding(horizontal = spacing.xxs),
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
                            tint = OverlayForeground,
                            onClick = onCloseMedia,
                            testTag = "player_close_button"
                        )

                        Text(
                            text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
                            style = MaterialTheme.typography.titleMedium.copy(shadow = OverlayTextShadow),
                            color = OverlayForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        playback.videoQualityBadge?.let { badge ->
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(shadow = OverlayTextShadow),
                                color = colors.accent,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .testTag("video_quality_badge")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VesperIconButtonWithTooltip(
                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = stringResource(R.string.cd_playlist),
                            tooltipText = stringResource(R.string.tooltip_playlist),
                            tint = if (isPlaylistVisible) colors.accent else OverlayForeground,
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
                                OverlayForeground
                            },
                            onClick = onOpenSubtitles,
                            testTag = "bar_subtitles_button"
                        )

                        VesperIconButtonWithTooltip(
                            icon = Icons.Rounded.Audiotrack,
                            contentDescription = stringResource(R.string.cd_audio_track),
                            tooltipText = stringResource(R.string.tooltip_audio_tracks),
                            tint = OverlayForeground,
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
                            tint = if (hasActiveQuickTuning) colors.accent else OverlayForeground,
                            onClick = onOpenQuickSettings,
                            testTag = "player_more_button"
                        )
                    }
                }
            }
        }

        // 2. Center transport cluster — transparent crisp white icons (no solid circles hindering video)
        AnimatedVisibility(
            visible = visible && playback.status != PlaybackStatus.LOADING && playback.status != PlaybackStatus.ERROR,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)) +
                scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.92f),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)) +
                scaleOut(tween(VesperMotion.FastDurationMs), targetScale = 0.92f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.hoverObserver(onHoverControlsChanged),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) spacing.md else spacing.xl)
            ) {
                if (playback.playlist.size > 1) {
                    TransparentCenterIconControl(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.cd_previous_track),
                        tooltipText = stringResource(R.string.tooltip_previous),
                        enabled = playback.canSkipPrevious,
                        onClick = onPreviousTrack,
                        testTag = "center_previous_button"
                    )
                }

                TransparentCenterIconControl(
                    icon = replayIcon,
                    contentDescription = stringResource(R.string.cd_replay_skip),
                    tooltipText = stringResource(R.string.tooltip_replay_format, skipSeconds),
                    enabled = playback.canSeek,
                    onClick = onSkipBack,
                    testTag = "center_skip_back_button"
                )

                CentralPlayPauseButton(
                    isPlaying = playback.isPlaying,
                    onClick = onPlayPause
                )

                TransparentCenterIconControl(
                    icon = forwardIcon,
                    contentDescription = stringResource(R.string.cd_forward_skip),
                    tooltipText = stringResource(R.string.tooltip_forward_format, skipSeconds),
                    enabled = playback.canSeek,
                    onClick = onSkipForward,
                    testTag = "center_skip_forward_button"
                )

                if (playback.playlist.size > 1) {
                    TransparentCenterIconControl(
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

        // 3. Bottom controls — completely transparent over video
        AnimatedVisibility(
            visible = visible && playback.status != PlaybackStatus.ERROR,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(if (!isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = spacing.md, vertical = spacing.xs)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .hoverObserver(onHoverControlsChanged)
                ) {
                    // Timeline row isolated to its own composable scope so 250ms ticks
                    // ONLY redraw the seek bar & timecodes (zero overlay/surface recomposition)
                    PlayerTimelineRow(
                        progressFlow = effectiveProgressFlow,
                        isLiveStream = playback.isLiveStream,
                        canSeek = playback.canSeek,
                        showRemainingTime = showRemainingTime,
                        onSeek = onSeek,
                        onScrubbingChanged = onScrubbingChanged,
                        onToggleRemainingTime = onToggleRemainingTime
                    )

                    // Action row: Speed chip (+ Volume on wide) | Aspect Ratio (1-tap cycle), Lock, Rotate, PiP, Fullscreen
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
                                    tint = OverlayForeground,
                                    onClick = onOpenAspectRatio,
                                    testTag = "bar_aspect_ratio_button"
                                )
                            }

                            VesperIconButtonWithTooltip(
                                icon = Icons.Rounded.LockOpen,
                                contentDescription = stringResource(R.string.cd_lock_screen),
                                tooltipText = stringResource(R.string.tooltip_lock),
                                tint = OverlayForeground,
                                onClick = onLockScreen,
                                testTag = "player_lock_button"
                            )

                            if (playback.mediaKind != MediaKind.AUDIO) {
                                VesperIconButtonWithTooltip(
                                    icon = Icons.Rounded.ScreenRotation,
                                    contentDescription = stringResource(R.string.cd_rotate_screen),
                                    tooltipText = stringResource(R.string.tooltip_rotate),
                                    tint = OverlayForeground,
                                    onClick = onToggleOrientation,
                                    testTag = "player_rotate_button"
                                )
                            }

                            if (isPipSupported && playback.mediaKind != MediaKind.AUDIO) {
                                VesperIconButtonWithTooltip(
                                    icon = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = stringResource(R.string.cd_pip),
                                    tooltipText = stringResource(R.string.tooltip_pip),
                                    tint = OverlayForeground,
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
                                tint = OverlayForeground,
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

@Composable
private fun PlayerTimelineRow(
    progressFlow: StateFlow<PlaybackProgress>,
    isLiveStream: Boolean,
    canSeek: Boolean,
    showRemainingTime: Boolean,
    onSeek: (Long) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    onToggleRemainingTime: () -> Unit
) {
    val spacing = VesperTheme.spacing
    val progress by progressFlow.collectAsStateWithLifecycle()
    val durationMs = progress.durationMs
    val positionMs = progress.positionMs

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        if (isLiveStream) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("live_stream_badge")
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF4D4F))
                )
                Text(
                    text = stringResource(R.string.live_badge),
                    style = MaterialTheme.typography.labelMedium.copy(shadow = OverlayTextShadow),
                    color = OverlayForeground
                )
            }
        } else {
            Text(
                text = formatTimecode(positionMs),
                style = VesperTheme.timecodeStyle.copy(shadow = OverlayTextShadow),
                color = OverlayForeground,
                modifier = Modifier.testTag("current_time_label")
            )
        }

        CinematicSeekBar(
            positionMs = positionMs,
            bufferedPositionMs = progress.bufferedPositionMs,
            durationMs = durationMs,
            enabled = canSeek && !isLiveStream,
            isLiveStream = isLiveStream,
            onSeek = onSeek,
            onScrubbingChanged = onScrubbingChanged,
            modifier = Modifier.weight(1f)
        )

        if (!isLiveStream) {
            val hasDuration = durationMs > 0L
            val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
            val durationDisplay = when {
                !hasDuration -> stringResource(R.string.unknown_timecode)
                showRemainingTime -> "-${formatTimecode(remainingMs)}"
                else -> formatTimecode(durationMs)
            }
            val toggleTimeCd = stringResource(R.string.cd_toggle_remaining_time)

            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .semantics { contentDescription = toggleTimeCd }
                    .clickable(
                        enabled = hasDuration,
                        role = Role.Button,
                        onClick = onToggleRemainingTime
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("total_duration_label")
            ) {
                Text(
                    text = durationDisplay,
                    style = VesperTheme.timecodeStyle.copy(shadow = OverlayTextShadow),
                    color = OverlaySecondary
                )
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
                .padding(horizontal = 8.dp)
                .testTag("bar_speed_button")
        ) {
            Text(
                text = stringResource(R.string.speed_format, speedLabel),
                style = MaterialTheme.typography.labelLarge.copy(shadow = OverlayTextShadow),
                color = if (isCustom) colors.accent else OverlayForeground,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CentralPlayPauseButton(
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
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
                .background(Color.Transparent)
                .testTag("central_play_pause_button")
                .semantics { contentDescription = cd }
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = OverlayForeground),
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(tween(VesperMotion.FastDurationMs)) + scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.85f)) togetherWith
                        (fadeOut(tween(VesperMotion.FastDurationMs)) + scaleOut(tween(VesperMotion.FastDurationMs), targetScale = 0.85f))
                },
                label = "play_pause_icon_transition"
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = OverlayForeground,
                    modifier = Modifier.size(52.dp)
                )
            }
        }
    }
}

@Composable
private fun TransparentCenterIconControl(
    icon: ImageVector,
    contentDescription: String,
    tooltipText: String,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    TooltipWrapper(tooltipText = tooltipText) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.Transparent)
                .testTag(testTag)
                .semantics { this.contentDescription = contentDescription }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = OverlayForeground),
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) OverlayForeground else OverlayDisabled,
                modifier = Modifier.size(30.dp)
            )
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
            tint = if (isMuted) OverlayDisabled else OverlayForeground,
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
                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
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
    val effectiveTint = if (enabled) tint else tint.copy(alpha = 0.4f)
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
