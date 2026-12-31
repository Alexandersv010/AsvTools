package com.alexandersv010.asvtools.feature.networktools.portscan

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.InetAddress
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del escáner de puertos.
 *
 * Carga los dispositivos del último escaneo de red para elegir el host, valida
 * lo que se escribe y lanza el escaneo en segundo plano. Solo se actualiza el
 * estado del escaneo activo: cancelar y empezar otro no mezcla resultados.
 */
@HiltViewModel
class PortScanViewModel @Inject constructor(
    scanRepository: ScanRepository,
    private val scanner: PortScanner,
    savedStateHandle: SavedStateHandle,
    private val taskManager: TaskManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val initialHost: String = savedStateHandle.get<String>("host").orEmpty()

    private val mutableUiState: MutableStateFlow<PortScanUiState> get() = sharedState
    val uiState: StateFlow<PortScanUiState> = sharedState.asStateFlow()

    private var hasLoadedHost = false

    init {
        if (initialHost.isNotBlank() && sharedState.value.host.isBlank()) {
            sharedState.value = PortScanUiState(
                host = initialHost,
                isPublicHost = PortScanValidator.isPublicIp(initialHost),
            )
        }
        viewModelScope.launch {
            scanRepository.observeScans().collect { scans ->
                val latest = scans.firstOrNull() ?: return@collect
                val options = latest.devices
                    .sortedBy { device -> device.ip }
                    .map { device ->
                        PortScanHostOption(
                            host = device.ip,
                            label = device.hostname?.takeIf { it.isNotBlank() } ?: device.ip,
                        )
                    }

                if (!hasLoadedHost && options.isNotEmpty()) {
                    hasLoadedHost = true
                    val defaultHost = latest.scan.gatewayIp
                        ?.takeIf { gateway -> options.any { option -> option.host == gateway } }
                        ?: options.first().host

                    mutableUiState.update { state ->
                        val selectedHost = state.host.ifBlank { defaultHost }
                        state.copy(
                            hostOptions = options,
                            host = selectedHost,
                            isPublicHost = PortScanValidator.isPublicIp(selectedHost),
                        )
                    }
                } else {
                    mutableUiState.update { state -> state.copy(hostOptions = options) }
                }
            }
        }
    }

    /** Edita el host a mano; si había un resultado, lo descarta. */
    fun onHostChanged(rawHost: String) {
        if (mutableUiState.value.isScanning) return
        mutableUiState.update { state ->
            state.copy(
                host = rawHost,
                phase = PortScanPhase.IDLE,
                progress = PortScanProgress(),
                results = emptyList(),
                notice = null,
                isPublicHost = PortScanValidator.isPublicIp(rawHost),
            )
        }
    }

    /** Elige un dispositivo del último escaneo guardado. */
    fun onDeviceSelected(host: String) {
        onHostChanged(host)
    }

    /** Activa o desactiva todos los puertos comunes. */
    fun onAllCommonPortsToggled() {
        if (mutableUiState.value.isScanning) return
        mutableUiState.update { state ->
            val ports = if (state.allCommonSelected) {
                emptySet()
            } else {
                PortScanPorts.commonPorts
            }
            state.copy(
                selectedPorts = ports,
                phase = PortScanPhase.IDLE,
                progress = PortScanProgress(),
                results = emptyList(),
                notice = null,
            )
        }
    }

    /** Activa o desactiva un puerto concreto. */
    fun onPortToggled(port: Int) {
        if (mutableUiState.value.isScanning) return
        mutableUiState.update { state ->
            val ports = if (port in state.selectedPorts) {
                state.selectedPorts - port
            } else {
                state.selectedPorts + port
            }
            state.copy(
                selectedPorts = ports,
                phase = PortScanPhase.IDLE,
                progress = PortScanProgress(),
                results = emptyList(),
                notice = null,
            )
        }
    }

    /** Lee puertos libres o rangos escritos a mano; conserva los atajos. */
    fun onCustomPortsChanged(raw: String) {
        if (mutableUiState.value.isScanning) return
        val parsed = PortScanCustomPorts.parse(raw)
        mutableUiState.update { state ->
            state.copy(
                customPortsText = raw,
                customPorts = parsed?.toSet() ?: emptySet(),
                customPortsInvalid = parsed == null,
                phase = PortScanPhase.IDLE,
                progress = PortScanProgress(),
                results = emptyList(),
                notice = null,
            )
        }
    }

    /** Lanza el escaneo del host y los puertos elegidos. */
    fun startScan() {
        val state = mutableUiState.value
        if (state.isScanning || !state.canScan) return

        val host = PortScanValidator.normalize(state.host)
        val ports = (state.selectedPorts + state.customPorts).sorted()
        val title = context.getString(R.string.task_tool_port_scan)
        val scanningPhase = context.getString(R.string.task_phase_scanning)

        mutableUiState.update { current ->
            current.copy(
                phase = PortScanPhase.SCANNING,
                progress = PortScanProgress(completed = 0, total = ports.size),
                results = emptyList(),
                notice = null,
            )
        }

        taskManager.launch(
            id = TASK_ID,
            toolId = TaskTool.PORT_SCAN.key,
            title = title,
            phase = scanningPhase,
        ) { reportScan(host, ports, scanningPhase) }
    }

    private suspend fun TaskReporter.reportScan(
        host: String,
        ports: List<Int>,
        scanningPhase: String,
    ) {
        try {
            val addresses = try {
                withContext(Dispatchers.IO) { InetAddress.getAllByName(host) }
            } catch (_: IOException) {
                emptyArray()
            }

            if (addresses.isEmpty()) {
                mutableUiState.update { current ->
                    current.copy(
                        phase = PortScanPhase.FAILED,
                        notice = PortScanNotice.HOST_UNREACHABLE,
                        progress = PortScanProgress(),
                    )
                }
                throw IllegalStateException("host unreachable")
            }

            val isPublic = addresses.any { address ->
                !PortScanValidator.isPrivateAddress(address)
            }
            mutableUiState.update { current ->
                current.copy(isPublicHost = isPublic)
            }

            val results = scanner.scan(host = host, ports = ports) { progress ->
                mutableUiState.update { current ->
                    if (current.phase == PortScanPhase.SCANNING) {
                        current.copy(progress = progress)
                    } else {
                        current
                    }
                }
                val fraction = if (progress.total > 0) {
                    progress.completed.toFloat() / progress.total.toFloat()
                } else {
                    null
                }
                update(fraction, scanningPhase)
            }

            mutableUiState.update { current ->
                current.copy(
                    phase = PortScanPhase.FINISHED,
                    progress = PortScanProgress(completed = ports.size, total = ports.size),
                    results = results,
                    notice = null,
                )
            }
            update(1f, scanningPhase)
        } catch (cancelled: CancellationException) {
            mutableUiState.update { current -> current.copy(phase = PortScanPhase.CANCELLED) }
            throw cancelled
        } catch (error: Exception) {
            mutableUiState.update { current ->
                if (current.phase == PortScanPhase.FAILED) {
                    current
                } else {
                    current.copy(phase = PortScanPhase.FAILED, notice = PortScanNotice.FAILED)
                }
            }
            throw error
        }
    }

    /** Cancela el escaneo en curso; los resultados a medias se descartan. */
    fun cancelScan() {
        if (mutableUiState.value.phase == PortScanPhase.SCANNING) {
            mutableUiState.update { state -> state.copy(phase = PortScanPhase.CANCELLED) }
            taskManager.cancel(TASK_ID)
        }
    }

    private companion object {
        const val TASK_ID = "port_scan"
        val sharedState = MutableStateFlow(
            PortScanUiState(host = "", isPublicHost = false),
        )
    }
}
