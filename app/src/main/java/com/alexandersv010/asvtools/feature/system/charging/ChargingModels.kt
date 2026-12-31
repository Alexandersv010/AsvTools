package com.alexandersv010.asvtools.feature.system.charging

/** Estado visible del diagnóstico de carga y del comprobador de cargador. */
data class ChargingUiState(
    val reading: BatteryReading? = null,
    val samples: List<ChargeSample> = emptyList(),
    val ratePerHour: Double? = null,
    val minutesToFull: Int? = null,
    val comparisonIndex: Int? = null,
    val signCorrected: Boolean = false,
    val savedNotice: Boolean = false,
    val averageCurrentMa: Double? = null,
    val averagePowerW: Double? = null,
    val peakPowerW: Double? = null,
    val chargerLabel: String = "",
    val savedChargers: List<ChargerRecord> = emptyList(),
    val chargerLabelError: Boolean = false,
    val chargerSavedNotice: Boolean = false,
) {
    /** Muestras anteriores al cambio de cargador o cable. */
    val beforeChange: List<ChargeSample>
        get() = comparisonIndex?.let { index -> samples.take(index) } ?: emptyList()

    /** Muestras posteriores al cambio. */
    val afterChange: List<ChargeSample>
        get() = comparisonIndex?.let { index -> samples.drop(index) } ?: emptyList()

    val canCompare: Boolean
        get() = beforeChange.isNotEmpty() && afterChange.isNotEmpty()
}
