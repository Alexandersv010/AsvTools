package com.alexandersv010.asvtools.feature.calc

import kotlin.math.max
import kotlin.math.min

/** Resumen de una serie de medidas; vacío hasta la primera muestra. */
data class StatsSnapshot(
    val minimum: Double? = null,
    val mean: Double? = null,
    val maximum: Double? = null,
    val peak: Double? = null,
    val count: Int = 0,
) {
    val isEmpty: Boolean get() = count == 0
}

/**
 * Acumulador de estadísticas para las medidas en vivo.
 *
 * Guarda mínimo, media, máximo y pico. El pico puede ser distinto de la media
 * (en el sonómetro es el nivel más alto de una muestra dentro del bloque).
 * [reset] lo deja como recién creado, sin tocar la pantalla.
 */
class MeasurementStats {

    private var count = 0
    private var sum = 0.0
    private var minimum = Double.MAX_VALUE
    private var maximum = -Double.MAX_VALUE
    private var peak = -Double.MAX_VALUE

    fun add(value: Double, peakValue: Double = value) {
        if (!value.isFinite()) return
        count += 1
        sum += value
        minimum = min(minimum, value)
        maximum = max(maximum, value)
        val safePeak = if (peakValue.isFinite()) peakValue else value
        peak = max(peak, safePeak)
    }

    fun snapshot(): StatsSnapshot {
        if (count == 0) return StatsSnapshot()
        return StatsSnapshot(
            minimum = minimum,
            mean = sum / count,
            maximum = maximum,
            peak = peak,
            count = count,
        )
    }

    fun reset() {
        count = 0
        sum = 0.0
        minimum = Double.MAX_VALUE
        maximum = -Double.MAX_VALUE
        peak = -Double.MAX_VALUE
    }
}
