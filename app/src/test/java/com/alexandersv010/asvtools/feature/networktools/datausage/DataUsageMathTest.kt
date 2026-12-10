package com.alexandersv010.asvtools.feature.networktools.datausage

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataUsageMathTest {

    private val zone = ZoneId.of("Europe/Madrid")

    private fun app(
        label: String,
        mobile: Long = 0L,
        wifi: Long = 0L,
    ) = AppUsage(
        packageName = label.lowercase(),
        label = label,
        mobileBytes = mobile,
        wifiBytes = wifi,
    )

    @Test
    fun `los bytes pequenos no llevan decimales`() {
        assertEquals("0 B", DataUsageMath.formatBytes(0L))
        assertEquals("512 B", DataUsageMath.formatBytes(512L))
    }

    @Test
    fun `los kilobytes usan coma decimal`() {
        assertEquals("1,5 kB", DataUsageMath.formatBytes(1_536L))
    }

    @Test
    fun `los megabytes y gigabytes cambian de unidad`() {
        assertEquals("2,0 MB", DataUsageMath.formatBytes(2L * 1024L * 1024L))
        assertEquals("1,5 GB", DataUsageMath.formatBytes(1_610_612_736L))
    }

    @Test
    fun `un valor negativo se muestra como cero`() {
        assertEquals("0 B", DataUsageMath.formatBytes(-5L))
    }

    @Test
    fun `el porcentaje se calcula sobre el total`() {
        assertEquals(50f, DataUsageMath.percentOf(50L, 100L), 0.01f)
        assertEquals(25f, DataUsageMath.percentOf(1L, 4L), 0.01f)
    }

    @Test
    fun `sin total el porcentaje es cero`() {
        assertEquals(0f, DataUsageMath.percentOf(10L, 0L), 0f)
    }

    @Test
    fun `la barra se escala con la app que mas consume`() {
        assertEquals(0.5f, DataUsageMath.barFraction(50L, 100L), 0.001f)
        assertEquals(1f, DataUsageMath.barFraction(200L, 100L), 0.001f)
        assertEquals(0f, DataUsageMath.barFraction(10L, 0L), 0f)
    }

    @Test
    fun `los totales suman movil y wifi por separado`() {
        val totals = DataUsageMath.totals(
            listOf(
                app("uno", mobile = 100L, wifi = 10L),
                app("dos", mobile = 50L, wifi = 40L),
            ),
        )

        assertEquals(150L, totals.mobileBytes)
        assertEquals(50L, totals.wifiBytes)
        assertEquals(200L, totals.totalBytes)
    }

    @Test
    fun `la lista se ordena por consumo total`() {
        val sorted = DataUsageMath.sortByUsage(
            listOf(
                app("poco", mobile = 10L),
                app("mucho", wifi = 1_000L),
                app("medio", mobile = 500L),
            ),
        )

        assertEquals(listOf("mucho", "medio", "poco"), sorted.map { item -> item.label })
    }

    @Test
    fun `el periodo de hoy empieza a medianoche`() {
        val now = LocalDate.of(2026, 12, 9)
            .atTime(15, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val range = DataUsageMath.rangeFor(UsagePeriod.TODAY, now, zone)

        assertEquals(LocalDate.of(2026, 12, 9).atStartOfDay(zone).toInstant().toEpochMilli(), range!!.startMillis)
        assertEquals(now, range.endMillis)
    }

    @Test
    fun `el periodo de ayer acaba al empezar hoy`() {
        val now = LocalDate.of(2026, 12, 9)
            .atTime(9, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val range = DataUsageMath.rangeFor(UsagePeriod.YESTERDAY, now, zone)!!

        assertEquals(LocalDate.of(2026, 12, 8).atStartOfDay(zone).toInstant().toEpochMilli(), range.startMillis)
        assertEquals(LocalDate.of(2026, 12, 9).atStartOfDay(zone).toInstant().toEpochMilli(), range.endMillis)
    }

    @Test
    fun `la semana empieza el lunes`() {
        // Miércoles 9 de diciembre de 2026.
        val now = LocalDate.of(2026, 12, 9)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val range = DataUsageMath.rangeFor(UsagePeriod.WEEK, now, zone)!!

        assertEquals(LocalDate.of(2026, 12, 7).atStartOfDay(zone).toInstant().toEpochMilli(), range.startMillis)
    }

    @Test
    fun `el mes empieza el dia uno`() {
        val now = LocalDate.of(2026, 12, 9)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val range = DataUsageMath.rangeFor(UsagePeriod.MONTH, now, zone)!!

        assertEquals(LocalDate.of(2026, 12, 1).atStartOfDay(zone).toInstant().toEpochMilli(), range.startMillis)
    }

    @Test
    fun `el rango propio incluye el ultimo dia completo`() {
        val now = LocalDate.of(2026, 12, 9)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val range = DataUsageMath.rangeFor(
            period = UsagePeriod.CUSTOM,
            now = now,
            zone = zone,
            customStart = LocalDate.of(2026, 12, 1),
            customEnd = LocalDate.of(2026, 12, 3),
        )!!

        assertEquals(LocalDate.of(2026, 12, 1).atStartOfDay(zone).toInstant().toEpochMilli(), range.startMillis)
        assertEquals(LocalDate.of(2026, 12, 4).atStartOfDay(zone).toInstant().toEpochMilli(), range.endMillis)
    }

    @Test
    fun `un rango con el fin antes del inicio no es valido`() {
        val now = System.currentTimeMillis()

        assertNull(
            DataUsageMath.rangeFor(
                period = UsagePeriod.CUSTOM,
                now = now,
                zone = zone,
                customStart = LocalDate.of(2026, 12, 9),
                customEnd = LocalDate.of(2026, 12, 1),
            ),
        )
        assertNull(DataUsageMath.rangeFor(UsagePeriod.CUSTOM, now, zone))
    }

    @Test
    fun `el rango propio valido cubre al menos un dia`() {
        val range = DataUsageMath.rangeFor(
            period = UsagePeriod.CUSTOM,
            now = System.currentTimeMillis(),
            zone = zone,
            customStart = LocalDate.of(2026, 12, 9),
            customEnd = LocalDate.of(2026, 12, 9),
        )

        assertTrue(range!!.isValid)
        assertEquals(24 * 60 * 60 * 1000L, range.endMillis - range.startMillis)
    }
}
