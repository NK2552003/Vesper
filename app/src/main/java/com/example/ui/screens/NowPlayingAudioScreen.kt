package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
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
import com.example.data.NowPlayingLayoutStyle
import com.example.data.VisualizerStyle
import com.example.playback.EqualizerPreset
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackSnapshot
import com.example.playback.PlaylistItem
import com.example.playback.RealTimeSpectrumAudioProcessor
import com.example.playback.RepeatMode
import com.example.playback.ReverbPreset
import com.example.playback.SleepTimerOption
import com.example.playback.VesperMediaShare
import com.example.playback.VesperPlayerHolder
import com.example.playback.formatSpeedLabel
import com.example.playback.formatTimecode
import com.example.ui.ActivePlayerSheet
import com.example.ui.PlayerUiState
import com.example.ui.components.AppleMusicLyricsView
import com.example.ui.components.DrivingModeOverlay
import com.example.ui.components.LyricsEditorDialog
import com.example.ui.components.MiniVinylDiscThumb
import com.example.ui.components.NowPlayingAppearanceDialog
import com.example.ui.components.NowPlayingOutputAndVolumeBar
import com.example.ui.components.PlayerOptionsModalSheet
import com.example.ui.components.PlaylistBottomSheet
import com.example.ui.components.PlaylistSidePanel
import com.example.ui.components.QuickSettingsSlideOverPanel
import com.example.ui.components.RealTimeVisualizerView
import com.example.ui.components.ShareCardPreviewDialog
import com.example.ui.components.VesperBottomSheetActionRow
import com.example.ui.components.VesperBottomSheetSectionLabel
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.components.VesperVinylArtwork
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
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
@OptIn(ExperimentalMaterial3Api::class)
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
    onVirtualizerChange: (Int) -> Unit = {},
    onSelectReverbPreset: (ReverbPreset) -> Unit = {},
    onLoudnessNormalizationChange: (Boolean) -> Unit = {},
    onToggleAutoplay: (Boolean) -> Unit = {},
    onPlayHistoryItem: (PlaylistItem) -> Unit = {},
    onAdjustLyricsOffset: (Long) -> Unit = {},
    onResetLyricsOffset: () -> Unit = {},
    onSaveEditedLyrics: (String) -> Unit = {},
    onSelectNowPlayingLayout: (NowPlayingLayoutStyle) -> Unit = {},
    onSelectVisualizerStyle: (VisualizerStyle) -> Unit = {},
    onNavigateToArtist: ((String) -> Unit)? = null,
    onNavigateToAlbum: ((String, String) -> Unit)? = null,
    onToggleLockScreenLyrics: (() -> Unit)? = null,
    onPreviewLockScreenLyrics: (() -> Unit)? = null,
    onMinimizeFromDrag: (() -> Unit)? = null
) {
    val playback = uiState.playback
    val overlay = uiState.overlay
    val prefs = uiState.preferences
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val effectiveProgressFlow = progressFlow ?: remember(playback.positionMs, playback.bufferedPositionMs, playback.durationMs) {
        MutableStateFlow(PlaybackProgress(playback.positionMs, playback.bufferedPositionMs, playback.durationMs))
    }

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hostView = LocalView.current
    var activeTab by remember { mutableStateOf(AudioStageTab.ARTWORK) }
    // Visualizer starts HIDDEN; single-tap on album art toggles visualizer, long-press toggles full album cover!
    var showVisualizer by remember { mutableStateOf(false) }
    var isFullCoverMode by remember(prefs.nowPlayingLayout) {
        mutableStateOf(prefs.nowPlayingLayout != NowPlayingLayoutStyle.VINYL)
    }
    var showDrivingMode by remember { mutableStateOf(false) }
    var showLyricsEditor by remember { mutableStateOf(false) }
    var showShareCardDialog by remember { mutableStateOf(false) }
    var shareCardInitialLine by remember { mutableStateOf<String?>(null) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showMoreOptionsSheet by remember { mutableStateOf(false) }

    // Interruptible, single-source-of-truth vertical dismiss offset shared by top grabber and artwork stage.
    // On release, animates directly from current offset to either collapsed (containerHeightPx) or expanded (0f)
    // with zero reverse jump or double animation.
    val dismissOffsetY = remember { Animatable(0f) }

    // Optional Keep Screen Awake while viewing active synced lyrics
    val keepAwakeForLyrics = activeTab == AudioStageTab.LYRICS &&
        prefs.keepScreenAwakeOnLyrics &&
        playback.isPlaying
    androidx.compose.runtime.DisposableEffect(hostView, keepAwakeForLyrics) {
        val previous = hostView.keepScreenOn
        if (keepAwakeForLyrics) {
            hostView.keepScreenOn = true
        }
        onDispose {
            hostView.keepScreenOn = previous
        }
    }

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
        playback.mediaUri?.let { uri ->
            VesperMediaShare.shareMedia(
                context = context,
                uri = uri,
                title = playback.title,
                mediaKind = playback.mediaKind,
                isNetworkStream = playback.isNetworkStream
            )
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
            .graphicsLayer {
                translationY = dismissOffsetY.value
                val heightPx = size.height.coerceAtLeast(1f)
                val progress = (dismissOffsetY.value / heightPx).coerceIn(0f, 1f)
                alpha = 1f - (progress * 0.35f)
            }
            .background(colors.background)
            .testTag("now_playing_screen")
    ) {
        val isWideLayout = maxWidth >= 720.dp
        val hasTallPortraitSpace = maxHeight >= 560.dp
        val containerHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val collapseDistanceThresholdPx = minOf(
            with(density) { 140.dp.toPx() },
            containerHeightPx * 0.24f
        )
        val flingVelocityThresholdPx = with(density) { 820.dp.toPx() }
        val cancelUpFlingVelocityPx = with(density) { 480.dp.toPx() }
        val minFlingDragPx = with(density) { 24.dp.toPx() }

        fun settleDismissDrag(velocityY: Float) {
            val currentOffset = dismissOffsetY.value
            val shouldCollapse = when {
                velocityY >= flingVelocityThresholdPx && currentOffset >= minFlingDragPx -> true
                velocityY <= -cancelUpFlingVelocityPx -> false
                else -> currentOffset >= collapseDistanceThresholdPx
            }
            scope.launch {
                if (shouldCollapse) {
                    dismissOffsetY.animateTo(
                        targetValue = containerHeightPx,
                        initialVelocity = velocityY.coerceAtLeast(0f),
                        animationSpec = if (prefs.reducedMotionEnabled) {
                            tween(durationMillis = 120)
                        } else {
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        }
                    )
                    (onMinimizeFromDrag ?: onMinimize)()
                } else {
                    dismissOffsetY.animateTo(
                        targetValue = 0f,
                        initialVelocity = velocityY.coerceAtMost(0f),
                        animationSpec = if (prefs.reducedMotionEnabled) {
                            tween(durationMillis = 120)
                        } else {
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        }
                    )
                }
            }
        }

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
                    // Swipe-down grabber handle (follow-finger drag with velocity + direct settle)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(containerHeightPx, collapseDistanceThresholdPx) {
                                val velocityTracker = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        velocityTracker.resetTracking()
                                        scope.launch { dismissOffsetY.stop() }
                                    },
                                    onDragCancel = {
                                        settleDismissDrag(velocityY = 0f)
                                    },
                                    onDragEnd = {
                                        val velocityY = velocityTracker.calculateVelocity().y
                                        settleDismissDrag(velocityY = velocityY)
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val target = (dismissOffsetY.value + dragAmount).coerceIn(0f, containerHeightPx)
                                        scope.launch { dismissOffsetY.snapTo(target) }
                                    }
                                )
                            }
                            .padding(top = 8.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.textMuted.copy(alpha = 0.50f))
                        )
                    }

                    // Pure non-tappable content header at top (all interactive controls live at the bottom)
                    NowPlayingTopHeader(playback = playback)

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
                            // Left Stage: Vinyl Cover Jacket + Horizontal Skip + Slide-Down Minimize
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pointerInput(playback.canSkipNext, playback.canSkipPrevious, containerHeightPx) {
                                        var dragX = 0f
                                        var lockedVertical: Boolean? = null
                                        val velocityTracker = VelocityTracker()
                                        detectDragGestures(
                                            onDragStart = {
                                                dragX = 0f
                                                lockedVertical = null
                                                velocityTracker.resetTracking()
                                                scope.launch { dismissOffsetY.stop() }
                                            },
                                            onDragCancel = {
                                                val wasVertical = lockedVertical == true
                                                dragX = 0f
                                                lockedVertical = null
                                                if (wasVertical) {
                                                    settleDismissDrag(velocityY = 0f)
                                                }
                                            },
                                            onDragEnd = {
                                                when (lockedVertical) {
                                                    true -> {
                                                        val velocityY = velocityTracker.calculateVelocity().y
                                                        settleDismissDrag(velocityY = velocityY)
                                                    }
                                                    false -> {
                                                        if (dragX < -90f && playback.canSkipNext) onNextTrack()
                                                        else if (dragX > 90f && playback.canSkipPrevious) onPreviousTrack()
                                                    }
                                                    null -> Unit
                                                }
                                                dragX = 0f
                                                lockedVertical = null
                                            },
                                            onDrag = { change, dragAmount ->
                                                if (lockedVertical == null) {
                                                    lockedVertical = abs(dragAmount.y) >= abs(dragAmount.x)
                                                }
                                                if (lockedVertical == true) {
                                                    change.consume()
                                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                    val target = (dismissOffsetY.value + dragAmount.y).coerceIn(0f, containerHeightPx)
                                                    scope.launch { dismissOffsetY.snapTo(target) }
                                                } else {
                                                    change.consume()
                                                    dragX += dragAmount.x
                                                }
                                            }
                                        )
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                NowPlayingArtworkStage(
                                    artwork = artworkBitmap,
                                    isPlaying = playback.isPlaying,
                                    layoutStyle = prefs.nowPlayingLayout,
                                    fullCoverMode = isFullCoverMode,
                                    onTap = {
                                        if (prefs.visualizerStyle != VisualizerStyle.OFF) {
                                            showVisualizer = !showVisualizer
                                        }
                                    },
                                    onLongPress = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isFullCoverMode = !isFullCoverMode
                                    },
                                    modifier = Modifier
                                        .widthIn(max = if (prefs.nowPlayingLayout == NowPlayingLayoutStyle.MINIMAL) 280.dp else 360.dp)
                                        .fillMaxWidth()
                                )
                                AnimatedVisibility(
                                    visible = showVisualizer && prefs.visualizerStyle != VisualizerStyle.OFF,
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
                                            style = prefs.visualizerStyle,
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
                                        fontSizeSp = prefs.lyricsFontSizeSp,
                                        lyricsOffsetMs = playback.lyricsOffsetMs,
                                        onAdjustLyricsOffset = onAdjustLyricsOffset,
                                        onResetLyricsOffset = onResetLyricsOffset,
                                        onEditLyricsClick = { showLyricsEditor = true },
                                        onShareLyricCardClick = { line ->
                                            shareCardInitialLine = line
                                            showShareCardDialog = true
                                        },
                                        isLockScreenLyricsEnabled = prefs.lockScreenLyricsEnabled,
                                        onToggleLockScreenLyrics = onToggleLockScreenLyrics,
                                        onPreviewLockScreenLyrics = onPreviewLockScreenLyrics,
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
                                        onArtistClick = if (onNavigateToArtist != null && playback.artist.isNotBlank()) {
                                            { onNavigateToArtist(playback.artist) }
                                        } else null,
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
                                        onMinimize = onMinimize,
                                        onSelectTab = { tab ->
                                            if (tab == AudioStageTab.QUEUE) {
                                                onTogglePlaylist()
                                            } else {
                                                activeTab = tab
                                            }
                                        },
                                        onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                                        onToggleQuickSettings = onToggleQuickSettings,
                                        onOpenMoreOptions = { showMoreOptionsSheet = true }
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
                                                    .pointerInput(playback.canSkipNext, playback.canSkipPrevious, containerHeightPx) {
                                                        var dragX = 0f
                                                        var lockedVertical: Boolean? = null
                                                        val velocityTracker = VelocityTracker()
                                                        detectDragGestures(
                                                            onDragStart = {
                                                                dragX = 0f
                                                                lockedVertical = null
                                                                velocityTracker.resetTracking()
                                                                scope.launch { dismissOffsetY.stop() }
                                                            },
                                                            onDragCancel = {
                                                                val wasVertical = lockedVertical == true
                                                                dragX = 0f
                                                                lockedVertical = null
                                                                if (wasVertical) {
                                                                    settleDismissDrag(velocityY = 0f)
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                when (lockedVertical) {
                                                                    true -> {
                                                                        val velocityY = velocityTracker.calculateVelocity().y
                                                                        settleDismissDrag(velocityY = velocityY)
                                                                    }
                                                                    false -> {
                                                                        if (dragX < -90f && playback.canSkipNext) onNextTrack()
                                                                        else if (dragX > 90f && playback.canSkipPrevious) onPreviousTrack()
                                                                    }
                                                                    null -> Unit
                                                                }
                                                                dragX = 0f
                                                                lockedVertical = null
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                if (lockedVertical == null) {
                                                                    lockedVertical = abs(dragAmount.y) >= abs(dragAmount.x)
                                                                }
                                                                if (lockedVertical == true) {
                                                                    change.consume()
                                                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                                    val target = (dismissOffsetY.value + dragAmount.y).coerceIn(0f, containerHeightPx)
                                                                    scope.launch { dismissOffsetY.snapTo(target) }
                                                                } else {
                                                                    change.consume()
                                                                    dragX += dragAmount.x
                                                                }
                                                            }
                                                        )
                                                    },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                NowPlayingArtworkStage(
                                                    artwork = artworkBitmap,
                                                    isPlaying = playback.isPlaying,
                                                    layoutStyle = prefs.nowPlayingLayout,
                                                    fullCoverMode = isFullCoverMode,
                                                    onTap = {
                                                        if (prefs.visualizerStyle != VisualizerStyle.OFF) {
                                                            showVisualizer = !showVisualizer
                                                        }
                                                    },
                                                    onLongPress = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        isFullCoverMode = !isFullCoverMode
                                                    },
                                                    modifier = Modifier.width(
                                                        if (prefs.nowPlayingLayout == NowPlayingLayoutStyle.MINIMAL) {
                                                            (targetArtWidth * 0.78f).coerceAtLeast(24.dp)
                                                        } else {
                                                            targetArtWidth
                                                        }
                                                    )
                                                )
                                                AnimatedVisibility(
                                                    visible = canShowVis && prefs.visualizerStyle != VisualizerStyle.OFF,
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
                                                            style = prefs.visualizerStyle,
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
                                                fontSizeSp = prefs.lyricsFontSizeSp,
                                                lyricsOffsetMs = playback.lyricsOffsetMs,
                                                onAdjustLyricsOffset = onAdjustLyricsOffset,
                                                onResetLyricsOffset = onResetLyricsOffset,
                                                onEditLyricsClick = { showLyricsEditor = true },
                                                onShareLyricCardClick = { line ->
                                                    shareCardInitialLine = line
                                                    showShareCardDialog = true
                                                },
                                                isLockScreenLyricsEnabled = prefs.lockScreenLyricsEnabled,
                                                onToggleLockScreenLyrics = onToggleLockScreenLyrics,
                                                onPreviewLockScreenLyrics = onPreviewLockScreenLyrics,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }

                                        AudioStageTab.QUEUE -> {
                                            InlineAppleMusicQueueView(
                                                playlist = playback.playlist,
                                                queueHistory = playback.queueHistory,
                                                currentIndex = playback.currentIndex,
                                                isPlaying = playback.isPlaying,
                                                autoplayEnabled = playback.autoplayEnabled,
                                                onToggleAutoplay = onToggleAutoplay,
                                                onPlayIndex = onPlayPlaylistIndex,
                                                onPlayHistoryItem = onPlayHistoryItem,
                                                onRemoveIndex = onRemovePlaylistItem,
                                                onAddFiles = onAppendFiles,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Track Title, Artist (tappable), Codec pill, and Heart Favorite Button
                            NowPlayingTrackMeta(
                                playback = playback,
                                isFavorite = isFavorite,
                                onToggleFavorite = onToggleFavorite,
                                onArtistClick = if (onNavigateToArtist != null && playback.artist.isNotBlank()) {
                                    { onNavigateToArtist(playback.artist) }
                                } else null,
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

                            if (hasTallPortraitSpace) {
                                Spacer(modifier = Modifier.height(4.dp))

                                // Volume Slider + Style Chooser + System Audio Output Switcher
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    NowPlayingOutputAndVolumeBar(modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { showAppearanceDialog = true },
                                        modifier = Modifier.testTag("now_playing_style_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = stringResource(R.string.cd_now_playing_style),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Bottom Utility Bar: Minimize, Lyrics, Speed, EQ, Queue, More Options
                            AppleMusicBottomToolbar(
                                playback = playback,
                                activeTab = activeTab,
                                onMinimize = onMinimize,
                                onSelectTab = { activeTab = it },
                                onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                                onToggleQuickSettings = onToggleQuickSettings,
                                onOpenMoreOptions = { showMoreOptionsSheet = true }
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
                    onVirtualizerChange = onVirtualizerChange,
                    onSelectReverbPreset = onSelectReverbPreset,
                    onLoudnessNormalizationChange = onLoudnessNormalizationChange,
                    onShareMedia = shareCurrentTrack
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

        if (showDrivingMode) {
            DrivingModeOverlay(
                title = playback.title,
                artist = playback.artist,
                isPlaying = playback.isPlaying,
                isFavorite = isFavorite,
                canSkipPrevious = playback.canSkipPrevious,
                canSkipNext = playback.canSkipNext,
                progressFlow = effectiveProgressFlow,
                onTogglePlayPause = onPlayPause,
                onPrevious = onPreviousTrack,
                onNext = onNextTrack,
                onToggleFavorite = onToggleFavorite,
                onExitDrivingMode = { showDrivingMode = false }
            )
        }

        if (showLyricsEditor) {
            val editorProgress by effectiveProgressFlow.collectAsStateWithLifecycle()
            LyricsEditorDialog(
                initialLyrics = playback.lyrics,
                currentPositionMs = editorProgress.positionMs,
                onDismiss = { showLyricsEditor = false },
                onSave = { edited ->
                    onSaveEditedLyrics(edited)
                    showLyricsEditor = false
                }
            )
        }

        if (showShareCardDialog) {
            ShareCardPreviewDialog(
                title = playback.title,
                artist = playback.artist,
                album = playback.album,
                lyrics = playback.lyrics,
                initialSelectedLine = shareCardInitialLine,
                artworkBitmap = artworkBitmap,
                onDismiss = { showShareCardDialog = false }
            )
        }

        if (showAppearanceDialog) {
            NowPlayingAppearanceDialog(
                currentLayout = prefs.nowPlayingLayout,
                currentVisualizer = prefs.visualizerStyle,
                onSelectLayout = onSelectNowPlayingLayout,
                onSelectVisualizer = onSelectVisualizerStyle,
                onDismiss = { showAppearanceDialog = false }
            )
        }

        if (showMoreOptionsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showMoreOptionsSheet = false },
                sheetState = sheetState,
                containerColor = colors.panel,
                contentColor = colors.textPrimary,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    VesperBottomSheetSectionLabel(text = stringResource(R.string.now_playing_header))
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.DirectionsCar,
                        label = stringResource(R.string.cd_driving_mode),
                        onClick = {
                            showMoreOptionsSheet = false
                            showDrivingMode = true
                        },
                        testTag = "now_playing_driving_mode_button"
                    )
                    if (onNavigateToAlbum != null && playback.album.isNotBlank()) {
                        VesperBottomSheetActionRow(
                            icon = Icons.Rounded.Album,
                            label = playback.album,
                            subtitle = stringResource(R.string.section_albums),
                            onClick = {
                                showMoreOptionsSheet = false
                                onNavigateToAlbum(playback.album, playback.artist)
                            },
                            testTag = "now_playing_go_to_album_button"
                        )
                    }
                    if (playback.mediaUri != null) {
                        VesperBottomSheetActionRow(
                            icon = Icons.Rounded.Share,
                            label = stringResource(R.string.share_card_title),
                            onClick = {
                                showMoreOptionsSheet = false
                                shareCardInitialLine = null
                                showShareCardDialog = true
                            },
                            testTag = "now_playing_share_button"
                        )
                    }
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.Palette,
                        label = stringResource(R.string.cd_now_playing_style),
                        onClick = {
                            showMoreOptionsSheet = false
                            showAppearanceDialog = true
                        },
                        testTag = "now_playing_sheet_style_button"
                    )
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.Info,
                        label = stringResource(R.string.video_info_title),
                        onClick = {
                            showMoreOptionsSheet = false
                            onOpenSheet(ActivePlayerSheet.VIDEO_INFO)
                        },
                        testTag = "now_playing_info_button"
                    )
                    VesperBottomSheetActionRow(
                        icon = Icons.Rounded.Close,
                        label = stringResource(R.string.now_playing_stop_short),
                        destructive = true,
                        onClick = {
                            showMoreOptionsSheet = false
                            onCloseMedia()
                        },
                        testTag = "now_playing_stop_button"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun NowPlayingTopHeader(
    playback: PlaybackSnapshot
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.lg, vertical = 4.dp)
    ) {
        Text(
            text = playback.album.ifBlank { stringResource(R.string.now_playing_header) },
            style = MaterialTheme.typography.labelLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .semantics { heading() }
                .testTag("now_playing_album_title")
        )
        if (playback.playlist.size > 1 && playback.currentIndex >= 0) {
            Text(
                text = stringResource(
                    R.string.now_playing_queue_format,
                    playback.currentIndex + 1,
                    playback.playlist.size
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NowPlayingArtworkStage(
    artwork: Bitmap?,
    isPlaying: Boolean,
    layoutStyle: NowPlayingLayoutStyle = NowPlayingLayoutStyle.VINYL,
    fullCoverMode: Boolean = false,
    onTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.94f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "now_playing_artwork_scale"
    )

    val effectiveFullCover = fullCoverMode || layoutStyle != NowPlayingLayoutStyle.VINYL
    VesperVinylArtwork(
        isPlaying = isPlaying,
        centerArt = artwork,
        fullCoverMode = effectiveFullCover,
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
    queueHistory: List<PlaylistItem>,
    currentIndex: Int,
    isPlaying: Boolean,
    autoplayEnabled: Boolean,
    onToggleAutoplay: (Boolean) -> Unit,
    onPlayIndex: (Int) -> Unit,
    onPlayHistoryItem: (PlaylistItem) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onAddFiles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    var showHistory by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("now_playing_inline_queue")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = { showHistory = false },
                    shape = RoundedCornerShape(999.dp),
                    color = if (!showHistory) colors.accent else colors.panelElevated,
                    contentColor = if (!showHistory) colors.onAccent else colors.textSecondary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("queue_tab_up_next")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.queue_tab_up_next)} (${playlist.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Surface(
                    onClick = { showHistory = true },
                    shape = RoundedCornerShape(999.dp),
                    color = if (showHistory) colors.accent else colors.panelElevated,
                    contentColor = if (showHistory) colors.onAccent else colors.textSecondary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("queue_tab_history")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.queue_tab_history)} (${queueHistory.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = { onToggleAutoplay(!autoplayEnabled) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (autoplayEnabled) colors.accentContainer else colors.panelElevated,
                    contentColor = if (autoplayEnabled) colors.onAccentContainer else colors.textSecondary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("queue_autoplay_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = stringResource(R.string.queue_autoplay_label),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.queue_autoplay_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (!showHistory) {
                    Surface(
                        onClick = onAddFiles,
                        color = colors.panelElevated,
                        contentColor = colors.textPrimary,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showHistory) {
            if (queueHistory.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("queue_history_empty")
                ) {
                    Text(
                        text = stringResource(R.string.queue_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("queue_history_list")
                ) {
                    itemsIndexed(
                        items = queueHistory,
                        key = { idx, item -> "hist_${item.id}_$idx" }
                    ) { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.panel)
                                .border(0.5.dp, colors.divider.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .clickable { onPlayHistoryItem(item) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("queue_history_item_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MiniVinylDiscThumb(
                                isPlaying = false,
                                accentColor = colors.textSecondary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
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
                                else colors.panel.copy(alpha = 0.72f)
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
}

@Composable
private fun NowPlayingTrackMeta(
    playback: PlaybackSnapshot,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onArtistClick: (() -> Unit)? = null,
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
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (onArtistClick != null) FontWeight.Medium else FontWeight.Normal
                        ),
                        color = if (onArtistClick != null) colors.accent else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (onArtistClick != null) {
                                    Modifier.clickable(role = Role.Button, onClick = onArtistClick)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(vertical = 2.dp)
                            .testTag("now_playing_artist_link")
                    )
                }
                if (codecLine.isNotBlank()) {
                    Surface(
                        color = colors.panelElevated,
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

        // Heart Love toggle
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
    onMinimize: () -> Unit,
    onSelectTab: (AudioStageTab) -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onOpenMoreOptions: () -> Unit,
    isQueueHighlighted: Boolean = false
) {
    val colors = VesperTheme.colors
    val lyricsActive = activeTab == AudioStageTab.LYRICS
    val queueActive = activeTab == AudioStageTab.QUEUE || isQueueHighlighted

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Minimize to Mini Player (bottom-left thumb reach)
        IconButton(
            onClick = onMinimize,
            modifier = Modifier.testTag("now_playing_minimize_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_minimize_player),
                tint = colors.textPrimary,
                modifier = Modifier.size(26.dp)
            )
        }

        // Lyrics toggle
        IconButton(
            onClick = { onSelectTab(if (lyricsActive) AudioStageTab.ARTWORK else AudioStageTab.LYRICS) },
            modifier = Modifier.testTag("now_playing_lyrics_button")
        ) {
            Icon(
                imageVector = if (lyricsActive) Icons.Rounded.Album else Icons.Rounded.Lyrics,
                contentDescription = stringResource(R.string.lyrics_toggle_cd),
                tint = if (lyricsActive || playback.lyrics != null) colors.accent else colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Speed pill
        Surface(
            onClick = onOpenSpeed,
            shape = RoundedCornerShape(999.dp),
            color = colors.panelElevated.copy(alpha = 0.65f),
            contentColor = colors.textPrimary,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .testTag("now_playing_speed_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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
                .heightIn(min = 44.dp)
                .testTag("now_playing_eq_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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

        // Inline Queue toggle
        IconButton(
            onClick = { onSelectTab(if (queueActive) AudioStageTab.ARTWORK else AudioStageTab.QUEUE) },
            modifier = Modifier.testTag("now_playing_inline_queue_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.cd_playlist),
                tint = if (queueActive) colors.accent else colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Bottom options sheet trigger (Driving Mode, Share Card, Album, Style, Track Info, Stop)
        IconButton(
            onClick = onOpenMoreOptions,
            modifier = Modifier.testTag("now_playing_more_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(R.string.cd_item_options),
                tint = colors.textSecondary,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}
