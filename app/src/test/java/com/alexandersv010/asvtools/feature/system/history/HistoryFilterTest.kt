package com.alexandersv010.asvtools.feature.system.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** Búsqueda, filtros, orden y agrupación por día. */
class HistoryFilterTest {

    private fun entry(
        key: String,
        title: String,
        subtitle: String = "",
        kind: HistoryKind = HistoryKind.NETWORK,
        timestamp: Long = 0L,
    ) = HistoryEntry(
        key = key,
        kind = kind,
        title = title,
        subtitle = subtitle,
        timestamp = timestamp,
        source = HistorySource.SCAN,
        sourceId = 0L,
    )

    @Test
    fun `la búsqueda ignora mayúsculas y acentos`() {
        val entries = listOf(entry("1", "Código leído", "https://ejemplo.es"))
        val found = filterHistory(entries, HistoryFilter(query = "CODIGO"))
        assertEquals(1, found.size)
        assertEquals("codigo", normalizeSearch("  CÓDIGO "))
    }

    @Test
    fun `la búsqueda mira también el subtítulo`() {
        val entries = listOf(
            entry("1", "Escaneo de red", "8 dispositivos · Casa", HistoryKind.NETWORK),
            entry("2", "Ruta de la mañana"),
        )
        assertEquals(1, filterHistory(entries, HistoryFilter(query = "casa")).size)
        assertEquals(1, filterHistory(entries, HistoryFilter(query = "mañana")).size)
    }

    @Test
    fun `el filtro de tipo deja solo su categoría`() {
        val entries = listOf(
            entry("1", "Escaneo", kind = HistoryKind.NETWORK),
            entry("2", "QR", kind = HistoryKind.CODES),
            entry("3", "Ruta", kind = HistoryKind.ROUTES),
        )
        val codes = filterHistory(entries, HistoryFilter(kind = HistoryKind.CODES))
        assertEquals(listOf("QR"), codes.map { it.title })
        assertEquals(3, filterHistory(entries, HistoryFilter()).size)
    }

    @Test
    fun `el filtro de fecha descarta lo antiguo`() {
        val entries = listOf(
            entry("1", "Viejo", timestamp = 1_000L),
            entry("2", "Nuevo", timestamp = 100_000L),
        )
        val filtered = filterHistory(entries, HistoryFilter(since = 50_000L))
        assertEquals(listOf("Nuevo"), filtered.map { it.title })
    }

    @Test
    fun `las entradas salen de la más nueva a la más antigua`() {
        val entries = listOf(
            entry("1", "Antigua", timestamp = 10L),
            entry("2", "Nueva", timestamp = 30L),
            entry("3", "Media", timestamp = 20L),
        )
        assertEquals(
            listOf("Nueva", "Media", "Antigua"),
            filterHistory(entries, HistoryFilter()).map { it.title },
        )
    }

    @Test
    fun `se agrupa por día local`() {
        val day = 24L * 60L * 60L * 1_000L
        val entries = listOf(
            entry("1", "Hoy", timestamp = day * 20_000L),
            entry("2", "Ayer", timestamp = day * 19_999L),
        )
        val groups = groupHistoryByDay(entries, ZoneId.of("UTC"))
        assertEquals(2, groups.size)
        assertTrue(groups.first().epochDay > groups.last().epochDay)
        assertEquals("Hoy", groups.first().entries.first().title)
    }

    @Test
    fun `los grupos vacíos no existen`() {
        assertTrue(groupHistoryByDay(emptyList()).isEmpty())
    }

    @Test
    fun `la búsqueda sin resultados devuelve lista vacía`() {
        val entries = listOf(entry("1", "Escaneo de red"))
        assertTrue(filterHistory(entries, HistoryFilter(query = "zzz")).isEmpty())
    }
}
