package com.alexandersv010.asvtools.feature.networktools.carrierquality

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CarrierQualityMathTest {

    private fun sample(
        operator: String,
        latency: Long,
        roaming: Boolean = false,
        loss: Double = 0.0,
        jitter: Long = 2,
        down: Double? = null,
        at: Long = 1_000L,
        id: Long = 1L,
    ) = CarrierSample(
        id = id,
        operator = operator,
        roaming = roaming,
        networkType = "4G",
        latencyMs = latency,
        jitterMs = jitter,
        lossPercent = loss,
        downMbps = down,
        createdAt = at,
    )

    @Test
    fun `el operador vacio se muestra como desconocido`() {
        assertEquals("Operador desconocido", CarrierQualityMath.normalizeOperator(null))
        assertEquals("Operador desconocido", CarrierQualityMath.normalizeOperator("   "))
        assertEquals("Movistar", CarrierQualityMath.normalizeOperator(" Movistar "))
    }

    @Test
    fun `el tipo de red se traduce`() {
        assertEquals("2G", CarrierQualityMath.networkTypeLabel(2))
        assertEquals("3G", CarrierQualityMath.networkTypeLabel(3))
        assertEquals("4G", CarrierQualityMath.networkTypeLabel(13))
        assertEquals("4G", CarrierQualityMath.networkTypeLabel(19))
        assertEquals("5G", CarrierQualityMath.networkTypeLabel(20))
        assertEquals("Desconocida", CarrierQualityMath.networkTypeLabel(99))
    }

    @Test
    fun `la clave y el texto del grupo incluyen el roaming`() {
        assertEquals(
            CarrierQualityMath.groupKey("Orange", roaming = false),
            CarrierQualityMath.groupKey("orange", roaming = false),
        )
        assertTrue(CarrierQualityMath.groupKey("Orange", true) !=
            CarrierQualityMath.groupKey("Orange", false))
        assertEquals("Movistar — sin roaming", CarrierQualityMath.groupLabel("Movistar", false))
        assertEquals("Movistar — roaming", CarrierQualityMath.groupLabel("Movistar", true))
    }

    @Test
    fun `la calidad sale de latencia y perdida`() {
        assertEquals(CarrierQuality.EXCELLENT, CarrierQualityMath.quality(30, 0.2))
        assertEquals(CarrierQuality.GOOD, CarrierQualityMath.quality(80, 2.0))
        assertEquals(CarrierQuality.FAIR, CarrierQualityMath.quality(150, 6.0))
        assertEquals(CarrierQuality.POOR, CarrierQualityMath.quality(300, 0.0))
        assertEquals(CarrierQuality.POOR, CarrierQualityMath.quality(40, 20.0))
    }

    @Test
    fun `la mediana de una lista`() {
        assertEquals(30L, CarrierQualityMath.median(listOf(10L, 30L, 50L)))
        assertEquals(25L, CarrierQualityMath.median(listOf(10L, 20L, 30L, 40L)))
        assertEquals(0L, CarrierQualityMath.median(emptyList()))
    }

    @Test
    fun `la mediana de velocidades ignora las que faltan`() {
        assertEquals(50.0, CarrierQualityMath.medianDouble(listOf(10.0, 50.0, 90.0))!!, 0.001)
        assertNull(CarrierQualityMath.medianDouble(emptyList()))
    }

    @Test
    fun `las muestras se agrupan por operador y roaming`() {
        val groups = CarrierQualityMath.aggregate(
            listOf(
                sample("Movistar", latency = 40, down = 100.0, id = 1),
                sample("Movistar", latency = 60, down = 300.0, id = 2),
                sample("Movistar", roaming = true, latency = 200, id = 3),
                sample("Orange", latency = 80, id = 4),
            ),
        )

        assertEquals(3, groups.size)
        val movistar = groups.first { group -> group.operator == "Movistar" && !group.roaming }
        assertEquals(2, movistar.sampleCount)
        assertEquals(50L, movistar.medianLatencyMs)
        assertEquals(200.0, movistar.medianDownMbps!!, 0.001)
        assertNull(groups.first { group -> group.roaming }.medianDownMbps)
    }

    @Test
    fun `el historial se ordena del mejor al peor`() {
        val groups = CarrierQualityMath.aggregate(
            listOf(
                sample("Lento", latency = 250, loss = 10.0, id = 1),
                sample("Rapido", latency = 30, id = 2),
                sample("Medio", latency = 90, id = 3),
            ),
        )

        assertEquals(listOf("Rapido", "Medio", "Lento"), groups.map { group -> group.operator })
        assertEquals("Rapido", CarrierQualityMath.best(groups)?.operator)
    }

    @Test
    fun `el grupo guarda la fecha de la ultima muestra`() {
        val groups = CarrierQualityMath.aggregate(
            listOf(
                sample("Vodafone", latency = 40, at = 1_000L, id = 1),
                sample("Vodafone", latency = 50, at = 9_000L, id = 2),
            ),
        )

        assertEquals(9_000L, groups.first().lastAt)
    }

    @Test
    fun `la latencia y la velocidad se formatean`() {
        assertEquals("45 ms", CarrierQualityMath.formatLatency(45))
        assertEquals("—", CarrierQualityMath.formatLatency(null))
        assertEquals("12.50 Mbps", CarrierQualityMath.formatMbps(12.5))
        assertEquals("—", CarrierQualityMath.formatMbps(null))
    }
}
