package com.alexandersv010.asvtools.feature.calc.rf

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Campos numéricos de la pantalla; todos son texto libre. */
enum class RfField {
    FREQUENCY_MHZ,
    DISTANCE_KM,
    POWER_MW,
    POWER_DBM,
    VOLTAGE_IN,
    RESISTOR_1,
    RESISTOR_2,
    LED_SUPPLY,
    LED_FORWARD,
    LED_CURRENT_MA,
}

/** Estado de la pantalla de RF y electrónica. */
data class RfCalcUiState(
    val mode: RfCalcMode = RfCalcMode.WAVELENGTH,
    val frequencyMhz: String = "",
    val distanceKm: String = "",
    val powerMw: String = "",
    val powerDbm: String = "",
    val dbmSource: RfDbmMwSource = RfDbmMwSource.MW,
    val voltageIn: String = "",
    val resistor1: String = "",
    val resistor2: String = "",
    val ledSupply: String = "",
    val ledForward: String = "",
    val ledCurrentMa: String = "",
    val result: RfCalcResult? = null,
    val invalid: Boolean = false,
)

/** ViewModel de las calculadoras de RF; todo el cálculo está en [RfCalcMath]. */
@HiltViewModel
class RfCalcViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(RfCalcUiState())
    val uiState: StateFlow<RfCalcUiState> = _uiState.asStateFlow()

    fun onModeSelected(mode: RfCalcMode) {
        _uiState.update { state -> state.copy(mode = mode).recalculated() }
    }

    fun onFieldChanged(field: RfField, value: String) {
        _uiState.update { state ->
            val next = when (field) {
                RfField.FREQUENCY_MHZ -> state.copy(frequencyMhz = value)
                RfField.DISTANCE_KM -> state.copy(distanceKm = value)
                RfField.POWER_MW -> state.copy(powerMw = value, dbmSource = RfDbmMwSource.MW)
                RfField.POWER_DBM -> state.copy(powerDbm = value, dbmSource = RfDbmMwSource.DBM)
                RfField.VOLTAGE_IN -> state.copy(voltageIn = value)
                RfField.RESISTOR_1 -> state.copy(resistor1 = value)
                RfField.RESISTOR_2 -> state.copy(resistor2 = value)
                RfField.LED_SUPPLY -> state.copy(ledSupply = value)
                RfField.LED_FORWARD -> state.copy(ledForward = value)
                RfField.LED_CURRENT_MA -> state.copy(ledCurrentMa = value)
            }
            next.recalculated()
        }
    }
}

private fun RfCalcUiState.recalculated(): RfCalcUiState {
    val computed = when (mode) {
        RfCalcMode.WAVELENGTH -> {
            if (frequencyMhz.isBlank()) {
                null to false
            } else {
                val result = RfCalcMath.parseNumber(frequencyMhz)?.let { freq ->
                    RfCalcMath.wavelengthResult(freq)
                }
                result to true
            }
        }

        RfCalcMode.FSPL -> {
            if (frequencyMhz.isBlank() || distanceKm.isBlank()) {
                null to false
            } else {
                val freq = RfCalcMath.parseNumber(frequencyMhz)
                val distance = RfCalcMath.parseNumber(distanceKm)
                val result = if (freq != null && distance != null) {
                    RfCalcMath.fsplResult(freq, distance)
                } else {
                    null
                }
                result to true
            }
        }

        RfCalcMode.DBM_MW -> {
            if (dbmSource == RfDbmMwSource.MW) {
                if (powerMw.isBlank()) {
                    null to false
                } else {
                    val result = RfCalcMath.parseNumber(powerMw)?.let { mw ->
                        RfCalcMath.dbmMwResultFromMw(mw)
                    }
                    result to true
                }
            } else {
                if (powerDbm.isBlank()) {
                    null to false
                } else {
                    val result = RfCalcMath.parseNumber(powerDbm)?.let { dbm ->
                        RfCalcMath.dbmMwResultFromDbm(dbm)
                    }
                    result to true
                }
            }
        }

        RfCalcMode.DIVIDER -> {
            if (voltageIn.isBlank() || resistor1.isBlank() || resistor2.isBlank()) {
                null to false
            } else {
                val voltage = RfCalcMath.parseNumber(voltageIn)
                val r1 = RfCalcMath.parseNumber(resistor1)
                val r2 = RfCalcMath.parseNumber(resistor2)
                val result = if (voltage != null && r1 != null && r2 != null) {
                    RfCalcMath.dividerResult(voltage, r1, r2)
                } else {
                    null
                }
                result to true
            }
        }

        RfCalcMode.LED -> {
            if (ledSupply.isBlank() || ledForward.isBlank() || ledCurrentMa.isBlank()) {
                null to false
            } else {
                val supply = RfCalcMath.parseNumber(ledSupply)
                val forward = RfCalcMath.parseNumber(ledForward)
                val currentMa = RfCalcMath.parseNumber(ledCurrentMa)
                val result = if (supply != null && forward != null && currentMa != null) {
                    RfCalcMath.ledResult(supply, forward, currentMa / 1000.0)
                } else {
                    null
                }
                result to true
            }
        }
    }

    val result = computed.first
    return copy(result = result, invalid = computed.second && result == null)
}
