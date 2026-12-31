package com.alexandersv010.asvtools.feature.compass.sunmoon

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Estado de «Rumbo del sol y de la luna». */
data class SunMoonUiState(
    val hasPermission: Boolean = false,
    val location: GeoPoint? = null,
    val nowMillis: Long = 0L,
    val sun: HorizontalPosition? = null,
    val moon: HorizontalPosition? = null,
    val sunRiseSet: SunRiseSet? = null,
    val use24Hour: Boolean = true,
    val showMoon: Boolean = true,
    val settingsOpen: Boolean = false,
) {
    val hasLocation: Boolean get() = location != null && sun != null
}

/**
 * ViewModel del rumbo del sol y de la luna.
 *
 * Solo usa la hora del sistema y la ubicación GPS/red. No registra el
 * magnetómetro ni el vector de rotación: por eso sirve cuando la brújula del
 * móvil está desmagnetizada o dentro de un coche. Las posiciones se recalculan
 * cada segundo mientras la pantalla está visible.
 */
@HiltViewModel
class SunMoonViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SunMoonUiState())
    val uiState: StateFlow<SunMoonUiState> = _uiState.asStateFlow()

    private val locationManager: LocationManager? by lazy {
        runCatching { context.getSystemService(LocationManager::class.java) }.getOrNull()
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            applyLocation(location)
        }

        @Deprecated("Necesario para Android 8 y 9")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
    }

    private var tickerJob: Job? = null
    private var updatesRegistered = false
    private var currentLocation: GeoPoint? = null

    init {
        refreshPermission()
    }

    /** Relee el permiso de ubicación al volver a la pantalla o pedirlo. */
    fun refreshPermission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        _uiState.update { state ->
            if (granted) {
                state.copy(hasPermission = true)
            } else {
                state.copy(
                    hasPermission = false,
                    location = null,
                    sun = null,
                    moon = null,
                    sunRiseSet = null,
                )
            }
        }
    }

    /** Empieza el reloj y la escucha de ubicación. */
    fun onScreenVisible() {
        refreshPermission()
        if (!_uiState.value.hasPermission) return

        if (currentLocation == null) {
            readLastKnownLocation()
        }
        startLocationUpdates()
        startTicker()
        recalculate(System.currentTimeMillis())
    }

    /** Para la ubicación y el reloj al salir de la pantalla. */
    fun onScreenHidden() {
        tickerJob?.cancel()
        tickerJob = null
        if (updatesRegistered) {
            runCatching { locationManager?.removeUpdates(locationListener) }
            updatesRegistered = false
        }
    }

    fun setUse24Hour(enabled: Boolean) {
        _uiState.update { state -> state.copy(use24Hour = enabled) }
    }

    fun setShowMoon(enabled: Boolean) {
        _uiState.update { state -> state.copy(showMoon = enabled) }
    }

    fun openSettings() {
        _uiState.update { state -> state.copy(settingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { state -> state.copy(settingsOpen = false) }
    }

    private fun readLastKnownLocation() {
        val manager = locationManager ?: return
        val best = runCatching {
            manager.getProviders(true)
                .mapNotNull { provider ->
                    runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { location -> location.time }
        }.getOrNull()
        best?.let(::applyLocation)
    }

    @Suppress("DEPRECATION", "MissingPermission")
    private fun startLocationUpdates() {
        if (updatesRegistered) return
        val manager = locationManager ?: return
        val provider = runCatching {
            manager.getProviders(true).let { providers ->
                when {
                    LocationManager.GPS_PROVIDER in providers -> LocationManager.GPS_PROVIDER
                    LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
                    else -> null
                }
            }
        }.getOrNull() ?: return

        val registered = runCatching {
            manager.requestLocationUpdates(
                provider,
                LOCATION_INTERVAL_MS,
                0f,
                locationListener,
                Looper.getMainLooper(),
            )
        }.isSuccess
        updatesRegistered = registered
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                recalculate(System.currentTimeMillis())
                delay(1_000L)
            }
        }
    }

    private fun applyLocation(location: Location) {
        val point = GeoPoint(
            latitudeDeg = location.latitude,
            longitudeDeg = location.longitude,
        )
        currentLocation = point
        _uiState.update { state -> state.copy(location = point) }
        recalculate(System.currentTimeMillis())
    }

    private fun recalculate(nowMillis: Long) {
        val point = currentLocation
        if (point == null) {
            _uiState.update { state -> state.copy(nowMillis = nowMillis) }
            return
        }
        val sun = SunMoonMath.sunPosition(nowMillis, point.latitudeDeg, point.longitudeDeg)
        val moon = SunMoonMath.moonPosition(nowMillis, point.latitudeDeg, point.longitudeDeg)
        val riseSet = SunMoonMath.sunRiseSet(nowMillis, point.latitudeDeg, point.longitudeDeg)
        _uiState.update { state ->
            state.copy(
                nowMillis = nowMillis,
                sun = sun,
                moon = moon,
                sunRiseSet = riseSet,
            )
        }
    }

    override fun onCleared() {
        onScreenHidden()
        super.onCleared()
    }

    private companion object {
        const val LOCATION_INTERVAL_MS = 1_000L
    }
}
