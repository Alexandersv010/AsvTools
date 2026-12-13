package com.alexandersv010.asvtools.feature.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado del historial de análisis. */
data class SecurityHistoryUiState(
    val queries: List<SecurityQueryEntity> = emptyList(),
)

/**
 * Historial de consultas guardadas.
 *
 * Muestra las últimas 100 y deja borrar una o todas. No hay clave ni archivos
 * guardados en la tabla.
 */
@HiltViewModel
class SecurityHistoryViewModel @Inject constructor(
    private val repository: PackageAuditRepository,
) : ViewModel() {

    val uiState: StateFlow<SecurityHistoryUiState> = repository.queries()
        .map { queries -> SecurityHistoryUiState(queries) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SecurityHistoryUiState(),
        )

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteQuery(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearQueries() }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
