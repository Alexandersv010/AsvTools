package com.alexandersv010.asvtools.feature.networkscan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.ScanDetailRoute
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado del detalle de un escaneo. */
data class ScanDetailUiState(
    val isLoading: Boolean = true,
    val scan: ScanWithDevices? = null,
    val isMissing: Boolean = false,
    val isError: Boolean = false,
)

/**
 * ViewModel del detalle de un escaneo.
 *
 * El id llega por la ruta tipada; se lee el escaneo con su repositorio en IO.
 */
@HiltViewModel
class ScanDetailViewModel @Inject constructor(
    private val scanRepository: ScanRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScanDetailRoute>()

    private val _uiState = MutableStateFlow(ScanDetailUiState())
    val uiState: StateFlow<ScanDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val scan = try {
                withContext(Dispatchers.IO) { scanRepository.getScan(route.scanId) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _uiState.update { state -> state.copy(isLoading = false, isError = true) }
                return@launch
            }

            _uiState.update { state ->
                if (scan == null) {
                    state.copy(isLoading = false, isMissing = true)
                } else {
                    state.copy(isLoading = false, scan = scan)
                }
            }
        }
    }
}
