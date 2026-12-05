package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.repository.BufferbloatRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityMonitor
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestServer
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestServerCatalog
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargets
import com.alexandersv010.asvtools.feature.speedtest.data.SpeedTestTargetsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del test de bufferbloat.
 *
 * Resuelve el host estable (monitor de estabilidad, gateway o servidor del
 * speedtest) y el servidor de carga (el elegido en el speedtest; Cloudflare en
 * «automático»), ejecuta las tres fases y guarda el resultado en Room.
 */
@HiltViewModel
class BufferbloatViewModel @Inject constructor(
    private val engine: BufferbloatEngine,
    private val repository: BufferbloatRepository,
    private val stabilityMonitor: StabilityMonitor,
    private val networkInfoProvider: NetworkInfoProvider,
    private val targetsRepository: SpeedTestTargetsRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(BufferbloatUiState())
    val uiState: StateFlow<BufferbloatUiState> = mutableUiState.asStateFlow()

    private var testJob: Job? = null

    fun startTest() {
        if (testJob?.isActive == true) return

        val startedAt = System.currentTimeMillis()
        mutableUiState.value = BufferbloatUiState(
            phase = BufferbloatPhase.BASELINE,
            progress = BufferbloatProgress(
                phase = BufferbloatPhase.BASELINE,
                fraction = 0f,
                remainingMs = BufferbloatThresholds.BASELINE_DURATION_MS,
            ),
        )

        testJob = viewModelScope.launch {
            val savedId = AtomicLong(0L)
            try {
                val targets = targetsRepository.targets.first()
                val selectedId = targetsRepository.selectedServerId.first()
                val server = resolveLoadServer(selectedId = selectedId, targets = targets)

                val lookup = withContext(Dispatchers.IO) { networkInfoProvider.lookup() }
                if (lookup is NetworkLookupResult.NoNetwork) {
                    throw BufferbloatException(BufferbloatError.NO_NETWORK)
                }

                val gateway = (lookup as? NetworkLookupResult.Available)?.snapshot?.gatewayIp
                val host = stabilityMonitor.state.value.host
                    .takeIf { value -> value.isNotBlank() }
                    ?: gateway
                    ?: server.latencyHost

                mutableUiState.update { state ->
                    state.copy(
                        phase = BufferbloatPhase.BASELINE,
                        host = host,
                        loadServer = server.name,
                        error = null,
                    )
                }

                val measurement = engine.measure(
                    host = host,
                    loadUrl = server.downloadUrl,
                ) { progress ->
                    mutableUiState.update { state ->
                        state.copy(
                            phase = progress.phase,
                            progress = progress,
                            baselineMs = progress.baselineMs ?: state.baselineMs,
                            loadedMs = progress.loadedMs ?: state.loadedMs,
                        )
                    }
                }

                val result = BufferbloatResultEntity(
                    timestamp = startedAt,
                    host = host,
                    loadServer = server.name,
                    baselineMs = measurement.baselineMs,
                    loadedMs = measurement.loadedMs,
                    recoveryMs = measurement.recoveryMs,
                    baselineP95Ms = measurement.baselineP95Ms,
                    loadedP95Ms = measurement.loadedP95Ms,
                    deltaMs = measurement.deltaMs,
                    increasePercent = measurement.increasePercent,
                    grade = measurement.grade.name,
                    reliable = measurement.reliable,
                    loadBytes = measurement.loadBytes,
                    baselineSamples = measurement.baselineSamples,
                    loadedSamples = measurement.loadedSamples,
                )

                val resultId = withContext(Dispatchers.IO) {
                    try {
                        repository.saveResult(result).also { id -> savedId.set(id) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        0L
                    }
                }

                // Si el usuario canceló mientras se guardaba, se borra la fila
                // recién insertada para que «cancelar» descarte el resultado.
                currentCoroutineContext().ensureActive()

                mutableUiState.update { state ->
                    if (state.phase == BufferbloatPhase.CANCELLED) {
                        state
                    } else {
                        state.copy(
                        phase = BufferbloatPhase.FINISHED,
                        progress = BufferbloatProgress(
                            phase = BufferbloatPhase.FINISHED,
                            fraction = 1f,
                            remainingMs = 0L,
                            baselineMs = measurement.baselineMs,
                            loadedMs = measurement.loadedMs,
                        ),
                        baselineMs = measurement.baselineMs,
                        loadedMs = measurement.loadedMs,
                        deltaMs = measurement.deltaMs,
                        increasePercent = measurement.increasePercent,
                        grade = measurement.grade,
                        reliable = measurement.reliable,
                        loadBytes = measurement.loadBytes,
                        savedResultId = resultId.takeIf { id -> id > 0L },
                        error = null,
                        )
                    }
                }

                if (mutableUiState.value.phase == BufferbloatPhase.CANCELLED) {
                    deleteSavedResult(resultId = resultId)
                }
            } catch (cancelled: CancellationException) {
                deleteSavedResult(resultId = savedId.get())
                mutableUiState.update { state ->
                    state.copy(
                        phase = BufferbloatPhase.CANCELLED,
                        savedResultId = null,
                        progress = BufferbloatProgress(
                            phase = BufferbloatPhase.CANCELLED,
                            fraction = 0f,
                            remainingMs = 0L,
                        ),
                    )
                }
                throw cancelled
            } catch (error: BufferbloatException) {
                mutableUiState.update { state ->
                    state.copy(phase = BufferbloatPhase.FAILED, error = error.error)
                }
            } catch (_: Exception) {
                mutableUiState.update { state ->
                    state.copy(phase = BufferbloatPhase.FAILED, error = BufferbloatError.UNEXPECTED)
                }
            }
        }
    }

    /** Cancela y descarta el resultado: no se guarda nada en Room. */
    fun cancelTest() {
        if (!mutableUiState.value.isRunning) return

        testJob?.cancel()
        engine.cancel()
        mutableUiState.update { state ->
            state.copy(
                phase = BufferbloatPhase.CANCELLED,
                savedResultId = null,
                progress = BufferbloatProgress(
                    phase = BufferbloatPhase.CANCELLED,
                    fraction = 0f,
                    remainingMs = 0L,
                ),
            )
        }
    }

    private suspend fun deleteSavedResult(resultId: Long) {
        if (resultId <= 0L) return
        withContext(NonCancellable + Dispatchers.IO) {
            runCatching { repository.deleteResult(resultId) }
        }
    }

    private suspend fun resolveLoadServer(
        selectedId: String,
        targets: SpeedTestTargets,
    ): SpeedTestServer {
        val fallback = SpeedTestServerCatalog.servers.first()
        val custom = SpeedTestServerCatalog.customServer(targets)

        return when (selectedId) {
            SpeedTestServerCatalog.CUSTOM_ID -> custom ?: fallback
            SpeedTestServerCatalog.AUTO_ID -> fallback
            else -> SpeedTestServerCatalog.servers
                .firstOrNull { server -> server.id == selectedId }
                ?: fallback
        }
    }
}
