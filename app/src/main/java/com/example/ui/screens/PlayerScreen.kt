package com.example.ui.screens

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toRect
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import com.example.R
import com.example.data.LibraryMediaEntity
import com.example.playback.AspectRatioMode
import com.example.playback.EqualizerPreset
import com.example.playback.GestureHudState
import com.example.playback.MediaKind
import com.example.playback.MediaTrackOption
import com.example.playback.PlaybackErrorType
import com.example.playback.PlaybackProgress
import com.example.playback.PlaybackStatus
import com.example.playback.SkipDirection
import com.example.playback.SkipFeedback
import com.example.playback.SleepTimerOption
import com.example.playback.VesperMediaShare
import com.example.playback.formatTimecode
import com.example.ui.ActivePlayerSheet
import com.example.ui.PlayerUiState
import com.example.ui.components.PlayerControlsOverlay
import com.example.ui.components.PlayerOptionsModalSheet
import com.example.ui.components.PlaylistBottomSheet
import com.example.ui.components.PlaylistSidePanel
import com.example.ui.components.QuickSettingsSlideOverPanel
import com.example.ui.components.SubtitleOverlay
import com.example.ui.components.VesperIconButtonWithTooltip
import com.example.ui.theme.SubtitleColorOption
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private enum class DragGestureMode {
    NONE,
    BRIGHTNESS,
    VOLUME,
    SEEK,
    ZOOM,
    LONG_PRESS_2X,
    PORTRAIT_SWIPE_DOWN
}

