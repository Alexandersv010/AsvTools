package com.alexandersv010.asvtools.feature.networktools.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NetworkAlertsRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.networkscan.NetworkScanner
import com.alexandersv010.asvtools.feature.networkscan.ScanPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel de las alertas de red.
 *
 * Reutiliza el escáner de la app: cada pasada compara lo que hay en la red con
 * los dispositivos guardados en Room, guarda el avistamiento y avisa de los
 * nuevos. Si la pantalla no está abierta y el dueño activó los avisos, la
 * notificación local sale igual: el bucle sigue vivo mientras este ViewModel
 * existe (la app puede estar en segundo plano, con el proceso en marcha).
 */
@HiltViewModel
class NetworkAlertsViewModel @Inject constructor(
    private val networkInfoProvider: NetworkInfoProvider,
    private val networkScanner: NetworkScanner,
    private val repository: NetworkAlertsRepository,
    private val preferences: NetworkAlertsPreferences,
    private val notifier: NetworkAlertsNotifier,
) : ViewModel() {

    private data class LocalState(
        val isScanning: Boolean = false,
        val scannedHosts: Int = 0,
        val totalHosts: Int = 0,
        val lastScanAt: Long? = null,
        val networkName: String? = null,
        val newDeviceKeys: Set<String> = emptySet(),
        val notice: AlertsNotice? = null,
        val showForgetAllDialog: Boolean = false,
    )

    private val local = MutableStateFlow(LocalState())
    private var screenVisible = false
    private var scanJob: Job? = null
    private var watchJob: Job? = null

    val uiState: StateFlow<NetworkAlertsUiState> = combine(
        repository.observeDevices(),
        preferences.alertsEnabled,
        local,
    ) { devices, alertsEnabled, state ->
        NetworkAlertsUiState(
            devices = NetworkAlertsMath.sortDevices(devices),
            alertsEnabled = alertsEnabled,
            isScanning = state.isScanning,
            scannedHosts = state.scannedHosts,
            totalHosts = state.totalHosts,
            lastScanAt = state.lastScanAt,
            networkName = state.networkName,
            newDeviceKeys = state.newDeviceKeys,
            notice = state.notice,
            showForgetAllDialog = state.showForgetAllDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NetworkAlertsUiState(),
    )

    init {
        // Repaso periódico: así se avisa de un dispositivo nuevo aunque la
        // pantalla esté en segundo plano y el proceso siga vivo.
        watchJob = viewModelScope.launch {
            while (isActive) {
                delay(WATCH_INTERVAL_MS)
                if (!local.value.isScanning) scan(showSavedNotice = false)
            }
        }
    }

    /** La pantalla entra en primer plano. */
    fun onScreenVisible() {
        screenVisible = true
        if (local.value.lastScanAt == null && !local.value.isScanning) {
            scan(showSavedNotice = true)
        }
    }

    /** La pantalla deja de estar visible (la app pasa a segundo plano). */
    fun onScreenHidden() {
        screenVisible = false
    }

    /** Botón «Buscar ahora». */
    fun scanNow() {
        scan(showSavedNotice = true)
    }

    private fun scan(showSavedNotice: Boolean) {
        if (local.value.isScanning) return

        local.update { state ->
            state.copy(
                isScanning = true,
                scannedHosts = 0,
                notice = null,
            )
        }

        scanJob = viewModelScope.launch {
            val lookup = withContext(Dispatchers.IO) { networkInfoProvider.lookup() }
            if (lookup !is NetworkLookupResult.Available) {
                local.update { state ->
                    state.copy(
                        isScanning = false,
                        notice = if (lookup is NetworkLookupResult.NoNetwork) {
                            AlertsNotice.NO_NETWORK
                        } else {
                            AlertsNotice.NOT_LOCAL_NETWORK
                        },
                    )
                }
                return@launch
            }

            val snapshot = lookup.snapshot
            val plan = ScanPlan.fromSnapshot(snapshot)
            if (plan == null) {
                local.update { state ->
                    state.copy(isScanning = false, notice = AlertsNotice.SCAN_FAILED)
                }
                return@launch
            }

            local.update { state ->
                state.copy(
                    totalHosts = plan.totalHosts,
                    networkName = snapshot.networkName,
                )
            }

            val result = try {
                withContext(Dispatchers.IO) {
                    networkScanner.scan(plan) { progress ->
                        local.update { state -> state.copy(scannedHosts = progress.scanned) }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                local.update { state ->
                    state.copy(isScanning = false, notice = AlertsNotice.SCAN_FAILED)
                }
                return@launch
            }

            val now = System.currentTimeMillis()
            try {
                withContext(Dispatchers.IO) {
                    val previous = repository.observeDevices().first()
                    val merged = NetworkAlertsMath.mergeAll(previous, result.devices, now)
                    val keyByIp = merged.associate { device -> device.ip to device.key }
                    val sightings = result.devices.mapNotNull { device ->
                        keyByIp[device.ip]?.let { key ->
                            DeviceSighting(key = key, ip = device.ip, seenAt = now)
                        }
                    }
                    repository.record(devices = merged, sightings = sightings)

                    val fresh = NetworkAlertsMath.findNewDevices(previous, result.devices)
                    val freshKeys = fresh.mapNotNull { device -> keyByIp[device.ip] }.toSet()

                    local.update { state ->
                        state.copy(
                            isScanning = false,
                            scannedHosts = plan.totalHosts,
                            lastScanAt = now,
                            newDeviceKeys = freshKeys,
                            notice = if (showSavedNotice && screenVisible) {
                                AlertsNotice.SAVED
                            } else {
                                null
                            },
                        )
                    }

                    val alertsEnabled = preferences.alertsEnabled.first()
                    if (freshKeys.isNotEmpty() && !screenVisible && alertsEnabled) {
                        val names = merged
                            .filter { device -> device.key in freshKeys }
                            .map { device -> device.name }
                        notifier.notifyNewDevices(names)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                local.update { state ->
                    state.copy(isScanning = false, notice = AlertsNotice.SCAN_FAILED)
                }
            }
        }
    }

    /** Activa o desactiva los avisos (se guarda en DataStore). */
    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setAlertsEnabled(enabled) }
    }

    /** Marca todos los dispositivos como conocidos. */
    fun markAllKnown() {
        viewModelScope.launch {
            repository.markAllKnown()
            local.update { state ->
                state.copy(newDeviceKeys = emptySet(), notice = AlertsNotice.MARKED_ALL)
            }
        }
    }

    /** Marca un dispositivo como conocido. */
    fun markKnown(key: String) {
        viewModelScope.launch {
            repository.markKnown(key)
            local.update { state -> state.copy(newDeviceKeys = state.newDeviceKeys - key) }
        }
    }

    /** Olvida un dispositivo (pide confirmación solo para todos). */
    fun forget(key: String) {
        viewModelScope.launch {
            repository.forget(key)
            local.update { state ->
                state.copy(
                    newDeviceKeys = state.newDeviceKeys - key,
                    notice = AlertsNotice.FORGOTTEN,
                )
            }
        }
    }

    fun requestForgetAll() {
        local.update { state -> state.copy(showForgetAllDialog = true) }
    }

    fun cancelForgetAll() {
        local.update { state -> state.copy(showForgetAllDialog = false) }
    }

    fun confirmForgetAll() {
        viewModelScope.launch {
            repository.forgetAll()
            local.update { state ->
                state.copy(
                    showForgetAllDialog = false,
                    newDeviceKeys = emptySet(),
                    notice = AlertsNotice.FORGOTTEN_ALL,
                )
            }
        }
    }

    fun dismissNotice() {
        local.update { state -> state.copy(notice = null) }
    }

    override fun onCleared() {
        watchJob?.cancel()
        scanJob?.cancel()
        super.onCleared()
    }

    private companion object {
        /** Repaso automático mientras la pantalla de alertas está en la pila. */
        const val WATCH_INTERVAL_MS = 5 * 60 * 1000L
    }
}
