package com.alexandersv010.asvtools.feature.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.ClientVisitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la lista global de visitas. */
data class ClientVisitsUiState(
    val isLoading: Boolean = true,
    val visits: List<ClientVisit> = emptyList(),
)

/** Todas las visitas de todos los clientes, con su borrado. */
@HiltViewModel
class ClientVisitsViewModel @Inject constructor(
    private val repository: ClientVisitRepository,
) : ViewModel() {

    val uiState: StateFlow<ClientVisitsUiState> = repository.observeAll()
        .catch { emit(emptyList()) }
        .map { visits -> ClientVisitsUiState(isLoading = false, visits = visits) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ClientVisitsUiState(),
        )

    fun delete(visit: ClientVisit) {
        viewModelScope.launch {
            runCatching { repository.delete(visit.id) }
        }
    }
}
