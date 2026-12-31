package com.alexandersv010.asvtools.feature.networktools.wifirtt

import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.rtt.RangingRequest
import android.net.wifi.rtt.RangingResult
import android.net.wifi.rtt.RangingResultCallback
import android.net.wifi.rtt.WifiRttManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.wifi.cleanSsid
import com.alexandersv010.asvtools.feature.wifi.data.WifiScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * ViewModel de la distancia Wi-Fi RTT (802.11mc).
 *
 * Comprueba `FEATURE_WIFI_RTT` y el servicio `WifiRttManager`, escanea puntos
 * de acceso, se queda solo con los que responden a 802.11mc y lanza una
 * `RangingRequest` con ellos. El resultado trae distancia, desviación y el
 * número de medidas; no se guarda nada ni se sale a internet.
 */
@HiltViewModel
class WifiRttViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: WifiScanner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WifiRttUiState())
    val uiState: StateFlow<WifiRttUiState> = _uiState.asStateFlow()

    private val rttManager: WifiRttManager? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { context.getSystemService(WifiRttManager::class.java) }.getOrNull()
        } else {
            null
        }
    }

    init {
        refreshSupport()
    }

    /** Revisa hardware, servicio y permiso al entrar en la pantalla. */
    fun refreshSupport() {
        val unsupported = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.P -> RttUnsupported.OLD_ANDROID
            !context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT) ->
                RttUnsupported.NO_FEATURE
            rttManager == null -> RttUnsupported.NO_SERVICE
            !scanner.hasScanPermission() -> RttUnsupported.NO_PERMISSION
            else -> null
        }

        _uiState.update { state ->
            if (unsupported == RttUnsupported.NO_PERMISSION) {
                state.copy(unsupported = null)
            } else {
                state.copy(
                    unsupported = unsupported,
                    accessPoints = if (unsupported == null) state.accessPoints else emptyList(),
                    measurements = if (unsupported == null) state.measurements else emptyList(),
                )
            }
        }
    }

    /** Lanza escaneo y medición; también sirve para repetir. */
    fun search() {
        refreshSupport()
        val state = _uiState.value
        if (state.unsupported != null || state.isWorking) return
        if (!scanner.hasScanPermission()) {
            _uiState.update { current -> current.copy(unsupported = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    isScanning = true,
                    isRanging = false,
                    message = null,
                    accessPoints = emptyList(),
                    measurements = emptyList(),
                )
            }

            val scanOutcome = runCatching { scanner.startScanAndWait() }.getOrNull()
            if (scanOutcome == null) {
                _uiState.update { current ->
                    current.copy(isScanning = false, hasSearched = true, message = RttMessage.SCAN_FAILED)
                }
                return@launch
            }

            val compatible = runCatching {
                scanner.latestResults()
                    .filter { result -> result.is80211mcResponder }
                    .distinctBy { result -> result.BSSID?.lowercase() ?: "" }
                    .sortedByDescending { result -> result.level }
                    .take(RttMath.limitAccessPoints(RttMath.MAX_APS))
            }.getOrDefault(emptyList())

            val accessPoints = compatible.map { result -> result.toAccessPoint() }
            if (accessPoints.isEmpty()) {
                _uiState.update { current ->
                    current.copy(
                        isScanning = false,
                        accessPoints = emptyList(),
                        hasSearched = true,
                        message = RttMessage.NO_COMPATIBLE_APS,
                    )
                }
                return@launch
            }

            _uiState.update { current ->
                current.copy(
                    isScanning = false,
                    isRanging = true,
                    accessPoints = accessPoints,
                )
            }

            val rangeOutcome = runCatching { range(compatible) }.getOrNull()
            if (rangeOutcome == null) {
                _uiState.update { current ->
                    current.copy(
                        isRanging = false,
                        hasSearched = true,
                        message = RttMessage.RANGING_FAILED,
                    )
                }
                return@launch
            }

            val measurements = rangeOutcome.map { result -> result.toMeasurement() }
            _uiState.update { current ->
                current.copy(
                    isRanging = false,
                    measurements = measurements,
                    hasSearched = true,
                    message = if (measurements.isEmpty()) RttMessage.RANGING_FAILED else null,
                )
            }
        }
    }

    fun setShowDetails(enabled: Boolean) {
        _uiState.update { state -> state.copy(showDetails = enabled) }
    }

    fun openSettings() {
        _uiState.update { state -> state.copy(settingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { state -> state.copy(settingsOpen = false) }
    }

    private suspend fun range(results: List<ScanResult>): List<RangingResult>? {
        val manager = rttManager ?: return null
        val builder = RangingRequest.Builder()
        results.forEach { result -> builder.addAccessPoint(result) }
        val request = builder.build()

        val outcome = suspendCancellableCoroutine<Pair<Int?, List<RangingResult>>> { continuation ->
            val callback = object : RangingResultCallback() {
                override fun onRangingFailure(code: Int) {
                    if (continuation.isActive) continuation.resume(code to emptyList())
                }

                override fun onRangingResults(results: MutableList<RangingResult>) {
                    if (continuation.isActive) continuation.resume(null to results.toList())
                }
            }
            val started = runCatching {
                manager.startRanging(request, ContextCompat.getMainExecutor(context), callback)
            }.isSuccess
            if (!started && continuation.isActive) {
                continuation.resume(RangingResultCallback.STATUS_CODE_FAIL to emptyList())
            }
        }

        return if (outcome.first != null) null else outcome.second
    }

    @Suppress("DEPRECATION")
    private fun ScanResult.toAccessPoint(): RttAccessPoint = RttAccessPoint(
        ssid = cleanSsid(SSID),
        bssid = BSSID.orEmpty().uppercase(),
        frequencyMhz = frequency,
        levelDbm = level,
    )

    @Suppress("DEPRECATION")
    private fun RangingResult.toMeasurement(): RttMeasurement {
        val bssid = macAddress.toString().uppercase()
        val failure = when (status) {
            RangingResult.STATUS_SUCCESS -> null
            RangingResult.STATUS_RESPONDER_DOES_NOT_SUPPORT_IEEE80211MC -> RttFailure.DOES_NOT_SUPPORT
            else -> RttFailure.FAILED
        }

        return if (failure == null) {
            RttMeasurement(
                bssid = bssid,
                distanceM = distanceMm / 1000.0,
                stdDevM = distanceStdDevMm / 1000.0,
                successfulMeasurements = numSuccessfulMeasurements,
                attemptedMeasurements = numAttemptedMeasurements,
                rssiDbm = rssi,
            )
        } else {
            RttMeasurement(
                bssid = bssid,
                distanceM = Double.NaN,
                stdDevM = Double.NaN,
                successfulMeasurements = numSuccessfulMeasurements,
                attemptedMeasurements = numAttemptedMeasurements,
                rssiDbm = rssi,
                failure = failure,
            )
        }
    }
}
