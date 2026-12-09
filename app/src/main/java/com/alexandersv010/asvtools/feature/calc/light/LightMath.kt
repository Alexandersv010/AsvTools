package com.alexandersv010.asvtools.feature.calc.light

import com.alexandersv010.asvtools.feature.calc.formatNumber
import kotlin.math.log10
import kotlin.math.max

/**
 * Lógica pura del medidor de luz.
 *
 * El sensor entrega lux ya corregidos por el fabricante, así que aquí solo se
 * clasifican por tramos, se prepara la escala logarítmica de la gráfica y se
 * recorta la ventana de 30 segundos.
 */

const val LIGHT_WINDOW_MS = 30_000L
const val LIGHT_SAMPLE_INTERVAL_MS = 100L
const val LIGHT_CHART_MAX_LUX = 100_000.0

enum class LuxBand { NIGHT, INDOOR, OFFICE, OVERCAST, DIRECT_SUN }

data class LightSample(
    val lux: Double,
    val elapsedMs: Long,
)

/**
 * Tramos orientativos: penumbra, interior, oficina, cielo nublado y sol.
 * Los límites siguen las referencias habituales de iluminación.
 */
fun luxBand(lux: Double): LuxBand = when {
    lux < 10.0 -> LuxBand.NIGHT
    lux < 500.0 -> LuxBand.INDOOR
    lux < 1_000.0 -> LuxBand.OFFICE
    lux < 10_000.0 -> LuxBand.OVERCAST
    else -> LuxBand.DIRECT_SUN
}

/** Altura en la gráfica con escala logarítmica de 1 a 100.000 lux. */
fun luxChartFraction(lux: Double): Float {
    val safe = max(lux, 1.0)
    return (log10(safe) / log10(LIGHT_CHART_MAX_LUX)).coerceIn(0.0, 1.0).toFloat()
}

/** Lux con decimales solo en valores pequeños; coma decimal española. */
fun formatLux(lux: Double): String {
    if (!lux.isFinite()) return "—"
    return formatNumber(lux, if (lux < 10.0) 1 else 0)
}

/** Conserva las muestras de la ventana que termina en [nowMs]. */
fun trimLightSamples(
    samples: List<LightSample>,
    nowMs: Long,
    windowMs: Long = LIGHT_WINDOW_MS,
): List<LightSample> {
    val oldest = nowMs - windowMs
    return samples.filter { sample -> sample.elapsedMs >= oldest }
}
