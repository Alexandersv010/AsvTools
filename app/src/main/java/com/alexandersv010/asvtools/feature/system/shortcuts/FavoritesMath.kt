package com.alexandersv010.asvtools.feature.system.shortcuts

import com.alexandersv010.asvtools.core.tools.ToolId

/** Máximo de atajos dinámicos que publica la app. */
const val MAX_DYNAMIC_SHORTCUTS = 4

/** Orden estable de las herramientas, sin depender de la UI. */
private val toolOrder: List<ToolId> = ToolId.entries

/**
 * Convierte los nombres guardados en el DataStore en identificadores válidos.
 *
 * Ignora nombres desconocidos o repetidos y devuelve el orden del hub, para
 * que la estrella, los atajos y el widget coincidan siempre.
 */
fun parseFavoriteIds(raw: Collection<String>): List<ToolId> {
    val selected = raw.mapNotNull { name ->
        toolOrder.firstOrNull { tool -> tool.name == name }
    }.toSet()
    return toolOrder.filter { tool -> tool in selected }
}

/** Añade o quita una favorita conservando el orden del hub. */
fun toggledFavorites(current: List<ToolId>, id: ToolId): List<ToolId> {
    val next = if (id in current) current - id else current + id
    return toolOrder.filter { tool -> tool in next }
}

/** Favoritas que caben como atajos dinámicos (las cuatro primeras). */
fun shortcutFavorites(favorites: List<ToolId>): List<ToolId> =
    favorites.take(MAX_DYNAMIC_SHORTCUTS)

/** Favoritas que caben en el widget (las cuatro primeras). */
fun widgetFavorites(favorites: List<ToolId>): List<ToolId> =
    favorites.take(MAX_DYNAMIC_SHORTCUTS)
