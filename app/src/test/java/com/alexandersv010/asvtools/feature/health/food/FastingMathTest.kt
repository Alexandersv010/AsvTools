package com.alexandersv010.asvtools.feature.health.food

import org.junit.Assert.assertEquals
import org.junit.Test

/** Cuentas del temporizador de ayuno. */
class FastingMathTest {

    private val hour = 3_600_000L

    @Test
    fun `el progreso va de cero a uno`() {
        assertEquals(0.0f, FastingMath.progress(0L, 0L, 16), 0.001f)
        assertEquals(0.5f, FastingMath.progress(0L, 8 * hour, 16), 0.001f)
        assertEquals(1.0f, FastingMath.progress(0L, 20 * hour, 16), 0.001f)
    }

    @Test
    fun `las horas transcurridas llevan un decimal`() {
        assertEquals(1.5, FastingMath.elapsedHours(0L, hour + hour / 2), 0.001)
        assertEquals(0.0, FastingMath.elapsedHours(10L, 5L), 0.001)
    }

    @Test
    fun `la duracion solo existe si el ayuno esta cerrado`() {
        val closed = FastingSession(1, 0L, 16 * hour, 16, true)
        val open = FastingSession(2, 0L, null, 16, false)

        assertEquals(16.0, FastingMath.durationHours(closed)!!, 0.001)
        assertEquals(null, FastingMath.durationHours(open))
    }

    @Test
    fun `la racha cuenta los completados seguidos`() {
        val sessions = listOf(
            FastingSession(1, 3 * hour, 20 * hour, 16, true),
            FastingSession(2, 30 * hour, 47 * hour, 16, false),
            FastingSession(3, 60 * hour, 70 * hour, 16, true),
            FastingSession(4, 90 * hour, 107 * hour, 16, true),
        )

        assertEquals(2, FastingMath.streak(sessions))
    }

    @Test
    fun `las horas objetivo se limitan entre cuatro y cuarenta y ocho`() {
        assertEquals(4, FastingMath.sanitizeHours(1))
        assertEquals(48, FastingMath.sanitizeHours(80))
        assertEquals(18, FastingMath.sanitizeHours(18))
    }
}
