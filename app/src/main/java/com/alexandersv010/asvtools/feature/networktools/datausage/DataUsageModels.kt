package com.alexandersv010.asvtools.feature.networktools.datausage

/** Estado de la pantalla de consumo de datos. */
data class DataUsageUiState(
    val hasUsageAccess: Boolean = false,
    val isLoading: Boolean = false,
    val period: UsagePeriod = UsagePeriod.TODAY,
    val apps: List<AppUsage> = emptyList(),
    val totals: DataTotals = DataTotals(mobileBytes = 0L, wifiBytes = 0L),
    val selectedApp: AppUsage? = null,
    val customStart: String? = null,
    val customEnd: String? = null,
    val error: DataUsageError? = null,
    val readAt: Long? = null,
) {
    val isEmpty: Boolean get() = apps.isEmpty()

    /** Mayor consumo de una app, para escalar las barras. */
    val maxAppBytes: Long get() = apps.maxOfOrNull { app -> app.totalBytes } ?: 0L
}

/** Errores posibles al leer las estadísticas del sistema. */
enum class DataUsageError {
    MISSING_PERMISSION,
    NO_NETWORK_STATS,
    UNEXPECTED,
}
