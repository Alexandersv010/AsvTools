package com.alexandersv010.asvtools.core.tools

/** Herramienta abierta recientemente, con el instante de su última apertura. */
data class RecentTool(
    val key: String,
    val openedAt: Long,
)

/**
 * «Sigue donde lo dejaste»: hasta tres últimas herramientas abiertas.
 *
 * Lógica pura y persistente: se guarda como líneas `clave|instante`. Al leer se
 * descartan claves desconocidas o fechas inválidas, se quitan repetidas y se
 * deja primero la más reciente.
 */
object HubRecentToolsMath {

    const val MAX_RECENT = 3

    fun parse(raw: String?, validKeys: Collection<String>): List<RecentTool> = raw
        .orEmpty()
        .lineSequence()
        .mapNotNull { line ->
            val separator = line.lastIndexOf('|')
            if (separator <= 0 || separator >= line.lastIndex) return@mapNotNull null
            val key = line.substring(0, separator)
            val openedAt = line.substring(separator + 1).toLongOrNull() ?: return@mapNotNull null
            if (key !in validKeys || openedAt <= 0L) null else RecentTool(key, openedAt)
        }
        .sortedByDescending { entry -> entry.openedAt }
        .distinctBy { entry -> entry.key }
        .take(MAX_RECENT)
        .toList()

    fun record(
        current: List<RecentTool>,
        key: String,
        openedAt: Long,
        validKeys: Collection<String>,
    ): List<RecentTool> {
        if (key !in validKeys || openedAt <= 0L) return current.take(MAX_RECENT)
        return (listOf(RecentTool(key, openedAt)) + current.filter { entry ->
            entry.key != key && entry.key in validKeys
        }).take(MAX_RECENT)
    }

    fun serialize(entries: List<RecentTool>): String = entries
        .take(MAX_RECENT)
        .joinToString(separator = "\n") { entry -> "${entry.key}|${entry.openedAt}" }
}
