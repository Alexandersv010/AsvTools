package com.alexandersv010.asvtools.feature.networktools.gameping

import android.os.SystemClock
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Mide el ping a un servidor con TCP connect.
 *
 * Abre un socket al host y puerto y mide el tiempo del handshake. No usa ICMP
 * (necesita root) ni hace peticiones HTTP: solo el saludo TCP, que es lo que
 * más se parece a la latencia de un juego. Un fallo cuenta como intento sin
 * respuesta; nunca se inventa un valor.
 */
@Singleton
class GamePingClient @Inject constructor() {

    /** Mide [attempts] intentos y devuelve el resultado del servidor. */
    suspend fun measure(
        server: GameServer,
        attempts: Int,
        onSample: (Long?) -> Unit,
    ): GamePingResult = withContext(Dispatchers.IO) {
        val total = GamePingMath.clampAttempts(attempts)
        val samples = ArrayList<Long>(total)

        repeat(total) {
            currentCoroutineContext().ensureActive()
            val sample = connectOnce(server.host, server.port)
            if (sample != null) samples.add(sample)
            onSample(sample)
            delay(PAUSE_MS)
        }

        GamePingResult(server = server, stats = GamePingMath.stats(samples, total))
    }

    private fun connectOnce(host: String, port: Int): Long? {
        val socket = Socket()
        return try {
            val startedAt = SystemClock.elapsedRealtime()
            socket.connect(InetSocketAddress(host, port), GamePingMath.TIMEOUT_MS)
            SystemClock.elapsedRealtime() - startedAt
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    private companion object {
        const val PAUSE_MS = 120L
    }
}
