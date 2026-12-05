package com.alexandersv010.asvtools.feature.networktools.dnstest

import androidx.annotation.StringRes

/** Fase de la pantalla del comprobador de DNS. */
enum class DnsTestPhase {
    IDLE,
    ANALYZING,
    FINISHED,
    CANCELLED,
    FAILED,
}

/** Errores que la UI traduce a mensajes claros. */
enum class DnsTestError {
    NO_NETWORK,
    NO_RESPONSE,
    UNEXPECTED,
}

/** Error tipado del comprobador de DNS. */
class DnsTestException(val error: DnsTestError) : Exception(error.name)

/** Cómo se consulta un resolutor: UDP/53 o DNS sobre HTTPS. */
enum class DnsResolverTransport { UDP, DOH }

/** Identidad visible de cada resolutor; la UI usa [labelRes]. */
enum class DnsResolverBrand {
    SYSTEM,
    ROUTER,
    GOOGLE,
    CLOUDFLARE,
    QUAD9,
    OPENDNS,
    ADGUARD,
    CLOUDFLARE_DOH,
    GOOGLE_DOH,
}

/**
 * Un resolutor que se puede consultar.
 *
 * [address] es la IP para UDP y la URL para DoH. [endpointLabel] es lo que se
 * enseña en la lista (IP o host del DoH). [labelRes] y [labelArgs] permiten
 * traducir el nombre sin hardcodear textos en el modelo.
 */
data class DnsResolver(
    val id: String,
    val brand: DnsResolverBrand,
    @StringRes val labelRes: Int,
    val labelArgs: List<Any> = emptyList(),
    val address: String,
    val endpointLabel: String,
    val dohUrl: String? = null,
    val transport: DnsResolverTransport = DnsResolverTransport.UDP,
    val isPrivate: Boolean = false,
    val isSystem: Boolean = false,
    val isCurrent: Boolean = false,
    val isRouter: Boolean = false,
)

/** Resumen de los DNS configurados y el gateway de las redes activas. */
data class DnsSystemInfo(
    val servers: List<DnsResolver> = emptyList(),
    val gatewayIp: String? = null,
)

/** Una consulta A resuelta, con su latencia. */
data class DnsAnswer(
    val latencyMs: Long,
    val addresses: Set<String>,
)

/** Resultado de las tres consultas de un resolutor. */
data class DnsResult(
    val resolver: DnsResolver,
    val averageMs: Double?,
    val minMs: Long?,
    val p95Ms: Long?,
    val failures: Int,
    val attempts: Int,
    val addresses: Set<String> = emptySet(),
) {
    val responded: Boolean get() = averageMs != null
}

/** Progreso del análisis: resolutores terminados y total. */
data class DnsProgress(
    val completed: Int = 0,
    val total: Int = 0,
) {
    val fraction: Float
        get() = if (total <= 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

/** Diagnóstico comparativo de los resolutores que respondieron. */
data class DnsDiagnosis(
    /** Resultados ordenados por media; los que fallaron van al final. */
    val results: List<DnsResult> = emptyList(),
    val fastest: DnsResult? = null,
    val slowest: DnsResult? = null,
    val current: DnsResult? = null,
    val currentRank: Int? = null,
    val currentAmongSlowest: Boolean = false,
)

/** Resultado de la comprobación de secuestro del DNS actual. */
sealed interface DnsHijackCheck {
    /** No se pudo comparar (por ejemplo, Cloudflare no respondió). */
    data object Unknown : DnsHijackCheck

    /** El DNS actual comparte al menos una IP con Cloudflare. */
    data object Clean : DnsHijackCheck

    /** El DNS actual devolvió IPs distintas de las de Cloudflare. */
    data class Suspicious(
        val domain: String,
        val systemAddresses: Set<String>,
        val controlAddresses: Set<String>,
    ) : DnsHijackCheck
}

/** Estado completo de la pantalla. */
data class DnsTestUiState(
    val phase: DnsTestPhase = DnsTestPhase.IDLE,
    val isLoadingSystem: Boolean = true,
    val systemInfo: DnsSystemInfo = DnsSystemInfo(),
    val progress: DnsProgress = DnsProgress(),
    val results: List<DnsResult> = emptyList(),
    val diagnosis: DnsDiagnosis? = null,
    val summary: String? = null,
    val hijack: DnsHijackCheck = DnsHijackCheck.Unknown,
    val error: DnsTestError? = null,
    val shareText: String? = null,
) {
    val isRunning: Boolean get() = phase == DnsTestPhase.ANALYZING

    val canStart: Boolean get() = !isRunning
}
