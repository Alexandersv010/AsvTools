package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedScheduleMathTest {

    @Test
    fun `los atajos son 1 2 3 6 12 y 24 y vale cualquier hora de 1 a 24`() {
        assertEquals(listOf(1, 2, 3, 6, 12, 24), SpeedScheduleMath.INTERVAL_OPTIONS)
        assertTrue(SpeedScheduleMath.isValidInterval(6))
        assertTrue(SpeedScheduleMath.isValidInterval(5))
        assertTrue(SpeedScheduleMath.isValidInterval(24))
        assertFalse(SpeedScheduleMath.isValidInterval(25))
        assertFalse(SpeedScheduleMath.isValidInterval(0))
    }

    @Test
    fun `las horas libres se leen y se limitan a 1 24`() {
        assertEquals(5, SpeedScheduleMath.parseIntervalHours("5"))
        assertEquals(24, SpeedScheduleMath.parseIntervalHours(" 24 "))
        assertNull(SpeedScheduleMath.parseIntervalHours("0"))
        assertNull(SpeedScheduleMath.parseIntervalHours("25"))
        assertNull(SpeedScheduleMath.parseIntervalHours("abc"))
        assertNull(SpeedScheduleMath.parseIntervalHours(""))
    }

    @Test
    fun `la hora y el minuto se validan`() {
        assertTrue(SpeedScheduleMath.isValidHour(0))
        assertTrue(SpeedScheduleMath.isValidHour(23))
        assertFalse(SpeedScheduleMath.isValidHour(24))
        assertFalse(SpeedScheduleMath.isValidHour(-1))
        assertTrue(SpeedScheduleMath.isValidMinute(59))
        assertFalse(SpeedScheduleMath.isValidMinute(60))
    }

    @Test
    fun `los umbrales aceptan vacio y rechazan cero`() {
        assertTrue(SpeedScheduleMath.isValidDownload(null))
        assertTrue(SpeedScheduleMath.isValidDownload(50.0))
        assertFalse(SpeedScheduleMath.isValidDownload(0.0))
        assertFalse(SpeedScheduleMath.isValidDownload(20_000.0))
        assertTrue(SpeedScheduleMath.isValidUpload(null))
        assertFalse(SpeedScheduleMath.isValidUpload(-1.0))
        assertTrue(SpeedScheduleMath.isValidPing(null))
        assertFalse(SpeedScheduleMath.isValidPing(0L))
        assertFalse(SpeedScheduleMath.isValidPing(20_000L))
    }

    @Test
    fun `una programacion por intervalo valida`() {
        val validation = SpeedScheduleMath.validate(
            mode = ScheduleMode.INTERVAL,
            intervalHours = 6,
            hour = 0,
            minute = 0,
            thresholds = SpeedThresholds(),
        )
        assertEquals(ScheduleValidation.OK, validation)
    }

    @Test
    fun `un intervalo raro no vale`() {
        val validation = SpeedScheduleMath.validate(
            mode = ScheduleMode.INTERVAL,
            intervalHours = 25,
            hour = 0,
            minute = 0,
            thresholds = SpeedThresholds(),
        )
        assertEquals(ScheduleValidation.INTERVAL, validation)
    }

    @Test
    fun `una hora fuera de rango no vale`() {
        val validation = SpeedScheduleMath.validate(
            mode = ScheduleMode.ONCE,
            intervalHours = 1,
            hour = 25,
            minute = 10,
            thresholds = SpeedThresholds(),
        )
        assertEquals(ScheduleValidation.HOUR, validation)
    }

    @Test
    fun `los umbrales se validan en orden`() {
        assertEquals(
            ScheduleValidation.DOWNLOAD_THRESHOLD,
            SpeedScheduleMath.validate(
                ScheduleMode.ONCE, 1, 8, 0,
                SpeedThresholds(downloadMbps = 0.0, uploadMbps = 0.0),
            ),
        )
        assertEquals(
            ScheduleValidation.UPLOAD_THRESHOLD,
            SpeedScheduleMath.validate(
                ScheduleMode.ONCE, 1, 8, 0,
                SpeedThresholds(uploadMbps = 0.0, pingMs = 0L),
            ),
        )
        assertEquals(
            ScheduleValidation.PING_THRESHOLD,
            SpeedScheduleMath.validate(
                ScheduleMode.ONCE, 1, 8, 0,
                SpeedThresholds(pingMs = 0L),
            ),
        )
    }

    @Test
    fun `la proxima ejecucion de hoy suma la diferencia`() {
        val now = utc(2026, 1, 15, 8, 0)
        val delay = SpeedScheduleMath.nextRunDelayMillis(now, hour = 9, minute = 30)

        assertEquals(90 * 60 * 1000L, delay)
    }

    @Test
    fun `si la hora ya paso salta al dia siguiente`() {
        val now = utc(2026, 1, 15, 10, 0)
        val delay = SpeedScheduleMath.nextRunDelayMillis(now, hour = 9, minute = 0)

        assertEquals(23 * 60 * 60 * 1000L, delay)
    }

    @Test
    fun `a la misma hora salta al dia siguiente`() {
        val now = utc(2026, 1, 15, 9, 0)
        val delay = SpeedScheduleMath.nextRunDelayMillis(now, hour = 9, minute = 0)

        assertEquals(24 * 60 * 60 * 1000L, delay)
    }

    @Test
    fun `una descarga baja cruza el umbral`() {
        val breaches = SpeedScheduleMath.breaches(
            downloadMbps = 20.0,
            uploadMbps = 50.0,
            pingMs = 12,
            thresholds = SpeedThresholds(downloadMbps = 40.0),
        )

        assertEquals(1, breaches.size)
        assertTrue(breaches.first().message.contains("20.00"))
    }

    @Test
    fun `subida baja y ping alto cruzan a la vez`() {
        val breaches = SpeedScheduleMath.breaches(
            downloadMbps = 200.0,
            uploadMbps = 5.0,
            pingMs = 90,
            thresholds = SpeedThresholds(uploadMbps = 10.0, pingMs = 50),
        )

        assertEquals(2, breaches.size)
        assertTrue(breaches.last().message.contains("Ping alto"))
    }

    @Test
    fun `sin umbrales no hay aviso`() {
        val breaches = SpeedScheduleMath.breaches(10.0, 5.0, 100, SpeedThresholds())
        assertTrue(breaches.isEmpty())
        assertNull(SpeedScheduleMath.breachText(breaches))
        assertEquals(
            "Ping alto: 90 ms (máximo 50)",
            SpeedScheduleMath.breachText(
                SpeedScheduleMath.breaches(1.0, 1.0, 90, SpeedThresholds(pingMs = 50)),
            ),
        )
    }

    @Test
    fun `el resumen y el maximo de la grafica`() {
        assertEquals(
            "Cada 6 h",
            SpeedScheduleMath.describe(ScheduleMode.INTERVAL, 6, 0, 0),
        )
        assertEquals(
            "Una vez a las 09:05",
            SpeedScheduleMath.describe(ScheduleMode.ONCE, 1, 9, 5),
        )
        assertEquals(120.0, SpeedScheduleMath.chartMaximum(listOf(10.0, 120.0, 30.0)), 0.001)
        assertEquals(1.0, SpeedScheduleMath.chartMaximum(emptyList()), 0.001)
    }

    private fun utc(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        calendar.clear()
        calendar.set(year, month - 1, day, hour, minute, 0)
        return calendar.timeInMillis
    }
}
