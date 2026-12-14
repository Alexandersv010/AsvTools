package com.alexandersv010.asvtools.feature.dashboard

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Rachas del cuadro de mando, con fechas fijas. */
class DashboardMathTest {

    private val today = LocalDate.of(2026, 12, 14)

    @Test
    fun `sin dias no hay racha`() {
        assertEquals(0, DashboardMath.currentStreak(emptyList(), today))
        assertEquals(0, DashboardMath.bestStreak(emptyList()))
    }

    @Test
    fun `cuenta los dias seguidos que acaban hoy`() {
        val days = listOf("2026-12-14", "2026-12-13", "2026-12-12", "2026-12-10")

        assertEquals(3, DashboardMath.currentStreak(days, today))
    }

    @Test
    fun `si hoy no hay nada vale la racha que acaba ayer`() {
        val days = listOf("2026-12-13", "2026-12-12")

        assertEquals(2, DashboardMath.currentStreak(days, today))
    }

    @Test
    fun `un hueco corta la racha actual`() {
        val days = listOf("2026-12-14", "2026-12-11", "2026-12-10")

        assertEquals(1, DashboardMath.currentStreak(days, today))
    }

    @Test
    fun `la mejor racha mira todo el historial`() {
        val days = listOf(
            "2026-12-01",
            "2026-12-02",
            "2026-12-03",
            "2026-12-04",
            "2026-12-10",
        )

        assertEquals(4, DashboardMath.bestStreak(days))
    }

    @Test
    fun `ignora fechas invalidas y repetidas`() {
        val days = listOf("2026-12-14", "2026-12-14", "no-es-fecha", "2026-12-13")

        assertEquals(2, DashboardMath.currentStreak(days, today))
    }
}
