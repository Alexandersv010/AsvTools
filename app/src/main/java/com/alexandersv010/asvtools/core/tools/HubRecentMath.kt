package com.alexandersv010.asvtools.core.tools

/** Entrada mínima del historial para elegir las recientes del hub. */
data class HubRecentSource(
    val title: String,
    val sectionName: String,
)

/**
 * Recientes del hub a partir de `tool_history`.
 *
 * Lógica pura: descarta lo que no pertenece a una sección conocida, quita
 * títulos repetidos y deja como mucho [limit] elementos, en el mismo orden
 * del historial (lo más reciente primero).
 */
object HubRecentMath {

    const val MAX_RECENT = 3

    fun pick(
        entries: List<HubRecentSource>,
        validSections: Set<String>,
        limit: Int = MAX_RECENT,
    ): List<HubRecentSource> = entries.asSequence()
        .filter { entry -> entry.sectionName in validSections && entry.title.isNotBlank() }
        .distinctBy { entry -> entry.title }
        .take(limit)
        .toList()
}
