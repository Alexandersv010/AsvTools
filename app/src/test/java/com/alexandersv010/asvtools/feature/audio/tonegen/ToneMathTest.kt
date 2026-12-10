package com.alexandersv010.asvtools.feature.audio.tonegen

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Frecuencias, control logarítmico, formato, oscilador, ruido y barrido. */
class ToneMathTest {

    @Test
    fun `la frecuencia se limita al rango audible`() {
        assertEquals(20.0, clampFrequency(0.0), 0.0)
        assertEquals(20.0, clampFrequency(-10.0), 0.0)
        assertEquals(20.0, clampFrequency(20.0), 0.0)
        assertEquals(20_000.0, clampFrequency(25_000.0), 0.0)
        assertEquals(20_000.0, clampFrequency(20_000.0), 0.0)
        assertEquals(440.0, clampFrequency(Double.NaN), 0.0)
    }

    @Test
    fun `el control logarítmico va de 20 Hz a 20 kHz`() {
        assertEquals(0f, frequencyToSliderPosition(20.0), 0.0001f)
        assertEquals(1f, frequencyToSliderPosition(20_000.0), 0.0001f)
        assertEquals(0.4474f, frequencyToSliderPosition(440.0), 0.001f)
        assertEquals(20.0, sliderPositionToFrequency(0f), 0.001)
        assertEquals(20_000.0, sliderPositionToFrequency(1f), 0.5)
    }

    @Test
    fun `el control y la frecuencia se convierten de ida y vuelta`() {
        listOf(20.0, 100.0, 440.0, 1_000.0, 15_000.0, 20_000.0).forEach { hz ->
            val position = frequencyToSliderPosition(hz)
            assertEquals(hz, sliderPositionToFrequency(position), 0.05)
        }
        assertEquals(20.0, sliderPositionToFrequency(-0.5f), 0.001)
        assertEquals(20_000.0, sliderPositionToFrequency(2f), 0.5)
    }

    @Test
    fun `formatea hercios y kilohercios con coma`() {
        assertEquals("20 Hz", formatFrequency(20.0))
        assertEquals("440 Hz", formatFrequency(440.0))
        assertEquals("999 Hz", formatFrequency(999.0))
        assertEquals("1 kHz", formatFrequency(1_000.0))
        assertEquals("1,5 kHz", formatFrequency(1_500.0))
        assertEquals("20 kHz", formatFrequency(20_000.0))
        assertEquals("—", formatFrequency(Double.NaN))
    }

    @Test
    fun `el oscilador no salta al cambiar de frecuencia`() {
        val oscillator = ToneOscillator(48_000)
        oscillator.frequency = 440.0
        val samples = mutableListOf<Double>()
        repeat(200) { samples.add(oscillator.nextSample()) }

        oscillator.frequency = 880.0
        repeat(200) { samples.add(oscillator.nextSample()) }

        assertTrue(samples.all { sample -> sample in -1.0..1.0 })
        assertTrue(abs(samples[200] - samples[199]) < 0.2)
    }

    @Test
    fun `el oscilador rechaza frecuencias fuera del rango`() {
        val oscillator = ToneOscillator(48_000)
        oscillator.frequency = 0.0
        assertEquals(20.0, oscillator.frequency, 0.0)
        oscillator.frequency = -50.0
        assertEquals(20.0, oscillator.frequency, 0.0)
        oscillator.frequency = 50_000.0
        assertEquals(20_000.0, oscillator.frequency, 0.0)

        repeat(1_000) { oscillator.nextSample() }
    }

    @Test
    fun `las muestras PCM quedan dentro del rango de 16 bits`() {
        assertEquals(0, sampleToPcm16(0.0).toInt())
        assertEquals(32_767, sampleToPcm16(1.0).toInt())
        assertEquals(-32_767, sampleToPcm16(-1.0).toInt())
        assertEquals(32_767, sampleToPcm16(2.0).toInt())
        assertEquals(-32_767, sampleToPcm16(-2.0).toInt())
    }

    @Test
    fun `el barrido lineal recorre el rango en el tiempo indicado`() {
        val config = SweepConfig(
            startHz = 20.0,
            endHz = 20_000.0,
            durationSeconds = 10.0,
            logarithmic = false,
        )
        assertEquals(20.0, sweepFrequencyAt(config, 0.0), 0.001)
        assertEquals(10_010.0, sweepFrequencyAt(config, 5.0), 0.001)
        assertEquals(20_000.0, sweepFrequencyAt(config, 10.0), 0.001)
        assertEquals(20_000.0, sweepFrequencyAt(config, 99.0), 0.001)
        assertEquals(20.0, sweepFrequencyAt(config, -5.0), 0.001)
    }

