package com.alexandersv010.asvtools.feature.sensors.tuner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Afinador con el micrófono.
 *
 * Captura ventanas de 44,1 kHz en un solo trabajo y detecta el tono con
 * [TunerMath]. La frecuencia se suaviza entre ventanas y la nota se recalcula
 * al cambiar la referencia o el instrumento. Al parar, pausar o salir se
 * libera el micrófono: no queda captura en segundo plano.
 */
@HiltViewModel
class TunerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: TunerPreferences,
) : ViewModel() {

    private val hasMicrophone = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_MICROPHONE,
    )

    private val _uiState = MutableStateFlow(
        TunerUiState(
            hasMicrophone = hasMicrophone,
            hasPermission = hasRecordPermission(),
        ),
    )
    val uiState: StateFlow<TunerUiState> = _uiState.asStateFlow()

    private var recordJob: Job? = null
    private var smoothedHz: Double? = null
    private var lastFrequencyHz: Double? = null
    private var misses = 0

    init {
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _uiState.update { state ->
                    derive(state.copy(
                        referenceA4 = settings.referenceA4,
                        instrument = settings.instrument,
                    ))
                }
            }
        }
    }

    /** Empieza a escuchar; sin micrófono o permiso muestra el error. */
    fun start() {
        if (_uiState.value.isRunning) return
        if (!hasMicrophone) {
            _uiState.update { state -> state.copy(error = TunerError.NO_MICROPHONE) }
            return
        }
        if (!hasRecordPermission()) {
            _uiState.update { state -> state.copy(error = TunerError.PERMISSION) }
            return
        }

        smoothedHz = null
        lastFrequencyHz = null
        misses = 0
        _uiState.update { state ->
            state.copy(
                isRunning = true,
                error = null,
                note = null,
                nearestString = null,
                volumeFraction = 0f,
            )
        }

        recordJob = viewModelScope.launch(Dispatchers.IO) {
            val recorder = TunerRecorder()
            if (!recorder.start()) {
                withContext(Dispatchers.Main.immediate) { failRecording() }
                return@launch
            }
            try {
                while (isActive) {
                    val window = recorder.readWindow() ?: break
                    val detection = TunerMath.detectPitch(window)
                    withContext(Dispatchers.Main.immediate) { publish(detection) }
                }
                if (isActive) {
                    withContext(Dispatchers.Main.immediate) { failRecording() }
                }
            } finally {
                recorder.stop()
            }
        }
    }

    /** Para la captura y libera el micrófono. */
    fun stop() {
        recordJob?.cancel()
        recordJob = null
        smoothedHz = null
        lastFrequencyHz = null
        misses = 0
        _uiState.update { state ->
            state.copy(
                isRunning = false,
                note = null,
                nearestString = null,
                volumeFraction = 0f,
            )
        }
    }

    /** La pantalla deja de estar visible: no se captura nada. */
    fun onScreenHidden() {
        stop()
    }

    /** Relee el permiso tras concederlo o denegarlo. */
    fun refreshPermission() {
        val granted = hasRecordPermission()
        _uiState.update { state ->
            state.copy(
                hasPermission = granted,
                error = if (granted) null else state.error,
            )
        }
    }

    /** Cambia la referencia A4 sin guardarla todavía (deslizador). */
    fun previewReferenceA4(value: Double) {
        _uiState.update { state ->
            derive(state.copy(referenceA4 = TunerMath.clampReferenceA4(value)))
        }
    }

    /** Guarda la referencia elegida. */
    fun commitReferenceA4() {
        val value = _uiState.value.referenceA4
        viewModelScope.launch { preferences.setReferenceA4(value) }
    }

    fun setInstrument(instrument: Instrument) {
        if (_uiState.value.instrument == instrument) return
        _uiState.update { state -> derive(state.copy(instrument = instrument)) }
        viewModelScope.launch { preferences.setInstrument(instrument) }
    }

    private fun publish(detection: PitchDetection) {
        val volume = TunerMath.volumeFraction(detection.rms)
        val frequency = detection.frequencyHz
        if (frequency == null) {
            misses++
            val hideNote = misses >= MISS_LIMIT
            _uiState.update { state ->
                state.copy(
                    volumeFraction = volume,
                    note = if (hideNote) null else state.note,
                    nearestString = if (hideNote) null else state.nearestString,
                )
            }
            return
        }

        misses = 0
        val previous = smoothedHz
        val smoothed = if (previous == null ||
            abs(TunerMath.centsBetween(frequency, previous)) > SNAP_CENTS
        ) {
            frequency
        } else {
            previous + SMOOTHING_ALPHA * (frequency - previous)
        }
        smoothedHz = smoothed
        lastFrequencyHz = smoothed

        _uiState.update { state ->
            derive(state.copy(volumeFraction = volume, error = null))
        }
    }

    /** Recalcula la nota y la cuerda con la referencia y el instrumento actuales. */
    private fun derive(state: TunerUiState): TunerUiState {
        val frequency = lastFrequencyHz ?: return state.copy(nearestString = null)
        return state.copy(
            note = TunerMath.noteForFrequency(frequency, state.referenceA4),
            nearestString = TunerMath.nearestString(
                frequencyHz = frequency,
                instrument = state.instrument,
                a4Hz = state.referenceA4,
            ),
        )
    }

    private fun failRecording() {
        recordJob = null
        _uiState.update { state ->
            state.copy(
                isRunning = false,
                note = null,
                nearestString = null,
                volumeFraction = 0f,
                error = TunerError.RECORD_FAILED,
            )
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

    private companion object {
        const val MISS_LIMIT = 3
        const val SMOOTHING_ALPHA = 0.35
        const val SNAP_CENTS = 200.0
    }
}
