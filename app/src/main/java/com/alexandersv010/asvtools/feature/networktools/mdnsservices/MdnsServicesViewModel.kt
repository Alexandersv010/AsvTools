package com.alexandersv010.asvtools.feature.networktools.mdnsservices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Fase del explorador de servicios mDNS. */
enum class MdnsServicesPhase {
    IDLE,
    SCANNING,
    FINISHED,
    CANCELLED,
    FAILED,
}

/** Estado visible de los servicios mDNS agrupados por tipo. */
data class MdnsServicesUiState(
    val phase: MdnsServicesPhase = MdnsServicesPhase.IDLE,
    val groups: List<MdnsServiceGroup> = emptyList(),
    val totalServices: Int = 0,
) {
    val isScanning: Boolean get() = phase == MdnsServicesPhase.SCANNING
}

/**
 * ViewModel del explorador mDNS.
 *
 * El escaneo corre en un trabajo cancelable; al parar o salir se conserva lo
 * encontrado hasta ese momento. Una búsqueda nueva reemplaza la lista.
 */
@HiltViewModel
class MdnsServicesViewModel @Inject constructor(
    private val browser: MdnsServicesBrowser,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MdnsServicesUiState())
    val uiState: StateFlow<MdnsServicesUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null
    private var generation = 0

    fun scan() {
        if (_uiState.value.isScanning) return
        val current = ++generation
        scanJob?.cancel()
        _uiState.value = MdnsServicesUiState(phase = MdnsServicesPhase.SCANNING)

        val job = viewModelScope.launch {
            try {
                browser.scan { services ->
                    if (generation == current) {
                        _uiState.update { state ->
                            state.copy(
                                groups = MdnsServicesMath.group(services),
                                totalServices = services.size,
                            )
                        }
                    }
                }
                if (generation == current) {
                    _uiState.update { state -> state.copy(phase = MdnsServicesPhase.FINISHED) }
                }
            } catch (cancelled: CancellationException) {
                if (generation == current) {
                    _uiState.update { state -> state.copy(phase = MdnsServicesPhase.CANCELLED) }
                }
                throw cancelled
            } catch (_: Exception) {
                if (generation == current) {
                    _uiState.update { state -> state.copy(phase = MdnsServicesPhase.FAILED) }
                }
            }
        }
        scanJob = job
        job.invokeOnCompletion { if (scanJob === job) scanJob = null }
    }

    fun stop() {
        if (_uiState.value.phase != MdnsServicesPhase.SCANNING) return
        generation++
        scanJob?.cancel()
        scanJob = null
        _uiState.update { state -> state.copy(phase = MdnsServicesPhase.CANCELLED) }
    }

    override fun onCleared() {
        generation++
        scanJob?.cancel()
        scanJob = null
        super.onCleared()
    }
}
