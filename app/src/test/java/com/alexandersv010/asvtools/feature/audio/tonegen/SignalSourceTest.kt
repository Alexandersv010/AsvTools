package com.alexandersv010.asvtools.feature.audio.tonegen

import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bloques PCM: arranque, volumen, ruido, barrido y parada. */
class SignalSourceTest {

    private val blockSize = 960

    private fun settings(
        mode: ToneMode,
        frequency: Double = 440.0,
        volume: Double = 1.0,
        sweep: SweepConfig = SweepConfig(),
    ) = AudioSettings(
        mode = mode,
        frequency = frequency,
        volume = volume,
        sweep = sweep,
    )

    @Test
    fun `el tono genera muestras y arranca desde el silencio`() {
        val source = SignalSource(sampleRate = 48_000, random = Random(1))
        val buffer = ShortArray(blockSize)

        val result = source.render(buffer, settings(ToneMode.TONE))

        assertNull(result.sweepHz)
        assertFalse(result.finished)
        assertTrue(buffer.any { sample -> sample.toInt() != 0 })
        assertTrue(abs(buffer.last().toInt()) > 0)
        assertTrue(abs(buffer.first().toInt()) < abs(buffer.last().toInt()))
    }

    @Test
    fun `con volumen cero no se oye nada`() {
        val source = SignalSource(sampleRate = 48_000, random = Random(2))
        val buffer = ShortArray(blockSize)

        source.render(buffer, settings(ToneMode.TONE, volume = 0.0))

        assertTrue(buffer.all { sample -> sample.toInt() == 0 })
    }

    @Test
    fun `el ruido blanco y el rosa también generan audio`() {
        listOf(ToneMode.WHITE_NOISE, ToneMode.PINK_NOISE).forEach { mode ->
            val source = SignalSource(sampleRate = 48_000, random = Random(3))
            val buffer = ShortArray(blockSize)
            val result = source.render(buffer, settings(mode))

            assertFalse(result.finished)
            assertTrue(buffer.any { sample -> sample.toInt() != 0 })
        }
    }

    @Test
    fun `el barrido sin bucle termina y no deja el bloque anterior`() {
        val source = SignalSource(sampleRate = 48_000, random = Random(4))
        val sweep = SweepConfig(
            startHz = 20.0,
            endHz = 20_000.0,
            durationSeconds = 0.02,
            logarithmic = false,
            loop = false,
        )
        val first = ShortArray(blockSize)
        val firstResult = source.render(first, settings(ToneMode.SWEEP, sweep = sweep))

        assertFalse(firstResult.finished)
        assertNotNull(firstResult.sweepHz)

        val second = ShortArray(blockSize)
        val secondResult = source.render(second, settings(ToneMode.SWEEP, sweep = sweep))

        assertTrue(secondResult.finished)
        assertTrue(second.all { sample -> sample.toInt() == 0 })
    }

    @Test
    fun `el barrido con bucle nunca termina`() {
        val source = SignalSource(sampleRate = 48_000, random = Random(5))
        val sweep = SweepConfig(
            startHz = 20.0,
            endHz = 20_000.0,
            durationSeconds = 0.02,
            logarithmic = true,
            loop = true,
        )

        repeat(5) {
            val result = source.render(ShortArray(blockSize), settings(ToneMode.SWEEP, sweep = sweep))
            assertFalse(result.finished)
            assertNotNull(result.sweepHz)
        }
    }

    @Test
    fun `un barrido de duración cero termina en el primer bloque`() {
        val source = SignalSource(sampleRate = 48_000, random = Random(6))
        val buffer = ShortArray(blockSize)
        val result = source.render(
            buffer,
            settings(
                ToneMode.SWEEP,
                sweep = SweepConfig(durationSeconds = 0.0, loop = false),
            ),
        )

        assertTrue(result.finished)
        assertTrue(buffer.all { sample -> sample.toInt() == 0 })
    }

    @Test
    fun `el volumen se aplica de forma suave`() {
        val source = SignalSource(sampleRate = 48_000, random = Random(7))
        val buffer = ShortArray(blockSize)

        source.render(buffer, settings(ToneMode.TONE, volume = 1.0))

        val firstTen = buffer.take(10).maxOf { sample -> abs(sample.toInt()) }
        val lastTen = buffer.takeLast(10).maxOf { sample -> abs(sample.toInt()) }
        assertTrue(firstTen < lastTen)
    }
}
