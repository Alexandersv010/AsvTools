package com.alexandersv010.asvtools.feature.calc.sound

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.calc.MeasurementStats
import com.alexandersv010.asvtools.feature.calc.StatsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.round
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del sonómetro.
 *
 * La captura vive en un solo trabajo de corrutinas: el bloque PCM se lee en IO
 * y el nivel se publica en el hilo principal. Al pausar, salir o pulsar Parar
 * se cancela el trabajo y se libera [AudioRecord]; nunca hay captura en
 * segundo plano. La calibración se guarda en DataStore.
 */
@HiltViewModel
class SoundMeterViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: SoundMeterPreferences,
) : ViewModel() {

    private val hasMicrophone = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_MICROPHONE,
    )
    private val stats = MeasurementStats()
    private var recordJob: Job? = null

    private val _uiState = MutableStateFlow(
        SoundMeterUiState(hasMicrophone = hasMicrophone),
    )
    val uiState: StateFlow<SoundMeterUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = preferences.calibrationOffset.first()
            _uiState.update { state -> state.copy(calibrationOffset = saved) }
        }
    }

    fun start() {
        if (_uiState.value.isRunning) return
        if (!hasMicrophone) {
            _uiState.update { state -> state.copy(error = SoundMeterError.RECORD_FAILED) }
            return
        }
        if (!hasRecordPermission()) {
            _uiState.update { state -> state.copy(error = SoundMeterError.PERMISSION_DENIED) }
            return
        }

        stats.reset()
        _uiState.update { state ->
            state.copy(
                isRunning = true,
                levelDb = null,
                samples = emptyList(),
                stats = StatsSnapshot(),
                error = null,
            )
        }

        recordJob = viewModelScope.launch(Dispatchers.IO) {
            val recorder = SoundMeterRecorder()
            if (!recorder.start()) {
                withContext(Dispatchers.Main.immediate) { failRecording() }
                return@launch
            }
            try {
                while (isActive) {
                    val block = recorder.readBlock() ?: break
                    val rms = rmsOf(block)
                    val peak = peakRmsOf(block)
                    withContext(Dispatchers.Main.immediate) { publish(rms, peak) }
                }
                if (isActive) {
                    withContext(Dispatchers.Main.immediate) { failRecording() }
                }
            } finally {
                recorder.stop()
            }
        }
    }

    fun stop() {
        recordJob?.cancel()
        recordJob = null
        _uiState.update { state -> state.copy(isRunning = false, levelDb = null) }
    }

    /** La pantalla deja de estar visible: no se captura nada. */
    fun onScreenHidden() {
        stop()
    }

    fun resetStats() {
        stats.reset()
        _uiState.update { state ->
            state.copy(
                stats = StatsSnapshot(),
                samples = emptyList(),
                levelDb = null,
            )
        }
    }

    fun onCalibrationChanged(value: Double) {
        val clamped = clampCalibration(round(value))
        stats.reset()
        _uiState.update { state ->
            state.copy(
                calibrationOffset = clamped,
                stats = StatsSnapshot(),
                samples = emptyList(),
                levelDb = null,
            )
        }
        viewModelScope.launch { preferences.setCalibrationOffset(clamped) }
    }

    private fun publish(rms: Double, peakRms: Double) {
        val offset = _uiState.value.calibrationOffset
        val level = soundLevelFromRms(rms, offset)
        val peak = soundLevelFromRms(peakRms, offset)
        stats.add(level, peak)
        _uiState.update { state ->
            state.copy(
                levelDb = level,
                samples = (state.samples + level).takeLast(SOUND_WINDOW_BLOCKS),
                stats = stats.snapshot(),
            )
        }
    }

    private fun failRecording() {
        recordJob = null
        _uiState.update { state ->
            state.copy(isRunning = false, levelDb = null, error = SoundMeterError.RECORD_FAILED)
        }
    }

    private fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}
