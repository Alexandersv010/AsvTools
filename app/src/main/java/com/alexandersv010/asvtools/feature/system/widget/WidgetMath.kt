package com.alexandersv010.asvtools.feature.system.widget

import com.alexandersv010.asvtools.core.tools.ToolId

/**
 * Reglas del widget, sin Android.
 *
 * Aquí vive todo lo que se puede probar con JUnit: el tamaño en celdas, la
 * forma del widget, las herramientas que caben, los modos y el identificador
 * que llega desde un toque o desde el URI `asvtools://tool/<toolId>`.
 */

/** Máximo de herramientas en modo lista. */
const val MAX_WIDGET_TOOLS = 8

/** Mínimo de herramientas en modo lista. */
const val MIN_WIDGET_TOOLS = 2

/** Esquema y host del enlace directo a una herramienta. */
const val WIDGET_URI_PREFIX = "asvtools://tool/"

/** Ancho o alto mínimo para que quepa un nombre. */
const val MIN_LABEL_DP = 60

/** Mínimo de iconos en una franja de una sola celda de alto o de ancho. */
const val MIN_STRIP_SLOTS = 4

/** Una celda del escritorio mide unos 70 dp, menos 30 dp de margen. */
private const val CELL_DP = 70

/** Ancho de un icono con su separación en una franja. */
private const val STRIP_SLOT_DP = 56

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

/**
 * Forma del widget según el hueco real que da el lanzador.
 *
 * - [ICON]: una celda pequeña, un solo icono centrado y sin texto.
 * - [STRIP_ROW]: una franja de una celda de alto, solo iconos en fila.
 * - [STRIP_COLUMN]: una franja de una celda de ancho, solo iconos en columna.
 * - [GRID]: un bloque cuadrado, icono y nombre.
 */
enum class WidgetLayout {
    ICON,
    STRIP_ROW,
    STRIP_COLUMN,
    GRID,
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
 * Forma del widget a partir del ancho y alto reales de sus opciones.
 *
 * Si el hueco no da para un nombre (menos de [MIN_LABEL_DP] en un eje), no se
 * pinta texto: un icono solo o una franja de iconos.
 */
fun widgetLayout(minWidthDp: Int, minHeightDp: Int): WidgetLayout {
    val width = minWidthDp.coerceAtLeast(1)
    val height = minHeightDp.coerceAtLeast(1)
    return when {
        width < MIN_LABEL_DP && height < MIN_LABEL_DP -> WidgetLayout.ICON
        height < MIN_LABEL_DP -> WidgetLayout.STRIP_ROW
        width < MIN_LABEL_DP -> WidgetLayout.STRIP_COLUMN
        else -> WidgetLayout.GRID
    }
}

/**
 * Accesos que se pintan con este tamaño.
 *
 * 1x1 enseña uno; 2x2, cuatro; 4x4, los ocho del límite. El widget no hace
 * scroll: muestra lo que cabe y el resto se alcanza abriendo el hub.
 */
fun widgetSlotCount(columns: Int, rows: Int): Int =
    (widgetContentColumns(columns) * rows).coerceIn(1, MAX_WIDGET_TOOLS)

/**
 * Accesos de este tamaño, según su forma.
 *
 * Las franjas de una sola celda muestran al menos [MIN_STRIP_SLOTS] iconos y
 * crecen con el hueco hasta [MAX_WIDGET_TOOLS]. Los bloques usan
 * [widgetSlotCount].
 */
fun widgetStripSlots(minWidthDp: Int, minHeightDp: Int, layout: WidgetLayout): Int =
    when (layout) {
        WidgetLayout.ICON -> 1
        WidgetLayout.STRIP_ROW ->
            (minWidthDp.coerceAtLeast(1) / STRIP_SLOT_DP)
                .coerceIn(MIN_STRIP_SLOTS, MAX_WIDGET_TOOLS)
        WidgetLayout.STRIP_COLUMN ->
            (minHeightDp.coerceAtLeast(1) / STRIP_SLOT_DP)
                .coerceIn(MIN_STRIP_SLOTS, MAX_WIDGET_TOOLS)
        WidgetLayout.GRID ->
            widgetSlotCount(widgetColumns(minWidthDp), widgetRows(minHeightDp))
    }

/**
 * Rellena los huecos del widget sin dejar celdas vacías.
 *
 * Primero las herramientas configuradas del widget, después las favoritas del
 * hub en su orden y, si aún falta, las primeras herramientas del catálogo.
 */
fun fillWidgetTools(
    configured: List<ToolId>,
    favorites: List<ToolId>,
    slots: Int,
): List<ToolId> {
    val target = slots.coerceIn(1, MAX_WIDGET_TOOLS)
    val result = linkedSetOf<ToolId>()
    (configured + favorites + ToolId.entries).forEach { id ->
        if (result.size < target) result.add(id)
    }
    return result.toList()
}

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
