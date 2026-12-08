package com.alexandersv010.asvtools.feature.compass.route

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.compass.route.data.RoutePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ajustes del rastreador que se editan desde la pantalla de ruta. */
data class RouteSettingsUiState(
    val filterEnabled: Boolean = true,
    val snapToRoadsEnabled: Boolean = false,
    val valhallaEndpoint: String = RoutePreferences.DEFAULT_VALHALLA_ENDPOINT,
    val valhallaApiKey: String = "",
)

/** Coordina la pantalla del rastreador con el servicio y el motor. */
@HiltViewModel
class RouteViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recorder: RouteRecorder,
    private val preferences: RoutePreferences,
) : ViewModel() {

    val uiState: StateFlow<RouteTrackingState> = recorder.state

    /** Filtro y snap, leídos de DataStore y aplicados al motor al cambiar. */
    val settings: StateFlow<RouteSettingsUiState> = combine(
        preferences.filterEnabled,
        preferences.snapToRoadsEnabled,
        preferences.valhallaEndpoint,
        preferences.valhallaApiKey,
    ) { filterEnabled, snapEnabled, endpoint, apiKey ->
        RouteSettingsUiState(
            filterEnabled = filterEnabled,
            snapToRoadsEnabled = snapEnabled,
            valhallaEndpoint = endpoint,
            valhallaApiKey = apiKey,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RouteSettingsUiState(),
    )

    fun setFilterEnabled(enabled: Boolean) {
        recorder.setFilterEnabled(enabled)
        viewModelScope.launch { preferences.setFilterEnabled(enabled) }
    }

    fun setSnapToRoadsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSnapToRoadsEnabled(enabled) }
    }

    fun setValhallaEndpoint(endpoint: String) {
        viewModelScope.launch { preferences.setValhallaEndpoint(endpoint) }
    }

    fun setValhallaApiKey(apiKey: String) {
        viewModelScope.launch { preferences.setValhallaApiKey(apiKey) }
    }

    fun start(routeName: String) {
        if (!hasLocationPermission()) {
            recorder.reportError(RouteRecordingError.PERMISSION)
            return
        }
        val intent = RouteTrackingService.startIntent(context, routeName)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            recorder.reportError(RouteRecordingError.START_FAILED)
        }
    }

    fun pause() {
        if (!uiState.value.serviceActive) return
        runCatching { context.startService(RouteTrackingService.pauseIntent(context)) }
    }

    fun resume() {
        if (!hasLocationPermission()) {
            recorder.reportError(RouteRecordingError.PERMISSION)
            return
        }
        if (uiState.value.serviceActive) {
            runCatching { context.startService(RouteTrackingService.resumeIntent(context)) }
        } else {
            start(uiState.value.routeName)
        }
    }

    fun finish() {
        if (uiState.value.serviceActive) {
            runCatching { context.startService(RouteTrackingService.stopIntent(context)) }
        } else {
            viewModelScope.launch { recorder.finish() }
        }
    }

    fun dismissError() {
        recorder.dismissError()
    }

    fun reportError(error: RouteRecordingError) {
        recorder.reportError(error)
    }

    @SuppressLint("MissingPermission")
    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }
}
