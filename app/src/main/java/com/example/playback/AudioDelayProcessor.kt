package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Live PCM audio delay processor wired into ExoPlayer's AudioSink.
 * - Positive delay (> 0 ms): inserts calibrated silence frames into the PCM stream to delay audio.
 * - Negative delay (< 0 ms): trims leading PCM frames to advance audio relative to video.
 * - Zero delay (0 ms): zero-copy passthrough.
 */
@OptIn(UnstableApi::class)
class AudioDelayProcessor : BaseAudioProcessor() {

    @Volatile
    private var targetDelayMs: Long = 0L

    private var appliedDelayMs: Long = 0L
    private var bytesPerMs: Int = 0
    private var pendingSilenceBytes: Int = 0
    private var pendingDropBytes: Int = 0

    fun setDelayMs(delayMs: Long) {
        targetDelayMs = delayMs.coerceIn(MIN_AUDIO_DELAY_MS, MAX_AUDIO_DELAY_MS)
    }

    fun getDelayMs(): Long = targetDelayMs

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        val frameSize = inputAudioFormat.channelCount * 2
        bytesPerMs = ((inputAudioFormat.sampleRate * frameSize) / 1000).coerceAtLeast(frameSize)
        return inputAudioFormat
    }

    override fun onFlush() {
        appliedDelayMs = 0L
        pendingSilenceBytes = 0
        pendingDropBytes = 0
        recomputePendingShift()
    }

    override fun onReset() {
        appliedDelayMs = 0L
        pendingSilenceBytes = 0
        pendingDropBytes = 0
        bytesPerMs = 0
    }

    private fun recomputePendingShift() {
        val deltaMs = targetDelayMs - appliedDelayMs
        if (deltaMs == 0L || bytesPerMs <= 0) return
        val frameSize = (inputAudioFormat.channelCount * 2).coerceAtLeast(2)
        val rawBytes = (abs(deltaMs) * bytesPerMs).toInt().coerceAtMost(MAX_SHIFT_BUFFER_BYTES)
        val alignedBytes = (rawBytes / frameSize) * frameSize
        if (deltaMs > 0L) {
            pendingSilenceBytes += alignedBytes
        } else {
            pendingDropBytes += alignedBytes
        }
        appliedDelayMs = targetDelayMs
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        if (targetDelayMs != appliedDelayMs) {
            recomputePendingShift()
        }

        if (!inputBuffer.hasRemaining() && pendingSilenceBytes <= 0) return

        // Negative shift: trim incoming PCM bytes to pull audio earlier
        if (pendingDropBytes > 0 && inputBuffer.hasRemaining()) {
            val dropNow = minOf(pendingDropBytes, inputBuffer.remaining())
            inputBuffer.position(inputBuffer.position() + dropNow)
            pendingDropBytes -= dropNow
            if (!inputBuffer.hasRemaining()) return
        }

        // Positive shift: prepend calibrated silence frames before incoming PCM audio
        if (pendingSilenceBytes > 0) {
            val silenceChunk = minOf(pendingSilenceBytes, MAX_SILENCE_CHUNK_BYTES)
            val remainingInput = inputBuffer.remaining()
            val out = replaceOutputBuffer(silenceChunk + remainingInput)
            out.order(ByteOrder.nativeOrder())
            repeat(silenceChunk) { out.put(0) }
            pendingSilenceBytes -= silenceChunk
            if (remainingInput > 0) {
                out.put(inputBuffer)
            }
            out.flip()
            return
        }

        // Zero pending shift: straight passthrough copy
        val remaining = inputBuffer.remaining()
        if (remaining > 0) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
        }
    }

    companion object {
        const val MIN_AUDIO_DELAY_MS = -2_000L
        const val MAX_AUDIO_DELAY_MS = 2_000L
        private const val MAX_SHIFT_BUFFER_BYTES = 2 * 1024 * 1024
        private const val MAX_SILENCE_CHUNK_BYTES = 16_384
    }
}
