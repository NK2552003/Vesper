package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer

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

enum class ReverbPreset(
    val nativePreset: Short,
    val label: String
) {
    NONE(PresetReverb.PRESET_NONE, "Off"),
    SMALL_ROOM(PresetReverb.PRESET_SMALLROOM, "Studio"),
    MEDIUM_HALL(PresetReverb.PRESET_MEDIUMHALL, "Hall"),
    LARGE_HALL(PresetReverb.PRESET_LARGEHALL, "Arena"),
    PLATE(PresetReverb.PRESET_PLATE, "Plate")
}

data class EqualizerState(
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val bandLevelsDb: List<Float> = EqualizerPreset.FLAT.bandLevelsDb,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val reverbPreset: ReverbPreset = ReverbPreset.NONE,
    val loudnessNormalizationEnabled: Boolean = false
) {
    companion object {
        val BAND_LABELS: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
        const val MIN_DB: Float = -12f
        const val MAX_DB: Float = 12f
        const val MAX_EFFECT_STRENGTH: Int = 1000
        const val NORMALIZATION_TARGET_GAIN_MB: Int = 350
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
 * Hardware-accelerated 5-band Android Equalizer + BassBoost + 3D Surround Virtualizer +
 * PresetReverb + LoudnessEnhancer controller attached directly to ExoPlayer's audio session ID,
 * with graceful fallback on headless runtimes.
 */
@Suppress("DEPRECATION")
class VesperAudioEqualizer {

    private var nativeEqualizer: Equalizer? = null
    private var nativeBassBoost: BassBoost? = null
    private var nativeVirtualizer: Virtualizer? = null
    private var nativeReverb: PresetReverb? = null
    private var nativeLoudnessEnhancer: LoudnessEnhancer? = null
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
        nativeEqualizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        nativeBassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        nativeVirtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
        nativeReverb = runCatching { PresetReverb(0, audioSessionId) }.getOrNull()
        nativeLoudnessEnhancer = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
        applyToNative(latestState)
    }

    fun applyState(state: EqualizerState) {
        latestState = state
        applyToNative(state)
    }

    private fun applyToNative(state: EqualizerState) {
        nativeEqualizer?.let { eq ->
            runCatching {
                eq.enabled = state.enabled
                val numBands = eq.numberOfBands.toInt().coerceAtLeast(0)
                if (numBands > 0) {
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
        }

        nativeBassBoost?.let { bass ->
            runCatching {
                val strength = state.bassBoostStrength.coerceIn(0, EqualizerState.MAX_EFFECT_STRENGTH)
                val shouldEnable = state.enabled && strength > 0
                bass.enabled = shouldEnable
                if (bass.strengthSupported) {
                    bass.setStrength(strength.toShort())
                }
            }
        }

        nativeVirtualizer?.let { virt ->
            runCatching {
                val strength = state.virtualizerStrength.coerceIn(0, EqualizerState.MAX_EFFECT_STRENGTH)
                val shouldEnable = state.enabled && strength > 0
                virt.enabled = shouldEnable
                if (virt.strengthSupported) {
                    virt.setStrength(strength.toShort())
                }
            }
        }

        nativeReverb?.let { reverb ->
            runCatching {
                val shouldEnable = state.reverbPreset != ReverbPreset.NONE
                reverb.preset = state.reverbPreset.nativePreset
                reverb.enabled = shouldEnable
            }
        }

        nativeLoudnessEnhancer?.let { enhancer ->
            runCatching {
                enhancer.setTargetGain(
                    if (state.loudnessNormalizationEnabled) EqualizerState.NORMALIZATION_TARGET_GAIN_MB else 0
                )
                enhancer.enabled = state.loudnessNormalizationEnabled
            }
        }
    }

    fun release() {
        runCatching {
            nativeEqualizer?.enabled = false
            nativeEqualizer?.release()
        }
        runCatching {
            nativeBassBoost?.enabled = false
            nativeBassBoost?.release()
        }
        runCatching {
            nativeVirtualizer?.enabled = false
            nativeVirtualizer?.release()
        }
        runCatching {
            nativeReverb?.enabled = false
            nativeReverb?.release()
        }
        runCatching {
            nativeLoudnessEnhancer?.enabled = false
            nativeLoudnessEnhancer?.release()
        }
        nativeEqualizer = null
        nativeBassBoost = null
        nativeVirtualizer = null
        nativeReverb = null
        nativeLoudnessEnhancer = null
        attachedSessionId = 0
    }
}
