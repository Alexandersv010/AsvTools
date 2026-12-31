package com.alexandersv010.asvtools.feature.networkscan

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.repository.ScanRepository
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del analizador de red.
 *
 * Mantiene el escaneo vivo durante la rotación (el estado está aquí, no en la
 * pantalla) y lo cancela si la app pasa a segundo plano o el usuario pulsa
 * "Cancelar". El trabajo pesado corre en [NetworkScanner], fuera del hilo
 * principal.
 */
@HiltViewModel
class NetworkScanViewModel @Inject constructor(
    private val networkInfoProvider: NetworkInfoProvider,
    private val networkScanner: NetworkScanner,
    private val scanRepository: ScanRepository,
    private val deviceMemoryRepository: DeviceMemoryRepository,
    private val taskManager: TaskManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState: MutableStateFlow<NetworkScanUiState> get() = sharedState
    val uiState: StateFlow<NetworkScanUiState> = sharedState.asStateFlow()

    private var storedDevicesJob: Job? = null
    private var cancelNotice: ScanNotice? = null

    init {
        refreshNetwork()
    }

    /** Relee la red actual (al entrar en la pantalla o al volver a primer plano). */
    fun refreshNetwork() {
        if (_uiState.value.isScanning) return

        _uiState.update { state -> state.copy(isLoadingNetwork = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { networkInfoProvider.lookup() }
            if (_uiState.value.isScanning) {
                // Un escaneo empezó mientras se leía la red: no se pisa el estado.
                _uiState.update { state -> state.copy(isLoadingNetwork = false) }
                return@launch
            }

            _uiState.update { state ->
                when (result) {
                    is NetworkLookupResult.Available -> state.copy(
                        network = result.snapshot,
                        isLoadingNetwork = false,
                        notice = state.notice.takeUnless {
                            it == ScanNotice.NO_NETWORK || it == ScanNotice.NOT_LOCAL_NETWORK
                        },
                    )

                    NetworkLookupResult.NoNetwork -> state.copy(
                        network = null,
                        isLoadingNetwork = false,
                        notice = ScanNotice.NO_NETWORK,
                    )

                    NetworkLookupResult.NotLocalNetwork -> state.copy(
                        network = null,
                        isLoadingNetwork = false,
                        notice = ScanNotice.NOT_LOCAL_NETWORK,
                    )
                }
            }

            val snapshot = (_uiState.value.network) ?: return@launch
            observeStoredDevices(networkKey(snapshot))
        }
    }

    /** Sigue la lista guardada de la red actual (se actualiza al renombrar). */
    private fun observeStoredDevices(network: String) {
        storedDevicesJob?.cancel()
        storedDevicesJob = viewModelScope.launch {
            deviceMemoryRepository.observe(network).collect { rows ->
                val fresh = _uiState.value.freshDevices
                _uiState.update { state ->
                    if (state.isScanning) {
                        state
                    } else {
                        state.copy(devices = rows.map { row -> row.toCardModel(fresh[row.ip]) })
                    }
                }
            }
        }
    }

    /** Lanza un escaneo completo y guarda el resultado al terminar. */
    fun startScan() {
        if (taskManager.isActive(TASK_ID) || _uiState.value.isScanning) return

        val snapshot = _uiState.value.network
        if (snapshot == null) {
            refreshNetwork()
            return
        }

        val plan = ScanPlan.fromSnapshot(snapshot)
        if (plan == null) {
            _uiState.update { state -> state.copy(notice = ScanNotice.FAILED) }
            return
        }

        cancelNotice = null
        val scanningPhase = context.getString(R.string.task_phase_scanning)
        _uiState.update { state ->
            state.copy(
                phase = ScanPhase.SCANNING,
                stage = ScanStage.SWEEP,
                totalHosts = plan.totalHosts,
                scannedHosts = 0,
                foundIps = emptyList(),
                freshDevices = emptyMap(),
                savedScanId = null,
                notice = when {
                    plan.isLimitedToLocal24 -> ScanNotice.SUBNET_LIMITED
                    plan.isHostCapReached -> ScanNotice.HOSTS_CAPPED
                    else -> null
                },
            )
        }

        taskManager.launch(
            id = TASK_ID,
            toolId = TaskTool.NETWORK_SCAN.key,
            title = context.getString(R.string.task_tool_network_scan),
            phase = scanningPhase,
        ) {
            runNetworkScan(snapshot, plan, scanningPhase)
        }
    }

    private suspend fun TaskReporter.runNetworkScan(
        snapshot: NetworkSnapshot,
        plan: ScanPlan,
        scanningPhase: String,
    ) {
        val result = try {
            networkScanner.scan(plan) { progress ->
                _uiState.update { state ->
                    state.copy(
                        stage = progress.stage,
                        scannedHosts = progress.scanned,
                        totalHosts = progress.total,
                        foundIps = progress.foundIps,
                    )
                }
                val fraction = if (progress.total > 0) {
                    progress.scanned.toFloat() / progress.total.toFloat()
                } else {
                    null
                }
                update(fraction, scanningPhase)
            }
        } catch (cancelled: CancellationException) {
            _uiState.update { state ->
                state.copy(
                    phase = ScanPhase.CANCELLED,
                    notice = cancelNotice ?: ScanNotice.CANCELLED,
                )
            }
            throw cancelled
        } catch (error: Exception) {
            _uiState.update { state ->
                state.copy(phase = ScanPhase.FAILED, notice = ScanNotice.FAILED)
            }
            throw error
        }

        val savedScanId = try {
            persistScan(snapshot, plan, result)
        } catch (cancelled: CancellationException) {
            // Cancelado justo al guardar: no se deja la pantalla "escaneando".
            _uiState.update { state ->
                state.copy(
                    phase = ScanPhase.CANCELLED,
                    notice = cancelNotice ?: ScanNotice.CANCELLED,
                )
            }
            throw cancelled
        }

        val freshByIp = result.devices.associateBy { device -> device.ip }
        val rows = try {
            withContext(Dispatchers.IO) {
                deviceMemoryRepository.remember(
                    network = networkKey(snapshot),
                    devices = result.devices,
                    now = System.currentTimeMillis(),
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            emptyList()
        }

        _uiState.update { state ->
            state.copy(
                phase = ScanPhase.FINISHED,
                stage = ScanStage.PORTS,
                scannedHosts = plan.totalHosts,
                totalHosts = plan.totalHosts,
                foundIps = result.devices.map { device -> device.ip },
                freshDevices = freshByIp,
                devices = if (rows.isNotEmpty()) {
                    rows.map { row -> row.toCardModel(freshByIp[row.ip]) }
                } else {
                    result.devices.map { device -> device.toCardModel() }
                },
                savedScanId = savedScanId,
                macAvailable = result.macAvailable,
                notice = if (savedScanId != null) ScanNotice.SAVED else ScanNotice.SAVE_FAILED,
            )
        }
        update(1f, scanningPhase)
    }

    /** Cancela el escaneo en marcha (botón "Cancelar"). */
    fun cancelScan() {
        if (!_uiState.value.isScanning) return
        cancelNotice = ScanNotice.CANCELLED
        taskManager.cancel(TASK_ID)
    }

    /** La app pasa a segundo plano: la tarea sigue en curso con notificación. */
    fun onAppMovedToBackground() = Unit

    /** Al volver a primer plano se relee la red por si cambió. */
    fun onScreenResumed() {
        if (!_uiState.value.isScanning) {
            refreshNetwork()
        }
    }

    /** La UI ya mostró el aviso de guardado: no se repite al volver a la pantalla. */
    fun onSavedNoticeShown() {
        _uiState.update { state ->
            if (state.notice == ScanNotice.SAVED) state.copy(notice = null) else state
        }
    }

    /** Buscador de la lista. */
    fun onQueryChange(query: String) {
        _uiState.update { state -> state.copy(query = query) }
    }

    /** Filtro por tipo; null quita el filtro. */
    fun onKindFilterChange(kind: DeviceKind?) {
        _uiState.update { state -> state.copy(kindFilter = kind) }
    }

    /** Nombre puesto a mano por el usuario; vacío lo borra. */
    fun renameDevice(storedId: Long?, name: String?) {
        val id = storedId ?: return
        viewModelScope.launch {
            deviceMemoryRepository.rename(id, name)
        }
    }

    /** Guarda el escaneo en Room; devuelve el id o null si no se pudo. */
    private suspend fun persistScan(
        snapshot: NetworkSnapshot,
        plan: ScanPlan,
        result: ScanResult,
    ): Long? = try {
        withContext(Dispatchers.IO) {
            val timestamp = System.currentTimeMillis()

            val scanEntity = ScanEntity(
                timestamp = timestamp,
                networkName = snapshot.networkName,
                gatewayIp = snapshot.gatewayIp,
                localIp = snapshot.localIp,
                subnetPrefix = plan.subnetLabel,
                deviceCount = result.devices.size,
                durationMs = result.durationMs,
            )

            val deviceEntities = result.devices.map { device ->
                // Si la MAC ya estaba en el historial, se conserva su primera vez.
                val firstSeen = device.mac
                    ?.let { mac -> scanRepository.findFirstSeenByMac(mac) }
                    ?: timestamp

                DeviceEntity(
                    scanId = 0L,
                    ip = device.ip,
                    mac = device.mac,
                    hostname = device.hostname,
                    vendor = device.vendor,
                    deviceType = device.deviceType.storageValue,
                    isOnline = true,
                    firstSeen = firstSeen,
                    lastSeen = timestamp,
                    responseTimeMs = device.responseTimeMs,
                )
            }

            scanRepository.saveScan(scanEntity, deviceEntities)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        null
    }

    /** SSID o «Ethernet» como clave de la memoria de dispositivos. */
    private fun networkKey(snapshot: NetworkSnapshot): String =
        snapshot.networkName ?: ETHERNET_KEY

    private companion object {
        const val ETHERNET_KEY = "Ethernet"
        const val TASK_ID = "network_scan"
        val sharedState = MutableStateFlow(NetworkScanUiState())
    }
}
