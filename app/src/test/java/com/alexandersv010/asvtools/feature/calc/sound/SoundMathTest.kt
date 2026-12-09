package com.alexandersv010.asvtools.feature.calc.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** RMS, dBFS, nivel aproximado, calibración y tramos del sonómetro. */
class SoundMathTest {

    @Test
    fun `un bloque vacío o en silencio da RMS cero`() {
        assertEquals(0.0, rmsOf(ShortArray(0)), 0.0)
        assertEquals(0.0, rmsOf(ShortArray(SOUND_BLOCK_SAMPLES)), 0.0)
    }

    @Test
    fun `el RMS normaliza el fondo de escala`() {
        val fullScale = ShortArray(100) { Short.MAX_VALUE }
        assertEquals(32767.0 / 32768.0, rmsOf(fullScale), 0.000001)

        val half = ShortArray(100) { (32_768 / 2).toShort() }
        assertEquals(0.5, rmsOf(half), 0.000001)

        val negative = ShortArray(100) { (-16_384).toShort() }
        assertEquals(0.5, rmsOf(negative), 0.000001)
    }

    @Test
    fun `el silencio digital se queda en el suelo de dBFS`() {
        assertEquals(SOUND_SILENCE_DBFS, dbFsFromRms(0.0), 0.0)
        assertEquals(SOUND_SILENCE_DBFS, dbFsFromRms(-1.0), 0.0)
        assertEquals(0.0, dbFsFromRms(1.0), 0.0001)
        assertEquals(-6.0206, dbFsFromRms(0.5), 0.0001)
    }

    @Test
    fun `el nivel aproximado parte de la referencia de 94 dB`() {
        assertEquals(94.0, soundLevelFromRms(1.0, 0.0), 0.001)
        assertEquals(100.0, soundLevelFromRms(1.0, 6.0), 0.001)
        assertEquals(34.0, soundLevelFromRms(0.001, 0.0), 0.01)
    }

    @Test
    fun `el nivel se limita entre 0 y 120 dB`() {
        assertEquals(0.0, soundLevelFromRms(0.0, 0.0), 0.0)
        assertEquals(120.0, soundLevelFromRms(1.0, 30.0), 0.0)
    }

    @Test
    fun `el pico usa la muestra de mayor valor absoluto`() {
        assertEquals(0.5, peakRmsOf(shortArrayOf(16_384, -16_384, 0)), 0.000001)
        assertEquals(1.0, peakRmsOf(shortArrayOf(-32_768)), 0.000001)
        assertEquals(0.0, peakRmsOf(ShortArray(0)), 0.0)
        assertEquals(94.0, soundPeakFromSamples(shortArrayOf(-32_768), 0.0), 0.001)
    }

    @Test
    fun `la calibración se limita a mas menos 30 dB`() {
        assertEquals(30.0, clampCalibration(90.0), 0.0)
        assertEquals(-30.0, clampCalibration(-90.0), 0.0)
        assertEquals(0.0, clampCalibration(Double.NaN), 0.0)
        assertEquals(3.0, clampCalibration(3.0), 0.0)
    }

    @Test
    fun `los tramos cambian en 60 y 85 dB`() {
        assertEquals(SoundBand.QUIET, soundBand(0.0))
        assertEquals(SoundBand.QUIET, soundBand(60.0))
        assertEquals(SoundBand.MODERATE, soundBand(60.1))
        assertEquals(SoundBand.MODERATE, soundBand(85.0))
        assertEquals(SoundBand.LOUD, soundBand(85.1))
        assertEquals(SoundBand.LOUD, soundBand(120.0))
    }

    @Test
    fun `la gráfica usa un eje fijo de 0 a 120 dB`() {
        assertEquals(0f, soundChartFraction(0.0), 0.0001f)
        assertEquals(1f, soundChartFraction(120.0), 0.0001f)
        assertEquals(0.5f, soundChartFraction(60.0), 0.0001f)
        assertEquals(0f, soundChartFraction(-20.0), 0.0001f)
        assertEquals(1f, soundChartFraction(200.0), 0.0001f)
    }

    @Test
    fun `los valores altos quedan por encima de los umbrales`() {
        val loud = soundLevelFromRms(0.9, 0.0)
        assertTrue(loud > 85.0)
        assertEquals(SoundBand.LOUD, soundBand(loud))
    }
}
