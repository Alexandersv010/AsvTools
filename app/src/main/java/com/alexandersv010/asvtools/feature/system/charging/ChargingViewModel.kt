package com.alexandersv010.asvtools.feature.system.charging

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import com.alexandersv010.asvtools.feature.system.history.ToolHistoryKind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * ViewModel del diagnóstico de carga.
 *
 * Lee la batería cada 2 s, corrige el signo de la corriente con la tendencia
 * del nivel y calcula %/hora y tiempo hasta el 100 % con muestras reales. La
 * marca de comparación parte la lista en «antes» y «después» del cambio de
 * cargador o cable.
 */
@HiltViewModel
class ChargingViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val historyRepository: GlobalHistoryRepository,
) : ViewModel() {

    private val reader = BatteryReader(context)

    private val _uiState = MutableStateFlow(ChargingUiState())
    val uiState: StateFlow<ChargingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.Default) {
            var lastLevel: Int? = null
            var trend = CurrentTrend.UNKNOWN
            while (isActive) {
                val raw = reader.read()
                trend = when (val next = trendBetween(lastLevel, raw.level)) {
                    CurrentTrend.UNKNOWN -> trend
                    else -> next
                }
                lastLevel = raw.level

                val correctedMa = signedCurrentMa(raw.currentMa, trend)
                val reading = raw.copy(
                    currentMa = correctedMa,
                    powerW = powerWatts(correctedMa, raw.voltageV),
                )
                val timestamp = System.currentTimeMillis()
                val sample = ChargeSample(
                    timestamp = timestamp,
                    level = raw.level,
                    currentMa = correctedMa,
                    voltageV = raw.voltageV,
                    temperatureC = raw.temperatureC,
                )

                _uiState.update { state ->
                    val samples = (state.samples + sample).takeLast(MAX_SAMPLES)
                    val rate = levelRatePercentPerHour(samples)
                    state.copy(
                        reading = reading,
                        samples = samples,
                        ratePerHour = rate,
                        minutesToFull = if (raw.status == BatteryStatus.CHARGING) {
                            minutesToFull(raw.level, rate)
                        } else {
                            null
                        },
                        signCorrected = isSignCorrected(raw.currentMa, correctedMa),
                    )
                }

                delay(POLL_MS)
            }
        }
    }

    /** Marca el punto del cambio de cargador o de cable. */
    fun onMarkComparison() {
        _uiState.update { state -> state.copy(comparisonIndex = state.samples.size) }
    }

    fun onClearComparison() {
        _uiState.update { state -> state.copy(comparisonIndex = null) }
    }

    /** Guarda un resumen en el historial global. */
    fun onSaveToHistory() {
        val state = _uiState.value
        val reading = state.reading ?: return
        val before = averagePowerWatts(state.beforeChange)
        val after = averagePowerWatts(state.afterChange)
        val subtitle = if (before != null && after != null) {
            "Antes ${formatWatts(before)} · Después ${formatWatts(after)}"
        } else {
            "Nivel ${reading.level} % · ${formatWatts(reading.powerW)}"
        }
        viewModelScope.launch {
            historyRepository.add(
                kind = ToolHistoryKind.CHARGING,
                title = "Carga al ${reading.level} %",
                subtitle = subtitle,
                toolId = TOOL_ID,
            )
            _uiState.update { current -> current.copy(savedNotice = true) }
        }
    }

    fun onSavedNoticeShown() {
        _uiState.update { state -> state.copy(savedNotice = false) }
    }

    override fun onCleared() {
        super.onCleared()
    }

    private fun formatWatts(watts: Double): String =
        "${(watts * 10).roundToInt() / 10.0} W"

    private companion object {
        const val POLL_MS = 2_000L
        const val MAX_SAMPLES = 240
        const val TOOL_ID = "SYSTEM"
    }
}