/**
 * Full-bleed player screen supporting all Phase 1, 2, and 3 capabilities:
 * mobile gestures (left brightness, right volume, horizontal seek, pinch-to-zoom),
 * screen lock, Picture-in-Picture, adaptive playlist, live styled subtitles, and clean controls.
 */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    player: Player,
    uiState: PlayerUiState,
    isPipSupported: Boolean,
    currentBrightness: Float,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeGestureChange: (Float) -> Unit,
    onBrightnessGestureChange: (Float) -> Unit,
    onSeekGesturePreview: (Long, Int) -> Unit,
    onSeekGestureCommitted: (Long) -> Unit,
    onSeekGestureCancelled: () -> Unit,
    onZoomGestureChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    onToggleOrientation: () -> Unit,
    onToggleRemainingTime: () -> Unit,
    onLongPressSpeedStart: () -> Unit,
    onLongPressSpeedEnd: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleScreenLock: () -> Unit,
    onVideoBoundsChanged: (Rect) -> Unit,
    onOpenFiles: () -> Unit,
    onAppendFiles: () -> Unit,
    onAppendFolder: () -> Unit,
    onCloseMedia: () -> Unit,
    onRetry: () -> Unit,
    onTogglePlaylist: () -> Unit,
    onDismissPlaylist: () -> Unit,
    onPlayPlaylistIndex: (Int) -> Unit,
    onReorderPlaylistItem: (Int, Int) -> Unit,
    onRemovePlaylistItem: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSheet: (ActivePlayerSheet) -> Unit,
    onDismissSheet: () -> Unit,
    onLoadSubtitleFile: () -> Unit,
    onSelectSubtitleTrack: (MediaTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSubtitleSizeChange: (Float) -> Unit,
    onSubtitleColorChange: (SubtitleColorOption) -> Unit,
    onSelectAudioTrack: (MediaTrackOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onCycleAspectRatio: () -> Unit,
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
    onSurfaceTap: () -> Unit,
    onPointerMovement: () -> Unit,
    onHoverControlsChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    progressFlow: StateFlow<PlaybackProgress>? = null,
    onBassBoostChange: (Int) -> Unit = {},
    onVirtualizerChange: (Int) -> Unit = {},
    onToggleVideoMirror: () -> Unit = {},
    onCaptureScreenshot: () -> Unit = {},
    onPlayAsAudio: () -> Unit = {},
    onPlayNextItem: (LibraryMediaEntity) -> Unit = {},
    onAddLibraryItemToQueue: (LibraryMediaEntity) -> Unit = {},
    onPlayLibraryItem: (List<LibraryMediaEntity>, Int) -> Unit = { _, _ -> },
    favoriteUris: Set<String> = emptySet(),
    onToggleFavoriteItem: (LibraryMediaEntity) -> Unit = {},
    onToggleFavoriteCurrent: () -> Unit = {}
) {
    val playback = uiState.playback
    val overlay = uiState.overlay
    val prefs = uiState.preferences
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

    val latestBrightness by rememberUpdatedState(currentBrightness)
    val latestVolume by rememberUpdatedState(playback.effectiveVolume)
    val latestProgressFlow by rememberUpdatedState(effectiveProgressFlow)
    val latestDurationMs by rememberUpdatedState(playback.durationMs)
    val latestZoom by rememberUpdatedState(overlay.videoZoomScale)
    val latestLocked by rememberUpdatedState(overlay.isScreenLocked)
    val latestInPip by rememberUpdatedState(overlay.isInPipMode)
    val latestCanSeek by rememberUpdatedState(playback.canSeek)
    val latestIsPlaying by rememberUpdatedState(playback.isPlaying)
    val latestIsVideo by rememberUpdatedState(playback.mediaKind != MediaKind.AUDIO)
    val latestBrightnessVolumeGestureEnabled by rememberUpdatedState(prefs.gestureBrightnessVolumeEnabled)
    val latestHorizontalSeekGestureEnabled by rememberUpdatedState(prefs.gestureHorizontalSeekEnabled)
    val latestDoubleTapSeekGestureEnabled by rememberUpdatedState(prefs.gestureDoubleTapSeekEnabled)
    val latestPinchZoomGestureEnabled by rememberUpdatedState(prefs.gesturePinchZoomEnabled)
    val latestLongPress2xGestureEnabled by rememberUpdatedState(prefs.gestureLongPress2xEnabled)
    val latestOnSurfaceTap by rememberUpdatedState(onSurfaceTap)
    val latestOnSkipBack by rememberUpdatedState(onSkipBack)
    val latestOnSkipForward by rememberUpdatedState(onSkipForward)
    val latestOnPlayPause by rememberUpdatedState(onPlayPause)
    val latestOnPointerMovement by rememberUpdatedState(onPointerMovement)
    val latestOnBrightnessChange by rememberUpdatedState(onBrightnessGestureChange)
    val latestOnVolumeChange by rememberUpdatedState(onVolumeGestureChange)
    val latestOnSeekPreview by rememberUpdatedState(onSeekGesturePreview)
    val latestOnSeekCommitted by rememberUpdatedState(onSeekGestureCommitted)
    val latestOnSeekCancelled by rememberUpdatedState(onSeekGestureCancelled)
    val latestOnZoomChange by rememberUpdatedState(onZoomGestureChange)
    val latestOnLongPressSpeedStart by rememberUpdatedState(onLongPressSpeedStart)
    val latestOnLongPressSpeedEnd by rememberUpdatedState(onLongPressSpeedEnd)

    var isPortraitQueueOpen by remember { mutableStateOf(false) }

    val currentFolderFiles = remember(uiState.library.mediaItems, playback.mediaUri) {
        val currentUriStr = playback.mediaUri?.toString()
        val currentEntity = currentUriStr?.let { uriStr ->
            uiState.library.mediaItems.firstOrNull { it.uriString == uriStr }
        }
        val bucketKey = currentEntity?.folderTreeUri
        if (bucketKey != null) {
            uiState.library.mediaItems.filter { it.folderTreeUri == bucketKey }
        } else {
            emptyList()
        }
    }

    BackHandler(enabled = !overlay.isInPipMode) {
        when {
            overlay.isScreenLocked -> onToggleScreenLock()
            overlay.isQuickSettingsVisible -> onDismissQuickSettings()
            overlay.activeSheet != ActivePlayerSheet.NONE -> onDismissSheet()
            overlay.isPlaylistVisible -> onDismissPlaylist()
            isPortraitQueueOpen -> isPortraitQueueOpen = false
            overlay.isFullscreen -> onExitFullscreen()
            else -> onCloseMedia()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.videoStageBackground)
            .testTag("player_screen_root")
    ) {
        val useSidePanelPlaylist = maxWidth >= 720.dp && !overlay.isInPipMode
        val isPortraitViewport = maxHeight > maxWidth && !overlay.isFullscreen && !overlay.isInPipMode
        val showPortraitSplit = isPortraitViewport && isPortraitQueueOpen && playback.mediaKind != MediaKind.AUDIO
        val latestIsPortraitViewport by rememberUpdatedState(isPortraitViewport)

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = if (showPortraitSplit) {
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(228.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }
            ) {
                // Primary media stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (playback.mediaKind == MediaKind.AUDIO) colors.background
                            else colors.videoStageBackground
                        )
                        .onGloballyPositioned { coords ->
                            onVideoBoundsChanged(coords.boundsInWindow().toAndroidRectF().toRect())
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Move) {
                                        latestOnPointerMovement()
                                    }
                                }
                            }
                        }
                ) {
                    // 1. Media surface (video with aspect ratio, mirror & pinch zoom OR minimal audio stage)
                    if (playback.mediaKind == MediaKind.AUDIO) {
                        MinimalAudioStage(
                            title = playback.title,
                            isPlaying = playback.isPlaying,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AspectRatioVideoFrame(
                            player = player,
                            aspectRatioMode = prefs.aspectRatioMode,
                            zoomScale = overlay.videoZoomScale,
                            isMirrored = playback.isVideoMirrored,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                // 2. Unified touch gesture layer (tap, double-tap, left brightness, right volume, horizontal seek, pinch zoom)
                if (!overlay.isInPipMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("player_gesture_surface")
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { latestOnSurfaceTap() },
                                    onDoubleTap = { offset ->
                                        if (latestLocked) return@detectTapGestures
                                        val width = size.width.toFloat().coerceAtLeast(1f)
                                        val ratio = offset.x / width
                                        when {
                                            ratio < 0.42f -> if (latestDoubleTapSeekGestureEnabled) latestOnSkipBack()
                                            ratio > 0.58f -> if (latestDoubleTapSeekGestureEnabled) latestOnSkipForward()
                                            else -> latestOnPlayPause()
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                                    if (latestLocked || latestInPip) return@awaitEachGesture

                                    val touchSlop = viewConfiguration.touchSlop
                                    val longPressDelayMs = 350L
                                    val downTimestampMs = System.currentTimeMillis()
                                    val startX = firstDown.position.x
                                    val startY = firstDown.position.y
                                    var mode = DragGestureMode.NONE
                                    var longPressBoostActive = false

                                    var initialBrightness = latestBrightness
                                    var initialVolume = latestVolume
                                    val initialPosMs = latestProgressFlow.value.positionMs
                                    var pendingSeekMs = initialPosMs
                                    var runningZoom = latestZoom

                                    try {
                                        while (true) {
                                            val event = if (
                                                mode == DragGestureMode.NONE &&
                                                latestIsPlaying &&
                                                latestLongPress2xGestureEnabled
                                            ) {
                                                val elapsed = System.currentTimeMillis() - downTimestampMs
                                                val waitMs = (longPressDelayMs - elapsed).coerceAtLeast(1L)
                                                withTimeoutOrNull(waitMs) { awaitPointerEvent() }
                                            } else {
                                                awaitPointerEvent()
                                            }

                                            if (event == null) {
                                                if (
                                                    mode == DragGestureMode.NONE &&
                                                    !latestLocked &&
                                                    !latestInPip &&
                                                    latestIsPlaying &&
                                                    latestLongPress2xGestureEnabled
                                                ) {
                                                    mode = DragGestureMode.LONG_PRESS_2X
                                                    longPressBoostActive = true
                                                    latestOnLongPressSpeedStart()
                                                }
                                                continue
                                            }

                                            val activePointers = event.changes.filter { it.pressed }
                                            if (activePointers.isEmpty()) {
                                                if (mode == DragGestureMode.LONG_PRESS_2X) {
                                                    event.changes.forEach { it.consume() }
                                                }
                                                break
                                            }

                                            if (mode == DragGestureMode.LONG_PRESS_2X) {
                                                event.changes.forEach { it.consume() }
                                                continue
                                            }

                                            if (activePointers.size >= 2 && latestIsVideo && latestPinchZoomGestureEnabled) {
                                                val zoomChange = event.calculateZoom()
                                                if (abs(zoomChange - 1f) > 0.01f) {
                                                    mode = DragGestureMode.ZOOM
                                                    runningZoom = (runningZoom * zoomChange).coerceIn(1f, 3f)
                                                    latestOnZoomChange(runningZoom)
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }
                                                continue
                                            }

                                            if (mode == DragGestureMode.ZOOM) continue

                                            val change = activePointers.first()
                                            val totalDx = change.position.x - startX
                                            val totalDy = change.position.y - startY

                                            if (mode == DragGestureMode.NONE) {
                                                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                                    val halfWidth = size.width / 2f
                                                    val inCenterBand = abs(startX - halfWidth) < size.width * 0.22f
                                                    mode = if (abs(totalDx) > abs(totalDy) * 1.15f) {
                                                        if (latestCanSeek && latestHorizontalSeekGestureEnabled) {
                                                            DragGestureMode.SEEK
                                                        } else {
                                                            DragGestureMode.NONE
                                                        }
                                                    } else if (latestIsPortraitViewport && inCenterBand && totalDy > touchSlop * 2f) {
                                                        DragGestureMode.PORTRAIT_SWIPE_DOWN
                                                    } else if (latestBrightnessVolumeGestureEnabled) {
                                                        if (startX < halfWidth) {
                                                            initialBrightness = latestBrightness
                                                            DragGestureMode.BRIGHTNESS
                                                        } else {
                                                            initialVolume = latestVolume
                                                            DragGestureMode.VOLUME
                                                        }
                                                    } else {
                                                        DragGestureMode.NONE
                                                    }
                                                }
                                            }

                                            when (mode) {
                                                DragGestureMode.BRIGHTNESS -> {
                                                    val height = size.height.toFloat().coerceAtLeast(1f)
                                                    val delta = -totalDy / (height * 0.65f)
                                                    val next = (initialBrightness + delta).coerceIn(0.05f, 1f)
                                                    latestOnBrightnessChange(next)
                                                    change.consume()
                                                }
                                                DragGestureMode.VOLUME -> {
                                                    val height = size.height.toFloat().coerceAtLeast(1f)
                                                    val delta = -totalDy / (height * 0.65f)
                                                    val next = (initialVolume + delta).coerceIn(0f, 1f)
                                                    latestOnVolumeChange(next)
                                                    change.consume()
                                                }
                                                DragGestureMode.PORTRAIT_SWIPE_DOWN -> {
                                                    if (totalDy > 96f) {
                                                        isPortraitQueueOpen = true
                                                    }
                                                    change.consume()
                                                }
                                                DragGestureMode.SEEK -> {
                                                    val width = size.width.toFloat().coerceAtLeast(1f)
                                                    val duration = latestProgressFlow.value.durationMs
                                                        .takeIf { it > 0L } ?: latestDurationMs
                                                    if (duration > 0L) {
                                                        val maxSwipeSpanMs = minOf(duration, 90_000L).coerceAtLeast(10_000L)
                                                        val deltaMs = ((totalDx / width) * maxSwipeSpanMs).roundToLong()
                                                        pendingSeekMs = (initialPosMs + deltaMs).coerceIn(0L, duration)
                                                        val deltaSec = ((pendingSeekMs - initialPosMs) / 1000L).toInt()
                                                        latestOnSeekPreview(pendingSeekMs, deltaSec)
                                                    }
                                                    change.consume()
                                                }
                                                else -> Unit
                                            }
                                        }
                                    } finally {
                                        if (longPressBoostActive) {
                                            latestOnLongPressSpeedEnd()
                                        }
                                    }

                                    if (mode == DragGestureMode.SEEK) {
                                        val commitDuration = latestProgressFlow.value.durationMs
                                            .takeIf { it > 0L } ?: latestDurationMs
                                        if (commitDuration > 0L) {
                                            latestOnSeekCommitted(pendingSeekMs)
                                        } else {
                                            latestOnSeekCancelled()
                                        }
                                    }
                                }
                            }
                    )
                }

                // 3. Live styled subtitle overlay
                SubtitleOverlay(
                    cueTexts = playback.activeCueTexts,
                    enabled = playback.subtitlesEnabled && playback.status != PlaybackStatus.ERROR,
                    fontSizeSp = prefs.subtitleFontSizeSp,
                    subtitleStyle = prefs.subtitleStyle,
                    subtitleColor = prefs.subtitleColor,
                    controlsVisible = overlay.controlsVisible && !overlay.isInPipMode && !overlay.isScreenLocked,
                    isFullscreen = overlay.isFullscreen || overlay.isInPipMode,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // 4. Double-tap / arrow-key skip feedback badges
                if (!overlay.isInPipMode) {
                    SkipFeedbackOverlay(
                        feedback = overlay.skipFeedback,
                        modifier = Modifier.fillMaxSize()
                    )

                    // 5. Dedicated positional gesture overlays:
                    //    Left brightness slider, Right volume slider, Center seek preview, Top 2x & zoom pills
                    PlayerGestureOverlays(
                        hud = overlay.gestureHud,
                        durationMs = playback.durationMs,
                        isLongPressSpeedBoost = overlay.isLongPressSpeedBoost,
                        isFullscreen = overlay.isFullscreen,
                        modifier = Modifier.fillMaxSize()
                    )

                    // 6. Friendly loading / buffering / auto-reconnecting indicator
                    androidx.compose.animation.AnimatedVisibility(
                        visible = playback.status == PlaybackStatus.LOADING ||
                            playback.status == PlaybackStatus.BUFFERING ||
                            playback.isReconnecting,
                        enter = fadeIn(tween(VesperMotion.FastDurationMs)),
                        exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        LoadingStatusPill(
                            label = when {
                                playback.isReconnecting -> stringResource(
                                    R.string.state_reconnecting_format,
                                    playback.reconnectAttempt.coerceAtLeast(1),
                                    playback.maxReconnectAttempts
                                )
                                playback.status == PlaybackStatus.LOADING -> stringResource(R.string.state_loading_media)
                                else -> stringResource(R.string.state_buffering)
                            }
                        )
                    }

                    // 7. Minimal floating translucent controls overlay (hidden when locked, quick settings, or portrait split)
                    PlayerControlsOverlay(
                        visible = overlay.controlsVisible && !overlay.isScreenLocked && !overlay.isQuickSettingsVisible && !showPortraitSplit,
                        playback = playback,
                        skipSeconds = prefs.skipSeconds,
                        isFullscreen = overlay.isFullscreen,
                        isPlaylistVisible = overlay.isPlaylistVisible,
                        isQuickSettingsVisible = overlay.isQuickSettingsVisible,
                        isPipSupported = isPipSupported,
                        showRemainingTime = overlay.showRemainingTime,
                        onPlayPause = onPlayPause,
                        onPreviousTrack = onPreviousTrack,
                        onNextTrack = onNextTrack,
                        onSeek = onSeek,
                        onScrubbingChanged = onScrubbingChanged,
                        onSkipBack = onSkipBack,
                        onSkipForward = onSkipForward,
                        onVolumeChange = onVolumeChange,
                        onToggleMute = onToggleMute,
                        onToggleFullscreen = onToggleFullscreen,
                        onToggleOrientation = onToggleOrientation,
                        onToggleRemainingTime = onToggleRemainingTime,
                        onEnterPip = onEnterPip,
                        onLockScreen = onToggleScreenLock,
                        onCloseMedia = onCloseMedia,
                        onTogglePlaylist = onTogglePlaylist,
                        onOpenQuickSettings = onToggleQuickSettings,
                        onOpenSubtitles = { onOpenSheet(ActivePlayerSheet.SUBTITLES) },
                        onOpenAudioTracks = { onOpenSheet(ActivePlayerSheet.AUDIO_TRACKS) },
                        onOpenSpeed = { onOpenSheet(ActivePlayerSheet.SPEED) },
                        onOpenAspectRatio = onCycleAspectRatio,
                        onHoverControlsChanged = onHoverControlsChanged,
                        progressFlow = effectiveProgressFlow
                    )

                    // Compact expand/play bar when in Portrait Split mode
                    if (showPortraitSplit) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { isPortraitQueueOpen = false }
                                .padding(10.dp)
                        ) {
                            Surface(
                                onClick = { isPortraitQueueOpen = false },
                                color = Color(0x8A000000),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .heightIn(min = 48.dp)
                                    .testTag("portrait_split_expand_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandLess,
                                        contentDescription = stringResource(R.string.action_done),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.action_done),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                onClick = onPlayPause,
                                color = Color(0x8A000000),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(52.dp)
                                    .testTag("portrait_split_play_pause")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(
                                            if (playback.isPlaying) R.string.cd_pause else R.string.cd_play
                                        ),
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Subtle Portrait swipe-down handle pill (visible when controls are visible in portrait)
                    if (isPortraitViewport && !showPortraitSplit && overlay.controlsVisible && !overlay.isScreenLocked && !overlay.isQuickSettingsVisible) {
                        Surface(
                            onClick = { isPortraitQueueOpen = true },
                            color = Color(0x66000000),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 56.dp)
                                .heightIn(min = 48.dp)
                                .testTag("portrait_queue_toggle_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.portrait_queue_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    val shareContext = LocalContext.current
                    // 7b. Screen 6 — Quick Settings Slide-Over Panel
                    QuickSettingsSlideOverPanel(
                        visible = overlay.isQuickSettingsVisible && !overlay.isScreenLocked,
                        playback = playback,
                        isFullscreen = overlay.isFullscreen,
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
                        onToggleVideoMirror = onToggleVideoMirror,
                        onCaptureScreenshot = onCaptureScreenshot,
                        onPlayAsAudio = onPlayAsAudio,
                        onShareMedia = playback.mediaUri?.let { uri ->
                            {
                                VesperMediaShare.shareMedia(
                                    context = shareContext,
                                    uri = uri,
                                    title = playback.title,
                                    mediaKind = playback.mediaKind,
                                    isNetworkStream = playback.isNetworkStream
                                )
                            }
                        }
                    )

                    // 8. Screen Lock minimal floating unlock button
                    androidx.compose.animation.AnimatedVisibility(
                        visible = overlay.isScreenLocked && overlay.lockHintVisible,
                        enter = fadeIn(tween(VesperMotion.FastDurationMs)),
                        exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .then(if (!overlay.isFullscreen) Modifier.statusBarsPadding() else Modifier)
                            .padding(VesperTheme.spacing.md)
                    ) {
                        Surface(
                            color = Color(0x73000000),
                            shape = CircleShape
                        ) {
                            VesperIconButtonWithTooltip(
                                icon = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.cd_unlock_screen),
                                tooltipText = stringResource(R.string.tooltip_unlock),
                                tint = colors.accent,
                                onClick = onToggleScreenLock,
                                testTag = "player_unlock_button"
                            )
                        }
                    }

                    // 9. Friendly error card (supports local missing files AND network stream retry)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = playback.status == PlaybackStatus.ERROR,
                        enter = fadeIn(tween(VesperMotion.StandardDurationMs)) +
                            scaleIn(tween(VesperMotion.StandardDurationMs), initialScale = 0.94f),
                        exit = fadeOut(tween(VesperMotion.FastDurationMs)) +
                            scaleOut(tween(VesperMotion.FastDurationMs), targetScale = 0.94f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(VesperTheme.spacing.lg)
                    ) {
                        PlaybackErrorCard(
                            errorType = playback.errorType ?: PlaybackErrorType.GENERIC,
                            fileName = playback.title,
                            canSkipNext = playback.canSkipNext && !playback.isNetworkStream,
                            onRetry = onRetry,
                            onSkipNext = onNextTrack,
                            onOpenAnother = onOpenFiles
                        )
                    }

                    // 10. Minimal drag-hover feedback overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = overlay.isDragHovering,
                        enter = fadeIn(tween(VesperMotion.FastDurationMs)),
                        exit = fadeOut(tween(VesperMotion.FastDurationMs)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.background.copy(alpha = 0.78f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = colors.accentContainer,
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.drop_zone_active),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onAccentContainer,
                                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Side panel playlist on tablet & desktop viewports
            if (useSidePanelPlaylist) {
                AnimatedVisibility(
                    visible = overlay.isPlaylistVisible && !overlay.isScreenLocked,
                    enter = expandHorizontally(tween(VesperMotion.StandardDurationMs)) +
                        fadeIn(tween(VesperMotion.StandardDurationMs)),
                    exit = shrinkHorizontally(tween(VesperMotion.StandardDurationMs)) +
                        fadeOut(tween(VesperMotion.FastDurationMs))
                ) {
                    PlaylistSidePanel(
                        playlist = playback.playlist,
                        currentIndex = playback.currentIndex,
                        isShuffleEnabled = playback.isShuffleEnabled,
                        repeatMode = playback.repeatMode,
                        isFullscreen = overlay.isFullscreen,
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
        }

            // Portrait Split Folder & Queue Drawer (Issue 9 — Apple Music / YouTube style)
            if (showPortraitSplit) {
                PortraitFolderQueuePanel(
                    playback = playback,
                    folderFiles = currentFolderFiles,
                    favoriteUris = favoriteUris,
                    onCloseSplit = { isPortraitQueueOpen = false },
                    onToggleFavoriteCurrent = onToggleFavoriteCurrent,
                    onPlayPlaylistIndex = onPlayPlaylistIndex,
                    onPlayLibraryItem = onPlayLibraryItem,
                    onPlayNextItem = onPlayNextItem,
                    onAddLibraryItemToQueue = onAddLibraryItemToQueue,
                    onToggleFavoriteItem = onToggleFavoriteItem,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        // Bottom sheet playlist on phones
        if (!useSidePanelPlaylist && !overlay.isInPipMode && overlay.isPlaylistVisible) {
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

        // Screen 7 — Adaptive Track Sheets (BottomSheet on phone, Frosted Popover on tablet/desktop)
        if (!overlay.isInPipMode) {
            PlayerOptionsModalSheet(
                activeSheet = overlay.activeSheet,
                playback = playback,
                subtitleFontSizeSp = prefs.subtitleFontSizeSp,
                subtitleStyle = prefs.subtitleStyle,
                subtitleColor = prefs.subtitleColor,
                aspectRatioMode = prefs.aspectRatioMode,
                usePopover = useSidePanelPlaylist,
                isFullscreen = overlay.isFullscreen,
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

@OptIn(UnstableApi::class)
@Composable
private fun AspectRatioVideoFrame(
    player: Player,
    aspectRatioMode: AspectRatioMode,
    zoomScale: Float,
    isMirrored: Boolean = false,
    modifier: Modifier = Modifier
) {
    val zoomModifier = Modifier.graphicsLayer(
        scaleX = if (isMirrored) -zoomScale else zoomScale,
        scaleY = zoomScale
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when (aspectRatioMode) {
            AspectRatioMode.FIT -> ContentFrame(
                player = player,
                modifier = Modifier.fillMaxSize().then(zoomModifier),
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = ContentScale.Fit
            )
            AspectRatioMode.FILL -> ContentFrame(
                player = player,
                modifier = Modifier.fillMaxSize().then(zoomModifier),
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = ContentScale.Crop
            )
            AspectRatioMode.STRETCH -> ContentFrame(
                player = player,
                modifier = Modifier.fillMaxSize().then(zoomModifier),
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = ContentScale.FillBounds
            )
            AspectRatioMode.RATIO_16_9 -> ContentFrame(
                player = player,
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(16f / 9f, matchHeightConstraintsFirst = false)
                    .then(zoomModifier),
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = ContentScale.FillBounds
            )
            AspectRatioMode.RATIO_4_3 -> ContentFrame(
                player = player,
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(4f / 3f, matchHeightConstraintsFirst = false)
                    .then(zoomModifier),
                surfaceType = SURFACE_TYPE_SURFACE_VIEW,
                contentScale = ContentScale.FillBounds
            )
        }
    }
}

@Composable
private fun MinimalAudioStage(
    title: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    // Run the wave transition only during active playback so paused audio consumes zero GPU frames
    val phase = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "audio_bars")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier.background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .widthIn(max = 420.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.panel,
                modifier = Modifier.size(112.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Canvas(
                modifier = Modifier
                    .width(120.dp)
                    .height(28.dp)
            ) {
                val barCount = 9
                val gap = 6.dp.toPx()
                val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3.dp.toPx())
                for (i in 0 until barCount) {
                    val norm = if (isPlaying) {
                        0.32f + 0.68f * ((sin(phase + i * 0.75f) + 1f) * 0.5f)
                    } else {
                        0.26f
                    }
                    val barHeight = size.height * norm
                    val left = i * (barWidth + gap)
                    val top = (size.height - barHeight) / 2f
                    drawRoundRect(
                        color = colors.accent,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = title.ifBlank { stringResource(R.string.untitled_media) },
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SkipFeedbackOverlay(
    feedback: SkipFeedback?,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = feedback?.direction == SkipDirection.BACKWARD,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)) + scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.88f),
            exit = fadeOut(tween(VesperMotion.StandardDurationMs)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 32.dp)
        ) {
            SkipBadge(
                icon = Icons.Rounded.FastRewind,
                label = stringResource(R.string.skip_backward_format, feedback?.amountSeconds ?: 10)
            )
        }

        AnimatedVisibility(
            visible = feedback?.direction == SkipDirection.FORWARD,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)) + scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.88f),
            exit = fadeOut(tween(VesperMotion.StandardDurationMs)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 32.dp)
        ) {
            SkipBadge(
                icon = Icons.Rounded.FastForward,
                label = stringResource(R.string.skip_forward_format, feedback?.amountSeconds ?: 10)
            )
        }
    }
}

@Composable
private fun SkipBadge(
    icon: ImageVector,
    label: String
) {
    val colors = VesperTheme.colors
    Surface(
        color = Color(0x8A000000),
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun PlayerGestureOverlays(
    hud: GestureHudState?,
    durationMs: Long,
    isLongPressSpeedBoost: Boolean,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    Box(modifier = modifier) {
        // Left-side vertical Brightness slider overlay
        val brightness = hud as? GestureHudState.Brightness
        AnimatedVisibility(
            visible = brightness != null,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        ) {
            if (brightness != null) {
                VerticalGestureSliderOverlay(
                    icon = Icons.Rounded.Brightness6,
                    contentDescription = stringResource(R.string.hud_brightness),
                    percent = brightness.percent,
                    testTag = "gesture_brightness_overlay"
                )
            }
        }

        // Right-side vertical Volume slider overlay
        val volume = hud as? GestureHudState.Volume
        AnimatedVisibility(
            visible = volume != null,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
        ) {
            if (volume != null) {
                VerticalGestureSliderOverlay(
                    icon = if (volume.isMuted || volume.percent <= 0) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = stringResource(R.string.hud_volume),
                    percent = volume.percent,
                    testTag = "gesture_volume_overlay"
                )
            }
        }

        // Center Seek Preview overlay
        val seek = hud as? GestureHudState.Seek
        AnimatedVisibility(
            visible = seek != null,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)) + scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.94f),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            if (seek != null) {
                val sign = if (seek.deltaSeconds >= 0) "+" else ""
                val progress = if (durationMs > 0L) {
                    (seek.targetMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Surface(
                    color = Color(0x99000000),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("gesture_seek_overlay")
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(min = 168.dp)
                            .padding(horizontal = 22.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatTimecode(seek.targetMs),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "${sign}${seek.deltaSeconds}s",
                            style = VesperTheme.timecodeStyle,
                            color = colors.accent
                        )
                        if (durationMs > 0L) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = colors.accent,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .width(124.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }

        // Top-center Long-Press "2x" indicator
        AnimatedVisibility(
            visible = isLongPressSpeedBoost,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)) + scaleIn(tween(VesperMotion.FastDurationMs), initialScale = 0.9f),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(top = 24.dp)
        ) {
            Surface(
                color = Color(0x99000000),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("gesture_2x_boost_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.speed_boost_2x),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Top-center Pinch-to-Zoom pill
        val zoom = hud as? GestureHudState.Zoom
        AnimatedVisibility(
            visible = zoom != null && !isLongPressSpeedBoost,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(top = 72.dp)
        ) {
            if (zoom != null) {
                Surface(
                    color = Color(0x99000000),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("gesture_zoom_overlay")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.hud_zoom_format, zoom.scale),
                            style = VesperTheme.timecodeStyle,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Top-center VLC-style Aspect Ratio cycle badge
        val aspect = hud as? GestureHudState.AspectRatio
        AnimatedVisibility(
            visible = aspect != null && !isLongPressSpeedBoost,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(if (!isFullscreen) Modifier.statusBarsPadding() else Modifier)
                .padding(top = 72.dp)
        ) {
            if (aspect != null) {
                val aspectLabel = when (aspect.mode) {
                    AspectRatioMode.FIT -> stringResource(R.string.aspect_fit)
                    AspectRatioMode.FILL -> stringResource(R.string.aspect_fill)
                    AspectRatioMode.STRETCH -> stringResource(R.string.aspect_stretch)
                    AspectRatioMode.RATIO_16_9 -> stringResource(R.string.aspect_16_9)
                    AspectRatioMode.RATIO_4_3 -> stringResource(R.string.aspect_4_3)
                }
                Surface(
                    color = Color(0x99000000),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("gesture_aspect_ratio_overlay")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = aspectLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalGestureSliderOverlay(
    icon: ImageVector,
    contentDescription: String,
    percent: Int,
    testTag: String
) {
    val colors = VesperTheme.colors
    val fraction = (percent / 100f).coerceIn(0f, 1f)

    Surface(
        color = Color(0x8A000000),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )

            // Vertical filled progress track
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.28f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.accent)
                )
            }

            Text(
                text = stringResource(R.string.volume_percent_format, percent),
                style = VesperTheme.timecodeStyle,
                color = Color.White
            )
        }
    }
}

@Composable
private fun LoadingStatusPill(label: String) {
    val colors = VesperTheme.colors
    Surface(
        color = Color(0x99000000),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.testTag("loading_indicator")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = colors.accent,
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeWidth = 3.dp,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun PlaybackErrorCard(
    errorType: PlaybackErrorType,
    fileName: String,
    canSkipNext: Boolean,
    onRetry: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenAnother: () -> Unit
) {
    val spacing = VesperTheme.spacing
    val colors = VesperTheme.colors
    val messageRes = when (errorType) {
        PlaybackErrorType.UNSUPPORTED_FORMAT -> R.string.error_unsupported_format
        PlaybackErrorType.FILE_ACCESS -> R.string.error_file_access
        PlaybackErrorType.NETWORK_ERROR -> R.string.error_network_stream
        PlaybackErrorType.EXPIRED_URL -> R.string.error_expired_url
        PlaybackErrorType.DECODER_ERROR -> R.string.error_decoder_failed
        PlaybackErrorType.GENERIC -> R.string.error_generic_playback
    }

    Surface(
        color = colors.panel,
        shape = RoundedCornerShape(spacing.panelRadius),
        modifier = Modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .testTag("playback_error_card")
    ) {
        Column(
            modifier = Modifier.padding(spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            com.example.ui.components.VesperStateIllustration(
                kind = com.example.ui.components.VesperIllustrationKind.ERROR_PLAYBACK,
                modifier = Modifier.size(width = 116.dp, height = 82.dp)
            )

            Spacer(modifier = Modifier.height(spacing.md))

            Text(
                text = stringResource(R.string.error_title_unplayable),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            if (fileName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(spacing.sm))

            Text(
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(spacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                FilledTonalButton(
                    onClick = if (canSkipNext) onSkipNext else onRetry,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.panelElevated,
                        contentColor = colors.textPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_retry_button")
                ) {
                    Icon(
                        imageVector = if (canSkipNext) Icons.Rounded.SkipNext else Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (canSkipNext) R.string.tooltip_next else R.string.action_try_again
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onOpenAnother,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_open_another_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_open_file))
                }
            }
        }
    }
}

@Composable
private fun PortraitFolderQueuePanel(
    playback: com.example.playback.PlaybackSnapshot,
    folderFiles: List<LibraryMediaEntity>,
    favoriteUris: Set<String>,
    onCloseSplit: () -> Unit,
    onToggleFavoriteCurrent: () -> Unit,
    onPlayPlaylistIndex: (Int) -> Unit,
    onPlayLibraryItem: (List<LibraryMediaEntity>, Int) -> Unit,
    onPlayNextItem: (LibraryMediaEntity) -> Unit,
    onAddLibraryItemToQueue: (LibraryMediaEntity) -> Unit,
    onToggleFavoriteItem: (LibraryMediaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors
    val spacing = VesperTheme.spacing
    val currentUriStr = playback.mediaUri?.toString()
    val isCurrentLoved = currentUriStr != null && currentUriStr in favoriteUris
    val upcomingQueue = remember(playback.playlist, playback.currentIndex) {
        if (playback.currentIndex in playback.playlist.indices) {
            playback.playlist.mapIndexed { idx, item -> idx to item }
                .filter { (idx, _) -> idx > playback.currentIndex }
        } else {
            emptyList()
        }
    }

    Surface(
        color = colors.background,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = modifier
            .border(
                width = 0.6.dp,
                color = colors.textSecondary.copy(alpha = 0.16f),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
            )
            .testTag("portrait_folder_queue_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Active video header + Heart + Collapse handle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenMargin, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playback.title.ifBlank { stringResource(R.string.untitled_media) },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.portrait_queue_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent
                    )
                }
                IconButton(
                    onClick = onToggleFavoriteCurrent,
                    modifier = Modifier.testTag("portrait_current_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isCurrentLoved) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                        tint = if (isCurrentLoved) colors.accent else colors.textSecondary
                    )
                }
                IconButton(
                    onClick = onCloseSplit,
                    modifier = Modifier.testTag("portrait_drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ExpandLess,
                        contentDescription = stringResource(R.string.action_done),
                        tint = colors.textPrimary
                    )
                }
            }

            HorizontalDivider(color = colors.textSecondary.copy(alpha = 0.12f))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = spacing.screenMargin, vertical = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (upcomingQueue.isNotEmpty()) {
                    item(key = "up_next_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.queue_playing_next_header, upcomingQueue.size),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary
                            )
                        }
                    }

                    itemsIndexed(
                        items = upcomingQueue,
                        key = { _, (idx, item) -> "q_${idx}_${item.uri}" }
                    ) { _, (playlistIdx, item) ->
                        Surface(
                            onClick = { onPlayPlaylistIndex(playlistIdx) },
                            color = colors.panel.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    0.6.dp,
                                    colors.textSecondary.copy(alpha = 0.14f),
                                    RoundedCornerShape(14.dp)
                                )
                                .testTag("portrait_up_next_$playlistIdx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.mediaKind == MediaKind.AUDIO) Icons.Rounded.MusicNote else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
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

                if (folderFiles.isNotEmpty()) {
                    item(key = "folder_files_header") {
                        Text(
                            text = stringResource(R.string.portrait_folder_files_header, folderFiles.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                        )
                    }

                    itemsIndexed(
                        items = folderFiles,
                        key = { _, entity -> "folder_${entity.uriString}" }
                    ) { idx, entity ->
                        val isActive = entity.uriString == currentUriStr
                        val isFav = entity.uriString in favoriteUris
                        Surface(
                            onClick = { onPlayLibraryItem(folderFiles, idx) },
                            color = if (isActive) colors.accentContainer.copy(alpha = 0.4f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isActive) 1.dp else 0.6.dp,
                                    color = if (isActive) colors.accent.copy(alpha = 0.55f) else colors.textSecondary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .testTag("portrait_folder_item_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entity.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (isActive) colors.accent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entity.durationMs > 0L) {
                                        Text(
                                            text = formatTimecode(entity.durationMs),
                                            style = VesperTheme.timecodeStyle,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onToggleFavoriteItem(entity) },
                                    modifier = Modifier.testTag("portrait_folder_fav_$idx")
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                                        tint = if (isFav) colors.accent else colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onPlayNextItem(entity) },
                                    modifier = Modifier.testTag("portrait_folder_play_next_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QueuePlayNext,
                                        contentDescription = stringResource(R.string.library_action_play_next),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onAddLibraryItemToQueue(entity) },
                                    modifier = Modifier.testTag("portrait_folder_add_queue_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                        contentDescription = stringResource(R.string.library_action_add_playlist),
                                        tint = colors.textSecondary,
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
}
