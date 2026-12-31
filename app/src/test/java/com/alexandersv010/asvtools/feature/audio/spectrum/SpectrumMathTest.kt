package com.alexandersv010.asvtools.feature.audio.spectrum

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FFT, frecuencia dominante, pico en dB y barras logarítmicas. */
class SpectrumMathTest {

    @Test
    fun `una senal de 1500 hz cae en el bin esperado`() {
        val sampleRate = 48_000
        val window = 2048
        val frequency = 1500.0
        val samples = ShortArray(window) { index ->
            (sin(2.0 * PI * frequency * index / sampleRate) * 20_000.0).toInt().toShort()
        }
        val magnitudes = SpectrumMath.magnitudes(samples, window)
        assertEquals(window / 2, magnitudes.size)
        val dominant = SpectrumMath.dominantFrequency(magnitudes, sampleRate, window)
        assertNotNull(dominant)
        assertEquals(frequency, dominant!!, 8.0)
        val peak = SpectrumMath.peakDb(magnitudes)
        assertNotNull(peak)
        val expectedDb = 20.0 * log10(20_000.0 / 32_768.0)
        assertEquals(expectedDb, peak!!, 1.0)
    }

    @Test
    fun `con dos tonos domina el mas fuerte`() {
        val sampleRate = 48_000
        val window = 2048
        val samples = ShortArray(window) { index ->
            val strong = sin(2.0 * PI * 1000.0 * index / sampleRate) * 28_000.0
            val weak = sin(2.0 * PI * 3000.0 * index / sampleRate) * 4_000.0
            (strong + weak).toInt().coerceIn(-32768, 32767).toShort()
        }
        val magnitudes = SpectrumMath.magnitudes(samples, window)
        val dominant = SpectrumMath.dominantFrequency(magnitudes, sampleRate, window)!!
        assertEquals(1000.0, dominant, 20.0)
    }

    @Test
    fun `sin senal el pico queda muy bajo`() {
        val magnitudes = SpectrumMath.magnitudes(ShortArray(1024), 1024)
        assertEquals(512, magnitudes.size)
        val peak = SpectrumMath.peakDb(magnitudes)!!
        assertTrue(peak < -100.0)
        assertNull(SpectrumMath.peakDb(DoubleArray(1)))
        assertNull(SpectrumMath.dominantFrequency(DoubleArray(1), 44_100, 1024))
    }

    @Test
    fun `las barras logaritmicas tienen el tamano pedido y marcan el tono`() {
        val sampleRate = 48_000
        val window = 2048
        val frequency = 1500.0
        val samples = ShortArray(window) { index ->
            (sin(2.0 * PI * frequency * index / sampleRate) * 24_000.0).toInt().toShort()
        }
        val magnitudes = SpectrumMath.magnitudes(samples, window)
        val bars = SpectrumMath.logBuckets(
            magnitudes = magnitudes,
            sampleRate = sampleRate,
            windowSize = window,
            bars = 48,
        )
        assertEquals(48, bars.size)
        val maxIndex = bars.indices.maxByOrNull { index -> bars[index] }!!
        assertTrue("El tono debe caer en la zona media-alta: $maxIndex", maxIndex in 24..32)
        assertTrue(bars[maxIndex] > 0.7f)
        assertTrue(bars.first() < 0.2f)
        assertTrue(SpectrumMath.logBuckets(magnitudes, sampleRate, window, bars = 0).isEmpty())
    }

    @Test
    fun `ventana de 1024 y escala se respetan`() {
        val samples = ShortArray(1024) { index ->
            (sin(2.0 * PI * 440.0 * index / 44_100.0) * 16_000.0).toInt().toShort()
        }
        val magnitudes = SpectrumMath.magnitudes(samples, SpectrumWindow.W1024.samples)
        assertEquals(512, magnitudes.size)
        val dominant = SpectrumMath.dominantFrequency(magnitudes, 44_100, 1024)!!
        assertTrue(abs(dominant - 440.0) < 30.0)
        val narrow = SpectrumMath.logBuckets(magnitudes, 44_100, 1024, bars = 16, minDb = -40.0)
        val wide = SpectrumMath.logBuckets(magnitudes, 44_100, 1024, bars = 16, minDb = -90.0)
        assertEquals(16, narrow.size)
        assertEquals(16, wide.size)
        assertTrue(narrow.max() <= wide.max() + 0.001f)
        assertTrue(narrow.first() <= wide.first() + 0.001f)
    }

    @Test
    fun `formatea frecuencia y nivel con coma decimal`() {
        assertEquals("440 Hz", SpectrumMath.formatFrequency(440.4))
        assertEquals("1,25 kHz", SpectrumMath.formatFrequency(1250.0))
        assertEquals("-12,3 dB", SpectrumMath.formatDb(-12.34))
        assertEquals("—", SpectrumMath.formatFrequency(Double.NaN))
        assertEquals("—", SpectrumMath.formatDb(Double.POSITIVE_INFINITY))
    }
}
