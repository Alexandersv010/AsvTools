package com.alexandersv010.asvtools.feature.system.history

import com.alexandersv010.asvtools.core.tools.ToolId
import java.time.Instant
import java.time.ZoneId
import java.text.Normalizer

/** Tipo visible de una entrada del historial global. */
enum class HistoryKind { NETWORK, CODES, NFC, ROUTES, MEASURES, SYSTEM }

/** Tabla de la que sale la entrada. */
enum class HistorySource {
    SCAN,
    KNOWN_DEVICE,
    QR_SCAN,
    QR_GENERATED,
    NFC,
    ROUTE,
    PRESSURE,
    SPEED_TEST,
    TOOL_HISTORY,
}

/** Una entrada ya lista para pintar y filtrar. */
data class HistoryEntry(
    val key: String,
    val kind: HistoryKind,
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val source: HistorySource,
    val sourceId: Long,
    val sourceKey: String? = null,
    val toolId: ToolId? = null,
)

/** Filtro de la pantalla: texto, tipo y fecha mínima. */
data class HistoryFilter(
    val query: String = "",
    val kind: HistoryKind? = null,
    val since: Long? = null,
)

/** Un grupo de entradas del mismo día. */
data class HistoryDayGroup(
    val epochDay: Long,
    val entries: List<HistoryEntry>,
)

/** Clave estable de las acciones sin tabla propia. */
enum class ToolHistoryKind(val storageKey: String) {
    CHARGING("CHARGING"),
    SCREEN_TEST("SCREEN_TEST"),
    DOCUMENT_SCAN("DOCUMENT_SCAN"),
    DOCUMENT_SHARE("DOCUMENT_SHARE"),
    DOCUMENT_DELETE("DOCUMENT_DELETE"),
}

/**
 * Normaliza el texto de búsqueda: minúsculas, sin acentos y sin espacios
 * sobrantes. Así «código» encuentra «codigo» y «Árbol» encuentra «arbol».
 */
fun normalizeSearch(text: String): String {
    val lowered = text.lowercase().trim()
    val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{M}+"), "")
}

/**
 * Aplica búsqueda, tipo y fecha, y devuelve las entradas de la más nueva a la
 * más antigua. La búsqueda mira el título y el subtítulo.
 */
fun filterHistory(
    entries: List<HistoryEntry>,
    filter: HistoryFilter,
): List<HistoryEntry> {
    val query = normalizeSearch(filter.query)
    return entries
        .asSequence()
        .filter { entry -> filter.kind == null || entry.kind == filter.kind }
        .filter { entry -> filter.since == null || entry.timestamp >= filter.since }
        .filter { entry ->
            if (query.isEmpty()) {
                true
            } else {
                normalizeSearch(entry.title).contains(query) ||
                    normalizeSearch(entry.subtitle).contains(query)
            }
        }
        .sortedByDescending { entry -> entry.timestamp }
        .toList()
}

/** Agrupa por día local, del más reciente al más antiguo. */
fun groupHistoryByDay(
    entries: List<HistoryEntry>,
    zone: ZoneId = ZoneId.systemDefault(),
): List<HistoryDayGroup> =
    entries
        .sortedByDescending { entry -> entry.timestamp }
        .groupBy { entry ->
            Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate().toEpochDay()
        }
        .toSortedMap(compareByDescending { day -> day })
        .map { (day, dayEntries) -> HistoryDayGroup(epochDay = day, entries = dayEntries) }
