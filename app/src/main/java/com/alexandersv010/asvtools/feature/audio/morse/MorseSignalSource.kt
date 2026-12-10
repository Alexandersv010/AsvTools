package com.alexandersv010.asvtools.feature.audio.morse

import com.alexandersv010.asvtools.feature.audio.tonegen.TONE_SAMPLE_RATE
import com.alexandersv010.asvtools.feature.audio.tonegen.ToneOscillator
import com.alexandersv010.asvtools.feature.audio.tonegen.sampleToPcm16

/**
 * Generador PCM de la señal morse.
 *
 * Mantiene la fase del tono entre puntos y rayas. La ganancia sube y baja en
 * unos milisegundos para que el interruptor no produzca chasquidos. Es lógica
 * pura: solo escribe ShortArray.
 */
class MorseSignalSource(private val sampleRate: Int = TONE_SAMPLE_RATE) {

    private val oscillator = ToneOscillator(sampleRate)
    private var gain = 0.0

    /**
     * Rellena las primeras [length] posiciones de [buffer] con tono o silencio.
     */
    fun render(
        buffer: ShortArray,
        length: Int,
        toneHz: Double,
        on: Boolean,
        volume: Double,
    ) {
        val target = if (on) volume.coerceIn(0.0, 1.0) else 0.0
        oscillator.frequency = clampMorseTone(toneHz)
        val count = length.coerceIn(0, buffer.size)
        for (index in 0 until count) {
            gain += (target - gain) * GAIN_SMOOTHING
            val value = if (on) oscillator.nextSample() else 0.0
            buffer[index] = sampleToPcm16(value * gain)
        }
    }

    private companion object {
        /** Unos 2 ms a 48 kHz: ataque y caída sin clic. */
        const val GAIN_SMOOTHING = 0.01
    }
}
