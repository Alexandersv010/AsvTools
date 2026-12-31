package com.alexandersv010.asvtools.feature.sensors.metaldetector

import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/** Nivel de proximidad que muestra el detector. */
enum class MetalProximity {
    NONE,
    NEAR,
    VERY_NEAR,
}

/** Una muestra de la curva: momento y diferencia respecto a la referencia. */
data class MetalSample(
    val timestamp: Long,
    val deltaUt: Float,
)

/** Resultado de evaluar el aviso con un umbral. */
data class MetalAlertResult(
    val trigger: Boolean,
    val nextArmed: Boolean,
)

/**
 * Reglas puras del detector de metales: magnitud del campo, referencia,
 * niveles de proximidad, aviso con histéresis y recorte de la curva a 60 s.
 */
object MetalDetectorMath {

    const val DEFAULT_THRESHOLD_UT = 60.0
    const val MIN_THRESHOLD_UT = 5.0
    const val MAX_THRESHOLD_UT = 200.0
    const val THRESHOLD_STEP_UT = 5.0
    const val CURVE_SECONDS = 60
    const val CURVE_WINDOW_MS = CURVE_SECONDS * 1_000L
    private const val REARM_RATIO = 0.8

    /** Magnitud total del vector del magnetómetro en µT. */
    fun magnitude(x: Float, y: Float, z: Float): Double {
        val dx = x.toDouble()
        val dy = y.toDouble()
        val dz = z.toDouble()
        if (!dx.isFinite() || !dy.isFinite() || !dz.isFinite()) return 0.0
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    /** Diferencia positiva respecto a la referencia (puesta a cero). */
    fun delta(magnitudeUt: Double, referenceUt: Double?): Double {
        if (!magnitudeUt.isFinite()) return 0.0
        val base = referenceUt?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        return (magnitudeUt - base).coerceAtLeast(0.0)
    }

    fun thresholdFraction(thresholdUt: Double): Double =
        ((thresholdUt - MIN_THRESHOLD_UT) /
            (MAX_THRESHOLD_UT - MIN_THRESHOLD_UT)).coerceIn(0.0, 1.0)

    fun thresholdFromFraction(fraction: Float): Double {
        if (!fraction.isFinite()) return DEFAULT_THRESHOLD_UT
        val raw = MIN_THRESHOLD_UT +
            fraction.coerceIn(0f, 1f) * (MAX_THRESHOLD_UT - MIN_THRESHOLD_UT)
        val steps = ((raw - MIN_THRESHOLD_UT) / THRESHOLD_STEP_UT)
        val rounded = MIN_THRESHOLD_UT +
            kotlin.math.round(steps) * THRESHOLD_STEP_UT
        return rounded.coerceIn(MIN_THRESHOLD_UT, MAX_THRESHOLD_UT)
    }

    /** Nada / cerca / muy cerca según el umbral ajustable. */
    fun proximity(deltaUt: Double, thresholdUt: Double): MetalProximity = when {
        !deltaUt.isFinite() || thresholdUt <= 0.0 -> MetalProximity.NONE
        deltaUt >= thresholdUt * 2.0 -> MetalProximity.VERY_NEAR
        deltaUt >= thresholdUt -> MetalProximity.NEAR
        else -> MetalProximity.NONE
    }

    /** 0..1 para la barra visual: el máximo (muy cerca) es el doble del umbral. */
    fun levelFraction(deltaUt: Double, thresholdUt: Double): Float {
        if (thresholdUt <= 0.0 || !deltaUt.isFinite()) return 0f
        return (deltaUt / (thresholdUt * 2.0)).coerceIn(0.0, 1.0).toFloat()
    }

    /**
     * Aviso con histéresis: dispara al pasar el umbral hacia arriba y no se
     * rearma hasta que el cambio baja del 80 % del umbral.
     */
    fun evaluateAlert(
        deltaUt: Double,
        thresholdUt: Double,
        armed: Boolean,
    ): MetalAlertResult {
        if (thresholdUt <= 0.0 || !deltaUt.isFinite()) {
            return MetalAlertResult(trigger = false, nextArmed = true)
        }
        if (armed && deltaUt >= thresholdUt) {
            return MetalAlertResult(trigger = true, nextArmed = false)
        }
        val nextArmed = if (!armed && deltaUt < thresholdUt * REARM_RATIO) true else armed
        return MetalAlertResult(trigger = false, nextArmed = nextArmed)
    }

    /** Deja solo las muestras de los últimos 60 s hasta [nowMs]. */
    fun trimSamples(
        samples: List<MetalSample>,
        nowMs: Long,
        windowMs: Long = CURVE_WINDOW_MS,
    ): List<MetalSample> {
        val since = nowMs - windowMs
        return samples.filter { sample -> sample.timestamp in since..nowMs }
    }

    fun formatMicroteslas(value: Double): String {
        if (!value.isFinite()) return "— µT"
        return String.format(Locale.US, "%.1f", value).replace('.', ',') + " µT"
    }

    fun formatDelta(value: Double): String {
        if (!value.isFinite()) return "— µT"
        return String.format(Locale.US, "%.1f", abs(value)).replace('.', ',') + " µT"
    }
}
