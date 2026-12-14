package com.alexandersv010.asvtools.feature.utilities.heatmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.WifiHeatmapRepository
import com.alexandersv010.asvtools.feature.wifi.data.WifiInfoProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Avisos breves del mapa de calor. */
enum class HeatmapMessage {
    NO_WIFI,
    SAVED,
    DELETED,
    INVALID_CELL,
}

/** Estado del mapa de calor WiFi. */
data class WifiHeatmapUiState(
    val loading: Boolean = true,
    val points: List<HeatPoint> = emptyList(),
    val selectedX: Int? = null,
    val selectedY: Int? = null,
    val label: String = "",
    val message: HeatmapMessage? = null,
)

/**
 * ViewModel del mapa de calor.
 *
 * Mide la señal de la WiFi conectada en la celda elegida y guarda el punto. Si
 * no hay WiFi, lo dice y no guarda nada. Todo queda en el móvil.
 */
@HiltViewModel
class WifiHeatmapViewModel @Inject constructor(
    private val repository: WifiHeatmapRepository,
    private val wifiInfoProvider: WifiInfoProvider,
) : ViewModel() {

    private val selection = MutableStateFlow<Pair<Int, Int>?>(null)
    private val label = MutableStateFlow("")
    private val message = MutableStateFlow<HeatmapMessage?>(null)

    val uiState: StateFlow<WifiHeatmapUiState> = combine(
        repository.observeAll().catch { emit(emptyList()) },
        selection,
        label,
        message,
    ) { points, cell, draft, notice ->
        WifiHeatmapUiState(
            loading = false,
            points = points,
            selectedX = cell?.first,
            selectedY = cell?.second,
            label = draft,
            message = notice,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WifiHeatmapUiState(),
    )

    fun selectCell(cellX: Int, cellY: Int) {
        if (!WifiHeatmapMath.isValidCell(cellX, cellY)) {
            message.value = HeatmapMessage.INVALID_CELL
            return
        }
        selection.value = cellX to cellY
        label.value = uiState.value.points
            .lastOrNull { point -> point.cellX == cellX && point.cellY == cellY }
            ?.label
            .orEmpty()
    }

    fun setLabel(value: String) {
        label.value = value
    }

    /** Lee la señal actual y guarda el punto en la celda elegida. */
    fun measureAndSave() {
        val cell = selection.value
        if (cell == null || !WifiHeatmapMath.isValidCell(cell.first, cell.second)) {
            message.value = HeatmapMessage.INVALID_CELL
            return
        }
        viewModelScope.launch {
            val rssi = withContext(Dispatchers.IO) {
                runCatching { wifiInfoProvider.lookup()?.rssiDbm }.getOrNull()
            }
            if (rssi == null) {
                message.value = HeatmapMessage.NO_WIFI
                return@launch
            }
            runCatching {
                val existing = WifiHeatmapMath.pointAt(
                    points = uiState.value.points,
                    cellX = cell.first,
                    cellY = cell.second,
                )
                if (existing != null) repository.delete(existing.id)
                repository.add(
                    label = label.value,
                    cellX = cell.first,
                    cellY = cell.second,
                    rssiDbm = rssi,
                )
            }
            message.value = HeatmapMessage.SAVED
            label.value = ""
        }
    }

    fun delete(point: HeatPoint) {
        viewModelScope.launch {
            runCatching { repository.delete(point.id) }
            message.value = HeatmapMessage.DELETED
        }
    }

    fun clear() {
        viewModelScope.launch {
            runCatching { repository.clear() }
            message.value = HeatmapMessage.DELETED
        }
    }

    fun consumeMessage() {
        message.value = null
    }
}
