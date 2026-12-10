package com.alexandersv010.asvtools.feature.audio.morse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bloques PCM de la señal morse. */
class MorseSignalSourceTest {

    @Test
    fun `una pausa deja el bloque en silencio`() {
        val source = MorseSignalSource(sampleRate = 48_000)
        val buffer = ShortArray(960)

        source.render(buffer, length = 960, toneHz = 700.0, on = false, volume = 0.7)

        assertEquals(0, buffer.count { sample -> sample.toInt() != 0 })
    }

    @Test
    fun `una señal encendida genera tono`() {
        val source = MorseSignalSource(sampleRate = 48_000)
        val buffer = ShortArray(960)

        source.render(buffer, length = 960, toneHz = 700.0, on = true, volume = 0.7)

        assertTrue(buffer.any { sample -> sample.toInt() != 0 })
        assertTrue(buffer.all { sample -> sample.toInt() in Short.MIN_VALUE..Short.MAX_VALUE })
    }

    @Test
    fun `la longitud no puede salir del búfer`() {
        val source = MorseSignalSource(sampleRate = 48_000)
        val buffer = ShortArray(100)

        source.render(buffer, length = 500, toneHz = 700.0, on = true, volume = 0.7)

        assertTrue(buffer.any { sample -> sample.toInt() != 0 })
    }
}
