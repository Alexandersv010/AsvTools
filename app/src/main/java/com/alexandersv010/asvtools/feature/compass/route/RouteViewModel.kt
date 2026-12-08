package com.alexandersv010.asvtools.feature.compass.route

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Coordina la pantalla del rastreador con el servicio y el motor. */
@HiltViewModel
class RouteViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recorder: RouteRecorder,
) : ViewModel() {

    val uiState: StateFlow<RouteTrackingState> = recorder.state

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
