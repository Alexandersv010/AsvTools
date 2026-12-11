package com.alexandersv010.asvtools.core.tools

/**
 * Orden de las secciones del hub.
 *
 * Lógica pura y sin Android: el orden por defecto es el del registro, y lo
 * guardado se sanea siempre contra las secciones que existen. Una sección
 * nueva (o desconocida) no rompe nada: se añade al final, en su orden natural.
 */
object HubOrder {

    /** Orden de fábrica, el mismo del registro de secciones. */
    fun defaultOrder(): List<ToolId> = ToolRegistry.tools.map { tool -> tool.id }

    /**
     * Convierte nombres guardados en un orden válido y completo.
     *
     * - Ignora nombres que no existen.
     * - Quita duplicados (se queda la primera aparición).
     * - Añade al final las secciones que falten, en su orden por defecto.
     */
    fun sanitize(
        stored: Collection<String>,
        available: List<ToolId> = defaultOrder(),
    ): List<ToolId> {
        val seen = mutableSetOf<ToolId>()
        val result = mutableListOf<ToolId>()
        stored.forEach { name ->
            val id = available.firstOrNull { tool -> tool.name == name } ?: return@forEach
            if (seen.add(id)) result += id
        }
        available.forEach { id ->
            if (seen.add(id)) result += id
        }
        return result
    }

    /** Igual que [sanitize], pero desde el texto guardado (ids separados por comas). */
    fun parse(
        stored: String?,
        available: List<ToolId> = defaultOrder(),
    ): List<ToolId> = sanitize(
        stored = stored
            ?.split(',')
            ?.map { name -> name.trim() }
            ?.filter { name -> name.isNotEmpty() }
            .orEmpty(),
        available = available,
    )

    /** Texto estable para DataStore. */
    fun serialize(order: List<ToolId>): String = order.joinToString(separator = ",") { it.name }

    /** Mueve una sección una posición arriba (offset -1) o abajo (+1). */
    fun move(order: List<ToolId>, id: ToolId, offset: Int): List<ToolId> {
        val from = order.indexOf(id)
        if (from < 0) return order
        val to = (from + offset).coerceIn(0, order.lastIndex)
        if (to == from) return order
        return order.toMutableList().apply {
            add(to, removeAt(from))
        }
    }
}
