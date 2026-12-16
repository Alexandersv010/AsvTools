package com.alexandersv010.asvtools.feature.wifi

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.wifi.data.ScanWaitResult
import com.alexandersv010.asvtools.feature.wifi.data.WifiInfoProvider
import com.alexandersv010.asvtools.feature.wifi.data.WifiScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel de la pantalla WiFi.
 *
 * La red conectada se relee cada pocos segundos mientras la pantalla está
 * visible (el job se para al salir). El escaneo corre fuera del hilo principal,
 * respeta el límite de Android (cuatro escaneos cada dos minutos) y se cancela
 * al salir de la pantalla o al pasar la app a segundo plano.
 */
@HiltViewModel
class WifiViewModel @Inject constructor(
    private val infoProvider: WifiInfoProvider,
    private val scanner: WifiScanner,
    private val preferences: WifiPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WifiUiState())
    val uiState: StateFlow<WifiUiState> = _uiState.asStateFlow()

    private var connectedJob: Job? = null
    private var tickerJob: Job? = null
    private var scanJob: Job? = null
    private var countdownJob: Job? = null
    private var lastScanRequestAt = 0L

    init {
        refreshConnected()
        viewModelScope.launch {
            preferences.connectedCollapsed.collect { collapsed ->
                _uiState.update { state -> state.copy(isConnectedCollapsed = collapsed) }
            }
        }
    }

    /**
     * La pantalla entra en primer plano: se relee la red, empieza el refresco
     * y se actualiza el aviso de permiso/ubicación (por si el usuario los
     * acaba de conceder o encender fuera de la app).
     */
    fun onScreenVisible() {
        refreshConnected()
        startTicker()

        val state = _uiState.value
        if (state.isScanning) return

        val notice = when {
            !scanner.hasScanPermission() -> WifiNotice.PERMISSION_MISSING
            !scanner.isLocationEnabled() -> WifiNotice.LOCATION_DISABLED
            state.notice == WifiNotice.PERMISSION_MISSING ||
                state.notice == WifiNotice.LOCATION_DISABLED -> null
            else -> state.notice
        }
        if (notice != state.notice) {
            _uiState.update { current -> current.copy(notice = notice) }
        }
    }

    /** La pantalla deja de estar visible: se para el refresco automático. */
    fun onScreenHidden() {
        tickerJob?.cancel()
        tickerJob = null
    }

    /** La app pasa a segundo plano: se para todo y se cancela el escaneo. */
    fun onAppMovedToBackground() {
        onScreenHidden()
        countdownJob?.cancel()
        countdownJob = null
        scanJob?.cancel()
        scanJob = null
        _uiState.update { state ->
            state.copy(isScanning = false, retryInSeconds = null)
        }
    }

    /** Pull-to-refresh: relee la red y vuelve a escanear. */
    fun refreshAll() {
        refreshConnected()
        scanNearby()
    }

    /** Pliega o despliega la tarjeta de la red conectada y lo recuerda. */
    fun toggleConnectedCollapsed() {
        val collapsed = !_uiState.value.isConnectedCollapsed
        _uiState.update { state -> state.copy(isConnectedCollapsed = collapsed) }
        viewModelScope.launch { preferences.setConnectedCollapsed(collapsed) }
    }

    /** Cambia el filtro y recalcula grupos y congestión. */
    fun onFilterSelected(filter: WifiFilter) {
        _uiState.update { state ->
            val filtered = filterNetworks(state.networks, filter)
            state.copy(
                filter = filter,
                groups = groupNetworks(filtered),
                channelLoads = channelLoads(filtered),
            )
        }
    }

    /** Abre/cierra el detalle de una red. */
    fun onNetworkSelected(network: NearbyNetwork?) {
        _uiState.update { state -> state.copy(selectedNetwork = network) }
    }

    /** Relee la red conectada fuera del hilo principal. */
    fun refreshConnected() {
        if (connectedJob?.isActive == true) return

        connectedJob = viewModelScope.launch {
            val showLoading = _uiState.value.connected == null
            if (showLoading) {
                _uiState.update { state -> state.copy(isLoadingConnected = true) }
            }

            val info = withContext(Dispatchers.IO) { infoProvider.lookup() }
            _uiState.update { state ->
                state.copy(connected = info, isLoadingConnected = false)
            }
        }
    }

    /**
     * Escanea las redes cercanas.
     *
     * Antes de llamar a `startScan` se comprueban permiso, ubicación y el
     * límite de Android; si hay que esperar, se muestra una cuenta atrás.
     */
    fun scanNearby() {
        if (scanJob?.isActive == true) return

        if (!scanner.hasScanPermission()) {
            _uiState.update { state -> state.copy(notice = WifiNotice.PERMISSION_MISSING) }
            return
        }

        if (!scanner.isLocationEnabled()) {
            _uiState.update { state -> state.copy(notice = WifiNotice.LOCATION_DISABLED) }
            return
        }

        val now = SystemClock.elapsedRealtime()
        val elapsed = now - lastScanRequestAt
        if (lastScanRequestAt > 0L && elapsed < SCAN_COOLDOWN_MS) {
            startCountdown(SCAN_COOLDOWN_MS - elapsed)
            return
        }

        lastScanRequestAt = now
        countdownJob?.cancel()
        countdownJob = null
        _uiState.update { state ->
            state.copy(isScanning = true, notice = null, retryInSeconds = null)
        }

        scanJob = viewModelScope.launch {
            try {
                val outcome = withContext(Dispatchers.IO) { scanner.startScanAndWait() }

                if (outcome == ScanWaitResult.THROTTLED) {
                    _uiState.update { state -> state.copy(isScanning = false) }
                    startCountdown(SCAN_COOLDOWN_MS)
                    return@launch
                }

                val networks = withContext(Dispatchers.Default) {
                    scanner.latestResults().mapNotNull(scanner::toNearbyNetwork)
                }
                val finishedAt = SystemClock.elapsedRealtime()

                _uiState.update { state ->
                    val filtered = filterNetworks(networks, state.filter)
                    state.copy(
                        isScanning = false,
                        networks = networks,
                        groups = groupNetworks(filtered),
                        channelLoads = channelLoads(filtered),
                        lastScanElapsedMs = finishedAt,
                        notice = if (networks.isEmpty()) WifiNotice.EMPTY else null,
                    )
                }
            } catch (cancelled: CancellationException) {
                _uiState.update { state -> state.copy(isScanning = false) }
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state ->
                    state.copy(isScanning = false, notice = WifiNotice.FAILED)
                }
            }
        }
    }

    /** Refresco automático de la red conectada mientras la pantalla está visible. */
    private fun startTicker() {
        if (tickerJob?.isActive == true) return

        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(CONNECTED_REFRESH_INTERVAL_MS)
                refreshConnected()
            }
        }
    }

    /**
     * Cuenta atrás del límite de escaneos.
     *
     * Android permite cuatro escaneos cada dos minutos; se usa una espera de
     * 30 s entre intentos, que es la que se muestra al usuario.
     */
    private fun startCountdown(durationMs: Long) {
        countdownJob?.cancel()

        val seconds = ((durationMs + 999) / 1000).toInt().coerceAtLeast(1)
        _uiState.update { state ->
            state.copy(notice = WifiNotice.THROTTLED, retryInSeconds = seconds)
        }

        countdownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1_000)
                remaining -= 1
                _uiState.update { state ->
                    state.copy(retryInSeconds = remaining.takeIf { value -> value > 0 })
                }
            }
        }
    }

    private companion object {
        const val CONNECTED_REFRESH_INTERVAL_MS = 4_000L
        const val SCAN_COOLDOWN_MS = 30_000L
    }
}
