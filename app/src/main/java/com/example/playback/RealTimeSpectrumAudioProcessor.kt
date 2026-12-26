package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln1p
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-permission real-time 24-band audio spectrum analyzer wired directly into ExoPlayer's
 * AudioSink PCM pipeline. Computes lightweight Goertzel/DFT magnitude estimates across
 * logarithmically spaced musical frequency bands (~60 Hz to 14 kHz) at ~30 fps without
 * requiring RECORD_AUDIO permission, and passes PCM audio through completely untouched.
 */
@OptIn(UnstableApi::class)
class RealTimeSpectrumAudioProcessor : BaseAudioProcessor() {

    private val _spectrumBands = MutableStateFlow(FloatArray(BAND_COUNT))
    val spectrumBands: StateFlow<FloatArray> = _spectrumBands.asStateFlow()

    private val smoothed = FloatArray(BAND_COUNT)
    private val sampleWindow = FloatArray(FFT_WINDOW_SIZE)
    private var sampleRateHz: Int = 44_100
    private var channelCount: Int = 2
    private var lastEmitTimeMs: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        return inputAudioFormat
    }

    override fun onFlush() {
        resetBands()
    }

    override fun onReset() {
        resetBands()
    }

    fun resetBands() {
        smoothed.fill(0f)
        _spectrumBands.value = FloatArray(BAND_COUNT)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        val now = System.currentTimeMillis()
        if (now - lastEmitTimeMs >= EMIT_INTERVAL_MS) {
            lastEmitTimeMs = now
            analyzePcm16(inputBuffer)
        }

        // Lossless passthrough copy to AudioSink output
        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()
    }

    private fun analyzePcm16(buffer: ByteBuffer) {
        val startPos = buffer.position()
        val limit = buffer.limit()
        val frameBytes = channelCount * 2
        val availableFrames = (limit - startPos) / frameBytes
        if (availableFrames < 32) return

        val sampleCount = minOf(availableFrames, FFT_WINDOW_SIZE)
        val stride = (availableFrames / sampleCount).coerceAtLeast(1)
        val littleEndian = buffer.order() == ByteOrder.LITTLE_ENDIAN

        var idx = 0
        var frame = 0
        while (idx < sampleCount && frame < availableFrames) {
            val byteOffset = startPos + frame * frameBytes
            // Mix down first two channels to mono for balanced L/R spectrum
            val s0 = readShort16(buffer, byteOffset, littleEndian)
            val mono = if (channelCount >= 2 && byteOffset + 3 < limit) {
                val s1 = readShort16(buffer, byteOffset + 2, littleEndian)
                ((s0 + s1) * 0.5f) / 32768f
            } else {
                s0 / 32768f
            }
            // Apply Hann window to eliminate spectral leakage
            val hann = 0.5f * (1f - cos(TWO_PI * idx / (sampleCount - 1).coerceAtLeast(1)).toFloat())
            sampleWindow[idx] = mono * hann
            idx++
            frame += stride
        }

        val effectiveRate = (sampleRateHz.toFloat() / stride.toFloat()).coerceAtLeast(4_000f)
        val nextBands = FloatArray(BAND_COUNT)
        var peakBand = 0.001f

        for (b in 0 until BAND_COUNT) {
            val targetFreq = BAND_CENTER_FREQS[b]
            val clampedFreq = targetFreq.coerceAtMost(effectiveRate * 0.45f)
            val omega = (TWO_PI * clampedFreq / effectiveRate).toFloat()
            val coeff = 2f * cos(omega)
            var q0 = 0f
            var q1 = 0f
            var q2 = 0f
            for (i in 0 until sampleCount) {
                q0 = coeff * q1 - q2 + sampleWindow[i]
                q2 = q1
                q1 = q0
            }
            val real = q1 - q2 * cos(omega)
            val imag = q2 * sin(omega)
            val magnitude = sqrt((real * real + imag * imag).coerceAtLeast(0f)) / sampleCount.toFloat()
            // Logarithmic perceptual scaling + subtle high-frequency tilt so treble dances smoothly
            val tilt = 1f + (b.toFloat() / BAND_COUNT) * 1.45f
            val scaled = (ln1p((magnitude * 42f * tilt).toDouble()).toFloat() / 2.65f).coerceIn(0f, 1f)
            nextBands[b] = scaled
            if (scaled > peakBand) peakBand = scaled
        }

        // Smooth attack (fast rise) and musical decay (silky fall)
        val out = FloatArray(BAND_COUNT)
        for (b in 0 until BAND_COUNT) {
            val raw = nextBands[b]
            val prev = smoothed[b]
            val alpha = if (raw > prev) 0.58f else 0.24f
            val blended = (prev + (raw - prev) * alpha).coerceIn(0f, 1f)
            smoothed[b] = if (abs(blended) < 0.008f) 0f else blended
            out[b] = smoothed[b]
        }

        _spectrumBands.value = out
    }

    private fun readShort16(buffer: ByteBuffer, offset: Int, littleEndian: Boolean): Int {
        val b0 = buffer.get(offset).toInt() and 0xFF
        val b1 = buffer.get(offset + 1).toInt() and 0xFF
        val combined = if (littleEndian) (b1 shl 8) or b0 else (b0 shl 8) or b1
        return combined.toShort().toInt()
    }

    companion object {
        const val BAND_COUNT = 24
        private const val FFT_WINDOW_SIZE = 160
        private const val EMIT_INTERVAL_MS = 32L
        private const val TWO_PI = 2.0 * Math.PI

        private val BAND_CENTER_FREQS = floatArrayOf(
            55f, 75f, 100f, 130f, 170f, 220f,
            285f, 365f, 465f, 590f, 745f, 940f,
            1180f, 1480f, 1850f, 2320f, 2900f, 3620f,
            4520f, 5650f, 7050f, 8800f, 10900f, 13500f
        )
    }
}
