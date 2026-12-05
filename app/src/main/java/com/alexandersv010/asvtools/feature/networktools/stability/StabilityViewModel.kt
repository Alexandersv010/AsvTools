package com.alexandersv010.asvtools.feature.networktools.stability

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.ScanRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado de la pantalla del monitor de estabilidad. */
data class StabilityUiState(
    val live: StabilityLiveState = StabilityLiveState(),
    val host: String = "",
    val intervalMs: Long = 1_000L,
    val gatewayIp: String? = null,
    val lastScanHost: String? = null,
    val localNetworkAvailable: Boolean = true,
    val isCheckingNetwork: Boolean = true,
    val serviceStartFailed: Boolean = false,
) {
    val isRunning: Boolean get() = live.phase == StabilityPhase.MONITORING
    val canStart: Boolean get() = host.isNotBlank() && !isRunning
}

/**
 * ViewModel del monitor de estabilidad.
 *
 * Carga por defecto el gateway de la red actual, ofrece un dispositivo del
 * último escaneo y permite escribir un host. Decide entre el servicio en primer
 * plano y la medición local si no hay permiso de notificaciones (o si el
 * servicio no se puede iniciar).
 */
@HiltViewModel
class StabilityViewModel @Inject constructor(
    private val monitor: StabilityMonitor,
    private val networkInfoProvider: NetworkInfoProvider,
    scanRepository: ScanRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(StabilityUiState())
    val uiState: StateFlow<StabilityUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val lookup = withContext(Dispatchers.IO) { networkInfoProvider.lookup() }
            val gateway = (lookup as? NetworkLookupResult.Available)?.snapshot?.gatewayIp

            mutableUiState.update { state ->
                state.copy(
                    gatewayIp = gateway,
                    localNetworkAvailable = lookup is NetworkLookupResult.Available,
                    isCheckingNetwork = false,
                    host = state.host.ifBlank { gateway.orEmpty() },
                )
            }
        }

        viewModelScope.launch {
            scanRepository.observeScans().collect { scans ->
                val lastHost = scans.firstOrNull()
                    ?.devices
                    ?.firstOrNull { device -> device.ip.isNotBlank() }
                    ?.ip

                mutableUiState.update { state -> state.copy(lastScanHost = lastHost) }
            }
        }

        viewModelScope.launch {
            monitor.state.collect { live ->
                mutableUiState.update { state ->
                    val selectedHost = if (live.phase == StabilityPhase.MONITORING) {
                        live.host
                    } else {
                        state.host
                    }
                    state.copy(live = live, host = selectedHost)
                }
            }
        }
    }

    /** Edita el host manual; se bloquea mientras hay una sesión activa. */
    fun onHostChanged(rawHost: String) {
        mutableUiState.update { state ->
            if (state.isRunning) {
                state
            } else {
                state.copy(host = rawHost, serviceStartFailed = false)
            }
        }
    }

    fun onUseGateway() {
        mutableUiState.update { state ->
            val gateway = state.gatewayIp
            if (gateway == null || state.isRunning) {
                state
            } else {
                state.copy(host = gateway, serviceStartFailed = false)
            }
        }
    }

    fun onUseLastScan() {
        mutableUiState.update { state ->
            val lastHost = state.lastScanHost
            if (lastHost == null || state.isRunning) {
                state
            } else {
                state.copy(host = lastHost, serviceStartFailed = false)
            }
        }
    }

    fun onIntervalSelected(intervalMs: Long) {
        mutableUiState.update { state ->
            if (state.isRunning) state else state.copy(intervalMs = intervalMs)
        }
    }

    /**
     * Inicia el servicio en primer plano. Si falta el permiso de notificaciones
     * (o el servicio no puede arrancar), mide solo con la app abierta.
     */
    fun startWithService() {
        val state = mutableUiState.value
        if (!state.canStart) return

        val host = state.host.trim()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            startLocal()
            return
        }

        val started = runCatching {
            ContextCompat.startForegroundService(
                context,
                StabilityMonitorService.startIntent(context, host, state.intervalMs),
            )
        }.isSuccess

        if (!started) {
            mutableUiState.update { current -> current.copy(serviceStartFailed = true) }
            monitor.start(host = host, intervalMs = state.intervalMs, mode = StabilityRunMode.LOCAL)
        }
    }

    /** Mide solo mientras la app está abierta, sin servicio ni notificación. */
    fun startLocal() {
        val state = mutableUiState.value
        if (!state.canStart) return

        mutableUiState.update { current -> current.copy(serviceStartFailed = false) }
        monitor.start(
            host = state.host.trim(),
            intervalMs = state.intervalMs,
            mode = StabilityRunMode.LOCAL,
        )
    }

    /**
     * Para la sesión. Si corre en el servicio, lo cierra y su `onDestroy`
     * guarda la sesión; si corre en local, se guarda directamente.
     */
    fun stop() {
        val live = mutableUiState.value.live
        if (live.mode == StabilityRunMode.SERVICE) {
            val stopped = runCatching {
                context.stopService(
                    android.content.Intent(context, StabilityMonitorService::class.java),
                )
            }.getOrDefault(false)
            if (!stopped) monitor.stopAndSave()
        } else {
            monitor.stopAndSave()
        }
    }

    /** En local no se mide en segundo plano: al salir se para y se guarda. */
    fun onAppMovedToBackground() {
        val state = mutableUiState.value
        if (state.live.mode == StabilityRunMode.LOCAL && state.isRunning) {
            monitor.stopAndSave()
        }
    }

    fun onServiceStartErrorDismissed() {
        mutableUiState.update { state -> state.copy(serviceStartFailed = false) }
    }
}
