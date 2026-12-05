package com.alexandersv010.asvtools.feature.speedtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.repository.SpeedTestResultRepository
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del test de velocidad.
 *
 * Lanza las tres fases en un solo job (no se pueden solapar dos tests), publica
 * el progreso con StateFlow (el test sobrevive a la rotación) y guarda el
 * resultado en Room al terminar. Si la app pasa a segundo plano o el usuario
 * cancela, el job se detiene de verdad.
 */
@HiltViewModel
class SpeedTestViewModel @Inject constructor(
    private val engine: SpeedTestEngine,
    private val targetsRepository: SpeedTestTargetsRepository,
    private val resultRepository: SpeedTestResultRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpeedTestUiState())
    val uiState: StateFlow<SpeedTestUiState> = _uiState.asStateFlow()

    /** Servidores configurados en Ajustes (se usan al empezar el test). */
    val targets: StateFlow<SpeedTestTargets> = targetsRepository.targets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpeedTestTargets(),
    )

    private var testJob: Job? = null
    private var cancelledByBackground = false

    /** Lanza un test completo; si ya hay uno en marcha, no hace nada. */
    fun startTest() {
        if (testJob?.isActive == true) return

        val currentTargets = targets.value
        cancelledByBackground = false

        _uiState.value = SpeedTestUiState(
            phase = SpeedTestPhase.LATENCY,
            phaseProgress = 0f,
            serverUrl = "${currentTargets.latencyHost}:${currentTargets.latencyPort}",
        )

        testJob = viewModelScope.launch {
            val startedAt = System.currentTimeMillis()

            try {
                val latency = engine.measureLatency(currentTargets) { progress ->
                    _uiState.update { state ->
                        state.copy(
                            phase = SpeedTestPhase.LATENCY,
                            phaseProgress = progress.fraction,
                            instantMbps = 0.0,
                            peakMbps = 0.0,
                        )
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.DOWNLOAD,
                        phaseProgress = 0f,
                        pingMs = latency.pingMs,
                        jitterMs = latency.jitterMs,
                        instantMbps = 0.0,
                        peakMbps = 0.0,
                    )
                }

                val download = engine.measureDownload(currentTargets) { progress ->
                    _uiState.update { state ->
                        state.copy(
                            phase = SpeedTestPhase.DOWNLOAD,
                            phaseProgress = progress.fraction,
                            instantMbps = progress.instantMbps,
                            peakMbps = progress.peakMbps,
                        )
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.UPLOAD,
                        phaseProgress = 0f,
                        downloadMbps = download.averageMbps,
                        downloadPeakMbps = download.peakMbps,
                        instantMbps = 0.0,
                        peakMbps = 0.0,
                    )
                }

                val upload = engine.measureUpload(currentTargets) { progress ->
                    _uiState.update { state ->
                        state.copy(
                            phase = SpeedTestPhase.UPLOAD,
                            phaseProgress = progress.fraction,
                            instantMbps = progress.instantMbps,
                            peakMbps = progress.peakMbps,
                        )
                    }
                }

                val result = SpeedTestResultEntity(
                    timestamp = startedAt,
                    pingMs = latency.pingMs,
                    jitterMs = latency.jitterMs,
                    downloadMbps = download.averageMbps,
                    downloadPeakMbps = download.peakMbps,
                    uploadMbps = upload.averageMbps,
                    uploadPeakMbps = upload.peakMbps,
                    serverUrl = "${currentTargets.latencyHost}:${currentTargets.latencyPort}",
                    error = null,
                )

                val savedId = withContext(Dispatchers.IO) {
                    resultRepository.saveResult(result)
                }

                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FINISHED,
                        instantMbps = upload.averageMbps,
                        peakMbps = upload.peakMbps,
                        phaseProgress = 1f,
                        uploadMbps = upload.averageMbps,
                        uploadPeakMbps = upload.peakMbps,
                        savedResultId = savedId,
                        completedAt = System.currentTimeMillis(),
                    )
                }
            } catch (cancelled: CancellationException) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.CANCELLED,
                        cancelledByBackground = cancelledByBackground,
                        instantMbps = 0.0,
                    )
                }
            } catch (error: SpeedTestException) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FAILED,
                        error = error.error,
                        instantMbps = 0.0,
                    )
                }
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(
                        phase = SpeedTestPhase.FAILED,
                        error = SpeedTestError.UNEXPECTED,
                        instantMbps = 0.0,
                    )
                }
            }
        }
    }

    /** Cancela el test en marcha (botón "Cancelar"). */
    fun cancelTest() {
        if (!_uiState.value.isRunning) return
        cancelledByBackground = false
        // Primero cancelar el job y luego cerrar la E/S: así la IOException
        // resultante se detecta como cancelación y no como error de red.
        testJob?.cancel()
        engine.cancelActiveTransfer()
    }

    /** La app pasa a segundo plano: se cancela y se avisa. */
    fun onAppMovedToBackground() {
        if (!_uiState.value.isRunning) return
        cancelledByBackground = true
        testJob?.cancel()
        engine.cancelActiveTransfer()
    }
}
