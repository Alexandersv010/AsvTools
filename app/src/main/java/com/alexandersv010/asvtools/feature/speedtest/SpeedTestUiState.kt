package com.alexandersv010.asvtools.feature.speedtest

/** Fase del test de velocidad. */
enum class SpeedTestPhase {
    /** Esperando a que el usuario empiece. */
    IDLE,
    /** Buscando el servidor cercano de menor latencia antes del test. */
    SELECTING,
    /** Midiendo latencia (handshake TCP). */
    LATENCY,
    /** Midiendo descarga. */
    DOWNLOAD,
    /** Midiendo subida. */
    UPLOAD,
    /** Test terminado y guardado. */
    FINISHED,
    /** Test cancelado por el usuario o al pasar a segundo plano. */
    CANCELLED,
    /** Test fallido. */
    FAILED,
}

/** Estado de la pantalla del test de velocidad. */
data class SpeedTestUiState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    /** Velocidad instantánea que se muestra en el velocímetro, en Mbps. */
    val instantMbps: Double = 0.0,
    /** Pico de la fase actual, en Mbps. */
    val peakMbps: Double = 0.0,
    /** Progreso de la fase actual entre 0 y 1. */
    val phaseProgress: Float = 0f,
    val pingMs: Long? = null,
    val jitterMs: Long? = null,
    val downloadMbps: Double? = null,
    val downloadPeakMbps: Double? = null,
    val uploadMbps: Double? = null,
    val uploadPeakMbps: Double? = null,
    val error: SpeedTestError? = null,
    /** Si la cancelación fue por pasar a segundo plano (para el aviso). */
    val cancelledByBackground: Boolean = false,
    /** Servidor usado en este test, para la tarjeta de resultado. */
    val serverUrl: String? = null,
    /** Nombre visible del servidor usado. */
    val serverName: String? = null,
    /** Host del servidor usado. */
    val serverHost: String? = null,
    /** Si el servidor solo permite descarga y se omitió la subida. */
    val uploadSkipped: Boolean = false,
    /** Si se eligió «Cercano» y el test acabó usando Cloudflare. */
    val usedCloudflareFallback: Boolean = false,
    /** Id del resultado guardado en Room. */
    val savedResultId: Long? = null,
    /** Momento en que terminó el test, en epoch millis. */
    val completedAt: Long? = null,
) {

    val isRunning: Boolean
        get() = phase == SpeedTestPhase.SELECTING ||
            phase == SpeedTestPhase.LATENCY ||
            phase == SpeedTestPhase.DOWNLOAD ||
            phase == SpeedTestPhase.UPLOAD

    val hasResult: Boolean
        get() = phase == SpeedTestPhase.FINISHED &&
            pingMs != null &&
            downloadMbps != null &&
            uploadMbps != null
}
