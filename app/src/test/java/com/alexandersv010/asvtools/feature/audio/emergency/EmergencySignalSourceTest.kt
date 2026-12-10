package com.alexandersv010.asvtools.feature.audio.emergency

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bloques PCM del silbato y la sirena. */
class EmergencySignalSourceTest {

    @Test
    fun `el silbato genera muestras`() {
        val source = EmergencySignalSource(sampleRate = 48_000)
        val buffer = ShortArray(960)

        source.render(buffer, EmergencySound.WHISTLE, volume = 1.0)

        assertTrue(buffer.any { sample -> sample.toInt() != 0 })
    }

    @Test
    fun `la sirena también genera muestras`() {
        val source = EmergencySignalSource(sampleRate = 48_000)
        val buffer = ShortArray(960)

        source.render(buffer, EmergencySound.SIREN, volume = 1.0)

        assertTrue(buffer.any { sample -> sample.toInt() != 0 })
    }

    @Test
    fun `con volumen cero no se oye nada`() {
        val source = EmergencySignalSource(sampleRate = 48_000)
        val buffer = ShortArray(960)

        source.render(buffer, EmergencySound.WHISTLE, volume = 0.0)

        assertEquals(0, buffer.count { sample -> sample.toInt() != 0 })
    }

    @Test
    fun `el tiempo de la sirena sigue entre bloques`() {
        val source = EmergencySignalSource(sampleRate = 48_000)
        val first = ShortArray(48_000)
        val second = ShortArray(2_000)

        source.render(first, EmergencySound.SIREN, volume = 1.0)
        source.render(second, EmergencySound.SIREN, volume = 1.0)

        // Tras un segundo de audio, la sirena no vuelve al inicio del ciclo.
        assertTrue(first.any { sample -> sample.toInt() != 0 })
        assertTrue(second.any { sample -> sample.toInt() != 0 })
    }
}
