package com.alexandersv010.asvtools.feature.compass.route

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import com.alexandersv010.asvtools.data.repository.RouteRepository
import com.alexandersv010.asvtools.feature.compass.route.processing.RouteExportFormat
import com.alexandersv010.asvtools.feature.compass.route.processing.RouteExportNames
import com.alexandersv010.asvtools.feature.compass.route.processing.buildContent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Petición de compartir un archivo ya generado en la caché. */
data class RouteShareRequest(
    val uri: Uri,
    val mimeType: String,
)

/** Avisos del detalle que la pantalla convierte en snackbar. */
enum class RouteDetailNotice {
    NO_POINTS,
    EXPORT_FAILED,
    SAVED_DOWNLOADS,
    SAVE_FAILED,
    PERMISSION_DENIED,
}

/** Estado del detalle de una ruta guardada. */
data class RouteDetailUiState(
    val isLoading: Boolean = true,
    val route: RouteWithPoints? = null,
    val isMissing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteError: Boolean = false,
    val isExporting: Boolean = false,
    val shareRequest: RouteShareRequest? = null,
    val notice: RouteDetailNotice? = null,
)

/** Carga, muestra, exporta y borra una ruta con sus puntos. */
@HiltViewModel
class RouteDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RouteRepository,
    private val exportManager: RouteExportManager,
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

    /** Genera el archivo en la caché y deja lista la petición de compartir. */
    fun share(format: RouteExportFormat) {
        val route = mutableUiState.value.route ?: return
        if (mutableUiState.value.isExporting) return
        if (route.points.isEmpty()) {
            showNotice(RouteDetailNotice.NO_POINTS)
            return
        }

        mutableUiState.update { state -> state.copy(isExporting = true, notice = null) }
        viewModelScope.launch {
            val content = format.buildContent(
                routeName = route.route.name,
                samples = route.points.toRouteSamples(),
            )
            val fileName = RouteExportNames.fileName(route.route.startedAt, format.extension)
            val uri = exportManager.writeToCache(fileName = fileName, content = content)
            mutableUiState.update { state ->
                state.copy(
                    isExporting = false,
                    shareRequest = uri?.let { RouteShareRequest(it, format.mimeType) },
                    notice = if (uri == null) RouteDetailNotice.EXPORT_FAILED else state.notice,
                )
            }
        }
    }

    /** Guarda el archivo en Descargas/AsvTools. */
    fun saveToDownloads(format: RouteExportFormat) {
        val route = mutableUiState.value.route ?: return
        if (mutableUiState.value.isExporting) return
        if (route.points.isEmpty()) {
            showNotice(RouteDetailNotice.NO_POINTS)
            return
        }

        mutableUiState.update { state -> state.copy(isExporting = true, notice = null) }
        viewModelScope.launch {
            val content = format.buildContent(
                routeName = route.route.name,
                samples = route.points.toRouteSamples(),
            )
            val fileName = RouteExportNames.fileName(route.route.startedAt, format.extension)
            val result = exportManager.saveToDownloads(
                fileName = fileName,
                content = content,
                mimeType = format.mimeType,
            )
            mutableUiState.update { state ->
                state.copy(
                    isExporting = false,
                    notice = when (result) {
                        RouteDownloadResult.SAVED -> RouteDetailNotice.SAVED_DOWNLOADS
                        RouteDownloadResult.PERMISSION_DENIED -> {
                            RouteDetailNotice.PERMISSION_DENIED
                        }

                        RouteDownloadResult.FAILED -> RouteDetailNotice.SAVE_FAILED
                    },
                )
            }
        }
    }

    fun onShareHandled() {
        mutableUiState.update { state -> state.copy(shareRequest = null) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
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

    private fun showNotice(notice: RouteDetailNotice) {
        mutableUiState.update { state -> state.copy(notice = notice) }
    }
}
