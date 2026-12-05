package com.alexandersv010.asvtools.feature.networktools.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel del descubrimiento.
 *
 * Lee el último escaneo de red solo para enriquecer MAC/fabricante cuando el
 * host coincide; no escribe en Room. El resultado vive en memoria durante la
 * sesión y cada búsqueda reemplaza al anterior.
 */
@HiltViewModel
class DiscoveryViewModel @Inject constructor(
    scanRepository: ScanRepository,
    private val engine: DiscoveryEngine,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = mutableUiState.asStateFlow()

    private var discoveryJob: Job? = null
    private var generation = 0
    private var scanDevicesByIp: Map<String, DeviceEntity> = emptyMap()
    private var scanDevicesByHost: Map<String, DeviceEntity> = emptyMap()

    init {
        viewModelScope.launch {
            scanRepository.observeScans().collect { scans ->
                val devices = scans.firstOrNull()?.devices.orEmpty()
                scanDevicesByIp = devices.associateBy { device -> device.ip }
                scanDevicesByHost = devices
                    .mapNotNull { device ->
                        val hostname = device.hostname
                            ?.trim()
                            ?.lowercase()
                            ?.takeIf { value -> value.isNotBlank() }
                        hostname?.let { host -> host to device }
                    }
                    .toMap()
            }
        }
    }

    fun startDiscovery() {
        if (mutableUiState.value.isSearching) return

        val currentGeneration = ++generation
        discoveryJob?.cancel()

        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            mutableUiState.value = DiscoveryUiState(
                phase = DiscoveryPhase.SEARCHING,
                progress = 0f,
            )

            try {
                val result = engine.discover { progress ->
                    if (generation == currentGeneration) {
                        mutableUiState.update { state ->
                            if (state.phase == DiscoveryPhase.SEARCHING) {
                                state.copy(progress = progress.coerceIn(0f, 1f))
                            } else {
                                state
                            }
                        }
                    }
                }

                if (generation != currentGeneration) return@launch

                val devices = result.devices.map(::enrichWithLastScan)
                val failed = result.hadFailure && devices.isEmpty()

                mutableUiState.update { state ->
                    state.copy(
                        phase = if (failed) {
                            DiscoveryPhase.FAILED
                        } else {
                            DiscoveryPhase.FINISHED
                        },
                        progress = 1f,
                        devices = if (failed) emptyList() else devices,
                    )
                }
            } catch (cancelled: CancellationException) {
                if (generation == currentGeneration) {
                    mutableUiState.update { state ->
                        state.copy(phase = DiscoveryPhase.CANCELLED)
                    }
                }
                throw cancelled
            } catch (_: Exception) {
                if (generation == currentGeneration) {
                    mutableUiState.update { state ->
                        state.copy(
                            phase = DiscoveryPhase.FAILED,
                            progress = 1f,
                            devices = emptyList(),
                        )
                    }
                }
            }
        }

        discoveryJob = job
        job.invokeOnCompletion { if (discoveryJob === job) discoveryJob = null }
        job.start()
    }

    fun cancelDiscovery() {
        generation++
        discoveryJob?.cancel()
        discoveryJob = null
        mutableUiState.update { state ->
            if (state.phase == DiscoveryPhase.SEARCHING) {
                state.copy(phase = DiscoveryPhase.CANCELLED)
            } else {
                state
            }
        }
    }

    private fun enrichWithLastScan(device: DiscoveredDevice): DiscoveredDevice {
        val entity = device.ipv4
            ?.let { ip -> scanDevicesByIp[ip] }
            ?: device.host
                ?.trim()
                ?.lowercase()
                ?.let { host -> scanDevicesByHost[host] }

        return if (entity == null) {
            device
        } else {
            device.copy(
                mac = entity.mac?.takeIf { value -> value.isNotBlank() },
                vendor = entity.vendor?.takeIf { value -> value.isNotBlank() },
            )
        }
    }
}
