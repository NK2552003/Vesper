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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.playback.RealTimeSpectrumAudioProcessor
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.PI
import kotlin.math.sin

/**
 * Real-time 24-band audio spectrum visualizer connected directly to ExoPlayer's
 * [RealTimeSpectrumAudioProcessor]. Falls back seamlessly to a subtle harmonic idle pulse
 * if audio output is silent or on headless test environments where PCM buffers don't run.
 */
@Composable
fun RealTimeVisualizerView(
    spectrumBandsFlow: StateFlow<FloatArray>,
    isPlaying: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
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
        val totalSlots = count
        val gap = (size.width / (totalSlots * 2.15f)).coerceAtLeast(2.dp.toPx())
        val barWidth = ((size.width - gap * (totalSlots - 1)) / totalSlots).coerceAtLeast(2.5.dp.toPx())
        val minBarH = 4.dp.toPx()

        for (i in 0 until totalSlots) {
            val rawLevel = bands.getOrElse(i) { 0f }
            val energy = when {
                !isPlaying -> 0.10f + 0.06f * ((i % 4) / 3f)
                hasRealEnergy -> rawLevel.coerceIn(0.08f, 1f)
                else -> {
                    // Subtle musical wave when playing before PCM buffers arrive (or on emulator/tests)
                    val envelope = sin((i.toFloat() / (totalSlots - 1)) * PI.toFloat()).coerceAtLeast(0.25f)
                    val wave = 0.24f + 0.62f * envelope * ((sin(phase * 1.4f + i * 0.48f) + 1f) / 2f)
                    wave.coerceIn(0.10f, 0.92f)
                }
            }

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
}
