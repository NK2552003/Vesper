package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import android.content.Intent
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.LibraryRepository
import com.example.playback.EqualizerPreset
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaylistItem
import com.example.playback.RealTimeSpectrumAudioProcessor
import com.example.playback.RepeatMode
import com.example.playback.SleepTimerOption
import com.example.playback.VesperPlayerHolder
import com.example.playback.formatSpeedLabel
import com.example.playback.formatTimecode
import com.example.ui.ActivePlayerSheet
import com.example.ui.PlayerUiState
import com.example.ui.components.AppleMusicLyricsView
import com.example.ui.components.MiniVinylDiscThumb
import com.example.ui.components.PlayerOptionsModalSheet
import com.example.ui.components.PlaylistBottomSheet
import com.example.ui.components.PlaylistSidePanel
import com.example.ui.components.QuickSettingsSlideOverPanel
import com.example.ui.components.RealTimeVisualizerView
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.components.VesperVinylArtwork
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private enum class AudioStageTab {
    ARTWORK,
    LYRICS,
    QUEUE
}

/**
 * Screen 9 — Apple Music-inspired Full Now-Playing Audio Stage:
 * - Ambient diffused backdrop matching the active artwork (or studio obsidian warmth for vinyl)
 * - Centered 3D rotating Vinyl LP Sleeve when no cover art exists (and elevated vinyl/album stage when art exists)
 * - Live 24-band real-time audio spectrum visualizer directly under the stage
 * - Smooth one-tap switching between Artwork, Apple Music Synced Lyrics (auto-detected + .lrc import), and Up Next Queue
 * - Heart / Loved toggle, Shuffle/Prev/Play-Pause/Next/Repeat transport, EQ + Bass Boost + 3D Virtualizer
 * - Swipe-down handle to minimize cleanly into the floating Mini Player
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
    progressFlow: StateFlow<PlaybackProgress>? = null,
    spectrumBandsFlow: StateFlow<FloatArray> = VesperPlayerHolder.spectrumProcessor.spectrumBands,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onImportLyrics: () -> Unit = {},
    onBassBoostChange: (Int) -> Unit = {},
    onVirtualizerChange: (Int) -> Unit = {}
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

    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(AudioStageTab.ARTWORK) }
    // Visualizer starts HIDDEN; single-tap on album art toggles visualizer, long-press toggles full album cover!
    var showVisualizer by remember { mutableStateOf(false) }
    var isFullCoverMode by remember { mutableStateOf(false) }

    val initialArt = remember(playback.mediaUri, cachedThumbnailPath) {
        LibraryRepository.getCachedArtworkSync(playback.mediaUri, cachedThumbnailPath)
    }
    val artworkBitmap by produceState<Bitmap?>(
        initialValue = initialArt,
        key1 = playback.mediaUri,
        key2 = cachedThumbnailPath
    ) {
        value = LibraryRepository.loadArtworkForUri(
            context = context,
            uri = playback.mediaUri,
            cachedPath = cachedThumbnailPath
        )
    }
    // Pre-downscaled 24x24 ambient bitmap replaces expensive 64dp GPU RenderEffect blur -> zero slide lag!
    val ambientBitmap = remember(artworkBitmap) {
        artworkBitmap?.let { bmp ->
            runCatching { Bitmap.createScaledBitmap(bmp, 24, 24, true) }.getOrNull()
        }
    }

    val shareCurrentTrack: () -> Unit = {
        val uri = playback.mediaUri
        if (uri != null) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                if (playback.isNetworkStream) {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, uri.toString())
                } else {
                    type = "audio/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                putExtra(Intent.EXTRA_SUBJECT, playback.title)
            }
            runCatching {
                context.startActivity(
                    Intent.createChooser(shareIntent, context.getString(R.string.share_media_chooser_title))
                )
            }
        }
    }

    // Back closes active overlays/tabs cleanly, then minimizes to floating Mini Player
    BackHandler {
        when {
            overlay.isQuickSettingsVisible -> onDismissQuickSettings()
            overlay.activeSheet != ActivePlayerSheet.NONE -> onDismissSheet()
            overlay.isPlaylistVisible -> onDismissPlaylist()
            activeTab != AudioStageTab.ARTWORK -> activeTab = AudioStageTab.ARTWORK
            isFullCoverMode -> isFullCoverMode = false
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

        // Ultra-fast diffused ambient backdrop (pre-downscaled 24x24 bitmap, zero per-frame GPU blur lag)
        Box(modifier = Modifier.fillMaxSize()) {
            val bmp = ambientBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.34f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = if (bmp == null) 0.14f else 0.08f),
                                colors.background.copy(alpha = 0.86f),
                                colors.background.copy(alpha = 0.97f)
                            )
                        )
                    )
            )
        }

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
                    // Swipe-down grabber handle (dedicated drag target so top bar buttons never lose clicks)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                var dragAccum = 0f
                                detectVerticalDragGestures(
                                    onDragEnd = { dragAccum = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                        if (dragAccum > 72f) {
                                            dragAccum = 0f
                                            onMinimize()
                                        }
                                    }
                                )
                            }
                            .padding(top = 6.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.textMuted.copy(alpha = 0.45f))
                        )
                    }

                    NowPlayingTopBar(
                        playback = playback,
                        onMinimize = onMinimize,
                        onShare = shareCurrentTrack,
                        onOpenInfo = { onOpenSheet(ActivePlayerSheet.VIDEO_INFO) }
                    )

                    if (isWideLayout) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 1040.dp)
                                .padding(vertical = spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xl)
                        ) {
                            // Left Stage: Vinyl Cover Jacket + Tap-to-reveal Real-time Visualizer
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pointerInput(playback.canSkipNext, playback.canSkipPrevious) {
                                        var dragX = 0f
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                if (dragX < -90f && playback.canSkipNext) onNextTrack()
                                                else if (dragX > 90f && playback.canSkipPrevious) onPreviousTrack()
                                                dragX = 0f
                                            },
                                            onHorizontalDrag = { _, amt -> dragX += amt }
                                        )
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                NowPlayingArtworkStage(
                                    artwork = artworkBitmap,
                                    isPlaying = playback.isPlaying,
                                    fullCoverMode = isFullCoverMode,
                                    onTap = { showVisualizer = !showVisualizer },
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isFullCoverMode = !isFullCoverMode
                                    },
                                    modifier = Modifier
                                        .widthIn(max = 360.dp)
                                        .fillMaxWidth()
                                )
                                AnimatedVisibility(
                                    visible = showVisualizer,
                                    enter = fadeIn(tween(200)),
                                    exit = fadeOut(tween(150))
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        RealTimeVisualizerView(
                                            spectrumBandsFlow = spectrumBandsFlow,
                                            isPlaying = playback.isPlaying,
                                            accentColor = colors.accent,
                                            secondaryColor = colors.textSecondary,
                                            modifier = Modifier
                                                .widthIn(max = 320.dp)
                                                .fillMaxWidth()
                                                .height(34.dp)
                                                .testTag("now_playing_visualizer_container")
                                        )
                                    }
                                }
                            }

                            // Right Stage: Lyrics OR Controls
                            Column(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (activeTab == AudioStageTab.LYRICS) {
                                    AppleMusicLyricsView(
                                        lyrics = playback.lyrics,
                                        progressFlow = effectiveProgressFlow,
                                        onSeekToMs = onSeek,
                                        onImportLyrics = onImportLyrics,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(0.25f))
                                    NowPlayingTrackMeta(
                                        playback = playback,
                                        isFavorite = isFavorite,
                                        onToggleFavorite = onToggleFavorite,
                                        centered = false
                                    )
                                    Spacer(modifier = Modifier.weight(0.25f))
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    AppleMusicBottomToolbar(
                                        playback = playback,
                                        activeTab = activeTab,
                                        isQueueHighlighted = overlay.isPlaylistVisible,
                                        onSelectTab = { tab ->
                                            if (tab == AudioStageTab.QUEUE) {
                                                onTogglePlaylist()
                                            } else {
                                                activeTab = tab
                                            }
                                        },
                                        onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                                        onToggleQuickSettings = onToggleQuickSettings,
                                        onCloseMedia = onCloseMedia
                                    )
                                }
                            }
                        }
                    } else {
                        // Portrait Apple Music Layout: Swappable Main Stage (Artwork / Synced Lyrics / Up Next Queue)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 480.dp)
                                .padding(bottom = spacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Top expandable Stage (Artwork + Visualizer OR Synced Lyrics OR Up Next Queue)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clipToBounds(),
                                contentAlignment = Alignment.Center
                            ) {
                                val stageMaxHeight = maxHeight
                                val stageMaxWidth = maxWidth
                                AnimatedContent(
                                    targetState = activeTab,
                                    transitionSpec = {
                                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                    },
                                    label = "audio_stage_tab"
                                ) { tab ->
                                    when (tab) {
                                        AudioStageTab.ARTWORK -> {
                                            val canShowVis = showVisualizer
                                            val visualizerHeight = when {
                                                stageMaxHeight >= 180.dp -> 32.dp
                                                stageMaxHeight >= 110.dp -> 22.dp
                                                else -> 16.dp
                                            }
                                            val gapHeight = if (stageMaxHeight >= 180.dp) 14.dp else 4.dp
                                            val reservedForVis = if (canShowVis) (visualizerHeight + gapHeight) else 0.dp
                                            val maxArtHeight = (stageMaxHeight - reservedForVis).coerceAtLeast(24.dp)
                                            // VesperVinylArtwork uses aspectRatio(1.26f) -> width <= height * 1.26f
                                            val widthBoundByHeight = maxArtHeight * 1.26f
                                            val targetArtWidth = minOf(
                                                stageMaxWidth * 0.92f,
                                                324.dp,
                                                widthBoundByHeight
                                            ).coerceAtLeast(24.dp)

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .pointerInput(playback.canSkipNext, playback.canSkipPrevious) {
                                                        var dragX = 0f
                                                        detectHorizontalDragGestures(
                                                            onDragEnd = {
                                                                if (dragX < -90f && playback.canSkipNext) onNextTrack()
                                                                else if (dragX > 90f && playback.canSkipPrevious) onPreviousTrack()
                                                                dragX = 0f
                                                            },
                                                            onHorizontalDrag = { _, amt -> dragX += amt }
                                                        )
                                                    },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                NowPlayingArtworkStage(
                                                    artwork = artworkBitmap,
                                                    isPlaying = playback.isPlaying,
                                                    fullCoverMode = isFullCoverMode,
                                                    onTap = { showVisualizer = !showVisualizer },
                                                    onLongPress = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        isFullCoverMode = !isFullCoverMode
                                                    },
                                                    modifier = Modifier.width(targetArtWidth)
                                                )
                                                AnimatedVisibility(
                                                    visible = canShowVis,
                                                    enter = fadeIn(tween(200)),
                                                    exit = fadeOut(tween(150))
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Spacer(modifier = Modifier.height(gapHeight))
                                                        RealTimeVisualizerView(
                                                            spectrumBandsFlow = spectrumBandsFlow,
                                                            isPlaying = playback.isPlaying,
                                                            accentColor = colors.accent,
                                                            secondaryColor = colors.textSecondary,
                                                            modifier = Modifier
                                                                .widthIn(max = 280.dp)
                                                                .fillMaxWidth(0.84f)
                                                                .height(visualizerHeight)
                                                                .testTag("now_playing_visualizer_container")
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        AudioStageTab.LYRICS -> {
                                            AppleMusicLyricsView(
                                                lyrics = playback.lyrics,
                                                progressFlow = effectiveProgressFlow,
                                                onSeekToMs = onSeek,
                                                onImportLyrics = onImportLyrics,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        AudioStageTab.QUEUE -> {
                                            InlineAppleMusicQueueView(
                                                playlist = playback.playlist,
                                                currentIndex = playback.currentIndex,
                                                isPlaying = playback.isPlaying,
                                                onPlayIndex = onPlayPlaylistIndex,
                                                onRemoveIndex = onRemovePlaylistItem,
                                                onAddFiles = onAppendFiles,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Track Title, Artist, Codec pill, and Heart Favorite Button
                            NowPlayingTrackMeta(
                                playback = playback,
                                isFavorite = isFavorite,
                                onToggleFavorite = onToggleFavorite,
                                centered = false
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Smooth Scrubbing Timeline
                            NowPlayingTimeline(
                                playback = playback,
                                progressFlow = effectiveProgressFlow,
                                showRemainingTime = overlay.showRemainingTime,
                                onSeek = onSeek,
                                onScrubbingChanged = onScrubbingChanged,
                                onToggleRemainingTime = onToggleRemainingTime
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Primary Transport Row
                            NowPlayingTransportRow(
                                playback = playback,
                                onToggleShuffle = onToggleShuffle,
                                onPreviousTrack = onPreviousTrack,
                                onPlayPause = onPlayPause,
                                onNextTrack = onNextTrack,
                                onCycleRepeat = onCycleRepeat
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Apple Music Bottom Utility Bar: Lyrics, EQ, Speed, Queue, Close
                            AppleMusicBottomToolbar(
                                playback = playback,
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it },
                                onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                                onToggleQuickSettings = onToggleQuickSettings,
                                onCloseMedia = onCloseMedia
                            )
                        }
                    }
                }

                // Quick Settings Slide-Over Panel (EQ, Bass Boost, Virtualizer, Sleep Timer, A-B Repeat)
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
                    onStopPlayback = onStop,
                    onBassBoostChange = onBassBoostChange,
                    onVirtualizerChange = onVirtualizerChange
                )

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
    onMinimize: () -> Unit,
    onShare: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.xxs),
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
                text = playback.album.ifBlank { stringResource(R.string.now_playing_header) },
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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

        // Single clean right-side utility pair (Share + Track Info) — zero duplicate Queue button!
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (playback.mediaUri != null) {
                VesperIconButtonWithTooltip(
                    icon = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.cd_share_media),
                    tooltipText = stringResource(R.string.cd_share_media),
                    tint = colors.textSecondary,
                    onClick = onShare,
                    testTag = "now_playing_share_button"
                )
            }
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
private fun NowPlayingArtworkStage(
    artwork: Bitmap?,
    isPlaying: Boolean,
    fullCoverMode: Boolean = false,
    onTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "now_playing_artwork_scale"
    )

    // Redesigned cover jacket + peeking spinning vinyl disc:
    // - Tap toggles real-time spectrum visualizer
    // - Long press toggles full square cover art / collector sleeve showcase
    VesperVinylArtwork(
        isPlaying = isPlaying,
        centerArt = artwork,
        fullCoverMode = fullCoverMode,
        onTap = onTap,
        onLongPress = onLongPress,
        modifier = modifier
            .scale(artScale)
            .testTag("now_playing_artwork")
    )
}

@Composable
private fun InlineAppleMusicQueueView(
    playlist: List<PlaylistItem>,
    currentIndex: Int,
    isPlaying: Boolean,
    onPlayIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onAddFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("now_playing_inline_queue")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.queue_playing_next_header, playlist.size),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary
            )
            Surface(
                onClick = onAddFiles,
                color = colors.accentContainer,
                contentColor = colors.onAccentContainer,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 36.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.playlist_add_files),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(
                items = playlist,
                key = { idx, item -> "${item.id}_$idx" }
            ) { idx, item ->
                val isCurrent = idx == currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isCurrent) colors.accentContainer.copy(alpha = 0.55f)
                            else colors.panel.copy(alpha = 0.42f)
                        )
                        .border(
                            width = 0.5.dp,
                            color = if (isCurrent) colors.accent.copy(alpha = 0.45f) else colors.divider.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onPlayIndex(idx) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniVinylDiscThumb(
                        isPlaying = isCurrent && isPlaying,
                        accentColor = colors.accent,
                        modifier = Modifier.size(34.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isCurrent) colors.accent else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCurrent) stringResource(R.string.queue_now_playing_label) else "#${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                    if (!isCurrent) {
                        IconButton(onClick = { onRemoveIndex(idx) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_remove_item),
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingTrackMeta(
    playback: PlaybackSnapshot,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("now_playing_title")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (playback.artist.isNotBlank()) {
                    Text(
                        text = playback.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (codecLine.isNotBlank()) {
                    Surface(
                        color = colors.panelElevated.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = codecLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Lark / Apple Music Heart Love toggle
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.testTag("now_playing_favorite_button")
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_favorite_toggle),
                tint = if (isFavorite) Color(0xFFE5486A) else colors.textSecondary,
                modifier = Modifier.size(26.dp)
            )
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
                inactiveTrackColor = colors.panelElevated.copy(alpha = 0.7f)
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
                    .heightIn(min = 32.dp)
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
                modifier = Modifier.size(36.dp)
            )
        }

        Surface(
            onClick = onPlayPause,
            shape = CircleShape,
            color = colors.accent,
            contentColor = colors.onAccent,
            modifier = Modifier
                .size(68.dp)
                .shadow(10.dp, CircleShape, ambientColor = colors.accent.copy(alpha = 0.45f))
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
                modifier = Modifier.size(36.dp)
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
private fun AppleMusicBottomToolbar(
    playback: PlaybackSnapshot,
    activeTab: AudioStageTab,
    onSelectTab: (AudioStageTab) -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onCloseMedia: () -> Unit,
    isQueueHighlighted: Boolean = false
) {
    val colors = VesperTheme.colors
    val lyricsActive = activeTab == AudioStageTab.LYRICS
    val queueActive = activeTab == AudioStageTab.QUEUE || isQueueHighlighted

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Lyrics toggle (Apple Music bottom-left style)
        IconButton(
            onClick = { onSelectTab(if (lyricsActive) AudioStageTab.ARTWORK else AudioStageTab.LYRICS) },
            modifier = Modifier.testTag("now_playing_lyrics_button")
        ) {
            Icon(
                imageVector = if (lyricsActive) Icons.Rounded.Album else Icons.Rounded.Lyrics,
                contentDescription = stringResource(R.string.lyrics_toggle_cd),
                tint = if (lyricsActive || playback.lyrics != null) colors.accent else colors.textSecondary,
                modifier = Modifier.size(23.dp)
            )
        }

        // Speed pill
        Surface(
            onClick = onOpenSpeed,
            shape = RoundedCornerShape(999.dp),
            color = colors.panelElevated.copy(alpha = 0.65f),
            contentColor = colors.textPrimary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("now_playing_speed_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.speed_format, formatSpeedLabel(playback.playbackSpeed)),
                    style = VesperTheme.timecodeStyle,
                    color = if (playback.playbackSpeed != 1f) colors.accent else colors.textPrimary
                )
            }
        }

        // Equalizer + BassBoost + Virtualizer chip
        Surface(
            onClick = onToggleQuickSettings,
            shape = RoundedCornerShape(999.dp),
            color = if (playback.equalizer.enabled) colors.accentContainer else colors.panelElevated.copy(alpha = 0.65f),
            contentColor = if (playback.equalizer.enabled) colors.onAccentContainer else colors.textPrimary,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("now_playing_eq_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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

        // Inline Queue toggle (Apple Music bottom-right style)
        IconButton(
            onClick = { onSelectTab(if (queueActive) AudioStageTab.ARTWORK else AudioStageTab.QUEUE) },
            modifier = Modifier.testTag("now_playing_inline_queue_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.cd_playlist),
                tint = if (queueActive) colors.accent else colors.textSecondary,
                modifier = Modifier.size(23.dp)
            )
        }

        // Close / Stop button
        IconButton(
            onClick = onCloseMedia,
            modifier = Modifier.testTag("now_playing_stop_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.now_playing_stop_short),
                tint = colors.textSecondary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
