package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import android.os.SystemClock
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestEngine
import java.net.HttpURLConnection
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

/**
 * Genera carga con varias descargas HTTP en paralelo.
 *
 * Reutiliza `SpeedTestEngine.openDownloadConnection` para usar los mismos
 * timeouts y cabeceras que el test de velocidad. Cada flujo vuelve a abrir la
 * conexión si el servidor termina el archivo antes de tiempo; los bytes se
 * cuentan para decidir si la carga fue suficiente.
 */
@Singleton
class BufferbloatLoad @Inject constructor(
    private val speedTestEngine: SpeedTestEngine,
) {

    private val activeConnections = ConcurrentHashMap.newKeySet<HttpURLConnection>()
    private val totalBytes = AtomicLong(0)

    /** Bytes descargados en la última fase de carga. */
    @Volatile
    var bytes: Long = 0L
        private set

    /** Corta las descargas en curso: se usa al cancelar el test. */
    fun cancelActiveLoads() {
        activeConnections.forEach { connection ->
            runCatching { connection.disconnect() }
        }
        activeConnections.clear()
    }

    /** Descarga en paralelo durante [durationMs] y devuelve los bytes totales. */
    suspend fun run(
        url: String,
        durationMs: Long,
        streams: Int,
    ): Long = coroutineScope {
        totalBytes.set(0)
        bytes = 0
        val deadline = SystemClock.elapsedRealtime() + durationMs

        val jobs = (1..streams).map {
            launch(Dispatchers.IO) { drain(url = url, deadline = deadline) }
        }
        jobs.joinAll()

        totalBytes.get().also { total -> bytes = total }
    }

    private suspend fun drain(url: String, deadline: Long) {
        while (currentCoroutineContext().isActive &&
            SystemClock.elapsedRealtime() < deadline
        ) {
            val connection = try {
                speedTestEngine.openDownloadConnection(url)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                delay(200)
                continue
            }

            activeConnections.add(connection)
            try {
                connection.inputStream.use { input ->
                    val buffer = ByteArray(READ_BUFFER_BYTES)
                    while (currentCoroutineContext().isActive &&
                        SystemClock.elapsedRealtime() < deadline
                    ) {
                        val read = try {
                            input.read(buffer)
                        } catch (_: Exception) {
                            currentCoroutineContext().ensureActive()
                            break
                        }
                        if (read <= 0) break

                        val total = totalBytes.addAndGet(read.toLong())
                        bytes = total
                    }
                }
            } finally {
                activeConnections.remove(connection)
                connection.disconnect()
            }
        }
    }

    private companion object {
        const val READ_BUFFER_BYTES = 64 * 1024
    }
}
