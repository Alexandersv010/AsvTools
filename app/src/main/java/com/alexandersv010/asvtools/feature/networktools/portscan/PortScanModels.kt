package com.alexandersv010.asvtools.feature.networktools.portscan

/** Dispositivo del último escaneo que se puede elegir como host. */
data class PortScanHostOption(
    val host: String,
    val label: String,
)

/** Un puerto que aceptó la conexión TCP. */
data class OpenPort(
    val port: Int,
    val service: String,
    /** Primera línea del banner, si el servidor la envió; nunca inventada. */
    val banner: String?,
    /** Resumen del certificado TLS en puertos HTTPS, si se pudo leer. */
    val tls: TlsCertificateInfo? = null,
)

/** Fase del escaneo de puertos. */
enum class PortScanPhase {
    IDLE,
    SCANNING,
    FINISHED,
    CANCELLED,
    FAILED,
}

/** Aviso que no depende de un puerto concreto. */
enum class PortScanNotice {
    HOST_UNREACHABLE,
    FAILED,
}

/** Progreso del escaneo: puertos terminados y total. */
data class PortScanProgress(
    val completed: Int = 0,
    val total: Int = 0,
) {
    val fraction: Float
        get() = if (total <= 0) 0f else (completed.toFloat() / total).coerceIn(0f, 1f)
}
