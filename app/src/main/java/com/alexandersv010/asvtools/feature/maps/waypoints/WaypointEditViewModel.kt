package com.alexandersv010.asvtools.feature.maps.waypoints

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.WaypointDao
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import com.alexandersv010.asvtools.feature.calc.parseNumber
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Alta y edición de un waypoint. */
@HiltViewModel
class WaypointEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dao: WaypointDao,
    private val locationReader: CurrentLocationReader,
) : ViewModel() {

    private val waypointId: Long = savedStateHandle.get<Long>("waypointId") ?: -1L
    private val initialLatitude: Double = savedStateHandle.get<Double>("latitude") ?: 0.0
    private val initialLongitude: Double = savedStateHandle.get<Double>("longitude") ?: 0.0
    private val hasPoint: Boolean = savedStateHandle.get<Boolean>("hasPoint") ?: false

    private var existing: WaypointEntity? = null

    private val _uiState = MutableStateFlow(
        WaypointEditUiState(
            isNew = waypointId <= 0L,
            latitude = if (hasPoint) formatCoordinate(initialLatitude) else "",
            longitude = if (hasPoint) formatCoordinate(initialLongitude) else "",
        ),
    )
    val uiState: StateFlow<WaypointEditUiState> = _uiState.asStateFlow()

    init {
        if (waypointId > 0L) load()
    }

    private fun load() {
        viewModelScope.launch {
            val waypoint = runCatching { dao.getById(waypointId) }.getOrNull()
            if (waypoint == null) {
                _uiState.update { it.copy(isMissing = true) }
                return@launch
            }
            existing = waypoint
            _uiState.update {
                it.copy(
                    isNew = false,
                    name = waypoint.name,
                    notes = waypoint.notes,
                    latitude = formatCoordinate(waypoint.latitude),
                    longitude = formatCoordinate(waypoint.longitude),
                )
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update { it.copy(name = value, error = null) }
    }

    fun onNotesChanged(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun onLatitudeChanged(value: String) {
        _uiState.update { it.copy(latitude = value, error = null) }
    }

    fun onLongitudeChanged(value: String) {
        _uiState.update { it.copy(longitude = value, error = null) }
    }

    /** Rellena los campos con la última ubicación conocida. */
    fun useCurrentLocation() {
        if (!locationReader.hasPermission()) {
            _uiState.update {
                it.copy(locationPermissionMissing = true, locationUnavailable = false)
            }
            return
        }
        val point = locationReader.lastKnown()
        if (point == null) {
            _uiState.update {
                it.copy(locationUnavailable = true, locationPermissionMissing = false)
            }
            return
        }
        _uiState.update {
            it.copy(
                latitude = formatCoordinate(point.latitude),
                longitude = formatCoordinate(point.longitude),
                locationPermissionMissing = false,
                locationUnavailable = false,
                error = null,
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val name = state.name.trim()
        val latitude = parseNumber(state.latitude)
        val longitude = parseNumber(state.longitude)
        val error = when {
            latitude == null -> WaypointError.INVALID_LATITUDE
            longitude == null -> WaypointError.INVALID_LONGITUDE
            else -> validateWaypoint(name, latitude, longitude)
        }
        if (error != null) {
            _uiState.update { it.copy(error = error) }
            return
        }
        val safeLatitude = latitude ?: return
        val safeLongitude = longitude ?: return

        _uiState.update { it.copy(isSaving = true, error = null, saveFailed = false) }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val current = existing
            val entity = if (current == null) {
                WaypointEntity(
                    name = name,
                    notes = state.notes.trim(),
                    latitude = safeLatitude,
                    longitude = safeLongitude,
                    createdAt = now,
                    updatedAt = now,
                )
            } else {
                current.copy(
                    name = name,
                    notes = state.notes.trim(),
                    latitude = safeLatitude,
                    longitude = safeLongitude,
                    updatedAt = now,
                )
            }
            val result = runCatching {
                if (current == null) dao.insert(entity) else dao.update(entity)
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    saved = result.isSuccess,
                    saveFailed = result.isFailure,
                )
            }
        }
    }

    private fun formatCoordinate(value: Double): String =
        String.format(Locale.US, "%.6f", value)
}
