package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LibraryRepository
import com.example.playback.EqualizerPreset
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.RepeatMode
import com.example.playback.SleepTimerOption
import com.example.playback.formatSpeedLabel
import com.example.playback.formatTimecode
import com.example.ui.ActivePlayerSheet
import com.example.ui.PlayerUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import com.example.ui.components.PlayerOptionsModalSheet
import com.example.ui.components.PlaylistBottomSheet
import com.example.ui.components.PlaylistSidePanel
import com.example.ui.components.QuickSettingsSlideOverPanel
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Screen 9 — Full Now-Playing Audio Screen:
 * Expands from the Mini Player bar into a minimal luxury audio stage with large artwork,
 * live codec telemetry, scrubbing timeline, Shuffle/Previous/Play-Pause/Next/Repeat transport,
 * Quick Settings (EQ, Sleep Timer, Speed, A-B Repeat), and adaptive Queue/Track sheets.
 * Minimizing returns smoothly to browsing while audio continues uninterrupted.
 */
@Composable
fun NowPlayingAudioScreen(
    uiState: PlayerUiState,
    cachedThumbnailPath: String?,
    onMinimize: () -> Unit,
    onCloseMedia: () -> Unit,
    onStop: () -> Unit,
    onPlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    onToggleRemainingTime: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onAppendFiles: () -> Unit,
    onAppendFolder: () -> Unit,
    onTogglePlaylist: () -> Unit,
    onDismissPlaylist: () -> Unit,
    onPlayPlaylistIndex: (Int) -> Unit,
    onReorderPlaylistItem: (Int, Int) -> Unit,
    onRemovePlaylistItem: (Int) -> Unit,
    onOpenSheet: (ActivePlayerSheet) -> Unit,
    onDismissSheet: () -> Unit,
    onLoadSubtitleFile: () -> Unit,
    onSelectSubtitleTrack: (MediaTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleColorChange: (SubtitleColorOption) -> Unit,
    onSelectAudioTrack: (MediaTrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleQuickSettings: () -> Unit,
    onDismissQuickSettings: () -> Unit,
    onSubtitleDelayChange: (Long) -> Unit,
    onAudioDelayChange: (Long) -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onSelectEqualizerPreset: (EqualizerPreset) -> Unit,
    onEqualizerBandChange: (Int, Float) -> Unit,
    onSelectSleepTimer: (SleepTimerOption) -> Unit,
    onSetAbPointA: () -> Unit,
    onSetAbPointB: () -> Unit,
    onClearAbRepeat: () -> Unit,
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<PlaybackProgress>? = null
) {
    val playback = uiState.playback
    val overlay = uiState.overlay
    val prefs = uiState.preferences
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current
    val effectiveProgressFlow = progressFlow ?: remember(playback.positionMs, playback.bufferedPositionMs, playback.durationMs) {
        MutableStateFlow(PlaybackProgress(playback.positionMs, playback.bufferedPositionMs, playback.durationMs))
    }

    val artworkBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = playback.mediaUri,
        key2 = cachedThumbnailPath
    ) {
        value = LibraryRepository.loadArtworkForUri(
            context = context,
            uri = playback.mediaUri,
            cachedPath = cachedThumbnailPath
        )
    }

    // Back minimizes cleanly to the floating Mini Player so audio stays uninterrupted
    BackHandler {
        when {
            overlay.isQuickSettingsVisible -> onDismissQuickSettings()
            overlay.activeSheet != ActivePlayerSheet.NONE -> onDismissSheet()
            overlay.isPlaylistVisible -> onDismissPlaylist()
            else -> onMinimize()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("now_playing_screen")
    ) {
        val isWideLayout = maxWidth >= 720.dp

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = if (isWideLayout) spacing.xl else spacing.lg),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Bar: Minimize chevron, header/queue counter, Playlist, Info
                    NowPlayingTopBar(
                        playback = playback,
                        isPlaylistVisible = overlay.isPlaylistVisible,
                        onMinimize = onMinimize,
                        onTogglePlaylist = onTogglePlaylist,
                        onOpenInfo = { onOpenSheet(ActivePlayerSheet.VIDEO_INFO) }
                    )

                    if (isWideLayout) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 980.dp)
                                .padding(vertical = spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xl)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                NowPlayingArtworkCard(
                                    artwork = artworkBitmap,
                                    isPlaying = playback.isPlaying,
                                    modifier = Modifier
                                        .widthIn(max = 360.dp)
                                        .fillMaxWidth()
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(spacing.lg)
                            ) {
                                NowPlayingTrackMeta(playback = playback, centered = false)
                                NowPlayingTimeline(
                                    playback = playback,
                                    progressFlow = effectiveProgressFlow,
                                    showRemainingTime = overlay.showRemainingTime,
                                    onSeek = onSeek,
                                    onScrubbingChanged = onScrubbingChanged,
                                    onToggleRemainingTime = onToggleRemainingTime
                                )
                                NowPlayingTransportRow(
                                    playback = playback,
                                    onToggleShuffle = onToggleShuffle,
                                    onPreviousTrack = onPreviousTrack,
                                    onPlayPause = onPlayPause,
                                    onNextTrack = onNextTrack,
                                    onCycleRepeat = onCycleRepeat
                                )
                                NowPlayingUtilityStrip(
                                    playback = playback,
                                    onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                                    onToggleQuickSettings = onToggleQuickSettings,
                                    onCloseMedia = onCloseMedia
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 480.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = spacing.md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            NowPlayingArtworkCard(
                                artwork = artworkBitmap,
                                isPlaying = playback.isPlaying,
                                modifier = Modifier
                                    .padding(vertical = spacing.sm)
                                    .widthIn(max = 310.dp)
                                    .fillMaxWidth(0.86f)
                            )

                            Spacer(modifier = Modifier.height(spacing.md))

                            NowPlayingTrackMeta(playback = playback, centered = true)

                            Spacer(modifier = Modifier.height(spacing.md))

                            NowPlayingTimeline(
                                playback = playback,
                                progressFlow = effectiveProgressFlow,
                                showRemainingTime = overlay.showRemainingTime,
                                onSeek = onSeek,
                                onScrubbingChanged = onScrubbingChanged,
                                onToggleRemainingTime = onToggleRemainingTime
                            )

                            Spacer(modifier = Modifier.height(spacing.md))

                            NowPlayingTransportRow(
                                playback = playback,
                                onToggleShuffle = onToggleShuffle,
                                onPreviousTrack = onPreviousTrack,
                                onPlayPause = onPlayPause,
                                onNextTrack = onNextTrack,
                                onCycleRepeat = onCycleRepeat
                            )

                            Spacer(modifier = Modifier.height(spacing.lg))

                            NowPlayingUtilityStrip(
                                playback = playback,
                                onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                                onToggleQuickSettings = onToggleQuickSettings,
                                onCloseMedia = onCloseMedia
                            )
                        }
                    }
                }

                // Quick Settings Slide-Over Panel (EQ, Sleep Timer, Audio Delay, A-B Repeat)
                QuickSettingsSlideOverPanel(
                    visible = overlay.isQuickSettingsVisible,
                    playback = playback,
                    isFullscreen = false,
                    onDismiss = onDismissQuickSettings,
                    onSubtitleDelayChange = onSubtitleDelayChange,
                    onAudioDelayChange = onAudioDelayChange,
                    onEqualizerEnabledChange = onEqualizerEnabledChange,
                    onSelectEqualizerPreset = onSelectEqualizerPreset,
                    onEqualizerBandChange = onEqualizerBandChange,
                    onSelectSleepTimer = onSelectSleepTimer,
                    onSetAbPointA = onSetAbPointA,
                    onSetAbPointB = onSetAbPointB,
                    onClearAbRepeat = onClearAbRepeat,
                    onStopPlayback = onStop
                )

                // Adaptive Track/Info/Speed Popover on wide viewports
                if (isWideLayout) {
                    PlayerOptionsModalSheet(
                        activeSheet = overlay.activeSheet,
                        playback = playback,
                        subtitleFontSizeSp = prefs.subtitleFontSizeSp,
                        subtitleStyle = prefs.subtitleStyle,
                        subtitleColor = prefs.subtitleColor,
                        aspectRatioMode = prefs.aspectRatioMode,
                        usePopover = true,
                        isFullscreen = false,
                        onSelectSheet = onOpenSheet,
                        onDismiss = onDismissSheet,
                        onLoadExternalSubtitle = onLoadSubtitleFile,
                        onSelectSubtitleTrack = onSelectSubtitleTrack,
                        onDisableSubtitles = onDisableSubtitles,
                        onSubtitleSizeChange = onSubtitleSizeChange,
                        onSubtitleColorChange = onSubtitleColorChange,
                        onSelectAudioTrack = onSelectAudioTrack,
                        onSelectSpeed = onSelectSpeed
                    )
                }
            }

            // Adaptive Side Playlist Panel on tablets / desktops
            AnimatedVisibility(
                visible = isWideLayout && overlay.isPlaylistVisible,
                enter = expandHorizontally(tween(VesperMotion.StandardDurationMs)) + fadeIn(tween(VesperMotion.FastDurationMs)),
                exit = shrinkHorizontally(tween(VesperMotion.FastDurationMs)) + fadeOut(tween(VesperMotion.FastDurationMs))
            ) {
                PlaylistSidePanel(
                    playlist = playback.playlist,
                    currentIndex = playback.currentIndex,
                    isShuffleEnabled = playback.isShuffleEnabled,
                    repeatMode = playback.repeatMode,
                    isFullscreen = false,
                    onClose = onDismissPlaylist,
                    onPlayItem = onPlayPlaylistIndex,
                    onReorderItem = onReorderPlaylistItem,
                    onRemoveItem = onRemovePlaylistItem,
                    onAddFiles = onAppendFiles,
                    onAddFolder = onAppendFolder,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat
                )
            }
        }

        // Bottom sheets on phones (< 720.dp)
        if (!isWideLayout && overlay.isPlaylistVisible) {
            PlaylistBottomSheet(
                playlist = playback.playlist,
                currentIndex = playback.currentIndex,
                isShuffleEnabled = playback.isShuffleEnabled,
                repeatMode = playback.repeatMode,
                onDismiss = onDismissPlaylist,
                onPlayItem = onPlayPlaylistIndex,
                onReorderItem = onReorderPlaylistItem,
                onRemoveItem = onRemovePlaylistItem,
                onAddFiles = onAppendFiles,
                onAddFolder = onAppendFolder,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat
            )
        }

        if (!isWideLayout) {
            PlayerOptionsModalSheet(
                activeSheet = overlay.activeSheet,
                playback = playback,
                subtitleFontSizeSp = prefs.subtitleFontSizeSp,
                subtitleStyle = prefs.subtitleStyle,
                subtitleColor = prefs.subtitleColor,
                aspectRatioMode = prefs.aspectRatioMode,
                usePopover = false,
                isFullscreen = false,
                onSelectSheet = onOpenSheet,
                onDismiss = onDismissSheet,
                onLoadExternalSubtitle = onLoadSubtitleFile,
                onSelectSubtitleTrack = onSelectSubtitleTrack,
                onDisableSubtitles = onDisableSubtitles,
                onSubtitleSizeChange = onSubtitleSizeChange,
                onSubtitleColorChange = onSubtitleColorChange,
                onSelectAudioTrack = onSelectAudioTrack,
                onSelectSpeed = onSelectSpeed
            )
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    playback: PlaybackSnapshot,
    isPlaylistVisible: Boolean,
    onMinimize: () -> Unit,
    onTogglePlaylist: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        VesperIconButtonWithTooltip(
            icon = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_minimize_player),
            tooltipText = stringResource(R.string.cd_minimize_player),
            tint = colors.textPrimary,
            onClick = onMinimize,
            testTag = "now_playing_minimize_button"
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = stringResource(R.string.now_playing_header),
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                modifier = Modifier.semantics { heading() }
            )
            if (playback.playlist.size > 1 && playback.currentIndex >= 0) {
                Text(
                    text = stringResource(
                        R.string.now_playing_queue_format,
                        playback.currentIndex + 1,
                        playback.playlist.size
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            VesperIconButtonWithTooltip(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.cd_playlist),
                tooltipText = stringResource(R.string.playlist_title),
                tint = if (isPlaylistVisible) colors.accent else colors.textSecondary,
                onClick = onTogglePlaylist,
                testTag = "now_playing_playlist_button"
            )
            VesperIconButtonWithTooltip(
                icon = Icons.Rounded.Info,
                contentDescription = stringResource(R.string.video_info_title),
                tooltipText = stringResource(R.string.video_info_title),
                tint = colors.textSecondary,
                onClick = onOpenInfo,
                testTag = "now_playing_info_button"
            )
        }
    }
}

