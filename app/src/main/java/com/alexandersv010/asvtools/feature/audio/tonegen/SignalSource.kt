package com.alexandersv010.asvtools.feature.audio.tonegen

import kotlin.random.Random

/** Resultado de un bloque: última frecuencia del barrido y si ya terminó. */
data class BlockResult(
    val sweepHz: Double?,
    val finished: Boolean,
)

/**
 * Generador de bloques PCM 16 bits para el audio en streaming.
 *
 * Mantiene la fase del tono, el estado del ruido rosa y el tiempo del barrido
 * entre bloques. El volumen se suaviza muestra a muestra para que el control
 * deslizante no produzca chasquidos. Es lógica pura: no conoce AudioTrack.
 */
class SignalSource(
    sampleRate: Int = TONE_SAMPLE_RATE,
    random: Random = Random.Default,
) {

    private val sampleRate = sampleRate
    private val sine = ToneOscillator(sampleRate)
    private val white = WhiteNoise(random)
    private val pink = PinkNoise(random)

    private var gain = 0.0
    private var sweepSamples = 0.0

    fun resetSweep() {
        sweepSamples = 0.0
    }

    fun render(buffer: ShortArray, settings: AudioSettings): BlockResult {
        val targetGain = settings.volume.coerceIn(0.0, 1.0)
        val sweep = settings.sweep
        val duration = sweep.durationSeconds
        var lastSweepHz: Double? = null
        var finished = false

        if (settings.mode == ToneMode.TONE) {
            sine.frequency = settings.frequency
        }

        for (index in buffer.indices) {
            gain += (targetGain - gain) * GAIN_SMOOTHING

            val value = when (settings.mode) {
                ToneMode.TONE -> sine.nextSample()
                ToneMode.WHITE_NOISE -> white.next()
                ToneMode.PINK_NOISE -> pink.next()
                ToneMode.SWEEP -> {
                    val elapsed = sweepSamples / sampleRate
                    val progress = if (duration <= 0.0) 1.0 else elapsed / duration
                    if (!sweep.loop && progress >= 1.0) {
                        finished = true
                        0.0
                    } else {
                        val loopedElapsed = if (sweep.loop && duration > 0.0) {
                            elapsed % duration
                        } else {
                            elapsed
                        }
                        val hz = sweepFrequencyAt(sweep, loopedElapsed)
                        sine.frequency = hz
                        lastSweepHz = hz
                        sine.nextSample()
                    }
                }
            }

            buffer[index] = sampleToPcm16(value * gain)
            if (settings.mode == ToneMode.SWEEP) sweepSamples += 1.0
        }

        return BlockResult(sweepHz = lastSweepHz, finished = finished)
    }
}
