package com.alexandersv010.asvtools.feature.device.avtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reparto de canales, barrido y nivel del test de altavoz. */
class AvTestSignalTest {

    @Test
    fun `el canal izquierdo solo suena a la izquierda`() {
        assertEquals(1f to 0f, channelGain(SpeakerChannel.LEFT))
        assertEquals(0f to 1f, channelGain(SpeakerChannel.RIGHT))
        assertEquals(1f to 1f, channelGain(SpeakerChannel.STEREO))
    }

    @Test
    fun `el barrido empieza y termina en sus extremos`() {
        assertEquals(200.0, sweepFrequency(0f), 0.001)
        assertEquals(4_000.0, sweepFrequency(1f), 0.001)
    }

    @Test
    fun `el barrido es exponencial y crece en el centro`() {
        val middle = sweepFrequency(0.5f)

        assertTrue(middle > 200.0)
        assertTrue(middle < 4_000.0)
        assertEquals(894.4, middle, 0.5)
    }

    @Test
    fun `el PCM satura en los extremos`() {
        assertEquals(32767, toPcm16(2.0).toInt())
        assertEquals(-32767, toPcm16(-2.0).toInt())
        assertEquals(0, toPcm16(0.0).toInt())
    }

    @Test
    fun `el silencio esta en el suelo de la escala`() {
        assertEquals(MIN_LEVEL_DB, levelDbFs(ShortArray(64)), 0.001f)
    }

    @Test
    fun `una onda a plena escala marca cero dB`() {
        val block = ShortArray(64) { Short.MAX_VALUE }

        assertEquals(0f, levelDbFs(block), 0.2f)
    }

    @Test
    fun `media escala baja unos seis dB`() {
        val block = ShortArray(64) { (Short.MAX_VALUE / 2).toShort() }

        assertEquals(-6.02f, levelDbFs(block), 0.3f)
    }
}
