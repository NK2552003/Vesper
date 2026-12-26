package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.VesperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tracks one-shot launch animation execution across Activity recreations (rotation / config changes)
 * so the opening vector-drawing intro plays cleanly once per cold app start.
 */
object VesperLaunchSplashState {
    @Volatile
    var hasPlayed: Boolean = false
}

/**
 * Cinema-grade background-free app-open vector drawing animation:
 * - Zero box/circle backdrop behind the logo — pure precision gold vector strokes on clean canvas
 * - Phase 1: Outer Vesper aperture silhouette traces smoothly from 0% -> 100% with leading light tip
 * - Phase 2: Inner architectural prism facet traces smoothly as satin-gold fill blooms cleanly inside
 * - Phase 3: Tracked uppercase VESPER wordmark glides in, then dissolves effortlessly into Home
 */
@Composable
fun VesperLaunchAnimationOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VesperTheme.colors

    val outerStrokeProgress = remember { Animatable(0f) }
    val innerStrokeProgress = remember { Animatable(0f) }
    val fillAlpha = remember { Animatable(0f) }
    val wordmarkProgress = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    val overlayScale = remember { Animatable(0.96f) }

    LaunchedEffect(Unit) {
        // Gentle emblem presence scale throughout intro
        launch {
            overlayScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 760, easing = LinearOutSlowInEasing)
            )
        }
        // Phase 1: Outer geometric stroke traces cleanly
        launch {
            outerStrokeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        // Phase 2: Inner prism facet traces smoothly
        launch {
            delay(250L)
            innerStrokeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        // Phase 3: Satin-gold fill blooms inside traced silhouette (no background box!)
        launch {
            delay(460L)
            fillAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
        // Phase 4: Refined VESPER wordmark glides subtly into place
        launch {
            delay(500L)
            wordmarkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }

        // Brief studio beat, then effortless cross-dissolve into the live Home screen
        delay(960L)
        launch {
            overlayScale.animateTo(
                targetValue = 1.045f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
        )
        VesperLaunchSplashState.hasPlayed = true
        onFinished()
    }

    val outerMeasure = remember { PathMeasure() }
    val innerMeasure = remember { PathMeasure() }
    val drawnOuter = remember { Path() }
    val drawnInner = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(colors.background)
            .testTag("vesper_launch_animation_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                val s = overlayScale.value
                scaleX = s
                scaleY = s
            }
        ) {
            // Pure floating stroke-drawn Vesper emblem — ZERO box, circle, or card behind it
            Canvas(
                modifier = Modifier
                    .size(92.dp)
                    .testTag("vesper_launch_logo_canvas")
            ) {
                val w = size.width
                val h = size.height
                val strokeW = (w * 0.048f).coerceAtLeast(3.2f)

                val fullOuter = buildVesperOuterAperturePath(w, h)
                val fullInner = buildVesperInnerFacetPath(w, h)

                val fillA = fillAlpha.value
                if (fillA > 0.005f) {
                    val satinGold = Brush.linearGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = 0.98f * fillA),
                            colors.accent.copy(alpha = 0.90f * fillA),
                            colors.accent.copy(alpha = 0.72f * fillA)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                    drawPath(path = fullOuter, brush = satinGold, style = Fill)
                    drawPath(
                        path = fullInner,
                        color = colors.background.copy(alpha = fillA),
                        style = Fill
                    )
                }

                // 1. Traced outer contour stroke
                val outerT = outerStrokeProgress.value
                if (outerT > 0.001f) {
                    outerMeasure.setPath(fullOuter, forceClosed = false)
                    val stopDist = outerMeasure.length * outerT
                    drawnOuter.reset()
                    outerMeasure.getSegment(0f, stopDist, drawnOuter, startWithMoveTo = true)

                    // Subtle golden bloom halo beneath active drawing stroke
                    val glowAlpha = (1f - fillA * 0.7f) * 0.28f
                    if (glowAlpha > 0.01f) {
                        drawPath(
                            path = drawnOuter,
                            color = colors.accent.copy(alpha = glowAlpha),
                            style = Stroke(
                                width = strokeW * 2.4f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Crisp primary champagne-gold vector stroke
                    drawPath(
                        path = drawnOuter,
                        color = colors.accent,
                        style = Stroke(
                            width = strokeW,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Precision leading luminous spark tip while actively drawing
                    if (outerT < 0.98f) {
                        val tipPos = outerMeasure.getPosition(stopDist)
                        if (tipPos != Offset.Unspecified) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.95f),
                                        colors.accent.copy(alpha = 0.72f),
                                        Color.Transparent
                                    ),
                                    center = tipPos,
                                    radius = strokeW * 2.6f
                                ),
                                radius = strokeW * 2.6f,
                                center = tipPos
                            )
                        }
                    }
                }

                // 2. Traced inner architectural prism facet stroke
                val innerT = innerStrokeProgress.value
                if (innerT > 0.001f) {
                    innerMeasure.setPath(fullInner, forceClosed = false)
                    val innerStop = innerMeasure.length * innerT
                    drawnInner.reset()
                    innerMeasure.getSegment(0f, innerStop, drawnInner, startWithMoveTo = true)

                    drawPath(
                        path = drawnInner,
                        color = colors.accent.copy(alpha = (1f - fillA * 0.55f).coerceAtLeast(0.35f)),
                        style = Stroke(
                            width = strokeW * 0.62f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = stringResource(R.string.app_name).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 7.sp,
                    fontSize = 15.sp
                ),
                color = colors.textPrimary,
                modifier = Modifier.graphicsLayer {
                    val p = wordmarkProgress.value
                    alpha = p
                    translationY = (1f - p) * 18f
                }
            )
        }
    }
}
