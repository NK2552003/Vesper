package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.playback.formatTimecode
import com.example.ui.theme.VesperMotion
import com.example.ui.theme.VesperTheme
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Minimal borderless seek bar that expands smoothly on hover or drag
 * and floats a crisp timecode preview pill above the pointer/thumb.
 */
@Composable
fun CinematicSeekBar(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    onScrubbingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isLiveStream: Boolean = false
) {
    val colors = VesperTheme.colors
    val safeDuration = durationMs.coerceAtLeast(1L)
    var barWidthPx by remember { mutableIntStateOf(1) }
    var isHovered by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var hoverFraction by remember { mutableFloatStateOf(0f) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var pendingReleaseFraction by remember { mutableStateOf<Float?>(null) }
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestOnScrubbingChanged by rememberUpdatedState(onScrubbingChanged)

    val playedFraction = when {
        isLiveStream -> 1f
        durationMs > 0L -> (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val bufferedFraction = when {
        isLiveStream -> 1f
        durationMs > 0L -> (bufferedPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    // Clear post-release lock as soon as player position catches up or after 700ms safety timeout
    LaunchedEffect(pendingReleaseFraction, playedFraction) {
        val pending = pendingReleaseFraction ?: return@LaunchedEffect
        if (abs(playedFraction - pending) <= 0.025f) {
            pendingReleaseFraction = null
        } else {
            delay(700L)
            pendingReleaseFraction = null
        }
    }

    val activeFraction = when {
        isDragging -> dragFraction
        pendingReleaseFraction != null -> pendingReleaseFraction!!
        else -> playedFraction
    }
    val isExpanded = enabled && !isLiveStream && (isHovered || isDragging)

    val trackHeight by animateDpAsState(
        targetValue = if (isExpanded) 8.dp else 4.dp,
        animationSpec = tween(durationMillis = VesperMotion.FastDurationMs),
        label = "seek_track_height"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isExpanded) 8.dp else 5.dp,
        animationSpec = tween(durationMillis = VesperMotion.FastDurationMs),
        label = "seek_thumb_radius"
    )

    val previewFraction = if (isDragging) dragFraction else hoverFraction
    val previewTimeMs = (previewFraction * durationMs).roundToLong().coerceIn(0L, durationMs.coerceAtLeast(0L))
    val seekBarCd = stringResource(R.string.cd_seek_bar)
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("player_seek_bar")
            .semantics {
                contentDescription = seekBarCd
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = activeFraction,
                    range = 0f..1f
                )
            }
            .onSizeChanged { size ->
                barWidthPx = size.width.coerceAtLeast(1)
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val posX = event.changes.firstOrNull()?.position?.x
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Move -> {
                                isHovered = true
                                if (posX != null && barWidthPx > 0) {
                                    hoverFraction = (posX / barWidthPx.toFloat()).coerceIn(0f, 1f)
                                }
                            }
                            PointerEventType.Exit -> {
                                isHovered = false
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .pointerInput(enabled, isLiveStream, durationMs) {
                if (!enabled || isLiveStream || durationMs <= 0L) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                    pendingReleaseFraction = fraction
                    latestOnSeek((fraction * durationMs).roundToLong())
                }
            }
            .pointerInput(enabled, isLiveStream, durationMs) {
                if (!enabled || isLiveStream || durationMs <= 0L) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        pendingReleaseFraction = null
                        isDragging = true
                        latestOnScrubbingChanged(true)
                        dragFraction = (startOffset.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val targetFraction = dragFraction
                        val targetMs = (targetFraction * durationMs).roundToLong()
                        pendingReleaseFraction = targetFraction
                        isDragging = false
                        latestOnScrubbingChanged(false)
                        latestOnSeek(targetMs)
                    },
                    onDragCancel = {
                        pendingReleaseFraction = null
                        isDragging = false
                        latestOnScrubbingChanged(false)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        AnimatedVisibility(
            visible = isExpanded && durationMs > 0L,
            enter = fadeIn(tween(VesperMotion.FastDurationMs)),
            exit = fadeOut(tween(VesperMotion.FastDurationMs)),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            val pillHalfWidthPx = with(density) { 30.dp.toPx() }
            val rawX = previewFraction * barWidthPx
            val clampedX = (rawX - pillHalfWidthPx)
                .coerceIn(0f, (barWidthPx - pillHalfWidthPx * 2f).coerceAtLeast(0f))
            val yOffsetPx = with(density) { (-22).dp.roundToPx() }

            Box(
                modifier = Modifier
                    .offset { IntOffset(clampedX.roundToInt(), yOffsetPx) }
                    .background(
                        color = Color(0xB8000000),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = formatTimecode(previewTimeMs),
                    style = VesperTheme.timecodeStyle,
                    color = Color.White
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        ) {
            val trackHeightPx = trackHeight.toPx()
            val trackTop = (size.height - trackHeightPx) / 2f
            val corner = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackHeightPx),
                cornerRadius = corner
            )

            if (bufferedFraction > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.52f),
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width * bufferedFraction, trackHeightPx),
                    cornerRadius = corner
                )
            }

            val playedWidth = (size.width * activeFraction).coerceIn(0f, size.width)
            if (playedWidth > 0f) {
                drawRoundRect(
                    color = colors.accent,
                    topLeft = Offset(0f, trackTop),
                    size = Size(playedWidth, trackHeightPx),
                    cornerRadius = corner
                )
            }

            if (!isLiveStream && enabled) {
                val thumbCenter = Offset(playedWidth, size.height / 2f)
                val radiusPx = thumbRadius.toPx()
                drawCircle(
                    color = colors.accent,
                    radius = radiusPx,
                    center = thumbCenter
                )
                drawCircle(
                    color = colors.onAccent,
                    radius = (radiusPx * 0.42f).coerceAtLeast(1.dp.toPx()),
                    center = thumbCenter
                )
            }
        }
    }
}
