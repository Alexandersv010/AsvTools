package com.alexandersv010.asvtools.feature.compass

/**
 * Punto cardinal de 16 sectores, con la abreviatura que se muestra en pantalla.
 *
 * Se usa «O» para el oeste, como es habitual en español.
 */
enum class CompassDirection(val label: String) {
    NORTH("N"),
    NORTH_NORTHEAST("NNE"),
    NORTHEAST("NE"),
    EAST_NORTHEAST("ENE"),
    EAST("E"),
    EAST_SOUTHEAST("ESE"),
    SOUTHEAST("SE"),
    SOUTH_SOUTHEAST("SSE"),
    SOUTH("S"),
    SOUTH_SOUTHWEST("SSO"),
    SOUTHWEST("SO"),
    WEST_SOUTHWEST("OSO"),
    WEST("O"),
    WEST_NORTHWEST("ONO"),
    NORTHWEST("NO"),
    NORTH_NORTHWEST("NNO"),
    ;

    companion object {
        /** Sector de 22,5° centrado en cada dirección. */
        fun fromDegrees(degrees: Float): CompassDirection {
            val normalized = normalizeDegrees(degrees)
            val index = ((normalized + 11.25f) / 22.5f).toInt() % entries.size
            return entries[index]
        }
    }
}

/** Origen del rumbo: sensor principal, respaldo o ningún sensor utilizable. */
enum class CompassSource {
    ROTATION_VECTOR,
    ACCELEROMETER_MAGNETOMETER,
    NONE,
}

/** Calidad notificada por Android para el sensor que alimenta la brújula. */
enum class CompassAccuracy {
    UNKNOWN,
    UNRELIABLE,
    LOW,
    MEDIUM,
    HIGH,
}

/** Estado completo de la pantalla de brújula. */
data class CompassUiState(
    val magneticHeadingDegrees: Float = 0f,
    val headingDegrees: Float = 0f,
    val direction: CompassDirection? = null,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val accuracy: CompassAccuracy = CompassAccuracy.UNKNOWN,
    val source: CompassSource = CompassSource.NONE,
    val hasReading: Boolean = false,
    val useTrueNorth: Boolean = true,
    val hasLocation: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val declinationDegrees: Float = 0f,
    val locationTimestamp: Long? = null,
    val keepScreenOn: Boolean = true,
) {
    /** El rumbo mostrado ya incorpora la declinación si está activo. */
    val effectiveTrueNorth: Boolean get() = useTrueNorth && hasLocation
}

/** Normaliza un ángulo a [0, 360). */
internal fun normalizeDegrees(degrees: Float): Float {
    var value = degrees % 360f
    if (value < 0f) value += 360f
    return value
}

/** Diferencia más corta entre dos ángulos, en [-180, 180). */
internal fun shortestAngleDelta(from: Float, to: Float): Float {
    var delta = normalizeDegrees(to) - normalizeDegrees(from)
    if (delta >= 180f) delta -= 360f
    if (delta < -180f) delta += 360f
    return delta
}
