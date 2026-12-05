package com.alexandersv010.asvtools.feature.wifi.data

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.feature.networkscan.OuiLookup
import com.alexandersv010.asvtools.feature.wifi.NearbyNetwork
import com.alexandersv010.asvtools.feature.wifi.bandForFrequency
import com.alexandersv010.asvtools.feature.wifi.channelForFrequency
import com.alexandersv010.asvtools.feature.wifi.channelWidthFromScan
import com.alexandersv010.asvtools.feature.wifi.cleanSsid
import com.alexandersv010.asvtools.feature.wifi.estimatedDistanceMeters
import com.alexandersv010.asvtools.feature.wifi.securityFromCapabilities
import com.alexandersv010.asvtools.feature.wifi.signalPercent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Resultado de intentar lanzar el escaneo y esperar sus resultados. */
enum class ScanWaitResult {
    /** Llegó `SCAN_RESULTS_AVAILABLE_ACTION`. */
    RECEIVED,
    /** No llegó a tiempo; se usan los resultados en caché. */
    TIMEOUT,
    /** `startScan` devolvió false: Android está limitando los escaneos. */
    THROTTLED,
}

/**
 * Escaneo de redes WiFi con `WifiManager`.
 *
 * El receptor de `SCAN_RESULTS_AVAILABLE_ACTION` se registra antes de lanzar el
 * escaneo (así no se pierde el broadcast), se da de baja siempre al terminar y
 * al cancelar el job, y nunca se deja registrado al salir de la pantalla.
 */
@Singleton
class WifiScanner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ouiLookup: OuiLookup,
) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(WifiManager::class.java)

    private val locationManager: LocationManager? =
        context.applicationContext.getSystemService(LocationManager::class.java)

    /** ¿Está concedido el permiso que Android pide para escanear? */
    fun hasScanPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.NEARBY_WIFI_DEVICES
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    /**
     * ¿Están encendidos los servicios de ubicación?
     *
     * Android los exige para ver los SSID del escaneo, también con el permiso
     * de dispositivos cercanos en Android 13+.
     */
    @Suppress("DEPRECATION")
    fun isLocationEnabled(): Boolean {
        val manager = locationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.LOCATION_MODE,
                Settings.Secure.LOCATION_MODE_OFF,
            ) != Settings.Secure.LOCATION_MODE_OFF
        }
    }

    /** Lanza el escaneo y espera el broadcast, con timeout y cancelación. */
    suspend fun startScanAndWait(timeoutMs: Long = SCAN_TIMEOUT_MS): ScanWaitResult =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val handler = Handler(Looper.getMainLooper())
                val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
                var receiver: BroadcastReceiver? = null
                var finished = false

                fun finish(result: ScanWaitResult) {
                    if (finished) return
                    finished = true
                    handler.removeCallbacksAndMessages(null)
                    receiver?.let { registered ->
                        runCatching { context.unregisterReceiver(registered) }
                    }
                    if (continuation.isActive) continuation.resume(result)
                }

                val scanReceiver = object : BroadcastReceiver() {
                    override fun onReceive(receiverContext: Context?, intent: Intent?) {
                        finish(ScanWaitResult.RECEIVED)
                    }
                }
                receiver = scanReceiver

                ContextCompat.registerReceiver(
                    context,
                    scanReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )

                continuation.invokeOnCancellation { finish(ScanWaitResult.TIMEOUT) }
                handler.postDelayed({ finish(ScanWaitResult.TIMEOUT) }, timeoutMs)

                @Suppress("DEPRECATION")
                val started = wifiManager?.startScan() == true
                if (!started) finish(ScanWaitResult.THROTTLED)
            }
        }

    /** Resultados del escaneo en caché, que Android mantiene entre llamadas. */
    @Suppress("DEPRECATION")
    fun latestResults(): List<ScanResult> = wifiManager?.scanResults.orEmpty()

    /** Convierte un [ScanResult] en la red que pinta la UI. */
    @Suppress("DEPRECATION")
    fun toNearbyNetwork(result: ScanResult): NearbyNetwork? {
        val bssid = result.BSSID ?: return null
        val frequency = result.frequency.takeIf { it > 0 }
        val ssid = cleanSsid(result.SSID)

        return NearbyNetwork(
            ssid = ssid,
            bssid = bssid,
            vendor = ouiLookup.lookup(bssid),
            frequencyMhz = frequency,
            channel = channelForFrequency(frequency),
            band = bandForFrequency(frequency),
            channelWidthMhz = channelWidthFromScan(result),
            security = securityFromCapabilities(result.capabilities),
            capabilities = result.capabilities.orEmpty(),
            rssiDbm = result.level,
            signalPercent = signalPercent(wifiManager, result.level),
            groupKey = ssid ?: HIDDEN_GROUP_PREFIX + bssid,
            distanceMeters = estimatedDistanceMeters(result.level),
        )
    }

    private companion object {
        const val SCAN_TIMEOUT_MS = 10_000L

        /** Las redes ocultas no comparten SSID: se agrupan por BSSID. */
        const val HIDDEN_GROUP_PREFIX = "hidden:"
    }
}
