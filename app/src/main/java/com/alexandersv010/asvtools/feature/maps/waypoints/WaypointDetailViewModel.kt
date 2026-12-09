package com.alexandersv010.asvtools.feature.maps.waypoints

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.WaypointDao
import com.alexandersv010.asvtools.feature.codes.generator.QrEncoder
import com.alexandersv010.asvtools.feature.codes.generator.QrErrorCorrection
import com.alexandersv010.asvtools.feature.codes.generator.QrImageStore
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Detalle de un waypoint: distancia, rumbo, enlace y QR. */
@HiltViewModel
class WaypointDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dao: WaypointDao,
    private val locationReader: CurrentLocationReader,
    private val qrImageStore: QrImageStore,
) : ViewModel() {

    private val waypointId: Long = savedStateHandle.get<Long>("waypointId") ?: -1L

    private val _uiState = MutableStateFlow(WaypointDetailUiState())
    val uiState: StateFlow<WaypointDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val waypoint = runCatching { dao.getById(waypointId) }.getOrNull()
            if (waypoint == null) {
                _uiState.update { it.copy(isLoading = false, isMissing = true) }
                return@launch
            }
            _uiState.update { it.copy(isLoading = false, waypoint = waypoint) }
            refreshLocation()
        }
    }

    /** Calcula distancia y rumbo desde la última ubicación conocida. */
    fun refreshLocation() {
        val waypoint = _uiState.value.waypoint ?: return
        if (!locationReader.hasPermission()) {
            _uiState.update {
                it.copy(locationPermissionMissing = true, locationUnavailable = false)
            }
            return
        }
        val here = locationReader.lastKnown()
        if (here == null) {
            _uiState.update {
                it.copy(locationPermissionMissing = false, locationUnavailable = true)
            }
            return
        }
        val target = LatLon(waypoint.latitude, waypoint.longitude)
        _uiState.update {
            it.copy(
                distanceMeters = distanceMeters(here, target),
                bearingDegrees = bearingDegrees(here, target),
                locationPermissionMissing = false,
                locationUnavailable = false,
            )
        }
    }

    /** Genera el QR del enlace `geo:` una sola vez. */
    fun generateQr() {
        val waypoint = _uiState.value.waypoint ?: return
        if (_uiState.value.qrBitmap != null) return
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                runCatching {
                    QrEncoder.bitmap(
                        geoUri(waypoint.latitude, waypoint.longitude, waypoint.name),
                        QrErrorCorrection.M,
                        QR_SIZE_PX,
                    )
                }.getOrNull()
            }
            _uiState.update { it.copy(qrBitmap = bitmap, qrError = bitmap == null) }
        }
    }

    /** Prepara el PNG del QR en la caché para compartirlo. */
    fun shareQr() {
        val bitmap = _uiState.value.qrBitmap ?: return
        viewModelScope.launch {
            val uri = qrImageStore.cacheForShare(bitmap, "waypoint-$waypointId.png")
            _uiState.update { it.copy(shareQrUri = uri) }
        }
    }

    fun onShareHandled() {
        _uiState.update { it.copy(shareQrUri = null) }
    }

    fun delete() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, deleteError = false) }
        viewModelScope.launch {
            val result = runCatching { dao.delete(waypointId) }
            _uiState.update {
                it.copy(
                    isDeleting = false,
                    isDeleted = result.isSuccess,
                    deleteError = result.isFailure,
                )
            }
        }
    }

    fun dismissDeleteError() {
        _uiState.update { it.copy(deleteError = false) }
    }

    private companion object {
        const val QR_SIZE_PX = 768
    }
}
