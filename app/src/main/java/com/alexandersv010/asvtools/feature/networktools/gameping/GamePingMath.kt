package com.alexandersv010.asvtools.feature.networktools.gameping

/** Servidor de juego que se mide con TCP. */
data class GameServer(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val zone: String,
    val isCustom: Boolean = false,
)

/** Estadísticas de un servidor a partir de los intentos que respondieron. */
data class GamePingStats(
    val minMs: Long,
    val medianMs: Long,
    val meanMs: Long,
    val jitterMs: Long,
    val lossPercent: Double,
    val sent: Int,
    val received: Int,
)

/** Resultado de un servidor; [stats] null significa «sin respuesta». */
data class GamePingResult(
    val server: GameServer,
    val stats: GamePingStats?,
) {
    val hasResponse: Boolean get() = stats != null
}

/**
 * Lógica pura del ping a juegos: valida hosts, calcula mínimo, mediana, media,
 * jitter y pérdida, ordena la tabla y elige el mejor. Sin Android ni red.
 */
object GamePingMath {

    const val DEFAULT_ATTEMPTS = 5
    const val MIN_ATTEMPTS = 3
    const val MAX_ATTEMPTS = 20
    const val DEFAULT_PORT = 443
    const val TIMEOUT_MS = 2_000

    fun clampAttempts(value: Int): Int = value.coerceIn(MIN_ATTEMPTS, MAX_ATTEMPTS)

    fun isValidHost(text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 253) return false
        if (clean.any { char -> char.isWhitespace() || char == '/' || char == ':' }) return false
        val labels = clean.trimEnd('.').split('.')
        return labels.all { label ->
            label.isNotEmpty() && label.length <= 63 &&
                label.all { char -> char.isLetterOrDigit() || char == '-' }
        }
    }

    fun isValidPort(port: Int?): Boolean = port != null && port in 1..65535

    /**
     * Calcula las estadísticas.
     *
     * [samples] son solo las respuestas; [attempts] es el total enviado, para
     * la pérdida. Devuelve null si no respondió ninguna.
     */
    fun stats(samples: List<Long>, attempts: Int): GamePingStats? {
        if (samples.isEmpty() || attempts <= 0) return null
        val sorted = samples.sorted()
        val sent = attempts.coerceAtLeast(samples.size)
        val received = samples.size
        val loss = (sent - received).toDouble() * 100.0 / sent.toDouble()

        return GamePingStats(
            minMs = sorted.first(),
            medianMs = median(sorted),
            meanMs = samples.sum() / received,
            jitterMs = jitter(samples),
            lossPercent = loss.coerceIn(0.0, 100.0),
            sent = sent,
            received = received,
        )
    }

    fun median(sorted: List<Long>): Long {
        if (sorted.isEmpty()) return 0
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2
        } else {
            sorted[middle]
        }
    }

    /** Media de la diferencia absoluta entre muestras consecutivas. */
    fun jitter(samples: List<Long>): Long {
        if (samples.size < 2) return 0
        var total = 0L
        for (index in 1 until samples.size) {
            total += kotlin.math.abs(samples[index] - samples[index - 1])
        }
        return total / (samples.size - 1)
    }

    /** Texto de la latencia o «sin respuesta». */
    fun formatMs(value: Long?): String = value?.let { millis -> "$millis ms" } ?: "Sin respuesta"

    /** Texto de la pérdida con un decimal y el símbolo de porcentaje. */
    fun formatLoss(percent: Double): String =
        String.format(java.util.Locale.US, "%.1f %%", percent)

    /** Los que responden van primero, de menor a mayor mediana. */
    fun rank(results: List<GamePingResult>): List<GamePingResult> = results.sortedWith(
        compareBy<GamePingResult> { result -> !result.hasResponse }
            .thenBy { result -> result.stats?.medianMs ?: Long.MAX_VALUE }
            .thenBy { result -> result.server.name.lowercase() },
    )

    /** Mejor servidor: el de menor mediana entre los que responden. */
    fun best(results: List<GamePingResult>): GamePingResult? =
        results.filter { result -> result.hasResponse }
            .minByOrNull { result -> result.stats?.medianMs ?: Long.MAX_VALUE }

    fun progress(completed: Int, total: Int): Float {
        if (total <= 0) return 0f
        return (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    /** Id estable para un servidor propio, sin choques con el catálogo. */
    fun customId(name: String, host: String): String =
        "custom:" + host.trim().lowercase() + ":" + name.trim().lowercase()
}
