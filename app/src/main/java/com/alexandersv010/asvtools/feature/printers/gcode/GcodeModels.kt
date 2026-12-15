package com.alexandersv010.asvtools.feature.printers.gcode

import kotlin.math.PI
import kotlin.math.sqrt

/** Materiales de filamento con su densidad típica en g/cm³. */
enum class FilamentMaterial(val label: String, val densityGCm3: Double) {
    PLA("PLA", 1.24),
    PETG("PETG", 1.27),
    ABS("ABS", 1.04),
    TPU("TPU", 1.21),
    ASA("ASA", 1.07),
    NYLON("Nylon", 1.14),
    PC("PC", 1.20),
    HIPS("HIPS", 1.04),
    ;

    companion object {
        fun fromToken(token: String?): FilamentMaterial? =
            entries.firstOrNull { material ->
                material.name == token || material.label.equals(token, ignoreCase = true)
            }
    }
}

/** Volumen de impresión configurado del perfil de la impresora. */
data class PrinterVolume(
    val xMm: Double = 220.0,
    val yMm: Double = 220.0,
    val zMm: Double = 250.0,
)

data class GcodeAnalysisOptions(
    val filamentDiameterMm: Double = 1.75,
    val material: FilamentMaterial = FilamentMaterial.PLA,
    val buildVolume: PrinterVolume = PrinterVolume(),
    val checkVolume: Boolean = true,
)

enum class GcodeWarningKind {
    DANGEROUS_COMMAND,
    TEMPERATURE_NOZZLE,
    TEMPERATURE_BED,
    HOMING_OUT_OF_RANGE,
    VOLUME_EXCEEDS_PROFILE,
}

data class GcodeWarning(
    val kind: GcodeWarningKind,
    val message: String,
    val count: Int = 1,
)

data class GcodeAnalysis(
    val fileName: String,
    val fileSizeBytes: Long?,
    val slicer: String?,
    val headerMaterial: String?,
    val headerNozzleMm: Double?,
    val timeSeconds: Long,
    val timeFromSlicer: Boolean,
    val filamentMm: Double,
    val filamentMeters: Double,
    val filamentVolumeCm3: Double,
    val filamentGrams: Double,
    val layerHeightMm: Double?,
    val layerCount: Int?,
    val sizeXmm: Double?,
    val sizeYmm: Double?,
    val sizeZmm: Double?,
    val linesRead: Long,
    val warnings: List<GcodeWarning>,
)

enum class GcodeError {
    UNREADABLE,
    NOT_GCODE,
}

class GcodeException(
    val error: GcodeError,
    cause: Throwable? = null,
) : Exception(error.name, cause)

/** Cuentas de filamento y tiempos de movimiento, sin Android para poder probarlas. */
object FilamentMath {

    /** Gramos de filamento para una longitud y un diámetro de hilo. */
    fun grams(lengthMm: Double, diameterMm: Double, densityGCm3: Double): Double {
        if (lengthMm <= 0.0 || diameterMm <= 0.0 || densityGCm3 <= 0.0) return 0.0
        return lengthMm * areaMm2(diameterMm) / 1000.0 * densityGCm3
    }

    fun meters(lengthMm: Double): Double = if (lengthMm > 0.0) lengthMm / 1000.0 else 0.0

    fun volumeCm3(lengthMm: Double, diameterMm: Double): Double {
        if (lengthMm <= 0.0 || diameterMm <= 0.0) return 0.0
        return lengthMm * areaMm2(diameterMm) / 1000.0
    }

    /**
     * Tiempo estimado de un movimiento con arranque y frenada.
     *
     * Si el recorrido da para llegar a la velocidad máxima, suma el tramo de
     * aceleración; si es más corto, usa un perfil triangular.
     */
    fun estimateMoveSeconds(
        distanceMm: Double,
        feedRateMmPerMin: Double,
        accelerationMmPerSec2: Double = 1000.0,
    ): Double {
        if (distanceMm <= 0.0 || feedRateMmPerMin <= 0.0) return 0.0
        val speed = feedRateMmPerMin / 60.0
        val acceleration = if (accelerationMmPerSec2 > 0.0) accelerationMmPerSec2 else 1000.0
        val rampDistance = speed * speed / acceleration
        return if (distanceMm >= rampDistance) {
            distanceMm / speed + speed / acceleration
        } else {
            2.0 * sqrt(distanceMm / acceleration)
        }
    }

    private fun areaMm2(diameterMm: Double): Double {
        val radius = diameterMm / 2.0
        return PI * radius * radius
    }
}
