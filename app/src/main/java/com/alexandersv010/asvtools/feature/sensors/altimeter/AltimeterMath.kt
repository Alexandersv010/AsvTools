package com.alexandersv010.asvtools.feature.sensors.altimeter

import java.util.Locale
import kotlin.math.pow

/** Una medida de presión con su instante, para la gráfica y la tendencia. */
data class PressureSample(
    val atMillis: Long,
    val pressureHpa: Double,
)

/** Cambio de la presión en los últimos minutos. */
enum class PressureTrend {
    RISING,
    STEADY,
    FALLING,
    STORM,
}

/**
 * Lógica pura del altímetro.
 *
 * Convierte presión en altitud con la fórmula barométrica estándar, calcula la
 * tendencia a partir de las muestras y formatea las unidades. No usa Android:
 * las pruebas JVM cubren todo sin sensores ni pantalla.
 */
object AltimeterMath {

    /** Presión estándar al nivel del mar, en hPa. */
    const val STANDARD_SEA_LEVEL_HPA = 1013.25

    const val MIN_PRESSURE_HPA = 300.0
    const val MAX_PRESSURE_HPA = 1100.0

    const val MMHG_PER_HPA = 0.750061683

    /** Ventana de la gráfica y de la tendencia. */
    const val TREND_WINDOW_MINUTES = 15
    const val TREND_WINDOW_MILLIS = TREND_WINDOW_MINUTES * 60_000L
    const val MIN_TREND_SPAN_MILLIS = 60_000L

    /** Umbrales en hPa por hora. */
    const val RISE_THRESHOLD = 0.6
    const val FALL_THRESHOLD = -0.6
    const val STORM_THRESHOLD = -3.0

    private const val ALTITUDE_FACTOR = 44330.0
    private const val ALTITUDE_EXPONENT = 5.255

    fun isValidPressure(pressureHpa: Double): Boolean =
        pressureHpa.isFinite() && pressureHpa in MIN_PRESSURE_HPA..MAX_PRESSURE_HPA

    /**
     * Altitud barométrica en metros.
     *
     * Devuelve 0 si la presión o la referencia no son válidas, para que la
     * pantalla no muestre cifras imposibles.
     */
    fun altitudeFromPressure(
        pressureHpa: Double,
        seaLevelHpa: Double = STANDARD_SEA_LEVEL_HPA,
    ): Double {
        if (!isValidPressure(pressureHpa) || !isValidPressure(seaLevelHpa)) return 0.0
        val ratio = pressureHpa / seaLevelHpa
        return ALTITUDE_FACTOR * (1.0 - ratio.pow(1.0 / ALTITUDE_EXPONENT))
    }

    /** Presión esperada a una altitud, con la referencia dada. */
    fun pressureAtAltitude(
        altitudeM: Double,
        seaLevelHpa: Double = STANDARD_SEA_LEVEL_HPA,
    ): Double {
        val safeAltitude = if (altitudeM.isFinite()) altitudeM.coerceIn(-500.0, 9000.0) else 0.0
        val base = 1.0 - safeAltitude / ALTITUDE_FACTOR
        if (base <= 0.0) return seaLevelHpa
        return seaLevelHpa * base.pow(ALTITUDE_EXPONENT)
    }

    /**
     * Referencia al nivel del mar que hace que [currentPressureHpa] dé
     * [targetAltitudeM]. Es lo que usa «Ajustar referencia con el GPS».
     */
    fun referencePressureForAltitude(
        currentPressureHpa: Double,
        targetAltitudeM: Double,
    ): Double {
        if (!isValidPressure(currentPressureHpa)) return STANDARD_SEA_LEVEL_HPA
        val safeAltitude = if (targetAltitudeM.isFinite()) {
            targetAltitudeM.coerceIn(-500.0, 9000.0)
        } else {
            0.0
        }
        val factor = (1.0 - safeAltitude / ALTITUDE_FACTOR).pow(ALTITUDE_EXPONENT)
        if (factor <= 0.0) return STANDARD_SEA_LEVEL_HPA
        return (currentPressureHpa / factor).coerceIn(MIN_PRESSURE_HPA, MAX_PRESSURE_HPA)
    }

    fun toMmHg(pressureHpa: Double): Double = pressureHpa * MMHG_PER_HPA

    /** Solo las muestras de la ventana, en orden de tiempo. */
    fun windowSamples(samples: List<PressureSample>, nowMillis: Long): List<PressureSample> {
        val start = nowMillis - TREND_WINDOW_MILLIS
        return samples
            .filter { sample -> sample.atMillis in start..nowMillis }
            .sortedBy { it.atMillis }
    }

    /** Cambio de presión en hPa por hora, o null si faltan datos. */
    fun trendRatePerHour(samples: List<PressureSample>, nowMillis: Long): Double? {
        val window = windowSamples(samples, nowMillis)
        if (window.size < 2) return null
        val span = window.last().atMillis - window.first().atMillis
        if (span < MIN_TREND_SPAN_MILLIS) return null
        val hours = span / 3_600_000.0
        return (window.last().pressureHpa - window.first().pressureHpa) / hours
    }

    /**
     * Tendencia de los últimos minutos.
     *
     * Sin datos suficientes devuelve [PressureTrend.STEADY]: es el estado
     * neutro y no alarma al usuario sin motivo.
     */
    fun trendFromSamples(samples: List<PressureSample>, nowMillis: Long): PressureTrend {
        val rate = trendRatePerHour(samples, nowMillis) ?: return PressureTrend.STEADY
        return when {
            rate <= STORM_THRESHOLD -> PressureTrend.STORM
            rate < FALL_THRESHOLD -> PressureTrend.FALLING
            rate > RISE_THRESHOLD -> PressureTrend.RISING
            else -> PressureTrend.STEADY
        }
    }

    /** Valor con dos decimales y coma, sin unidad. */
    fun formatHpaValue(pressureHpa: Double): String {
        val safe = if (pressureHpa.isFinite()) pressureHpa else 0.0
        return String.format(Locale.ROOT, "%.2f", safe).replace('.', ',')
    }

    /** Acepta coma o punto decimal y devuelve null si no es un número. */
    fun parsePressure(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()

    fun formatHpa(pressureHpa: Double): String {
        val safe = if (pressureHpa.isFinite()) pressureHpa else 0.0
        return "${String.format(Locale.ROOT, "%.1f", safe).replace('.', ',')} hPa"
    }

    fun formatMmHg(pressureHpa: Double): String {
        val safe = if (pressureHpa.isFinite()) pressureHpa else 0.0
        val mmHg = toMmHg(safe)
        return "${String.format(Locale.ROOT, "%.1f", mmHg).replace('.', ',')} mmHg"
    }

    fun formatAltitude(altitudeM: Double): String {
        val safe = if (altitudeM.isFinite()) altitudeM else 0.0
        return "${String.format(Locale.ROOT, "%.0f", safe).replace('.', ',')} m"
    }

    /** Texto de la tendencia en hPa/h, sin signo para las caídas. */
    fun formatTrendRate(ratePerHour: Double?): String? {
        if (ratePerHour == null || !ratePerHour.isFinite()) return null
        return String.format(Locale.ROOT, "%.1f", kotlin.math.abs(ratePerHour))
            .replace('.', ',') + " hPa/h"
    }
}
