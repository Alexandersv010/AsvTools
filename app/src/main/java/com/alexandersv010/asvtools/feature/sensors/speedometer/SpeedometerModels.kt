package com.alexandersv010.asvtools.feature.sensors.speedometer

/**
 * Estado visible del velocímetro.
 *
 * Guarda la velocidad suavizada, los totales del viaje y los ajustes. Las
 * cifras de la pantalla se calculan con [SpeedometerMath].
 */
data class SpeedometerUiState(
    val hasLocationPermission: Boolean,
    val hasFix: Boolean = false,
    val speedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val averageSpeedMps: Double = 0.0,
    val distanceMeters: Double = 0.0,
    val accuracyMeters: Float? = null,
    val unit: SpeedUnit = SpeedUnit.KMH,
    val keepScreenOn: Boolean = true,
    val landscape: Boolean = false,
    val mirror: Boolean = false,
) {
    val displaySpeed: String
        get() = SpeedometerMath.formatSpeed(speedMps, unit)

    val displayMax: String
        get() = SpeedometerMath.formatSpeed(maxSpeedMps, unit)

    val displayAverage: String
        get() = SpeedometerMath.formatSpeed(averageSpeedMps, unit)

    val displayDistance: String
        get() = SpeedometerMath.formatDistance(distanceMeters, unit)

    val signal: SignalQuality
        get() = SpeedometerMath.signalQuality(accuracyMeters, hasFix)

    val accuracyText: String?
        get() = SpeedometerMath.formatAccuracy(accuracyMeters)
}
