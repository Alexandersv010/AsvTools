package com.alexandersv010.asvtools.feature.networkscan

import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Resolución inversa del nombre de un host (DNS inverso), con timeout.
 *
 * Es "best effort": muchos dispositivos no tienen DNS inverso y otros tardan.
 * La consulta DNS puede no ser cancelable, así que el timeout limita la espera
 * habitual pero no corta una consulta bloqueada del sistema.
 */
@Singleton
class HostnameResolver @Inject constructor() {

    suspend fun resolve(ip: String): String? = withContext(Dispatchers.IO) {
        try {
            val address = InetAddress.getByName(ip)
            withTimeoutOrNull(RESOLVE_TIMEOUT_MS) {
                val hostname = address.canonicalHostName
                hostname.takeIf { name -> name.isNotBlank() && name != ip }
            }
        } catch (error: Exception) {
            null
        }
    }

    private companion object {
        const val RESOLVE_TIMEOUT_MS = 1000L
    }
}
