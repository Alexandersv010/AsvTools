package com.alexandersv010.asvtools.feature.images

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nombres de las copias: prefijo, fecha, hora y extensión. */
class ImageFileNamesTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun timestamp(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
    ): Long = GregorianCalendar(utc).apply {
        clear()
        set(year, month - 1, day, hour, minute, second)
    }.timeInMillis

    @Test
    fun `la copia limpia usa el prefijo y la marca de tiempo`() {
        val millis = timestamp(2026, 12, 8, 14, 30, 5)

        assertEquals(
            "AsvTools-limpia-20261208-143005.jpg",
            ImageFileNames.cleanJpeg(timestamp = millis, timeZone = utc),
        )
    }

    @Test
    fun `la copia comprimida cambia prefijo y extensión`() {
        val millis = timestamp(2026, 1, 2, 3, 4, 5)

        assertEquals(
            "AsvTools-comprimida-20260102-030405.webp",
            ImageFileNames.compressed("webp", timestamp = millis, timeZone = utc),
        )
        assertEquals(
            "AsvTools-comprimida-20260102-030405.jpg",
            ImageFileNames.compressed("jpg", timestamp = millis, timeZone = utc),
        )
    }

    @Test
    fun `la extensión se normaliza`() {
        val millis = timestamp(2026, 6, 1, 0, 0, 0)

        assertEquals(
            "AsvTools-comprimida-20260601-000000.webp",
            ImageFileNames.compressed(".WEBP", timestamp = millis, timeZone = utc),
        )
    }

    @Test
    fun `cada segundo produce un nombre distinto`() {
        val first = ImageFileNames.withTimestamp(
            prefix = ImageFileNames.CLEAN_PREFIX,
            extension = "jpg",
            timestamp = timestamp(2026, 12, 8, 14, 30, 5),
            timeZone = utc,
        )
        val second = ImageFileNames.withTimestamp(
            prefix = ImageFileNames.CLEAN_PREFIX,
            extension = "jpg",
            timestamp = timestamp(2026, 12, 8, 14, 30, 6),
            timeZone = utc,
        )

        assertNotEquals(first, second)
        assertTrue(second.startsWith("AsvTools-limpia-"))
        assertTrue(second.endsWith(".jpg"))
        assertEquals("AsvTools-limpia-20261208-143006.jpg", second)
        assertFalse(second.contains(" "))
        assertEquals(second.lowercase(Locale.US).length, second.length)
    }
}
