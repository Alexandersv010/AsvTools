package com.alexandersv010.asvtools.feature.networktools.discovery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel del descubrimiento.
 *
 * La búsqueda corre en el gestor central de tareas: sigue al salir de la
 * pantalla y se puede cancelar desde la tarjeta o la notificación. El último
 * resultado se conserva en memoria durante la sesión.
 */
@HiltViewModel
class DiscoveryViewModel @Inject constructor(
    scanRepository: ScanRepository,
    private val engine: DiscoveryEngine,
    private val taskManager: TaskManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableUiState: MutableStateFlow<DiscoveryUiState> get() = sharedState
    val uiState: StateFlow<DiscoveryUiState> = sharedState.asStateFlow()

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
        if (mutableUiState.value.isSearching || taskManager.isActive(TASK_ID)) return

        val searching = context.getString(R.string.task_phase_scanning)
        mutableUiState.value = DiscoveryUiState(
            phase = DiscoveryPhase.SEARCHING,
            progress = 0f,
        )

        taskManager.launch(
            id = TASK_ID,
            toolId = TaskTool.DISCOVERY.key,
            title = context.getString(R.string.task_tool_discovery),
            phase = searching,
        ) {
            runDiscovery(searching)
        }
    }

    private suspend fun TaskReporter.runDiscovery(searching: String) {
        try {
            val result = engine.discover { progress ->
                mutableUiState.update { state ->
                    if (state.phase == DiscoveryPhase.SEARCHING) {
                        state.copy(progress = progress.coerceIn(0f, 1f))
                    } else {
                        state
                    }
                }
                update(progress.coerceIn(0f, 1f), searching)
            }

            val devices = result.devices.map(::enrichWithLastScan)
            val failed = result.hadFailure && devices.isEmpty()

            mutableUiState.update { state ->
                state.copy(
                    phase = if (failed) DiscoveryPhase.FAILED else DiscoveryPhase.FINISHED,
                    progress = 1f,
                    devices = if (failed) emptyList() else devices,
                )
            }
            if (failed) throw IllegalStateException("discovery failed")
            update(1f, searching)
        } catch (cancelled: CancellationException) {
            mutableUiState.update { state -> state.copy(phase = DiscoveryPhase.CANCELLED) }
            throw cancelled
        } catch (error: Exception) {
            mutableUiState.update { state ->
                if (state.phase == DiscoveryPhase.FAILED) {
                    state
                } else {
                    state.copy(
                        phase = DiscoveryPhase.FAILED,
                        progress = 1f,
                        devices = emptyList(),
                    )
                }
            }
            throw error
        }
    }

    fun cancelDiscovery() {
        if (mutableUiState.value.phase == DiscoveryPhase.SEARCHING) {
            mutableUiState.update { state -> state.copy(phase = DiscoveryPhase.CANCELLED) }
            taskManager.cancel(TASK_ID)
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

    private companion object {
        const val TASK_ID = "discovery"
        val sharedState = MutableStateFlow(DiscoveryUiState())
    }
}
