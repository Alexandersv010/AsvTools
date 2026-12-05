package com.alexandersv010.asvtools.feature.speedtest

import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Motor del test de velocidad, sin librerías de terceros.
 *
 * - Latencia: handshake TCP al host configurado (puerto 443 por defecto). Se
 *   descarta la primera muestra y se calculan mediana y jitter. No se usa ICMP
 *   porque Android no lo permite sin root; por eso la UI lo llama "latencia TCP".
 * - Descarga: streaming contra el endpoint configurado, con una ventana de
 *   medición de ~10 s. Se descarta un calentamiento para saltarse el arranque
 *   lento de TCP y las primeras muestras para la media final.
 * - Subida: POST de bloques de 4 MB con longitud fija, contando bytes escritos
 *   y haciendo flush antes de cada muestra.
 */
@Singleton
class SpeedTestEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Conexión en curso, para cortar la E/S bloqueante en cuanto se cancele. */
    @Volatile
    private var activeConnection: HttpURLConnection? = null

    /** Socket del handshake en curso, para cancelar la latencia al momento. */
    @Volatile
    private var activeSocket: Socket? = null

    /**
     * Corta la transferencia en curso. El ViewModel lo llama antes de cancelar
     * el job; la E/S bloqueante falla y el job termina como cancelación real.
     */
    fun cancelActiveTransfer() {
        runCatching { activeSocket?.close() }
        activeConnection?.disconnect()
    }

    suspend fun measureLatency(
        targets: SpeedTestTargets,
        onProgress: (LatencyProgress) -> Unit,
    ): LatencyResult = withContext(Dispatchers.IO) {
        ensureNetworkAvailable()

        val samples = ArrayList<Long>(LATENCY_SAMPLES + 1)
        repeat(LATENCY_SAMPLES + 1) { index ->
            currentCoroutineContext().ensureActive()

            val sample = handshake(targets.latencyHost, targets.latencyPort)
            if (sample == null) {
                // Si el socket se cerró por cancelación, no es un error de red.
                currentCoroutineContext().ensureActive()
                throw SpeedTestException(SpeedTestError.SERVER_UNREACHABLE)
            }
            samples.add(sample)

            onProgress(
                LatencyProgress(
                    completedSamples = index.coerceAtMost(LATENCY_SAMPLES),
                    totalSamples = LATENCY_SAMPLES,
                ),
            )
        }

        // La primera muestra es el calentamiento del socket: fuera de las cuentas.
        val measured = samples.drop(1)
        LatencyResult(
            pingMs = median(measured),
            jitterMs = meanAbsoluteDifference(measured),
        )
    }

    suspend fun measureDownload(
        targets: SpeedTestTargets,
        onProgress: (TransferProgress) -> Unit,
    ): TransferResult = withContext(Dispatchers.IO) {
        ensureNetworkAvailable()

        // Calentamiento descartado: evita medir el arranque lento de TCP.
        warmUpDownload(targets.downloadUrl)

        val startedAt = SystemClock.elapsedRealtime()
        val measurementStart = startedAt + WARMUP_MS
        val samples = ArrayList<Double>()
        var totalBytes = 0L
        var measurementBytes = 0L
        var peak = 0.0
        var windowStart = measurementStart
        var windowBytes = 0L
        val buffer = ByteArray(READ_BUFFER_BYTES)

        while (SystemClock.elapsedRealtime() - startedAt < DOWNLOAD_DURATION_MS) {
            currentCoroutineContext().ensureActive()

            val connection = try {
                openConnection(targets.downloadUrl)
            } catch (error: Exception) {
                throw mapError(error)
            }

            try {
                activeConnection = connection
                connection.inputStream.use { input ->
                    while (true) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - startedAt >= DOWNLOAD_DURATION_MS) break

                        val read = input.read(buffer)
                        if (read <= 0) break

                        totalBytes += read
                        if (now >= measurementStart) {
                            measurementBytes += read
                            windowBytes += read
                        }

                        val current = SystemClock.elapsedRealtime()
                        if (current >= measurementStart && current - windowStart >= SAMPLE_INTERVAL_MS) {
                            val instant = mbps(windowBytes, current - windowStart)
                            samples.add(instant)
                            peak = maxOf(peak, instant)
                            windowStart = current
                            windowBytes = 0
                            onProgress(
                                TransferProgress(
                                    elapsedMs = current - startedAt,
                                    durationMs = DOWNLOAD_DURATION_MS,
                                    instantMbps = instant,
                                    peakMbps = peak,
                                ),
                            )
                        }
                    }
                }
            } catch (error: SocketTimeoutException) {
                throw SpeedTestException(SpeedTestError.TIMEOUT)
            } catch (error: IOException) {
                // Si la conexión se cerró por cancelación, no es error de red.
                currentCoroutineContext().ensureActive()
                throw mapError(error)
            } finally {
                activeConnection = null
                connection.disconnect()
            }
        }

        if (totalBytes == 0L) {
            throw SpeedTestException(SpeedTestError.SERVER_UNREACHABLE)
        }

        TransferResult(
            averageMbps = averageMbps(
                samples = samples,
                measurementBytes = measurementBytes,
                measurementDurationMs = DOWNLOAD_MEASUREMENT_MS,
            ),
            peakMbps = peak,
            bytes = totalBytes,
        )
    }

    suspend fun measureUpload(
        targets: SpeedTestTargets,
        onProgress: (TransferProgress) -> Unit,
    ): TransferResult = withContext(Dispatchers.IO) {
        ensureNetworkAvailable()

        val payload = ByteArray(UPLOAD_BLOCK_BYTES).also { bytes -> Random.nextBytes(bytes) }
        warmUpUpload(targets.uploadUrl, payload)

        val startedAt = SystemClock.elapsedRealtime()
        val measurementStart = startedAt + WARMUP_MS
        val samples = ArrayList<Double>()
        var totalBytes = 0L
        var measurementBytes = 0L
        var peak = 0.0
        var windowStart = measurementStart
        var windowBytes = 0L

        while (SystemClock.elapsedRealtime() - startedAt < UPLOAD_DURATION_MS) {
            currentCoroutineContext().ensureActive()

            val connection = try {
                openUploadConnection(targets.uploadUrl, payload.size)
            } catch (error: Exception) {
                throw mapError(error)
            }

            try {
                activeConnection = connection
                connection.outputStream.use { output ->
                    var offset = 0
                    while (offset < payload.size) {
                        if (SystemClock.elapsedRealtime() - startedAt >= UPLOAD_DURATION_MS) break

                        val chunk = minOf(UPLOAD_CHUNK_BYTES, payload.size - offset)
                        output.write(payload, offset, chunk)
                        offset += chunk
                        totalBytes += chunk

                        val now = SystemClock.elapsedRealtime()
                        if (now >= measurementStart) {
                            measurementBytes += chunk
                            windowBytes += chunk
                        }

                        if (now >= measurementStart && now - windowStart >= SAMPLE_INTERVAL_MS) {
                            // Flush para medir bytes que ya salieron al socket.
                            output.flush()
                            val current = SystemClock.elapsedRealtime()
                            val instant = mbps(windowBytes, current - windowStart)
                            samples.add(instant)
                            peak = maxOf(peak, instant)
                            windowStart = current
                            windowBytes = 0
                            onProgress(
                                TransferProgress(
                                    elapsedMs = current - startedAt,
                                    durationMs = UPLOAD_DURATION_MS,
                                    instantMbps = instant,
                                    peakMbps = peak,
                                ),
                            )
                        }
                    }
                    output.flush()
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    throw SpeedTestException(SpeedTestError.SERVER_UNREACHABLE)
                }
            } catch (error: SocketTimeoutException) {
                throw SpeedTestException(SpeedTestError.TIMEOUT)
            } catch (error: IOException) {
                // Si la conexión se cerró por cancelación, no es error de red.
                currentCoroutineContext().ensureActive()
                throw mapError(error)
            } finally {
                activeConnection = null
                connection.disconnect()
            }
        }

        if (totalBytes == 0L) {
            throw SpeedTestException(SpeedTestError.SERVER_UNREACHABLE)
        }

        TransferResult(
            averageMbps = averageMbps(
                samples = samples,
                measurementBytes = measurementBytes,
                measurementDurationMs = UPLOAD_MEASUREMENT_MS,
            ),
            peakMbps = peak,
            bytes = totalBytes,
        )
    }

    private fun handshake(host: String, port: Int): Long? = try {
        val startedAt = SystemClock.elapsedRealtime()
        val socket = Socket()
        activeSocket = socket
        try {
            socket.connect(InetSocketAddress(host, port), LATENCY_TIMEOUT_MS)
        } finally {
            activeSocket = null
            socket.close()
        }
        SystemClock.elapsedRealtime() - startedAt
    } catch (error: IOException) {
        null
    }

    private fun warmUpDownload(url: String) {
        val connection = try {
            openConnection(url)
        } catch (error: Exception) {
            return
        }

        try {
            connection.inputStream.use { input ->
                val buffer = ByteArray(READ_BUFFER_BYTES)
                val deadline = SystemClock.elapsedRealtime() + WARMUP_MS
                while (SystemClock.elapsedRealtime() < deadline) {
                    if (input.read(buffer) <= 0) break
                }
            }
        } catch (error: IOException) {
            // El calentamiento no es obligatorio: la medición informa del error.
        } finally {
            connection.disconnect()
        }
    }

    private fun warmUpUpload(url: String, payload: ByteArray) {
        val connection = try {
            openUploadConnection(url, payload.size)
        } catch (error: Exception) {
            return
        }

        try {
            connection.outputStream.use { output ->
                output.write(payload)
                output.flush()
            }
        } catch (error: IOException) {
            // El calentamiento no es obligatorio.
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Abre una conexión de descarga con los mismos timeouts y cabeceras que
     * usa el test de velocidad. El bufferbloat la reutiliza para saturar el
     * enlace con varias descargas en paralelo.
     */
    fun openDownloadConnection(url: String): HttpURLConnection = openConnection(url)

    private fun openConnection(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            useCaches = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            // Sin compresión: se miden los bytes reales de la red.
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", USER_AGENT)
        }

    private fun openUploadConnection(url: String, contentLength: Int): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            useCaches = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setFixedLengthStreamingMode(contentLength)
            setRequestProperty("Content-Type", "application/octet-stream")
            setRequestProperty("User-Agent", USER_AGENT)
        }

    private fun ensureNetworkAvailable() {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java) ?: return
        if (connectivityManager.activeNetwork == null) {
            throw SpeedTestException(SpeedTestError.NO_NETWORK)
        }
    }

    private fun mapError(error: Exception): SpeedTestException = when (error) {
        is SpeedTestException -> error
        is SocketTimeoutException -> SpeedTestException(SpeedTestError.TIMEOUT)
        is IOException -> SpeedTestException(SpeedTestError.SERVER_UNREACHABLE)
        else -> SpeedTestException(SpeedTestError.UNEXPECTED)
    }

    private fun median(values: List<Long>): Long {
        if (values.isEmpty()) return 0
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2
        } else {
            sorted[middle]
        }
    }

    private fun meanAbsoluteDifference(values: List<Long>): Long {
        if (values.size < 2) return 0
        var total = 0L
        for (index in 1 until values.size) {
            total += abs(values[index] - values[index - 1])
        }
        return total / (values.size - 1)
    }

    private fun averageMbps(
        samples: List<Double>,
        measurementBytes: Long,
        measurementDurationMs: Long,
    ): Double {
        // Las primeras muestras aún incluyen el arranque lento de TCP.
        val measured = samples.drop(SLOW_START_SAMPLES)
        if (measured.isNotEmpty()) return measured.average()
        return mbps(measurementBytes, measurementDurationMs)
    }

    private fun mbps(bytes: Long, elapsedMs: Long): Double =
        if (elapsedMs <= 0) 0.0 else (bytes * 8.0 / (elapsedMs / 1000.0)) / 1_000_000.0

    private companion object {
        const val LATENCY_SAMPLES = 10
        const val LATENCY_TIMEOUT_MS = 3000

        const val SAMPLE_INTERVAL_MS = 250L
        const val WARMUP_MS = 1500L
        const val DOWNLOAD_MEASUREMENT_MS = 10_000L
        const val UPLOAD_MEASUREMENT_MS = 10_000L

        /** Calentamiento + ventana de medición: lo que dura cada fase. */
        const val DOWNLOAD_DURATION_MS = WARMUP_MS + DOWNLOAD_MEASUREMENT_MS
        const val UPLOAD_DURATION_MS = WARMUP_MS + UPLOAD_MEASUREMENT_MS

        /** Muestras de arranque descartadas de la media (TCP slow start). */
        const val SLOW_START_SAMPLES = 2

        const val READ_BUFFER_BYTES = 64 * 1024
        const val UPLOAD_BLOCK_BYTES = 4 * 1024 * 1024
        const val UPLOAD_CHUNK_BYTES = 64 * 1024

        const val CONNECT_TIMEOUT_MS = 8000
        const val READ_TIMEOUT_MS = 15_000

        const val USER_AGENT = "AsvTools/1.1.0"
    }
}
