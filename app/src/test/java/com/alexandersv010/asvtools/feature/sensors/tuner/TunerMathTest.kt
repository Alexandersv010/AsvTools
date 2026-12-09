package com.alexandersv010.asvtools.feature.sensors.tuner

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TunerMathTest {

    private fun sine(
        frequencyHz: Double,
        samples: Int = TunerMath.WINDOW_SAMPLES,
        amplitude: Double = 0.5,
    ): ShortArray = ShortArray(samples) { index ->
        val value = amplitude * 32_767.0 *
            sin(2.0 * PI * frequencyHz * index / TunerMath.SAMPLE_RATE)
        value.toInt().toShort()
    }

    @Test
    fun `A4 de 440 hercios es La 4 sin desviacion`() {
        val note = TunerMath.noteForFrequency(440.0) ?: error("Sin nota")

        assertEquals("A", note.noteName)
        assertEquals(4, note.octave)
        assertEquals("A4", note.displayName)
        assertEquals(0.0, note.cents, 0.01)
        assertTrue(note.inTune)
    }

    @Test
    fun `un La grave de 110 hercios es La 2`() {
        val note = TunerMath.noteForFrequency(110.0) ?: error("Sin nota")

        assertEquals("A2", note.displayName)
        assertEquals(0.0, note.cents, 0.01)
        assertEquals(110.0, note.targetFrequencyHz, 0.01)
    }

    @Test
    fun `una nota con 20 cents de mas devuelve 20 cents`() {
        val sharp = 440.0 * 2.0.pow(20.0 / 1200.0)

        val note = TunerMath.noteForFrequency(sharp) ?: error("Sin nota")

        assertEquals("A4", note.displayName)
        assertEquals(20.0, note.cents, 0.01)
        assertFalse(note.inTune)
        assertEquals(TuningStatus.SHARP, TunerMath.tuningStatus(note.cents))
    }

    @Test
    fun `Do de 261 coma 63 hercios es Do 4`() {
        val note = TunerMath.noteForFrequency(261.63) ?: error("Sin nota")

        assertEquals("C4", note.displayName)
        assertEquals(0.0, note.cents, 1.0)
    }

    @Test
    fun `una referencia de 442 baja los cents de 440`() {
        val note = TunerMath.noteForFrequency(440.0, a4Hz = 442.0) ?: error("Sin nota")

        assertEquals("A4", note.displayName)
        assertEquals(-7.85, note.cents, 0.1)
    }

    @Test
    fun `la frecuencia fuera de rango no da nota`() {
        assertNull(TunerMath.noteForFrequency(50.0))
        assertNull(TunerMath.noteForFrequency(3000.0))
        assertNull(TunerMath.noteForFrequency(Double.NaN))
    }

    @Test
    fun `la conversion entre nota MIDI y frecuencia ida y vuelta`() {
        assertEquals(440.0, TunerMath.frequencyForMidi(69), 0.001)
        assertEquals(220.0, TunerMath.frequencyForMidi(57), 0.001)
        assertEquals(442.0, TunerMath.frequencyForMidi(69, a4Hz = 442.0), 0.001)
        assertEquals(69.0, TunerMath.midiForFrequency(440.0), 0.001)
    }

    @Test
    fun `la referencia A4 se limita entre 415 y 466`() {
        assertEquals(415.0, TunerMath.clampReferenceA4(400.0), 0.0)
        assertEquals(466.0, TunerMath.clampReferenceA4(480.0), 0.0)
        assertEquals(440.0, TunerMath.clampReferenceA4(440.0), 0.0)
        assertEquals(440.0, TunerMath.clampReferenceA4(Double.NaN), 0.0)
    }

    @Test
    fun `la guitarra tiene seis cuerdas con la afinacion estandar`() {
        val strings = TunerMath.stringsFor(Instrument.GUITAR)

        assertEquals(6, strings.size)
        assertEquals(listOf("E2", "A2", "D3", "G3", "B3", "E4"), strings.map { it.label })
        assertEquals(82.41, strings[0].frequencyHz, 0.05)
        assertEquals(110.0, strings[1].frequencyHz, 0.05)
        assertEquals(329.63, strings[5].frequencyHz, 0.1)
    }

    @Test
    fun `el bajo tiene cuatro cuerdas`() {
        val strings = TunerMath.stringsFor(Instrument.BASS)

        assertEquals(4, strings.size)
        assertEquals(listOf("E1", "A1", "D2", "G2"), strings.map { it.label })
        assertEquals(41.20, strings[0].frequencyHz, 0.05)
    }

    @Test
    fun `el modo cromatico no tiene cuerdas`() {
        assertTrue(TunerMath.stringsFor(Instrument.CHROMATIC).isEmpty())
    }

    @Test
    fun `la cuerda mas cercana a 108 hercios es La 2`() {
        val nearest = TunerMath.nearestString(108.0, Instrument.GUITAR)

        assertEquals("A2", nearest?.label)
        assertNull(TunerMath.nearestString(440.0, Instrument.CHROMATIC))
    }

    @Test
    fun `el estado distingue afinado grave y agudo`() {
        assertEquals(TuningStatus.IN_TUNE, TunerMath.tuningStatus(0.0))
        assertEquals(TuningStatus.IN_TUNE, TunerMath.tuningStatus(5.0))
        assertEquals(TuningStatus.FLAT, TunerMath.tuningStatus(-5.1))
        assertEquals(TuningStatus.SHARP, TunerMath.tuningStatus(5.1))
    }

    @Test
    fun `la aguja va de cero a uno con el centro en medio`() {
        assertEquals(0.5f, TunerMath.needleFraction(0.0), 0.0001f)
        assertEquals(0.0f, TunerMath.needleFraction(-50.0), 0.0001f)
        assertEquals(1.0f, TunerMath.needleFraction(50.0), 0.0001f)
        assertEquals(1.0f, TunerMath.needleFraction(80.0), 0.0001f)
    }

    @Test
    fun `los formatos usan coma y signo`() {
        assertEquals("440,0 Hz", TunerMath.formatFrequency(440.0))
        assertEquals("+20,0 cents", TunerMath.formatCents(20.0))
        assertEquals("-3,4 cents", TunerMath.formatCents(-3.44))
    }

    @Test
    fun `el volumen normalizado va de cero a uno`() {
        assertEquals(0f, TunerMath.volumeFraction(0.0), 0.0001f)
        assertEquals(0.9f, TunerMath.volumeFraction(0.5), 0.01f)
    }

    @Test
    fun `la deteccion encuentra un tono de 110 hercios`() {
        val detection = TunerMath.detectPitch(sine(110.0))

        assertNotNull(detection.frequencyHz)
        assertEquals(110.0, detection.frequencyHz ?: 0.0, 1.0)
        assertTrue(detection.confidence > TunerMath.MIN_CONFIDENCE)
    }

    @Test
    fun `la deteccion encuentra un tono de 440 hercios`() {
        val detection = TunerMath.detectPitch(sine(440.0))

        assertEquals(440.0, detection.frequencyHz ?: 0.0, 2.0)
    }

    @Test
    fun `la deteccion llega a la cuerda mas grave de 82 hercios`() {
        val detection = TunerMath.detectPitch(sine(82.41))

        assertEquals(82.41, detection.frequencyHz ?: 0.0, 1.0)
    }

    @Test
    fun `la deteccion llega a 2000 hercios`() {
        val detection = TunerMath.detectPitch(sine(1500.0))

        assertEquals(1500.0, detection.frequencyHz ?: 0.0, 4.0)
    }

    @Test
    fun `el silencio no da nota`() {
        val silence = ShortArray(TunerMath.WINDOW_SAMPLES)
        val detection = TunerMath.detectPitch(silence)

        assertNull(detection.frequencyHz)
        assertEquals(0.0, detection.confidence, 0.0)
    }

    @Test
    fun `un sonido muy flojo tampoco da nota`() {
        val detection = TunerMath.detectPitch(sine(440.0, amplitude = 0.002))

        assertNull(detection.frequencyHz)
    }
}
