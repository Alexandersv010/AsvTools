package com.alexandersv010.asvtools.core.tools

/**
 * Favoritas de herramientas del hub.
 *
 * Se guardan como claves estables de [HubTool] en orden de llegada (la más
 * antigua primero). Caben cuatro; al marcar una quinta se sustituye la más
 * antigua para que nunca haya que borrar nada a mano.
 */
object HubFavoritesMath {

    /** Tope de herramientas favoritas en la fila del hub. */
    const val MAX_FAVORITES = 4

    /** Texto guardado en DataStore a partir de las claves. */
    fun serialize(keys: List<String>): String = keys.joinToString(separator = ",")

    /**
     * Lee las claves guardadas: ignora desconocidas y repetidas y conserva el
     * orden. Si hay más de [max], se quedan las más recientes.
     */
    fun parse(
        raw: String?,
        available: Collection<String>,
        max: Int = MAX_FAVORITES,
    ): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val allowed = available.toSet()
        val parsed = raw.split(',')
            .map { key -> key.trim() }
            .filter { key -> key.isNotEmpty() && key in allowed }
            .distinct()
        return if (parsed.size > max) parsed.takeLast(max) else parsed
    }

    /** Marca o desmarca una clave; al llegar a [max] sale la más antigua. */
    fun toggle(
        current: List<String>,
        key: String,
        max: Int = MAX_FAVORITES,
    ): List<String> {
        if (key in current) return current - key
        val next = if (current.size >= max) {
            current.drop(current.size - max + 1) + key
        } else {
            current + key
        }
        return next
    }
}
