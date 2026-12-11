package com.alexandersv010.asvtools.feature.system.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado visible del historial global. */
data class GlobalHistoryUiState(
    val entries: List<HistoryEntry> = emptyList(),
    val groups: List<HistoryDayGroup> = emptyList(),
    val filter: HistoryFilter = HistoryFilter(),
    val isLoading: Boolean = true,
)

/** Filtros y borrado del historial global. */
@HiltViewModel
class GlobalHistoryViewModel @Inject constructor(
    private val repository: GlobalHistoryRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter())

    val uiState: StateFlow<GlobalHistoryUiState> = combine(
        repository.observeEntries(),
        filter,
    ) { entries, currentFilter ->
        val filtered = filterHistory(entries, currentFilter)
        GlobalHistoryUiState(
            entries = filtered,
            groups = groupHistoryByDay(filtered),
            filter = currentFilter,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GlobalHistoryUiState(),
    )

    fun onQueryChanged(query: String) {
        filter.value = filter.value.copy(query = query)
    }

    fun onKindSelected(kind: HistoryKind?) {
        filter.value = filter.value.copy(kind = kind)
    }

    /** [since] en epoch millis; null muestra todo. */
    fun onSinceSelected(since: Long?) {
        filter.value = filter.value.copy(since = since)
    }

    fun deleteEntry(entry: HistoryEntry) {
        viewModelScope.launch { repository.delete(entry) }
    }

    fun deleteAll() {
        viewModelScope.launch { repository.clearAll() }
    }
}
