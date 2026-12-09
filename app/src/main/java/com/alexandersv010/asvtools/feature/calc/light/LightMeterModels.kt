package com.alexandersv010.asvtools.feature.calc.light

import com.alexandersv010.asvtools.feature.calc.StatsSnapshot

/** Estado visible del medidor de luz. */
data class LightMeterUiState(
    val hasSensor: Boolean = true,
    val isMeasuring: Boolean = false,
    val lux: Double? = null,
    val samples: List<LightSample> = emptyList(),
    val stats: StatsSnapshot = StatsSnapshot(),
)
