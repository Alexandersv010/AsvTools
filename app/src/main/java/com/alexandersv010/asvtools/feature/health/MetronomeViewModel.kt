package com.alexandersv010.asvtools.feature.health

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del metrónomo. */
data class MetronomeUiState(
    val bpm: Int = 170,
    val running: Boolean = false,
    val vibration: Boolean = true,
)

/**
 * Metrónomo de cadencia de 30 a 220 BPM.
 *
 * El clic se genera en el móvil con [HealthSound] y la vibración es opcional.
 * Entre clics espera lo que toca según el BPM actual, así los botones de ±5
 * se aplican sin reiniciar.
 */
@HiltViewModel
class MetronomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: HealthPreferences,
    private val sound: HealthSound,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MetronomeUiState())
    val uiState: StateFlow<MetronomeUiState> = _uiState.asStateFlow()

    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferences.metronome.first()
            _uiState.update { state ->
                state.copy(bpm = prefs.bpm, vibration = prefs.vibration)
            }
        }
    }

    fun changeBpm(delta: Int) {
        val next = (_uiState.value.bpm + delta).coerceIn(MIN_BPM, MAX_BPM)
        _uiState.update { state -> state.copy(bpm = next) }
        viewModelScope.launch { preferences.setMetronome(next, _uiState.value.vibration) }
    }

    fun setVibration(enabled: Boolean) {
        _uiState.update { state -> state.copy(vibration = enabled) }
        viewModelScope.launch { preferences.setMetronome(_uiState.value.bpm, enabled) }
    }

    fun toggle() {
        if (_uiState.value.running) stop() else start()
    }

    private fun start() {
        _uiState.update { state -> state.copy(running = true) }
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (true) {
                click()
                val interval = (60_000L / _uiState.value.bpm.coerceIn(MIN_BPM, MAX_BPM))
                delay(interval)
            }
        }
    }

    private fun stop() {
        ticker?.cancel()
        ticker = null
        _uiState.update { state -> state.copy(running = false) }
    }

    private fun click() {
        sound.beep(frequencyHz = 1_200.0, durationMs = 40)
        if (!_uiState.value.vibration) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            } ?: return
            if (!vibrator.hasVibrator()) return
            vibrator.vibrate(
                VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        }
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    private companion object {
        const val MIN_BPM = 30
        const val MAX_BPM = 220
    }
}
