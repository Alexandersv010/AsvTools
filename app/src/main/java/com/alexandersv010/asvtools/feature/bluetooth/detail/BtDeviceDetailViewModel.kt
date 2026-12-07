package com.alexandersv010.asvtools.feature.bluetooth.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.data.repository.BtRepository
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import com.alexandersv010.asvtools.feature.bluetooth.BleScanStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BtDeviceDetailUiState(
    val device: BleDeviceSnapshot? = null,
    val known: BtDeviceEntity? = null,
    val isLoading: Boolean = true,
)

/**
 * Detalle de un dispositivo BLE.
 *
 * Primero usa la instantánea de la última sesión (anuncio en bruto incluido);
 * si no existe, cae al registro de Room. No abre ninguna conexión GATT: eso
 * pertenece a otra pieza.
 */
@HiltViewModel
class BtDeviceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    store: BleScanStore,
    repository: BtRepository,
) : ViewModel() {

    private val address: String = savedStateHandle.get<String>("address").orEmpty()
    private val mutableUiState = MutableStateFlow(
        BtDeviceDetailUiState(device = store.find(address)),
    )
    val uiState: StateFlow<BtDeviceDetailUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val known = runCatching { repository.getDevice(address) }.getOrNull()
            mutableUiState.update { state ->
                state.copy(known = known, isLoading = false)
            }
        }
    }
}
