package com.alexandersv010.asvtools.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.data.repository.ScanRepository
import com.alexandersv010.asvtools.data.repository.SpeedTestResultRepository
import com.alexandersv010.asvtools.feature.wifi.ConnectedNetworkInfo
import com.alexandersv010.asvtools.feature.wifi.NetworkTransport
import com.alexandersv010.asvtools.feature.wifi.data.WifiInfoProvider
import com.alexandersv010.asvtools.feature.wifi.signalQuality
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel del hub.
 *
 * Expone las herramientas de [ToolRegistry] con el dato real de su última
 * actividad: el escaneo más reciente de Room, el último test de velocidad, la
 * última etiqueta NFC y la red actual. Room va con Flow, así que el hub se
 * actualiza solo al guardar.
 */
@HiltViewModel
class HubViewModel @Inject constructor(
    scanRepository: ScanRepository,
    speedTestResultRepository: SpeedTestResultRepository,
    nfcTagRepository: NfcTagRepository,
    private val wifiInfoProvider: WifiInfoProvider,
) : ViewModel() {

    private val wifiSnapshot = MutableStateFlow<ConnectedNetworkInfo?>(null)

    init {
        refreshWifi()
    }

    /** Relee la red actual (al entrar o volver al hub). */
    fun refreshWifi() {
        viewModelScope.launch {
            wifiSnapshot.value = withContext(Dispatchers.IO) { wifiInfoProvider.lookup() }
        }
    }

    val uiState: StateFlow<HubUiState> = combine(
        scanRepository.observeLatestScan(),
        speedTestResultRepository.observeResults(),
        nfcTagRepository.observeLatestTag(),
        wifiSnapshot,
    ) { scan, speedResults, latestNfcTag, wifi ->
        val latestSpeed = speedResults.firstOrNull()

        val statuses = mapOf(
            ToolId.NETWORK_TOOLS to (
                scan?.let { entity ->
                    HubToolStatus.LastScan(
                        timestamp = entity.timestamp,
                        deviceCount = entity.deviceCount,
                    )
                } ?: HubToolStatus.Empty
                ),
            ToolId.SPEED_TEST to (
                latestSpeed?.let { result ->
                    HubToolStatus.LastSpeedTest(
                        downloadMbps = result.downloadMbps,
                        uploadMbps = result.uploadMbps,
                        timestamp = result.timestamp,
                    )
                } ?: HubToolStatus.Empty
                ),
            ToolId.WIFI_INFO to (
                wifi?.let { info ->
                    HubToolStatus.Wifi(
                        hasWifi = info.transport == NetworkTransport.WIFI,
                        ssid = info.ssid,
                        quality = signalQuality(info.rssiDbm),
                    )
                } ?: HubToolStatus.Empty
                ),
            ToolId.NFC to (
                latestNfcTag?.let { tag ->
                    HubToolStatus.LastNfcTag(
                        type = tag.type,
                        summary = tag.summary,
                        timestamp = tag.timestamp,
                    )
                } ?: HubToolStatus.Empty
                ),
        )

        HubUiState(
            tools = ToolRegistry.tools,
            statuses = statuses,
            hasAnyData = statuses.values.any { status -> status != HubToolStatus.Empty },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HubUiState(tools = ToolRegistry.tools),
    )
}
