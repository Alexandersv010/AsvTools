package com.alexandersv010.asvtools.feature.networkscan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
) : ViewModel() {

    private val _uiState = MutableStateFlow(NetworkScanUiState())
    val uiState: StateFlow<NetworkScanUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null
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
        }
    }

    /** Lanza un escaneo completo y guarda el resultado al terminar. */
    fun startScan() {
        if (scanJob?.isActive == true || _uiState.value.isScanning) return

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
        _uiState.update { state ->
            state.copy(
                phase = ScanPhase.SCANNING,
                totalHosts = plan.totalHosts,
                scannedHosts = 0,
                foundIps = emptyList(),
                devices = emptyList(),
                savedScanId = null,
                notice = when {
                    plan.isLimitedToLocal24 -> ScanNotice.SUBNET_LIMITED
                    plan.isHostCapReached -> ScanNotice.HOSTS_CAPPED
                    else -> null
                },
            )
        }

        scanJob = viewModelScope.launch {
            val result = try {
                networkScanner.scan(plan) { progress ->
                    _uiState.update { state ->
                        state.copy(
                            scannedHosts = progress.scanned,
                            totalHosts = progress.total,
                            foundIps = progress.foundIps,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                _uiState.update { state ->
                    state.copy(
                        phase = ScanPhase.CANCELLED,
                        notice = cancelNotice ?: ScanNotice.CANCELLED,
                    )
                }
                return@launch
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(phase = ScanPhase.FAILED, notice = ScanNotice.FAILED)
                }
                return@launch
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
                return@launch
            }

            _uiState.update { state ->
                state.copy(
                    phase = ScanPhase.FINISHED,
                    scannedHosts = plan.totalHosts,
                    foundIps = result.devices.map { device -> device.ip },
                    devices = result.devices,
                    savedScanId = savedScanId,
                    notice = if (savedScanId != null) ScanNotice.SAVED else ScanNotice.SAVE_FAILED,
                )
            }
        }
    }

    /** Cancela el escaneo en marcha (botón "Cancelar"). */
    fun cancelScan() {
        if (!_uiState.value.isScanning) return
        cancelNotice = ScanNotice.CANCELLED
        scanJob?.cancel()
    }

    /** La app pasa a segundo plano: se cancela el escaneo y se avisa. */
    fun onAppMovedToBackground() {
        if (!_uiState.value.isScanning) return
        cancelNotice = ScanNotice.CANCELLED_BY_BACKGROUND
        scanJob?.cancel()
    }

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
}
