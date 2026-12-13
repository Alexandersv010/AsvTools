package com.alexandersv010.asvtools.feature.networktools.routerdiagnosis

import java.net.InetSocketAddress
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Prueba si un puerto responde en la IP pública.
 *
 * Se hace desde el propio móvil, dentro de la red. Si el router no permite la
 * vuelta (hairpin), el resultado negativo no es concluyente; la pantalla lo
 * explica y recomienda probar desde fuera. Null solo si no se pudo intentar.
 */
@Singleton
class PortReachabilityProbe @Inject constructor() {

    suspend fun probe(publicIp: String, port: Int): Boolean? = withContext(Dispatchers.IO) {
        if (publicIp.isBlank() || port !in 1..65535) return@withContext null

        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(publicIp, port), TIMEOUT_MS)
            true
        } catch (_: Exception) {
            false
        } finally {
            runCatching { socket.close() }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 3_000
    }
}
