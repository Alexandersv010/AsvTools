package com.alexandersv010.asvtools.feature.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la prueba de forma física. */
data class FitnessUiState(
    val mode: FitnessMode = FitnessMode.WALK,
    val running: Boolean = false,
    val elapsedSeconds: Int = 0,
    val stepsText: String = "",
    val distanceText: String = "",
    val pulse1Text: String = "",
    val pulse2Text: String = "",
    val durationSeconds: Int = 0,
    val walkDistanceMeters: Double = 0.0,
    val walkVo2Max: Double = 0.0,
    val harvardIndex: Double? = null,
    val walkSaved: Boolean = false,
    val harvardSaved: Boolean = false,
    val lastWalk: FitnessResult? = null,
    val lastHarvard: FitnessResult? = null,
)

/**
 * Prueba de forma física con cronómetro.
 *
 * La marcha de 6 minutos cuenta atrás desde 360 s y estima el VO2 máx con la
 * distancia. El escalón de Harvard cuenta el tiempo y calcula el índice con las
 * dos tomas de pulsaciones. Cada prueba se guarda con su fecha.
 */
@HiltViewModel
class FitnessTestViewModel @Inject constructor(
    private val preferences: HealthPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FitnessUiState())
    val uiState: StateFlow<FitnessUiState> = _uiState.asStateFlow()

    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            preferences.lastWalk.collect { result ->
                _uiState.update { state -> state.copy(lastWalk = result) }
            }
        }
        viewModelScope.launch {
            preferences.lastHarvard.collect { result ->
                _uiState.update { state -> state.copy(lastHarvard = result) }
            }
        }
    }

    fun setMode(mode: FitnessMode) {
        stop()
        _uiState.update { state ->
            state.copy(
                mode = mode,
                elapsedSeconds = 0,
                durationSeconds = 0,
                walkVo2Max = 0.0,
                walkDistanceMeters = 0.0,
                harvardIndex = null,
                walkSaved = false,
                harvardSaved = false,
            )
        }
    }

    fun setSteps(value: String) {
        _uiState.update { state -> state.copy(stepsText = value.filter { it.isDigit() }.take(6)) }
    }

    fun setDistance(value: String) {
        _uiState.update { state ->
            state.copy(distanceText = value.filter { it.isDigit() || it == ',' || it == '.' })
        }
    }

    fun setPulse1(value: String) {
        _uiState.update { state -> state.copy(pulse1Text = value.filter { it.isDigit() }.take(3)) }
    }

    fun setPulse2(value: String) {
        _uiState.update { state -> state.copy(pulse2Text = value.filter { it.isDigit() }.take(3)) }
    }

    fun start() {
        if (_uiState.value.running) return
        _uiState.update { state ->
            state.copy(
                running = true,
                elapsedSeconds = 0,
                durationSeconds = 0,
                harvardIndex = null,
                harvardSaved = false,
                walkVo2Max = 0.0,
                walkSaved = false,
            )
        }
        ticker = viewModelScope.launch {
            while (true) {
                delay(1_000)
                val state = _uiState.value
                if (!state.running) break
                val next = state.elapsedSeconds + 1
                if (state.mode == FitnessMode.WALK && next >= FitnessMath.WALK_SECONDS) {
                    _uiState.update { current ->
                        current.copy(
                            elapsedSeconds = FitnessMath.WALK_SECONDS,
                            running = false,
                            durationSeconds = FitnessMath.WALK_SECONDS,
                        )
                    }
                    break
                }
                _uiState.update { current ->
                    current.copy(elapsedSeconds = next, durationSeconds = next)
                }
            }
        }
    }

    fun stop() {
        ticker?.cancel()
        ticker = null
        _uiState.update { state -> state.copy(running = false) }
    }

    /** Calcula y guarda la marcha; el dato queda a la vista. */
    fun calculateWalk() {
        val state = _uiState.value
        val distance = FitnessMath.walkDistanceMeters(
            steps = state.stepsText.toIntOrNull() ?: 0,
            manualMeters = state.distanceText.replace(',', '.').toDoubleOrNull() ?: 0.0,
        )
        if (distance <= 0) return
        val vo2 = FitnessMath.walkVo2Max(distance)
        _uiState.update { current ->
            current.copy(walkDistanceMeters = distance, walkVo2Max = vo2, walkSaved = true)
        }
        viewModelScope.launch { preferences.saveWalk(distance, vo2) }
    }

    /** Calcula y guarda el índice de Harvard. */
    fun calculateHarvard() {
        val state = _uiState.value
        val pulses = listOfNotNull(
            state.pulse1Text.toIntOrNull(),
            state.pulse2Text.toIntOrNull(),
        )
        val index = FitnessMath.harvardIndex(state.durationSeconds, pulses) ?: return
        _uiState.update { current -> current.copy(harvardIndex = index, harvardSaved = true) }
        viewModelScope.launch { preferences.saveHarvard(state.durationSeconds, index) }
    }

    /** Segundos que quedan de la marcha. */
    fun walkRemainingSeconds(): Int =
        (FitnessMath.WALK_SECONDS - _uiState.value.elapsedSeconds).coerceAtLeast(0)

    override fun onCleared() {
        ticker?.cancel()
        ticker = null
        super.onCleared()
    }
}
