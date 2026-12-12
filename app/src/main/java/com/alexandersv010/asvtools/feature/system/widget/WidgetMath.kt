package com.alexandersv010.asvtools.feature.system.widget

import com.alexandersv010.asvtools.core.tools.ToolId

/**
 * Reglas del widget, sin Android.
 *
 * Aquí vive todo lo que se puede probar con JUnit: el tamaño en celdas, las
 * herramientas que caben, los modos y el identificador que llega desde un
 * toque o desde el URI `asvtools://tool/<toolId>`.
 */

/** Máximo de herramientas en modo lista. */
const val MAX_WIDGET_TOOLS = 8

/** Mínimo de herramientas en modo lista. */
const val MIN_WIDGET_TOOLS = 2

/** Esquema y host del enlace directo a una herramienta. */
const val WIDGET_URI_PREFIX = "asvtools://tool/"

/** Una celda del escritorio mide unos 70 dp, menos 30 dp de margen. */
private const val CELL_DP = 70

/** Modo del widget: una herramienta grande o una lista de accesos. */
enum class WidgetMode {
    SINGLE,
    LIST,
    ;

    companion object {
        /** Modo guardado; si el valor no existe o no se entiende, lista. */
        fun from(raw: String?): WidgetMode =
            entries.firstOrNull { mode -> mode.name == raw } ?: LIST
    }
}

/** Columnas visibles según el ancho del widget, de 1 a 4. */
fun widgetColumns(minWidthDp: Int): Int =
    ((minWidthDp.coerceAtLeast(1) + 30) / CELL_DP).coerceIn(1, 4)

/** Filas visibles según el alto del widget, de 1 a 4. */
fun widgetRows(minHeightDp: Int): Int =
    ((minHeightDp.coerceAtLeast(1) + 30) / CELL_DP).coerceIn(1, 4)

/** Columnas de contenido: dos en cuanto hay ancho para dos. */
fun widgetContentColumns(columns: Int): Int = if (columns >= 2) 2 else 1

/**
 * Accesos que se pintan con este tamaño.
 *
 * 1x1 enseña uno; 2x2, cuatro; 4x4, los ocho del límite. El widget no hace
 * scroll: muestra lo que cabe y el resto se alcanza abriendo el hub.
 */
fun widgetSlotCount(columns: Int, rows: Int): Int =
    (widgetContentColumns(columns) * rows).coerceIn(1, MAX_WIDGET_TOOLS)

/** Recorta la selección a lo que admite cada modo. */
fun limitWidgetTools(mode: WidgetMode, ids: List<ToolId>): List<ToolId> {
    val unique = ids.distinct()
    return when (mode) {
        WidgetMode.SINGLE -> unique.take(1)
        WidgetMode.LIST -> unique.take(MAX_WIDGET_TOOLS)
    }
}

/** Herramientas válidas de una lista guardada, en orden y sin repetir. */
fun parseWidgetToolIds(raw: String?): List<ToolId> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(',')
        .mapNotNull { name -> ToolId.entries.firstOrNull { id -> id.name == name.trim() } }
        .distinct()
        .take(MAX_WIDGET_TOOLS)
}

/** Texto con el que se guardan las herramientas elegidas. */
fun serializeWidgetToolIds(ids: List<ToolId>): String =
    limitWidgetTools(WidgetMode.LIST, ids).joinToString(",") { id -> id.name }

/** URI público que abre una herramienta. */
fun widgetToolUri(id: ToolId): String = WIDGET_URI_PREFIX + id.name

/** Identificador pedido por un toque o un URI; null si no es válido. */
fun parseWidgetToolTarget(raw: String?): ToolId? {
    if (raw.isNullOrBlank()) return null
    val name = raw.trim()
        .removePrefix(WIDGET_URI_PREFIX)
        .substringBefore('?')
        .trim('/')
    return ToolId.entries.firstOrNull { id -> id.name == name }
}

/**
 * Herramienta pedida desde un intent o un URI.
 *
 * Un identificador desconocido devuelve null: quien navega vuelve al hub.
 */
fun widgetToolFromRaw(raw: String?): ToolId? = parseWidgetToolTarget(raw)
