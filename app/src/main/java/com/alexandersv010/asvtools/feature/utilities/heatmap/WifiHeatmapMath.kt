package com.alexandersv010.asvtools.feature.utilities.heatmap

/** Un punto medido del mapa de calor. */
data class HeatPoint(
    val id: Long,
    val label: String,
    val cellX: Int,
    val cellY: Int,
    val rssiDbm: Int,
    val measuredAt: Long,
)

/** Calidad de la señal, con los mismos cortes que el resto de la app. */
enum class WifiSignalLevel {
    GOOD,
    FAIR,
    POOR,
    VERY_POOR,
}

/**
 * Lógica pura del mapa de calor WiFi.
 *
 * La cuadrícula no es un plano: solo sirve para colocar los puntos. Todo se
 * calcula en el móvil y se puede probar sin emulador.
 */
object WifiHeatmapMath {

    const val COLUMNS = 5
    const val ROWS = 7
    const val MIN_RSSI = -100
    const val MAX_RSSI = -30

    /** Señal de -60 dBm o mejor es buena; por debajo de -70 se avisa. */
    fun levelFor(rssiDbm: Int): WifiSignalLevel = when {
        rssiDbm >= -60 -> WifiSignalLevel.GOOD
        rssiDbm >= -70 -> WifiSignalLevel.FAIR
        rssiDbm >= -80 -> WifiSignalLevel.POOR
        else -> WifiSignalLevel.VERY_POOR
    }

    /** Media de los puntos, o null si todavía no hay ninguno. */
    fun average(points: List<HeatPoint>): Int? =
        if (points.isEmpty()) null else points.sumOf { point -> point.rssiDbm } / points.size

    /** Zonas flojas (peor de -70 dBm), de la peor a la mejor. */
    fun weakPoints(points: List<HeatPoint>): List<HeatPoint> = points
        .filter { point -> point.rssiDbm < -70 }
        .sortedWith(compareBy<HeatPoint> { point -> point.rssiDbm }.thenBy { point -> point.label })

    /** Celdas válidas de la cuadrícula. */
    fun isValidCell(cellX: Int, cellY: Int): Boolean =
        cellX in 0 until COLUMNS && cellY in 0 until ROWS

    /** Punto que ya ocupa una celda, si lo hay. */
    fun pointAt(points: List<HeatPoint>, cellX: Int, cellY: Int): HeatPoint? =
        points.lastOrNull { point -> point.cellX == cellX && point.cellY == cellY }

    /** Nombre corto y estable para un punto; vacío pasa a «Punto». */
    fun cleanLabel(raw: String): String = raw.trim().ifEmpty { "Punto" }

    /** Limita una lectura a un rango creíble antes de guardarla. */
    fun clampRssi(rssiDbm: Int): Int = rssiDbm.coerceIn(MIN_RSSI, MAX_RSSI)

    /** Diferencia con el punto más fuerte, útil para el resumen. */
    fun spreadDbm(points: List<HeatPoint>): Int? {
        if (points.size < 2) return null
        val best = points.maxOf { point -> point.rssiDbm }
        val worst = points.minOf { point -> point.rssiDbm }
        return best - worst
    }
}
