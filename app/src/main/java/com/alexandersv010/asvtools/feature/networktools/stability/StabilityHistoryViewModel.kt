package com.alexandersv010.asvtools.feature.networktools.stability

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.repository.StabilityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado del historial de estabilidad. */
data class StabilityHistoryUiState(
    val isLoading: Boolean = true,
    val sessions: List<StabilitySessionEntity> = emptyList(),
    val isError: Boolean = false,
)

/** ViewModel del historial de estabilidad: observa Room y borra todo. */
@HiltViewModel
class StabilityHistoryViewModel @Inject constructor(
    private val repository: StabilityRepository,
) : ViewModel() {

    val uiState: StateFlow<StabilityHistoryUiState> = repository.observeSessions()
        .map { sessions -> StabilityHistoryUiState(isLoading = false, sessions = sessions) }
        .catch { emit(StabilityHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StabilityHistoryUiState(),
        )

    /** Borra todo el historial; la lista se actualiza sola con el Flow de Room. */
    fun deleteAll() {
        viewModelScope.launch {
            runCatching { repository.deleteAll() }
        }
    }
}
