package com.alexandersv010.asvtools.feature.compass.route

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.repository.RouteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Estado del historial de rutas. */
data class RouteHistoryUiState(
    val isLoading: Boolean = true,
    val routes: List<RouteEntity> = emptyList(),
    val isError: Boolean = false,
)

/** Observa las rutas guardadas en Room. */
@HiltViewModel
class RouteHistoryViewModel @Inject constructor(
    repository: RouteRepository,
) : ViewModel() {

    val uiState: StateFlow<RouteHistoryUiState> = repository.observeRoutes()
        .map { routes -> RouteHistoryUiState(isLoading = false, routes = routes) }
        .catch { emit(RouteHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RouteHistoryUiState(),
        )
}
