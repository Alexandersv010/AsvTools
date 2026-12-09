package com.alexandersv010.asvtools.feature.sensors.altimeter

import com.alexandersv010.asvtools.data.local.entity.PressureReadingEntity

/**
 * Estado visible del altímetro.
 *
 * Guarda la última presión, la referencia y las muestras de la ventana. La
 * altitud y la presión en mmHg se calculan a partir de esos datos.
 */
data class AltimeterUiState(
    val hasBarometer: Boolean,
    val hasReading: Boolean = false,
    val pressureHpa: Double = 0.0,
    val seaLevelHpa: Double = AltimeterMath.STANDARD_SEA_LEVEL_HPA,
    val samples: List<PressureSample> = emptyList(),
    val trend: PressureTrend = PressureTrend.STEADY,
    val trendRateHpaPerHour: Double? = null,
    val gpsAltitudeM: Double? = null,
    val gpsAccuracyM: Float? = null,
    val hasLocationPermission: Boolean = false,
    val isRecording: Boolean = false,
    val note: String = "",
    val history: List<PressureReadingEntity> = emptyList(),
    val deleteTarget: PressureReadingEntity? = null,
    val confirmDeleteAll: Boolean = false,
) {
    /** Altitud barométrica con la referencia actual. */
    val altitudeM: Double
        get() = if (hasReading) {
            AltimeterMath.altitudeFromPressure(pressureHpa, seaLevelHpa)
        } else {
            0.0
        }

    val pressureMmHg: Double
        get() = AltimeterMath.toMmHg(pressureHpa)

    /** Se puede ajustar la referencia con la altitud del GPS. */
    val canAdjustWithGps: Boolean
        get() = hasReading && gpsAltitudeM != null
}
