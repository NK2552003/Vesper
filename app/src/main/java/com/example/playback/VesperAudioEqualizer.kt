package com.example.playback

import android.media.audiofx.Equalizer

enum class EqualizerPreset(
    val bandLevelsDb: List<Float>
) {
    FLAT(listOf(0f, 0f, 0f, 0f, 0f)),
    CINEMA(listOf(4f, 2f, 0f, 2f, 4f)),
    VOICE(listOf(-2f, 1f, 5f, 4f, 0f)),
    BASS(listOf(7f, 4f, 0f, 0f, 1f)),
    ACOUSTIC(listOf(2f, 1f, 2f, 3f, 2f)),
    NIGHT(listOf(-3f, 1f, 3f, 2f, -2f)),
    CUSTOM(listOf(0f, 0f, 0f, 0f, 0f))
}

data class EqualizerState(
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val bandLevelsDb: List<Float> = EqualizerPreset.FLAT.bandLevelsDb
) {
    companion object {
        val BAND_LABELS: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
        const val MIN_DB: Float = -12f
        const val MAX_DB: Float = 12f
    }
}

enum class SleepTimerOption(val durationMinutes: Int?) {
    OFF(null),
    MIN_15(15),
    MIN_30(30),
    MIN_45(45),
    MIN_60(60),
    END_OF_MEDIA(null)
}

/**
 * Hardware-accelerated 5-band Android Equalizer controller attached directly to
 * ExoPlayer's audio session ID, with graceful fallback on headless/test runtimes.
 */
class VesperAudioEqualizer {

    private var nativeEqualizer: Equalizer? = null
    private var attachedSessionId: Int = 0
    private var latestState: EqualizerState = EqualizerState()

    fun attachAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (attachedSessionId == audioSessionId && nativeEqualizer != null) {
            applyToNative(latestState)
            return
        }
        release()
        attachedSessionId = audioSessionId
        nativeEqualizer = runCatching {
            Equalizer(0, audioSessionId)
        }.getOrNull()
        applyToNative(latestState)
    }

    fun applyState(state: EqualizerState) {
        latestState = state
        applyToNative(state)
    }

    private fun applyToNative(state: EqualizerState) {
        val eq = nativeEqualizer ?: return
        runCatching {
            eq.enabled = state.enabled
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(0)
            if (numBands == 0) return
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500

            for (band in 0 until numBands) {
                val mappedIdx = ((band.toFloat() / numBands.coerceAtLeast(1)) * state.bandLevelsDb.size)
                    .toInt()
                    .coerceIn(0, state.bandLevelsDb.lastIndex)
                val db = state.bandLevelsDb[mappedIdx].coerceIn(EqualizerState.MIN_DB, EqualizerState.MAX_DB)
                val normalized = (db - EqualizerState.MIN_DB) / (EqualizerState.MAX_DB - EqualizerState.MIN_DB)
                val millibels = (minMb + normalized * (maxMb - minMb)).toInt().coerceIn(minMb, maxMb).toShort()
                eq.setBandLevel(band.toShort(), millibels)
            }
        }
    }

    fun release() {
        runCatching {
            nativeEqualizer?.enabled = false
            nativeEqualizer?.release()
        }
        nativeEqualizer = null
        attachedSessionId = 0
    }
}
