package com.alexandersv010.asvtools.feature.networktools.discovery

import android.content.Context
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Motor del descubrimiento.
 *
 * Adquiere el `MulticastLock` de WiFi y lo libera siempre en `finally`. Hace
 * SSDP y después mDNS, ambos acotados en tiempo; si uno falla, el otro puede
 * seguir. Los errores de ambos se reflejan en [DiscoveryResult.hadFailure].
 */
@Singleton
class DiscoveryEngine @Inject constructor(
    @ApplicationContext context: Context,
    private val mdnsDiscovery: MdnsDiscovery,
    private val ssdpDiscovery: SsdpDiscovery,
) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(WifiManager::class.java)

    suspend fun discover(
        onProgress: (Float) -> Unit,
    ): DiscoveryResult = withContext(Dispatchers.IO) {
        val multicastLock = createMulticastLock()

        try {
            runCatching { multicastLock?.acquire() }
            onProgress(0.05f)

            val ssdp = capture { ssdpDiscovery.discover() }
            onProgress(0.45f)

            val mdns = capture { mdnsDiscovery.discover() }
            onProgress(0.90f)

            val devices = DiscoveryMerger.merge(
                mdnsServices = mdns.getOrNull().orEmpty(),
                ssdpDevices = ssdp.getOrNull().orEmpty(),
            )
            onProgress(0.95f)

            DiscoveryResult(
                devices = devices,
                hadFailure = ssdp.isFailure || mdns.isFailure,
            )
        } finally {
            runCatching {
                if (multicastLock?.isHeld == true) {
                    multicastLock.release()
                }
            }
        }
    }

    private fun createMulticastLock(): WifiManager.MulticastLock? = runCatching {
        wifiManager
            ?.createMulticastLock("AsvToolsDiscovery")
            ?.apply { setReferenceCounted(false) }
    }.getOrNull()

    private suspend fun <T> capture(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
}
