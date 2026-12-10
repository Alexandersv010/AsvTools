package com.alexandersv010.asvtools.feature.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel del hub.
 *
 * Expone las herramientas de [ToolRegistry] con el dato real de su última
 * actividad: el escaneo más reciente de Room y la última etiqueta NFC. WiFi y
 * el test de velocidad viven dentro de «Herramientas de Red», así que ya no
 * tienen tarjeta ni estado propio aquí. Room va con Flow, así que el hub se
 * actualiza solo al guardar.
 */
@HiltViewModel
class HubViewModel @Inject constructor(
    scanRepository: ScanRepository,
    nfcTagRepository: NfcTagRepository,
) : ViewModel() {

    val uiState: StateFlow<HubUiState> = combine(
        scanRepository.observeLatestScan(),
        nfcTagRepository.observeLatestTag(),
    ) { scan, latestNfcTag ->
        val statuses = mapOf(
            ToolId.NETWORK_TOOLS to (
                scan?.let { entity ->
                    HubToolStatus.LastScan(
                        timestamp = entity.timestamp,
                        deviceCount = entity.deviceCount,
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
