package com.alexandersv010.asvtools.feature.speedtest

/** Errores de red que la UI traduce a mensajes claros en español. */
enum class SpeedTestError {
    /** No hay ninguna red conectada. */
    NO_NETWORK,
    /** El servidor no responde en el tiempo esperado. */
    TIMEOUT,
    /** No se pudo abrir la conexión o el servidor devolvió un error. */
    SERVER_UNREACHABLE,
    /** Cualquier otro fallo inesperado. */
    UNEXPECTED,
}

/** Error de un test con su causa tipada. */
class SpeedTestException(val error: SpeedTestError) : Exception(error.name)

/** Progreso de la fase de latencia (muestras hechas). */
data class LatencyProgress(
    val completedSamples: Int,
    val totalSamples: Int,
) {
    val fraction: Float
        get() = if (totalSamples <= 0) 0f else (completedSamples.toFloat() / totalSamples).coerceIn(0f, 1f)
}

/** Resultado de la fase de latencia. */
data class LatencyResult(
    /** Mediana del tiempo de handshake TCP, en milisegundos. */
    val pingMs: Long,
    /** Media de la diferencia absoluta entre muestras consecutivas. */
    val jitterMs: Long,
)

/** Progreso de una fase de transferencia (descarga o subida). */
data class TransferProgress(
    val elapsedMs: Long,
    val durationMs: Long,
    val instantMbps: Double,
    val peakMbps: Double,
) {
    val fraction: Float
        get() = if (durationMs <= 0) 0f else (elapsedMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

/** Resultado de una fase de transferencia. */
data class TransferResult(
    /** Media de la ventana (sin las muestras de arranque), en Mbps. */
    val averageMbps: Double,
    /** Pico instantáneo, en Mbps. */
    val peakMbps: Double,
    /** Bytes transferidos en todo el test, incluido el calentamiento. */
    val bytes: Long,
)