    @Test
    fun `el barrido logarítmico multiplica la frecuencia`() {
        val config = SweepConfig(
            startHz = 20.0,
            endHz = 20_000.0,
            durationSeconds = 10.0,
            logarithmic = true,
        )
        assertEquals(20.0, sweepFrequencyAt(config, 0.0), 0.001)
        assertEquals(632.4555, sweepFrequencyAt(config, 5.0), 0.01)
        assertEquals(20_000.0, sweepFrequencyAt(config, 10.0), 0.5)
    }

    @Test
    fun `un barrido de duración cero devuelve el final sin dividir por cero`() {
        val config = SweepConfig(
            startHz = 20.0,
            endHz = 20_000.0,
            durationSeconds = 0.0,
            logarithmic = false,
        )
        assertEquals(20_000.0, sweepFrequencyAt(config, 0.0), 0.001)
        assertEquals(20_000.0, sweepFrequencyAt(config, 5.0), 0.001)

        val logarithmic = config.copy(logarithmic = true)
        assertEquals(20_000.0, sweepFrequencyAt(logarithmic, 0.0), 0.001)
    }

    @Test
    fun `el barrido descendente empieza arriba`() {
        val config = SweepConfig(
            startHz = 20_000.0,
            endHz = 20.0,
            durationSeconds = 4.0,
            logarithmic = false,
        )
        assertEquals(20_000.0, sweepFrequencyAt(config, 0.0), 0.001)
        assertEquals(20.0, sweepFrequencyAt(config, 4.0), 0.001)
        assertFalse(isAscendingSweep(config))
        assertTrue(isAscendingSweep(config.copy(startHz = 20.0, endHz = 20_000.0)))
        assertTrue(isAscendingSweep(config.copy(startHz = 440.0, endHz = 440.0)))
    }

    @Test
    fun `las notas se calculan por semitonos desde La4`() {
        assertEquals(440.0, noteFrequency(0), 0.001)
        assertEquals(880.0, noteFrequency(12), 0.001)
        assertEquals(220.0, noteFrequency(-12), 0.001)
        assertEquals(261.6255, noteFrequency(-9), 0.01)
    }

    @Test
    fun `los atajos de notas incluyen La4 a 440 Hz`() {
        val la4 = NOTE_SHORTCUTS.firstOrNull { note -> note.name == "La4" }
        assertEquals(440.0, la4?.frequency ?: 0.0, 0.0)
        assertTrue(NOTE_SHORTCUTS.all { note -> note.frequency in MIN_FREQUENCY_HZ..MAX_FREQUENCY_HZ })
    }

    @Test
    fun `el aviso de audición cambia por rangos`() {
        assertEquals(AudibilityHint.AUDIBLE, audibilityHint(440.0))
        assertEquals(AudibilityHint.AUDIBLE, audibilityHint(15_000.0))
        assertEquals(AudibilityHint.HIGH, audibilityHint(16_500.0))
        assertEquals(AudibilityHint.HIGH, audibilityHint(18_000.0))
        assertEquals(AudibilityHint.VERY_HIGH, audibilityHint(19_500.0))
    }

    @Test
    fun `el ruido blanco está entre menos uno y uno`() {
        val white = WhiteNoise(Random(7))
        val samples = List(20_000) { white.next() }

        assertTrue(samples.all { sample -> sample in -1.0..1.0 })
        val mean = samples.average()
        assertTrue(abs(mean) < 0.05)
        val rms = sqrt(samples.sumOf { value -> value * value } / samples.size)
        assertTrue(rms > 0.4)
        assertTrue(samples.distinct().size > 1_000)
    }

    @Test
    fun `el ruido rosa está entre menos uno y uno y suena distinto`() {
        val white = WhiteNoise(Random(11))
        val pink = PinkNoise(Random(11))
        val whiteSamples = List(20_000) { white.next() }
        val pinkSamples = List(20_000) { pink.next() }

        assertTrue(pinkSamples.all { sample -> sample in -1.0..1.0 })
        val mean = pinkSamples.average()
        assertTrue(abs(mean) < 0.1)
        val rms = sqrt(pinkSamples.sumOf { value -> value * value } / pinkSamples.size)
        assertTrue(rms > 0.02)
        assertTrue(whiteSamples != pinkSamples)
    }
}
