package com.alexandersv010.asvtools.feature.audio.spectrum

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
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
 * ViewModel del analizador de espectro.
 *
 * La captura vive en un solo trabajo de corrutinas y se libera al pausar, al
 * salir de la pantalla o al pulsar Pausa. La FFT se calcula fuera del hilo
 * principal y solo se publican las barras, la frecuencia dominante y el pico.
 */
@HiltViewModel
class SpectrumViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val hasMicrophone = context.packageManager.hasSystemFeature(
        PackageManager.FEATURE_MICROPHONE,
    )

    private val _uiState = MutableStateFlow(SpectrumUiState(hasMicrophone = hasMicrophone))
    val uiState: StateFlow<SpectrumUiState> = _uiState.asStateFlow()

    private var recordJob: Job? = null
    private var visible = false

    /** La pantalla entra en primer plano: captura si no está en pausa. */
    fun onScreenVisible() {
        visible = true
        if (!_uiState.value.isPaused) start()
    }

    /** La pantalla deja de estar visible: se corta el micrófono. */
    fun onScreenHidden() {
        visible = false
        stopJob()
    }

    /** Resultado del permiso de micrófono. */
    fun onPermissionChanged(granted: Boolean) {
        if (granted) {
            _uiState.update { state -> state.copy(error = null) }
            if (visible && !_uiState.value.isPaused) start()
        } else {
            stopJob()
            _uiState.update { state ->
                state.copy(isRunning = false, error = SpectrumError.PERMISSION_DENIED)
            }
        }
    }

    /** Pausa o reanuda la captura y la gráfica. */
    fun togglePause() {
        val state = _uiState.value
        if (state.isPaused) {
            _uiState.update { current -> current.copy(isPaused = false) }
            start()
        } else {
            _uiState.update { current -> current.copy(isPaused = true) }
            stopJob()
        }
    }

    fun setWindow(window: SpectrumWindow) {
        if (_uiState.value.window == window) return
        _uiState.update { current -> current.copy(window = window) }
        if (_uiState.value.isRunning) {
            stopJob()
            start()
        }
    }

    fun setScale(scale: SpectrumScale) {
        if (_uiState.value.scale == scale) return
        _uiState.update { current -> current.copy(scale = scale) }
    }

    private fun start() {
        if (recordJob != null || !hasMicrophone) return
        if (!hasRecordPermission()) {
            _uiState.update { state ->
                state.copy(isRunning = false, error = SpectrumError.PERMISSION_DENIED)
            }
            return
        }

        _uiState.update { state -> state.copy(isRunning = true, error = null) }
        val job = viewModelScope.launch(Dispatchers.IO) {
            val recorder = SpectrumRecorder()
            if (!recorder.start()) {
                withContext(Dispatchers.Main.immediate) { failRecording() }
                return@launch
            }
            try {
                while (isActive) {
                    val window = _uiState.value.window
                    val samples = recorder.readSamples(window.samples) ?: break
                    val magnitudes = SpectrumMath.magnitudes(samples, window.samples)
                    val dominant = SpectrumMath.dominantFrequency(
                        magnitudes = magnitudes,
                        sampleRate = SpectrumMath.SAMPLE_RATE,
                        windowSize = window.samples,
                    )
                    val peak = SpectrumMath.peakDb(magnitudes)
                    val scale = _uiState.value.scale
                    val minDb = when (scale) {
                        SpectrumScale.WIDE -> -90.0
                        SpectrumScale.NARROW -> -40.0
                        SpectrumScale.AUTO -> ((peak ?: -80.0) - scale.minSpanDb)
                            .coerceIn(-110.0, -15.0)
                    }
                    val bars = SpectrumMath.logBuckets(
                        magnitudes = magnitudes,
                        sampleRate = SpectrumMath.SAMPLE_RATE,
                        windowSize = window.samples,
                        bars = SpectrumMath.DEFAULT_BARS,
                        minFrequencyHz = SpectrumMath.MIN_FREQUENCY_HZ,
                        minDb = minDb,
                        maxDb = 0.0,
                    )
                    withContext(Dispatchers.Main.immediate) {
                        if (recordJob != null) {
                            _uiState.update { state ->
                                state.copy(bars = bars, dominantHz = dominant, peakDb = peak)
                            }
                        }
                    }
                }
                if (isActive) {
                    withContext(Dispatchers.Main.immediate) { failRecording() }
                }
            } finally {
                recorder.stop()
            }
        }
        recordJob = job
        job.invokeOnCompletion { if (recordJob === job) recordJob = null }
    }

    private fun stopJob() {
        recordJob?.cancel()
        recordJob = null
        _uiState.update { state -> state.copy(isRunning = false) }
    }

    private fun failRecording() {
        recordJob = null
        _uiState.update { state ->
            state.copy(isRunning = false, error = SpectrumError.RECORD_FAILED)
        }
    }

    private fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    override fun onCleared() {
        visible = false
        stopJob()
        super.onCleared()
    }
}
