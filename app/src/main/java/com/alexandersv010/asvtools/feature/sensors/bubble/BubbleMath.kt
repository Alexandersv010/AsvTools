package com.alexandersv010.asvtools.feature.sensors.bubble

import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Inclinación del móvil en grados.
 *
 * El móvil plano y boca arriba es 0°. [pitchDegrees] mide la inclinación del
 * eje Y (borde superior o inferior) y [rollDegrees] la del eje X (lado derecho
 * o izquierdo). Los valores son positivos cuando ese lado baja.
 */
data class TiltReading(
    val pitchDegrees: Float,
    val rollDegrees: Float,
)

/** Posición normalizada de la burbuja: 0 es el centro y ±1 el borde. */
data class BubblePoint(val x: Float, val y: Float)

/**
 * Lógica pura del nivel de burbuja.
 *
 * No usa Android: recibe aceleración en m/s² y devuelve ángulos, posiciones y
 * etiquetas. Las pruebas JVM cubren estas funciones sin sensores ni interfaz.
 */
object BubbleMath {

    /** Gravedad estándar; un móvil en reposo mide este valor en algún eje. */
    const val GRAVITY = 9.80665f

    const val MIN_SENSITIVITY = 1
    const val MAX_SENSITIVITY = 5
    const val DEFAULT_SENSITIVITY = 3

    /** Ángulo al que la burbuja llega al borde del círculo. */
    const val MAX_DISPLAY_ANGLE_DEGREES = 10f

    /** Límite físico de la inclinación por eje. */
    const val MAX_TILT_DEGREES = 90f

    /**
     * Pasa la aceleración (o gravedad) medida a dos ángulos de inclinación.
     *
     * Con el móvil plano devuelve 0 y 0. Un vector no finito o casi nulo (el
     * sensor aún no tiene datos) también devuelve 0 para no romper la vista.
     */
    fun tiltFromAcceleration(x: Float, y: Float, z: Float): TiltReading {
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return TiltReading(0f, 0f)
        if (sqrt(x * x + y * y + z * z) < MIN_ACCELERATION) return TiltReading(0f, 0f)
        return TiltReading(
            pitchDegrees = Math.toDegrees(
                atan2(y, sqrt(x * x + z * z)).toDouble(),
            ).toFloat(),
            rollDegrees = Math.toDegrees(
                atan2(x, sqrt(y * y + z * z)).toDouble(),
            ).toFloat(),
        )
    }

    /** Inclinación total respecto a la posición plana, de 0° a 90°. */
    fun totalTiltDegrees(x: Float, y: Float, z: Float): Float {
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return 0f
        if (sqrt(x * x + y * y + z * z) < MIN_ACCELERATION) return 0f
        return Math.toDegrees(
            atan2(hypot(x, y), abs(z)).toDouble(),
        ).toFloat().coerceIn(0f, MAX_TILT_DEGREES)
    }

    /** Resta el cero guardado a una lectura. */
    fun applyZero(reading: TiltReading, zero: TiltReading): TiltReading = TiltReading(
        pitchDegrees = normalizeTilt(reading.pitchDegrees - zero.pitchDegrees),
        rollDegrees = normalizeTilt(reading.rollDegrees - zero.rollDegrees),
    )

    /** Lleva un ángulo al rango -90°..90° y convierte valores no finitos en 0. */
    fun normalizeTilt(value: Float): Float =
        if (value.isFinite()) value.coerceIn(-MAX_TILT_DEGREES, MAX_TILT_DEGREES) else 0f

    /** Inclinación combinada de los dos ejes ya corregidos. */
    fun combinedTiltDegrees(pitchDegrees: Float, rollDegrees: Float): Float {
        val pitch = normalizeTilt(pitchDegrees)
        val roll = normalizeTilt(rollDegrees)
        return hypot(pitch, roll).coerceIn(0f, MAX_TILT_DEGREES)
    }

    /** Indica si los dos ejes están dentro de la tolerancia del centro. */
    fun isCentered(reading: TiltReading, toleranceDegrees: Float): Boolean {
        val tolerance = toleranceDegrees.coerceAtLeast(0f)
        return abs(normalizeTilt(reading.pitchDegrees)) <= tolerance &&
            abs(normalizeTilt(reading.rollDegrees)) <= tolerance
    }

    /**
     * Posición de la burbuja dentro del círculo, de -1 a 1.
     *
     * La burbuja sube hacia el lado alto: por eso el signo es el contrario al
     * de la inclinación.
     */
    fun bubblePoint(
        reading: TiltReading,
        maxAngleDegrees: Float = MAX_DISPLAY_ANGLE_DEGREES,
    ): BubblePoint {
        val maxAngle = if (maxAngleDegrees.isFinite() && maxAngleDegrees > 0f) {
            maxAngleDegrees
        } else {
            MAX_DISPLAY_ANGLE_DEGREES
        }
        return BubblePoint(
            x = (-normalizeTilt(reading.rollDegrees) / maxAngle).coerceIn(-1f, 1f),
            y = (-normalizeTilt(reading.pitchDegrees) / maxAngle).coerceIn(-1f, 1f),
        )
    }

    /** Tolerancia del centro en grados según el nivel de sensibilidad. */
    fun sensitivityTolerance(level: Int): Float = when (level.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)) {
        1 -> 0.3f
        2 -> 0.5f
        3 -> 0.8f
        4 -> 1.2f
        else -> 2.0f
    }

    /** Amortiguación del sensor: más alta con más sensibilidad. */
    fun sensitivityAlpha(level: Int): Float = when (level.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)) {
        1 -> 0.08f
        2 -> 0.12f
        3 -> 0.2f
        4 -> 0.3f
        else -> 0.45f
    }

    /** Etiqueta con un decimal, coma decimal y signo solo si es negativo. */
    fun formatDegrees(value: Float): String {
        val safe = if (value.isFinite()) value else 0f
        val text = String.format(Locale.ROOT, "%.1f", abs(safe)).replace('.', ',')
        val sign = if (safe <= -0.05f) "-" else ""
        return "$sign$text°"
    }

    private const val MIN_ACCELERATION = 0.1f
}
