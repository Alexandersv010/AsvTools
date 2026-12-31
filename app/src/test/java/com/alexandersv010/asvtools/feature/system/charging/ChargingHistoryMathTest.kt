package com.alexandersv010.asvtools.feature.system.charging

import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Muestras, resumen de sesión, filtros, duración y CSV del historial de carga. */
class ChargingHistoryMathTest {

    private fun point(timestamp: Long, level: Int, temp: Double = 30.0) =
        ChargingPoint(timestamp = timestamp, level = level, temperatureC = temp)

    private fun session(
        id: Long,
        startedAt: Long,
        endLevel: Int = 80,
        plugType: PlugType = PlugType.AC,
        maxTemp: Double = 36.5,
    ) = ChargingSessionEntity(
        id = id,
        startedAt = startedAt,
        endedAt = startedAt + 90L * 60_000L,
        startLevel = 40,
        endLevel = endLevel,
        maxTempC = maxTemp,
        plugType = plugType.name,
        samplesText = ChargingHistoryMath.encodeSamples(listOf(point(startedAt, 40))),
    )

    @Test
    fun `las muestras se codifican y decodifican sin perder datos`() {
        val samples = listOf(
            point(1_000L, 40, 30.5),
            point(3_000L, 42, 31.2),
            point(5_000L, 45, 33.0),
        )
        val text = ChargingHistoryMath.encodeSamples(samples)
        assertEquals(samples, ChargingHistoryMath.decodeSamples(text))
        assertTrue(ChargingHistoryMath.decodeSamples("").isEmpty())
        assertTrue(ChargingHistoryMath.decodeSamples("malo;1,2").isEmpty())
        assertTrue(ChargingHistoryMath.decodeSamples("1000,150,30.0").isEmpty())
    }

    @Test
    fun `la sesion resume nivel, duracion, enchufe y temperatura maxima`() {
        val samples = listOf(
            point(10_000L, 35, 30.0),
            point(70_000L, 40, 38.4),
            point(130_000L, 44, 34.0),
        )
        val session = ChargingHistoryMath.sessionFromSamples(PlugType.USB, samples)
        assertEquals(10_000L, session!!.startedAt)
        assertEquals(130_000L, session.endedAt)
        assertEquals(35, session.startLevel)
        assertEquals(44, session.endLevel)
        assertEquals(38.4, session.maxTempC, 0.001)
        assertEquals("USB", session.plugType)
        assertEquals(samples, ChargingHistoryMath.decodeSamples(session.samplesText))
        assertNull(ChargingHistoryMath.sessionFromSamples(PlugType.AC, emptyList()))
    }

    @Test
    fun `el filtro de semana mes y todo usa la fecha de inicio`() {
        val now = 1_800_000_000_000L
        val day = 24L * 60L * 60L * 1000L
        val sessions = listOf(
            session(1, now - 2 * day),
            session(2, now - 10 * day),
            session(3, now - 40 * day),
        )
        assertEquals(listOf(1L), ChargingHistoryMath.filterByRange(sessions, ChargingRange.WEEK, now).map { it.id })
        assertEquals(
            listOf(1L, 2L),
            ChargingHistoryMath.filterByRange(sessions, ChargingRange.MONTH, now).map { it.id },
        )
        assertEquals(3, ChargingHistoryMath.filterByRange(sessions, ChargingRange.ALL, now).size)
    }

    @Test
    fun `la duracion se escribe en segundos minutos y horas`() {
        assertEquals("45 s", ChargingHistoryMath.formatDuration(45_000L))
        assertEquals("12 min", ChargingHistoryMath.formatDuration(12L * 60_000L))
        assertEquals("1 h 35 min", ChargingHistoryMath.formatDuration(95L * 60_000L))
        assertEquals("2 h", ChargingHistoryMath.formatDuration(120L * 60_000L))
        assertEquals("0 s", ChargingHistoryMath.formatDuration(-5L))
    }

    @Test
    fun `los niveles y el enchufe se formatean para la lista`() {
        assertEquals("40 % → 90 % (+50 %)", ChargingHistoryMath.formatLevelDelta(40, 90))
        assertEquals("40 % → 40 % (0 %)", ChargingHistoryMath.formatLevelDelta(40, 40))
        assertEquals("AC", ChargingHistoryMath.plugTypeLabel(PlugType.AC))
        assertEquals("Inalámbrico", ChargingHistoryMath.plugTypeLabel(PlugType.WIRELESS))
        assertEquals(PlugType.USB, ChargingHistoryMath.plugTypeOf("USB"))
        assertEquals(PlugType.NONE, ChargingHistoryMath.plugTypeOf("raro"))
        assertEquals("38,4 °C", ChargingHistoryMath.formatTemperature(38.4))
    }

    @Test
    fun `la temperatura media ignora la lista vacia`() {
        assertEquals(32.5, ChargingHistoryMath.averageTemperature(listOf(point(1, 40, 30.0), point(2, 41, 35.0)))!!, 0.001)
        assertNull(ChargingHistoryMath.averageTemperature(emptyList()))
    }

    @Test
    fun `el CSV tiene cabecera y una fila por sesion con sus datos`() {
        val zone = ZoneId.of("UTC")
        val start = ZonedDateTime.of(2026, 12, 28, 10, 30, 0, 0, zone).toInstant().toEpochMilli()
        val session = session(1, start, endLevel = 85, plugType = PlugType.WIRELESS, maxTemp = 37.2)
        assertEquals(7, ChargingHistoryMath.csvHeader.size)
        val rows = ChargingHistoryMath.csvRows(listOf(session))
        assertEquals(1, rows.size)
        assertEquals("2026-12-28 10:30", ChargingHistoryMath.formatDate(start, zone))
        assertEquals(listOf("2026-12-28 10:30", "2026-12-28 12:00", "90", "40", "85", "Inalámbrico", "37.2"), rows.first())
    }
}
