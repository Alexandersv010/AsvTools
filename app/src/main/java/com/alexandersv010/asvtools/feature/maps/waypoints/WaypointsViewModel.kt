package com.alexandersv010.asvtools.feature.maps.waypoints

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.WaypointDao
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lista de waypoints con búsqueda, orden y borrado confirmado. */
@HiltViewModel
class WaypointsViewModel @Inject constructor(
    private val dao: WaypointDao,
) : ViewModel() {

    private var all: List<WaypointEntity> = emptyList()

    private val _uiState = MutableStateFlow(WaypointsUiState())
    val uiState: StateFlow<WaypointsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            dao.observeAll().collect { list ->
                all = list
                refresh()
            }
        }
    }

    fun onQueryChanged(value: String) {
        _uiState.update { it.copy(query = value) }
        refresh()
    }

    fun onSortChanged(sort: WaypointSort) {
        _uiState.update { it.copy(sort = sort) }
        refresh()
    }

    fun requestDelete(waypoint: WaypointEntity) {
        _uiState.update { it.copy(deleteTarget = waypoint) }
    }

    fun dismissDelete() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        viewModelScope.launch {
            runCatching { dao.delete(target.id) }
            _uiState.update { it.copy(deleteTarget = null) }
        }
    }

    private fun refresh() {
        val state = _uiState.value
        val query = state.query.trim()
        val filtered = all.filter { waypoint ->
            query.isEmpty() ||
                waypoint.name.contains(query, ignoreCase = true) ||
                waypoint.notes.contains(query, ignoreCase = true)
        }
        val sorted = when (state.sort) {
            WaypointSort.DATE -> filtered.sortedByDescending { it.updatedAt }
            WaypointSort.NAME -> filtered.sortedBy { it.name.lowercase() }
        }
        _uiState.update { it.copy(waypoints = sorted, isLoading = false) }
    }
}
