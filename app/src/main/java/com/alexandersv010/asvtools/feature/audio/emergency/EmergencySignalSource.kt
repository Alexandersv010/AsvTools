package com.alexandersv010.asvtools.feature.audio.emergency

import com.alexandersv010.asvtools.feature.audio.tonegen.TONE_SAMPLE_RATE
import com.alexandersv010.asvtools.feature.audio.tonegen.ToneOscillator
import com.alexandersv010.asvtools.feature.audio.tonegen.sampleToPcm16

/**
 * Generador PCM del silbato y de la sirena.
 *
 * Mantiene la fase y el tiempo entre bloques para que la sirena suba y baje
 * sin saltos. El volumen se suaviza muestra a muestra al empezar y al parar.
 * Es lógica pura: solo produce ShortArray.
 */
class EmergencySignalSource(private val sampleRate: Int = TONE_SAMPLE_RATE) {

    private val oscillator = ToneOscillator(sampleRate)
    private var elapsedSeconds = 0.0
    private var gain = 0.0

    /** Rellena [buffer] según el sonido y el volumen (0..1). */
    fun render(buffer: ShortArray, sound: EmergencySound, volume: Double) {
        val target = volume.coerceIn(0.0, 1.0)
        for (index in buffer.indices) {
            gain += (target - gain) * GAIN_SMOOTHING
            val hz = when (sound) {
                EmergencySound.WHISTLE -> WHISTLE_HZ
                EmergencySound.SIREN -> sirenFrequencyAt(elapsedSeconds)
            }
            oscillator.frequency = hz
            buffer[index] = sampleToPcm16(oscillator.nextSample() * gain)
            elapsedSeconds += 1.0 / sampleRate
        }
    }

    /** Vuelve a empezar el ciclo de la sirena desde el tono bajo. */
    fun reset() {
        elapsedSeconds = 0.0
    }

    private companion object {
        /** Unos 2 ms a 48 kHz: quita el clic sin retrasar el ataque. */
        const val GAIN_SMOOTHING = 0.01
    }
}