@Composable
private fun NowPlayingArtworkCard(
    artwork: Bitmap?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.93f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "now_playing_artwork_scale"
    )
    val shape = RoundedCornerShape(VesperTheme.spacing.cardRadius)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .scale(artScale)
            .shadow(
                elevation = if (isPlaying) 6.dp else 2.dp,
                shape = shape,
                ambientColor = colors.glassShadow,
                spotColor = colors.glassShadow
            )
            .clip(shape)
            .background(colors.panel)
            .testTag("now_playing_artwork"),
        contentAlignment = Alignment.Center
    ) {
        if (artwork != null) {
            Image(
                bitmap = artwork.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Minimal luxury geometric audio artwork emblem with live subtle waveform bars
            val infiniteTransition = rememberInfiniteTransition(label = "audio_art_wave")
            val phase by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1900, easing = LinearEasing),
                    repeatMode = AnimRepeatMode.Restart
                ),
                label = "audio_art_phase"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(colors.accentContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Canvas(
                    modifier = Modifier
                        .width(120.dp)
                        .height(28.dp)
                ) {
                    val bars = 11
                    val gap = size.width / (bars * 2f)
                    val barW = gap
                    for (i in 0 until bars) {
                        val norm = if (isPlaying) {
                            0.25f + 0.75f * ((sin(phase + i * 0.65f) + 1f) / 2f)
                        } else {
                            0.22f + 0.16f * ((i % 3) / 2f)
                        }
                        val barH = (size.height * norm).coerceAtLeast(4.dp.toPx())
                        val x = i * (barW + gap) + gap * 0.5f
                        val y = (size.height - barH) / 2f
                        drawRoundRect(
                            color = if (isPlaying) colors.accent else colors.textMuted,
                            topLeft = Offset(x, y),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingTrackMeta(
    playback: PlaybackSnapshot,
    centered: Boolean
) {
    val colors = VesperTheme.colors
    val codecLine = remember(playback.audioCodec, playback.audioChannels, playback.audioSampleRateHz) {
        buildList {
            playback.audioCodec?.let { add(it) }
            if (playback.audioChannels > 0) add("${playback.audioChannels} ch")
            if (playback.audioSampleRateHz > 0) {
                add(String.format(Locale.US, "%.1f kHz", playback.audioSampleRateHz / 1000f))
            }
        }.joinToString(" • ")
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("now_playing_title")
        )

        if (codecLine.isNotBlank()) {
            Surface(
                color = colors.panelElevated,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = codecLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTimeline(
    playback: PlaybackSnapshot,
    progressFlow: StateFlow<PlaybackProgress>,
    showRemainingTime: Boolean,
    onSeek: (Long) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    onToggleRemainingTime: () -> Unit
) {
    val colors = VesperTheme.colors
    val progress by progressFlow.collectAsStateWithLifecycle()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var pendingReleaseFraction by remember { mutableStateOf<Float?>(null) }

    val duration = progress.durationMs.takeIf { it > 0L } ?: playback.durationMs.coerceAtLeast(0L)
    val liveFraction = when {
        playback.isLiveStream -> 1f
        duration > 0L -> (progress.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    LaunchedEffect(pendingReleaseFraction, liveFraction) {
        val pending = pendingReleaseFraction ?: return@LaunchedEffect
        if (abs(liveFraction - pending) <= 0.025f) {
            pendingReleaseFraction = null
        } else {
            delay(700L)
            pendingReleaseFraction = null
        }
    }

    val sliderValue = when {
        isDragging -> dragFraction
        pendingReleaseFraction != null -> pendingReleaseFraction!!
        else -> liveFraction
    }
    val displayPosMs = when {
        isDragging -> (dragFraction * duration).roundToLong()
        pendingReleaseFraction != null -> (pendingReleaseFraction!! * duration).roundToLong()
        else -> progress.positionMs
    }
    val remainingMs = (duration - displayPosMs).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderValue,
            onValueChange = { value ->
                if (!isDragging) {
                    pendingReleaseFraction = null
                    isDragging = true
                    onScrubbingChanged(true)
                }
                dragFraction = value.coerceIn(0f, 1f)
            },
            onValueChangeFinished = {
                val targetFraction = dragFraction
                val targetMs = (targetFraction * duration).roundToLong()
                pendingReleaseFraction = targetFraction
                isDragging = false
                onScrubbingChanged(false)
                onSeek(targetMs)
            },
            enabled = playback.canSeek,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.panelElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("now_playing_seek_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (playback.isLiveStream) stringResource(R.string.live_badge) else formatTimecode(displayPosMs),
                style = VesperTheme.timecodeStyle,
                color = if (playback.isLiveStream) colors.accent else colors.textSecondary,
                modifier = Modifier.testTag("now_playing_elapsed_time")
            )

            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !playback.isLiveStream && duration > 0L, role = Role.Button, onClick = onToggleRemainingTime)
                    .padding(horizontal = 4.dp)
                    .testTag("now_playing_duration_time")
            ) {
                Text(
                    text = when {
                        playback.isLiveStream -> stringResource(R.string.live_badge)
                        duration <= 0L -> stringResource(R.string.unknown_timecode)
                        showRemainingTime -> "-${formatTimecode(remainingMs)}"
                        else -> formatTimecode(duration)
                    },
                    style = VesperTheme.timecodeStyle,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTransportRow(
    playback: PlaybackSnapshot,
    onToggleShuffle: () -> Unit,
    onPreviousTrack: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val colors = VesperTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier.testTag("now_playing_shuffle_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(R.string.shuffle_label),
                tint = if (playback.isShuffleEnabled) colors.accent else colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        IconButton(
            onClick = onPreviousTrack,
            enabled = playback.canSkipPrevious,
            modifier = Modifier.testTag("now_playing_previous_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.cd_previous_track),
                tint = if (playback.canSkipPrevious) colors.textPrimary else colors.textMuted,
                modifier = Modifier.size(34.dp)
            )
        }

        Surface(
            onClick = onPlayPause,
            shape = CircleShape,
            color = colors.accent,
            contentColor = colors.onAccent,
            modifier = Modifier
                .size(72.dp)
                .testTag("now_playing_play_pause_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (playback.isPlaying) R.string.cd_pause else R.string.cd_play
                    ),
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        IconButton(
            onClick = onNextTrack,
            enabled = playback.canSkipNext,
            modifier = Modifier.testTag("now_playing_next_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next_track),
                tint = if (playback.canSkipNext) colors.textPrimary else colors.textMuted,
                modifier = Modifier.size(34.dp)
            )
        }

        IconButton(
            onClick = onCycleRepeat,
            modifier = Modifier.testTag("now_playing_repeat_button")
        ) {
            Icon(
                imageVector = if (playback.repeatMode == RepeatMode.ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                },
                contentDescription = stringResource(
                    when (playback.repeatMode) {
                        RepeatMode.ONE -> R.string.repeat_one_label
                        RepeatMode.ALL -> R.string.repeat_all_label
                        RepeatMode.OFF -> R.string.repeat_off_label
                    }
                ),
                tint = if (playback.repeatMode != RepeatMode.OFF) colors.accent else colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun NowPlayingUtilityStrip(
    playback: PlaybackSnapshot,
    onOpenSpeed: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onCloseMedia: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Playback speed chip
        Surface(
            onClick = onOpenSpeed,
            shape = RoundedCornerShape(999.dp),
            color = colors.panelElevated,
            contentColor = colors.textPrimary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("now_playing_speed_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.speed_format, formatSpeedLabel(playback.playbackSpeed)),
                    style = VesperTheme.timecodeStyle,
                    color = if (playback.playbackSpeed != 1f) colors.accent else colors.textPrimary
                )
            }
        }

        // Equalizer / Effects chip
        Surface(
            onClick = onToggleQuickSettings,
            shape = RoundedCornerShape(999.dp),
            color = if (playback.equalizer.enabled) colors.accentContainer else colors.panelElevated,
            contentColor = if (playback.equalizer.enabled) colors.onAccentContainer else colors.textPrimary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("now_playing_eq_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = if (playback.equalizer.enabled) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.now_playing_eq_short),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Stop & Close button
        Surface(
            onClick = onCloseMedia,
            shape = RoundedCornerShape(999.dp),
            color = colors.panelElevated,
            contentColor = colors.textSecondary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("now_playing_stop_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.now_playing_stop_short),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
