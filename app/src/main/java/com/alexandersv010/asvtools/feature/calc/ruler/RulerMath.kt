package com.alexandersv010.asvtools.feature.calc.ruler

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Lógica pura de la regla y el transportador.
 *
 * La regla usa el DPI real de la pantalla (densidad × 160). Si el DPI del
 * sistema no coincide con la pantalla física, la escala se corrige a mano
 * comparando con una tarjeta de crédito (85,60 mm × 53,98 mm).
 */
object RulerMath {

    const val CM_PER_INCH = 2.54f
    const val CARD_WIDTH_CM = 8.56f
    const val CARD_HEIGHT_CM = 5.398f
    const val MIN_SCALE = 0.5f
    const val MAX_SCALE = 2.0f

    /** DPI a partir de la densidad de Compose (dp por pulgada base de 160). */
    fun dpiFromDensity(density: Float): Float {
        if (!density.isFinite() || density <= 0f) return 160f
        return density * 160f
    }

    fun pxFromCm(cm: Float, dpi: Float): Float {
        if (dpi <= 0f || !cm.isFinite()) return 0f
        return cm / CM_PER_INCH * dpi
    }

    fun cmFromPx(px: Float, dpi: Float): Float {
        if (dpi <= 0f || !px.isFinite()) return 0f
        return px / dpi * CM_PER_INCH
    }

    fun pxFromInches(inches: Float, dpi: Float): Float {
        if (dpi <= 0f || !inches.isFinite()) return 0f
        return inches * dpi
    }

    fun inchesFromPx(px: Float, dpi: Float): Float {
        if (dpi <= 0f || !px.isFinite()) return 0f
        return px / dpi
    }

    /** DPI efectivo tras aplicar la corrección manual. */
    fun calibratedDpi(systemDpi: Float, scale: Float): Float {
        if (systemDpi <= 0f || !systemDpi.isFinite()) return 160f
        val safeScale = if (scale.isFinite()) scale.coerceIn(MIN_SCALE, MAX_SCALE) else 1f
        return systemDpi * safeScale
    }

    /**
     * Escala que hace que la tarjeta mida [measuredCardPx] píxeles en pantalla.
     * Un valor 1 deja el DPI del sistema tal cual.
     */
    fun calibrationScaleFromCard(measuredCardPx: Float, systemDpi: Float): Float {
        if (measuredCardPx <= 0f || systemDpi <= 0f || !measuredCardPx.isFinite()) return 1f
        val expected = pxFromCm(CARD_WIDTH_CM, systemDpi)
        if (expected <= 0f) return 1f
        return (measuredCardPx / expected).coerceIn(MIN_SCALE, MAX_SCALE)
    }

    /**
     * Lectura del transportador en grados: 0° a la izquierda, 90° arriba y
     * 180° a la derecha. Un toque por debajo de la base se refleja encima.
     */
    fun protractorReading(centerX: Float, centerY: Float, touchX: Float, touchY: Float): Float {
        if (!centerX.isFinite() || !centerY.isFinite() || !touchX.isFinite() || !touchY.isFinite()) {
            return 90f
        }
        val dx = touchX - centerX
        val dy = centerY - touchY
        if (dx == 0f && dy == 0f) return 90f
        val raw = Math.toDegrees(atan2(dy.toDouble(), (-dx).toDouble())).toFloat()
        val normalized = if (raw < 0f) raw + 180f else raw
        return normalized.coerceIn(0f, 180f)
    }

    /** Redondea una lectura a un paso en grados, por ejemplo 1° o 5°. */
    fun snapDegrees(angle: Float, step: Float = 1f): Float {
        if (!angle.isFinite() || step <= 0f) return 90f
        return ((angle / step).roundToInt() * step).coerceIn(0f, 180f)
    }

    fun formatDegrees(angle: Float): String {
        val safe = if (angle.isFinite()) angle.coerceIn(0f, 180f) else 0f
        return "${String.format(Locale.ROOT, "%.1f", safe).replace('.', ',')}°"
    }

    fun formatCm(px: Float, dpi: Float): String {
        val cm = cmFromPx(px, dpi)
        return "${String.format(Locale.ROOT, "%.1f", cm).replace('.', ',')} cm"
    }

    fun formatInches(px: Float, dpi: Float): String {
        val inches = inchesFromPx(px, dpi)
        return "${String.format(Locale.ROOT, "%.2f", inches).replace('.', ',')} in"
    }

    fun formatScalePercent(scale: Float): String {
        val safe = if (scale.isFinite()) scale else 1f
        return "${(safe * 100f).roundToInt()} %"
    }
}
