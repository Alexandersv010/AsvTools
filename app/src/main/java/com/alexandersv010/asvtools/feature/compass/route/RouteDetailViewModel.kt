package com.alexandersv010.asvtools.feature.compass.route

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import com.alexandersv010.asvtools.data.repository.RouteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del detalle de una ruta guardada. */
data class RouteDetailUiState(
    val isLoading: Boolean = true,
    val route: RouteWithPoints? = null,
    val isMissing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteError: Boolean = false,
)

/** Carga, muestra y borra una ruta con sus puntos. */
@HiltViewModel
class RouteDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RouteRepository,
) : ViewModel() {

    private val routeId: Long = savedStateHandle.get<Long>("routeId") ?: -1L

    private val mutableUiState = MutableStateFlow(RouteDetailUiState())
    val uiState: StateFlow<RouteDetailUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val route = runCatching { repository.getRoute(routeId) }.getOrNull()
            mutableUiState.value = if (route == null) {
                RouteDetailUiState(isLoading = false, isMissing = true)
            } else {
                RouteDetailUiState(isLoading = false, route = route)
            }
        }
    }

    /** Borra la ruta y sus puntos en cascada. */
    fun deleteRoute() {
        if (mutableUiState.value.isDeleting) return
        mutableUiState.update { state ->
            state.copy(isDeleting = true, deleteError = false)
        }
        viewModelScope.launch {
            val deleted = runCatching { repository.deleteRoute(routeId) }.isSuccess
            mutableUiState.update { state ->
                state.copy(
                    isDeleting = false,
                    isDeleted = deleted,
                    deleteError = !deleted,
                )
            }
        }
    }

    fun dismissDeleteError() {
        mutableUiState.update { state -> state.copy(deleteError = false) }
    }
}
