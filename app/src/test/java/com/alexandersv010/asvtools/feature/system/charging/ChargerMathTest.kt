package com.alexandersv010.asvtools.feature.system.charging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Medias de las últimas 10 lecturas, pico, etiquetas y guardado del comprobador. */
class ChargerMathTest {

    private fun sample(index: Int, currentMa: Double, voltageV: Double = 4.0) = ChargeSample(
        timestamp = index * 2_000L,
        level = 40 + index / 10,
        currentMa = currentMa,
        voltageV = voltageV,
        temperatureC = 31.0,
    )

    @Test
    fun `la media de corriente usa solo las ultimas diez lecturas`() {
        val samples = (1..12).map { index ->
            sample(index, currentMa = if (index <= 2) 1_000.0 else 2_000.0)
        }
        assertEquals(2_000.0, ChargerMath.averageCurrentMa(samples)!!, 0.001)
        assertEquals(2_000.0, ChargerMath.averageCurrentMa(samples, 10)!!, 0.001)
        assertEquals(11 * 2_000.0 / 12.0, ChargerMath.averageCurrentMa(samples, 12)!!, 0.001)
        assertNull(ChargerMath.averageCurrentMa(emptyList()))
    }

    @Test
    fun `la media de potencia y el pico salen de muestras reales`() {
        val samples = listOf(
            sample(1, currentMa = -1_000.0, voltageV = 4.0),
            sample(2, currentMa = 2_000.0, voltageV = 5.0),
            sample(3, currentMa = 1_500.0, voltageV = 4.0),
        )
        assertEquals((4.0 + 10.0 + 6.0) / 3.0, ChargerMath.averagePowerW(samples)!!, 0.001)
        assertEquals(10.0, ChargerMath.sessionPeakPowerW(samples)!!, 0.001)
        assertEquals(2_000.0, ChargerMath.sessionPeakCurrentMa(samples)!!, 0.001)
        assertNull(ChargerMath.averagePowerW(emptyList()))
        assertNull(ChargerMath.sessionPeakPowerW(emptyList()))
        assertNull(ChargerMath.sessionPeakCurrentMa(emptyList()))
    }

    @Test
    fun `la etiqueta se limpia y no admite vacios`() {
        assertEquals("Cargador de casa", ChargerMath.normalizeLabel("  Cargador   de   casa  "))
        assertNull(ChargerMath.normalizeLabel("   "))
        assertEquals(ChargerMath.MAX_LABEL_LENGTH, ChargerMath.normalizeLabel("x".repeat(80))!!.length)
    }

    @Test
    fun `la ficha del cargador necesita etiqueta y lecturas`() {
        val samples = listOf(sample(1, currentMa = 1_500.0, voltageV = 4.0))
        val record = ChargerMath.buildRecord("Casa", samples, timestamp = 5_000L, id = 0L)
        assertNotNull(record)
        assertEquals("Casa", record!!.label)
        assertEquals(1_500.0, record.averageCurrentMa, 0.001)
        assertEquals(6.0, record.averagePowerW, 0.001)
        assertEquals(6.0, record.peakPowerW, 0.001)
        assertNull(ChargerMath.buildRecord("  ", samples, 5_000L, 0L))
        assertNull(ChargerMath.buildRecord("Casa", emptyList(), 5_000L, 0L))
    }

    @Test
    fun `guardar dos veces la misma etiqueta reemplaza la media`() {
        val first = ChargerRecord(1L, "Casa", 1_000.0, 4.0, 5.0, 10_000L)
        val second = ChargerRecord(2L, "Coche", 2_000.0, 8.0, 9.0, 20_000L)
        var list = ChargerMath.upsert(emptyList(), first)
        assertEquals(listOf(1L), list.map { it.id })
        assertEquals(1L, list.first().id)
        list = ChargerMath.upsert(list, second)
        assertEquals(listOf(2L, 1L), list.map { it.id })

        val updated = ChargerRecord(0L, "casa", 1_200.0, 4.8, 6.0, 30_000L)
        list = ChargerMath.upsert(list, updated)
        assertEquals(2, list.size)
        assertEquals(30_000L, list.first().timestamp)
        assertEquals(1L, list.first().id)
        assertEquals(4.8, list.first().averagePowerW, 0.001)
        assertEquals(listOf("casa", "Coche"), list.map { it.label })
    }

    @Test
    fun `la diferencia de potencia compara con la media actual`() {
        val record = ChargerRecord(1L, "Casa", 1_000.0, 4.0, 5.0, 10_000L)
        assertEquals(1.5, ChargerMath.powerDifference(5.5, record)!!, 0.001)
        assertNull(ChargerMath.powerDifference(null, record))
        assertNull(ChargerMath.powerDifference(Double.NaN, record))
        assertEquals("+1,5 W", ChargerMath.formatSignedWatts(1.5))
        assertEquals("-0,4 W", ChargerMath.formatSignedWatts(-0.4))
    }

    @Test
    fun `las fichas se guardan y se leen como lineas de texto`() {
        val records = listOf(
            ChargerRecord(1L, "Casa|salon", 1_500.0, 6.0, 7.5, 10_000L),
            ChargerRecord(2L, "Coche", 2_000.0, 9.5, 10.0, 20_000L),
        )
        val lines = ChargerMath.encodeRecords(records).toSet()
        val decoded = ChargerMath.decodeRecords(lines)
        assertEquals(2, decoded.size)
        assertEquals("Coche", decoded.first().label)
        assertEquals("Casa salon", decoded.last().label)
        assertEquals(6.0, decoded.last().averagePowerW, 0.001)
        assertNull(ChargerMath.decodeRecord("malo"))
        assertNull(ChargerMath.decodeRecord("1||1500|6|7|10"))
        assertTrue(ChargerMath.decodeRecords(emptySet()).isEmpty())
    }
}
