package com.alexandersv010.asvtools.feature.sensors.bubble

/**
 * Estado visible del nivel de burbuja.
 *
 * Guarda la lectura cruda y el cero; los ángulos corregidos y si está centrada
 * se calculan a partir de ellos para que la vista no repita la cuenta.
 */
data class BubbleUiState(
    val hasSensor: Boolean,
    val hasReading: Boolean = false,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val rawTotalDegrees: Float = 0f,
    val zeroPitchDegrees: Float = 0f,
    val zeroRollDegrees: Float = 0f,
    val hasZero: Boolean = false,
    val sensitivity: Int = BubbleMath.DEFAULT_SENSITIVITY,
    val feedbackEnabled: Boolean = true,
) {
    /** Inclinación del eje Y con el cero aplicado. */
    val adjustedPitchDegrees: Float
        get() = BubbleMath.normalizeTilt(pitchDegrees - zeroPitchDegrees)

    /** Inclinación del eje X con el cero aplicado. */
    val adjustedRollDegrees: Float
        get() = BubbleMath.normalizeTilt(rollDegrees - zeroRollDegrees)

    /** Inclinación total respecto al cero. */
    val adjustedTotalDegrees: Float
        get() = BubbleMath.combinedTiltDegrees(adjustedPitchDegrees, adjustedRollDegrees)

    /** Tolerancia del centro según la sensibilidad elegida. */
    val toleranceDegrees: Float
        get() = BubbleMath.sensitivityTolerance(sensitivity)

    /** La burbuja está dentro del círculo central. */
    val centered: Boolean
        get() = hasReading &&
            BubbleMath.isCentered(
                reading = TiltReading(adjustedPitchDegrees, adjustedRollDegrees),
                toleranceDegrees = toleranceDegrees,
            )
}
