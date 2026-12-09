package com.alexandersv010.asvtools.feature.calc.sound

import com.alexandersv010.asvtools.feature.calc.StatsSnapshot

/** Estado visible del sonómetro. */
data class SoundMeterUiState(
    val isRunning: Boolean = false,
    val levelDb: Double? = null,
    val samples: List<Double> = emptyList(),
    val stats: StatsSnapshot = StatsSnapshot(),
    val calibrationOffset: Double = 0.0,
    val hasMicrophone: Boolean = true,
    val error: SoundMeterError? = null,
)

/** Fallo al abrir o leer el micrófono; la pantalla lo traduce. */
enum class SoundMeterError {
    PERMISSION_DENIED,
    RECORD_FAILED,
}
