package com.alexandersv010.asvtools.feature.sensors.metaldetector

/** Estado visible del detector de metales. */
data class MetalDetectorUiState(
    val hasSensor: Boolean,
    val hasReading: Boolean = false,
    val magnitudeUt: Float = 0f,
    val referenceUt: Float? = null,
    val deltaUt: Float = 0f,
    val thresholdUt: Float = MetalDetectorMath.DEFAULT_THRESHOLD_UT.toFloat(),
    val proximity: MetalProximity = MetalProximity.NONE,
    val samples: List<MetalSample> = emptyList(),
    val nowMs: Long = 0L,
    val alertPulse: Int = 0,
) {
    val hasReference: Boolean get() = referenceUt != null
    val alertActive: Boolean get() = proximity != MetalProximity.NONE
}
