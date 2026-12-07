package com.alexandersv010.asvtools.feature.bluetooth.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.data.repository.BtRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BtHistoryUiState(
    val devices: List<BtDeviceEntity> = emptyList(),
    val isLoading: Boolean = true,
    val failed: Boolean = false,
)

/** Dispositivos BLE conocidos, favoritos y borrado del histórico. */
@HiltViewModel
class BtHistoryViewModel @Inject constructor(
    private val repository: BtRepository,
) : ViewModel() {

    val uiState: StateFlow<BtHistoryUiState> = repository.observeDevices()
        .map { devices ->
            BtHistoryUiState(devices = devices, isLoading = false)
        }
        .catch {
            emit(BtHistoryUiState(isLoading = false, failed = true))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BtHistoryUiState(),
        )

    fun toggleFavorite(device: BtDeviceEntity) {
        viewModelScope.launch {
            repository.setFavorite(device.address, !device.isFavorite)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
