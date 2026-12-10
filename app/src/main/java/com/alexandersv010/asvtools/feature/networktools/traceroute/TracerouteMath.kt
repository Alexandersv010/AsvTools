package com.alexandersv010.asvtools.feature.networktools.traceroute

/** Estado de un salto. */
enum class HopStatus {
    /** El destino respondió en este salto. */
    REACHED,

    /** No hubo respuesta dentro del tiempo. */
    NO_ANSWER,
}

/** Un salto del recorrido. */
data class TracerouteHop(
    val number: Int,
    val address: String?,
    val latencyMs: Long?,
    val status: HopStatus,
)

/** Final del recorrido. */
enum class TraceOutcome { REACHED, NO_ANSWER, LIMIT }

/** Resumen del recorrido. */
data class TraceSummary(
    val outcome: TraceOutcome,
    val reachedHop: Int?,
    val hopCount: Int,
    val maxHops: Int,
)

/** Resultado de la comprobación de MTU. */
data class MtuEstimate(
    /** Tamaño estimado; null si ni el mínimo funciona. */
    val maxPayloadBytes: Int?,
    /** Si se llegó al máximo probado sin error. */
    val atLeastMaximum: Boolean,
    val testedUpTo: Int,
)

/**
 * Lógica pura del traceroute y del MTU.
 *
 * No abre sockets: valida el destino, numera los saltos, calcula el puerto de
 * sondeo, decide el resumen y aplica la búsqueda binaria del MTU. Así se puede
 * probar en la JVM.
 */
object TracerouteMath {

    const val DEFAULT_MAX_HOPS = 30
    const val MIN_MAX_HOPS = 1
    const val MAX_MAX_HOPS = 64
    const val PROBE_BASE_PORT = 33_434
    const val MTU_MIN = 576
    const val MTU_MAX = 1_500

    /** Máximo de saltos dentro del rango permitido. */
    fun clampMaxHops(value: Int): Int = value.coerceIn(MIN_MAX_HOPS, MAX_MAX_HOPS)

    /** Puerto UDP del sondeo para un TTL; sube con cada salto. */
    fun probePort(ttl: Int): Int = PROBE_BASE_PORT + ttl.coerceIn(1, MAX_MAX_HOPS)

    /** Latencia corta o raya si no hubo respuesta. */
    fun formatLatency(millis: Long?): String =
        millis?.let { value -> "$value ms" } ?: "—"

    /** Progreso de 0 a 1 para la barra. */
    fun progress(current: Int, maxHops: Int): Float {
        if (maxHops <= 0) return 0f
        return (current.toFloat() / maxHops.toFloat()).coerceIn(0f, 1f)
    }

    /** Texto del destino en un salto: la IP o «sin respuesta». */
    fun hopLabel(hop: TracerouteHop): String =
        hop.address?.takeIf { address -> address.isNotBlank() } ?: "Sin respuesta"

    /** Resume el final del recorrido. */
    fun summary(hops: List<TracerouteHop>, maxHops: Int): TraceSummary {
        val reached = hops.lastOrNull { hop -> hop.status == HopStatus.REACHED }
        val outcome = when {
            reached != null -> TraceOutcome.REACHED
            hops.size >= maxHops -> TraceOutcome.LIMIT
            else -> TraceOutcome.NO_ANSWER
        }

        return TraceSummary(
            outcome = outcome,
            reachedHop = reached?.number,
            hopCount = hops.size,
            maxHops = maxHops,
        )
    }

    /**
     * Destino válido: una IP o un nombre de host sin espacios ni barras.
     *
     * No resuelve el nombre; eso se hace al iniciar, con la red.
     */
    fun isValidHost(text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 253) return false
        if (clean.any { char -> char.isWhitespace() || char == '/' || char == '\\' }) return false
        if (clean.contains(':')) return isIpv6Like(clean)

        val labels = clean.trimEnd('.').split('.')
        return labels.all { label ->
            label.isNotEmpty() && label.length <= 63 &&
                label.all { char -> char.isLetterOrDigit() || char == '-' || char == '_' }
        }
    }

    /** Acepta la forma de una IPv6: grupos hexadecimales y un solo «::». */
    private fun isIpv6Like(text: String): Boolean {
        if (text.count { char -> char == ':' } < 2) return false
        if (text.split("::").size > 2) return false
        val groups = text.replace("::", ":").split(':').filter { group -> group.isNotEmpty() }
        if (groups.size !in 2..8) return false
        return groups.all { group ->
            group.length in 1..4 && group.all { char ->
                char.isDigit() || char.lowercaseChar() in 'a'..'f'
            }
        }
    }

    /**
     * Siguiente tamaño a probar en la búsqueda binaria del MTU.
     *
     * Devuelve null cuando el rango ya no deja valores nuevos.
     */
    fun nextMtuProbe(low: Int, high: Int): Int? {
        if (low > high) return null
        return low + (high - low) / 2
    }

    /** Texto del resultado del MTU, con el aviso de estimación. */
    fun mtuSummary(estimate: MtuEstimate): String = when {
        estimate.atLeastMaximum -> "Al menos ${estimate.testedUpTo} bytes"
        estimate.maxPayloadBytes != null -> "Unos ${estimate.maxPayloadBytes} bytes"
        else -> "No se pudo estimar"
    }
}
