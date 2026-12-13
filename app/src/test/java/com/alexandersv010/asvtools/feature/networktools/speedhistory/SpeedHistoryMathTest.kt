package com.alexandersv010.asvtools.feature.networktools.speedhistory

import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de las medias, el filtro por red, los días y la comparación. */
class SpeedHistoryMathTest {

    private val zone = ZoneId.of("UTC")
    private val now = ZonedDateTime.of(2026, 12, 13, 12, 0, 0, 0, zone)
        .toInstant()
        .toEpochMilli()

    private fun test(
        id: Long,
        daysAgo: Long,
        network: String = "Casa",
        download: Double = 100.0,
        upload: Double = 20.0,
        ping: Long = 10,
        mobile: Boolean = false,
    ): SpeedTestRecordEntity = SpeedTestRecordEntity(
        id = id,
        timestamp = now - daysAgo * DAY_MS,
        network = network,
        downloadMbps = download,
        uploadMbps = upload,
        pingMs = ping,
        jitterMs = 2,
        serverName = "Servidor",
        serverHost = "speed.example.com",
        isMobile = mobile,
    )

    @Test
    fun `la media de la semana ignora los tests viejos`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, download = 100.0, upload = 20.0, ping = 10),
            test(id = 2, daysAgo = 2, download = 200.0, upload = 40.0, ping = 20),
            test(id = 3, daysAgo = 10, download = 900.0, upload = 90.0, ping = 90),
        )

        val week = SpeedHistoryMath.weekAverage(tests, now)

        assertEquals(2, week.count)
        assertEquals(150.0, week.downloadMbps!!, 0.001)
        assertEquals(30.0, week.uploadMbps!!, 0.001)
        assertEquals(15.0, week.pingMs!!, 0.001)
    }

    @Test
    fun `la media del mes incluye hasta treinta dias`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, download = 100.0),
            test(id = 2, daysAgo = 29, download = 300.0),
            test(id = 3, daysAgo = 40, download = 900.0),
        )

        val month = SpeedHistoryMath.monthAverage(tests, now)

        assertEquals(2, month.count)
        assertEquals(200.0, month.downloadMbps!!, 0.001)
    }

    @Test
    fun `una subida cero no baja la media`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, upload = 0.0),
            test(id = 2, daysAgo = 2, upload = 30.0),
        )

        val week = SpeedHistoryMath.weekAverage(tests, now)

        assertEquals(30.0, week.uploadMbps!!, 0.001)
    }

    @Test
    fun `sin tests la media no inventa cifras`() {
        val week = SpeedHistoryMath.weekAverage(emptyList(), now)

        assertFalse(week.hasData)
        assertNull(week.downloadMbps)
        assertNull(week.uploadMbps)
        assertNull(week.pingMs)
    }

    @Test
    fun `el filtro por red deja solo esa red`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, network = "Casa"),
            test(id = 2, daysAgo = 2, network = "Oficina"),
        )

        val filtered = SpeedHistoryMath.filterByNetwork(tests, "Oficina")

        assertEquals(1, filtered.size)
        assertEquals(2, filtered.first().id)
        assertEquals(2, SpeedHistoryMath.filterByNetwork(tests, null).size)
    }

    @Test
    fun `las redes salen sin repetir y ordenadas`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, network = "Oficina"),
            test(id = 2, daysAgo = 2, network = "Casa"),
            test(id = 3, daysAgo = 3, network = "Oficina"),
        )

        assertEquals(listOf("Casa", "Oficina"), SpeedHistoryMath.networks(tests))
    }

    @Test
    fun `agrupa por dia del mas reciente al mas antiguo`() {
        val tests = listOf(
            test(id = 1, daysAgo = 0),
            test(id = 2, daysAgo = 1),
            test(id = 3, daysAgo = 1),
        )

        val days = SpeedHistoryMath.groupByDay(tests, zone)

        assertEquals(2, days.size)
        assertEquals(LocalDate.of(2026, 12, 13), days[0].date)
        assertEquals(1, days[0].tests.size)
        assertEquals(LocalDate.of(2026, 12, 12), days[1].date)
        assertEquals(2, days[1].tests.size)
    }

    @Test
    fun `mejor y peor se eligen por descarga`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, download = 120.0),
            test(id = 2, daysAgo = 2, download = 30.0),
            test(id = 3, daysAgo = 3, download = 80.0),
        )

        val comparison = SpeedHistoryMath.comparison(tests)

        assertNotNull(comparison)
        assertEquals(1, comparison!!.best.id)
        assertEquals(2, comparison.worst.id)
        assertEquals(90.0, comparison.spreadMbps, 0.001)
    }

    @Test
    fun `sin tests no hay comparacion`() {
        assertNull(SpeedHistoryMath.comparison(emptyList()))
    }

    @Test
    fun `la grafica va del mas antiguo al mas reciente`() {
        val tests = listOf(
            test(id = 1, daysAgo = 1, download = 100.0),
            test(id = 2, daysAgo = 3, download = 50.0),
        )

        val chart = SpeedHistoryMath.chartPoints(tests)

        assertEquals(2, chart.size)
        assertEquals(50.0, chart[0].downloadMbps, 0.001)
        assertEquals(100.0, chart[1].downloadMbps, 0.001)
    }

    @Test
    fun `el csv escribe la red y los datos moviles`() {
        val tests = listOf(test(id = 7, daysAgo = 1, network = "Casa", mobile = true))

        val rows = SpeedHistoryCsv.rows(tests)

        assertEquals(1, rows.size)
        assertEquals("7", rows[0][0])
        assertEquals("Casa", rows[0][2])
        assertEquals("si", rows[0].last())
        assertTrue(SpeedHistoryCsv.header.contains("red"))
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
