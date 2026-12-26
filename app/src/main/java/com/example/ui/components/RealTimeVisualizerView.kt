package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VisualizerStyle
import com.example.playback.RealTimeSpectrumAudioProcessor
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time 24-band audio spectrum visualizer connected directly to ExoPlayer's
 * [RealTimeSpectrumAudioProcessor]. Supports Studio Bars, Waveform, Ambient Pulse, and Off.
 */
@Composable
fun RealTimeVisualizerView(
    spectrumBandsFlow: StateFlow<FloatArray>,
    isPlaying: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    style: VisualizerStyle = VisualizerStyle.BARS
) {
    if (style == VisualizerStyle.OFF) return

    val bands by spectrumBandsFlow.collectAsStateWithLifecycle()

    val phase = if (isPlaying) {
        val idleTransition = rememberInfiniteTransition(label = "visualizer_harmonic_fallback")
        idleTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "visualizer_phase"
        ).value
    } else {
        0f
    }

    Canvas(
        modifier = modifier.testTag("now_playing_visualizer")
    ) {
        val count = RealTimeSpectrumAudioProcessor.BAND_COUNT
        val hasRealEnergy = bands.any { it > 0.025f }

        fun sampleEnergy(i: Int): Float {
            val rawLevel = bands.getOrElse(i) { 0f }
            return when {
                !isPlaying -> 0.10f + 0.06f * ((i % 4) / 3f)
                hasRealEnergy -> rawLevel.coerceIn(0.08f, 1f)
                else -> {
                    val envelope = sin((i.toFloat() / (count - 1).coerceAtLeast(1)) * PI.toFloat()).coerceAtLeast(0.25f)
                    val wave = 0.24f + 0.62f * envelope * ((sin(phase * 1.4f + i * 0.48f) + 1f) / 2f)
                    wave.coerceIn(0.10f, 0.92f)
                }
            }
        }

        when (style) {
            VisualizerStyle.BARS -> {
                val gap = (size.width / (count * 2.15f)).coerceAtLeast(2.dp.toPx())
                val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.5.dp.toPx())
                val minBarH = 4.dp.toPx()

                for (i in 0 until count) {
                    val energy = sampleEnergy(i)
                    val barH = (size.height * energy).coerceAtLeast(minBarH)
                    val x = i * (barWidth + gap)
                    val y = (size.height - barH) / 2f

                    val barBrush = Brush.verticalGradient(
                        colors = if (isPlaying) {
                            listOf(
                                accentColor,
                                accentColor.copy(alpha = 0.72f),
                                secondaryColor.copy(alpha = 0.45f)
                            )
                        } else {
                            listOf(
                                secondaryColor.copy(alpha = 0.35f),
                                secondaryColor.copy(alpha = 0.18f)
                            )
                        },
                        startY = y,
                        endY = y + barH
                    )

                    drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }

            VisualizerStyle.WAVE -> {
                val centerY = size.height / 2f
                val stepX = size.width / (count - 1).coerceAtLeast(1)
                val upperPath = Path()
                val lowerPath = Path()
                for (i in 0 until count) {
                    val x = i * stepX
                    val amp = (size.height * 0.45f) * sampleEnergy(i)
                    if (i == 0) {
                        upperPath.moveTo(x, centerY - amp)
                        lowerPath.moveTo(x, centerY + amp)
                    } else {
                        val prevX = (i - 1) * stepX
                        val midX = (prevX + x) / 2f
                        val prevAmp = (size.height * 0.45f) * sampleEnergy(i - 1)
                        upperPath.cubicTo(midX, centerY - prevAmp, midX, centerY - amp, x, centerY - amp)
                        lowerPath.cubicTo(midX, centerY + prevAmp, midX, centerY + amp, x, centerY + amp)
                    }
                }
                val strokeBrush = Brush.horizontalGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = if (isPlaying) 0.55f else 0.25f),
                        accentColor.copy(alpha = if (isPlaying) 0.95f else 0.35f),
                        secondaryColor.copy(alpha = if (isPlaying) 0.55f else 0.25f)
                    )
                )
                drawPath(
                    path = upperPath,
                    brush = strokeBrush,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = lowerPath,
                    brush = strokeBrush,
                    alpha = 0.65f,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawLine(
                    color = accentColor.copy(alpha = 0.18f),
                    start = Offset(0f, centerY),
                    end = Offset(size.width, centerY),
                    strokeWidth = 1.dp.toPx()
                )
            }

            VisualizerStyle.PULSE -> {
                val halfCount = count / 2
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val slotSpan = (size.width / 2f) / halfCount.coerceAtLeast(1)
                val dotRadiusBase = (slotSpan * 0.28f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())

                for (i in 0 until halfCount) {
                    val energy = sampleEnergy(i * 2)
                    val offset = (i + 0.5f) * slotSpan
                    val halfH = (size.height * 0.44f * energy).coerceAtLeast(3.dp.toPx())
                    val alpha = (1f - (i.toFloat() / halfCount.toFloat()) * 0.55f) * (if (isPlaying) 0.92f else 0.35f)
                    val col = accentColor.copy(alpha = alpha)

                    // Mirror left and right from center
                    drawLine(
                        color = col,
                        start = Offset(centerX - offset, centerY - halfH),
                        end = Offset(centerX - offset, centerY + halfH),
                        strokeWidth = dotRadiusBase * 1.4f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = col,
                        start = Offset(centerX + offset, centerY - halfH),
                        end = Offset(centerX + offset, centerY + halfH),
                        strokeWidth = dotRadiusBase * 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            VisualizerStyle.OFF -> Unit
        }
    }
}
