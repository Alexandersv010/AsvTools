package com.alexandersv010.asvtools.feature.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del volumen, los récords y los formatos del diario. */
class WorkoutMathTest {

    private fun entry(
        name: String,
        weight: Double = 50.0,
        reps: Int = 10,
        sets: Int = 3,
    ) = WorkoutEntry(
        ejercicio = name,
        series = sets,
        pesoKg = weight,
        repeticiones = reps,
        distanciaKm = 0.0,
        tiempoMin = 0,
    )

    @Test
    fun `el volumen es series por reps por peso`() {
        assertEquals(1500.0, WorkoutMath.volumeKg(entry("Press")), 0.001)
        assertEquals(0.0, WorkoutMath.volumeKg(entry("Press", sets = 0)), 0.001)
    }

    @Test
    fun `el mismo ejercicio sin mayusculas es un solo record`() {
        val records = WorkoutMath.records(
            listOf(
                entry("Press banca", weight = 50.0) to 1_000L,
                entry("press banca", weight = 60.0) to 2_000L,
            ),
        )

        assertEquals(1, records.size)
        assertEquals("Press banca", records.first().ejercicio)
        assertEquals(60.0, records.first().maxWeightKg, 0.001)
        assertEquals(3300.0, records.first().volumeKg, 0.001)
    }

    @Test
    fun `el historial va por fecha y guarda el maximo del dia`() {
        val records = WorkoutMath.records(
            listOf(
                entry("Sentadilla", weight = 60.0) to 2_000L,
                entry("Sentadilla", weight = 50.0) to 1_000L,
                entry("Sentadilla", weight = 70.0) to 2_000L,
            ),
        )

        val history = records.first().history
        assertEquals(2, history.size)
        assertEquals(1_000L, history.first().first)
        assertEquals(50.0, history.first().second, 0.001)
        assertEquals(70.0, history.last().second, 0.001)
    }

    @Test
    fun `los records salen ordenados por nombre`() {
        val records = WorkoutMath.records(
            listOf(
                entry("Zancada") to 1_000L,
                entry("Dominada") to 2_000L,
            ),
        )

        assertEquals(listOf("Dominada", "Zancada"), records.map { it.ejercicio })
    }

    @Test
    fun `los kilos se escriben con coma y sin ceros`() {
        assertEquals("62,5", WorkoutMath.formatKg(62.5))
        assertEquals("60", WorkoutMath.formatKg(60.0))
        assertTrue(WorkoutMath.formatKg(0.0) == "0")
    }

    @Test
    fun `el reloj del diario va en minutos y segundos`() {
        assertEquals("00:00", WorkoutMath.formatClock(0))
        assertEquals("06:00", WorkoutMath.formatClock(360))
    }
}
