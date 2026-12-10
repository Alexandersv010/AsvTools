package com.alexandersv010.asvtools.feature.networktools.wificoverage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.wifi.data.ScanWaitResult
import com.alexandersv010.asvtools.feature.wifi.data.WifiScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos del mapa de cobertura. */
enum class CoverageNotice { ADDED, DELETED, MEASURED }

/** Errores que impiden medir. */
enum class CoverageError { PERMISSION, LOCATION, THROTTLED, NO_RESULTS }

/** Estado del mapa de cobertura WiFi. */
data class WifiCoverageUiState(
    val rooms: List<CoverageRoom> = emptyList(),
    val scans: List<RoomScan> = emptyList(),
    val coverage: List<NetworkCoverage> = emptyList(),
    val recommendation: ChannelRecommendation? = null,
    val ownSsid: String? = null,
    val hasPermission: Boolean = false,
    val locationEnabled: Boolean = false,
    val showAddDialog: Boolean = false,
    val deletingRoom: CoverageRoom? = null,
    val measuringRoomId: Long? = null,
    val notice: CoverageNotice? = null,
    val error: CoverageError? = null,
)

/**
 * ViewModel del mapa de cobertura WiFi.
 *
 * Cada medición guarda las redes visibles en una habitación; al volver a medir
 * se sustituyen las medidas de esa habitación. La recomendación de canal usa
 * los canales del entorno y excluye la red propia.
 */
@HiltViewModel
class WifiCoverageViewModel @Inject constructor(
    private val repository: WifiCoverageRepository,
    private val scanner: WifiScanner,
    private val networkInfoProvider: NetworkInfoProvider,
) : ViewModel() {

    private val local = MutableStateFlow(
        WifiCoverageUiState(
            hasPermission = scanner.hasScanPermission(),
            locationEnabled = scanner.isLocationEnabled(),
        ),
    )

    val uiState: StateFlow<WifiCoverageUiState> = combine(
        repository.observeRooms(),
        repository.observeScans(),
        local,
    ) { rooms, scans, state ->
        val coverage = WifiCoverageMath.coverage(rooms, scans)
        state.copy(
            rooms = rooms,
            scans = scans,
            coverage = coverage,
            recommendation = if (scans.isEmpty()) {
                null
            } else {
                WifiCoverageMath.recommend(scans, ownSsid = state.ownSsid)
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = local.value,
    )

    /** Relee permisos, ubicación y el SSID conectado. */
    fun refreshEnvironment() {
        val ownSsid = when (val result = networkInfoProvider.lookup()) {
            is NetworkLookupResult.Available -> result.snapshot.networkName
            else -> null
        }
        local.update { state ->
            state.copy(
                hasPermission = scanner.hasScanPermission(),
                locationEnabled = scanner.isLocationEnabled(),
                ownSsid = ownSsid,
            )
        }
    }

    fun openAddDialog() {
        local.update { state -> state.copy(showAddDialog = true) }
    }

    fun dismissAddDialog() {
        local.update { state -> state.copy(showAddDialog = false) }
    }

    fun addRoom(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            runCatching { repository.addRoom(clean) }
            local.update { state -> state.copy(showAddDialog = false, notice = CoverageNotice.ADDED) }
        }
    }

    fun requestDeleteRoom(room: CoverageRoom) {
        local.update { state -> state.copy(deletingRoom = room) }
    }

    fun cancelDeleteRoom() {
        local.update { state -> state.copy(deletingRoom = null) }
    }

    fun confirmDeleteRoom() {
        val room = local.value.deletingRoom ?: return
        viewModelScope.launch {
            runCatching { repository.deleteRoom(room.id) }
            local.update { state -> state.copy(deletingRoom = null, notice = CoverageNotice.DELETED) }
        }
    }

    /** Mide la habitación: escanea y guarda lo visible. */
    fun measureRoom(room: CoverageRoom) {
        if (local.value.measuringRoomId != null) return
        if (!scanner.hasScanPermission()) {
            local.update { state -> state.copy(error = CoverageError.PERMISSION) }
            return
        }
        if (!scanner.isLocationEnabled()) {
            local.update { state -> state.copy(error = CoverageError.LOCATION) }
            return
        }

        local.update { state -> state.copy(measuringRoomId = room.id, error = null, notice = null) }

        viewModelScope.launch {
            val wait = scanner.startScanAndWait()
            if (wait == ScanWaitResult.THROTTLED) {
                local.update { state ->
                    state.copy(measuringRoomId = null, error = CoverageError.THROTTLED)
                }
                return@launch
            }

            val networks = scanner.latestResults().mapNotNull { result ->
                scanner.toNearbyNetwork(result)
            }
            val scans = networks.mapNotNull { network ->
                val rssi = network.rssiDbm ?: return@mapNotNull null
                RoomScan(
                    id = 0L,
                    roomId = room.id,
                    ssid = network.ssid ?: network.bssid,
                    bssid = network.bssid,
                    rssiDbm = rssi,
                    channel = network.channel,
                    band = bandLabel(network.band.name),
                    createdAt = System.currentTimeMillis(),
                )
            }

            if (scans.isEmpty()) {
                local.update { state ->
                    state.copy(measuringRoomId = null, error = CoverageError.NO_RESULTS)
                }
                return@launch
            }

            runCatching { repository.replaceRoomScans(room.id, scans) }
            local.update { state ->
                state.copy(measuringRoomId = null, notice = CoverageNotice.MEASURED)
            }
        }
    }

    fun dismissError() {
        local.update { state -> state.copy(error = null) }
    }

    fun dismissNotice() {
        local.update { state -> state.copy(notice = null) }
    }

    private fun bandLabel(band: String): String = when (band) {
        "GHZ_2_4" -> "2,4 GHz"
        "GHZ_5" -> "5 GHz"
        "GHZ_6" -> "6 GHz"
        else -> "Desconocida"
    }
}
