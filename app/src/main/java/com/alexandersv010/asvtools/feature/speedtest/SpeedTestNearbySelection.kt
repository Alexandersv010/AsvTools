package com.alexandersv010.asvtools.feature.speedtest

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Elige el servidor cercano de menor latencia antes de empezar el test.
 *
 * Hace unas pocas sondas TCP por servidor y se queda con la mediana, siempre
 * dentro de un tope de tiempo. Después comprueba con una petición HTTPS real
 * (certificado válido) que el servidor habla el mismo protocolo que el test.
 * Si nada responde a tiempo o falla la comprobación, devuelve null: el test
 * sigue con Cloudflare y la pantalla lo indica.
 */
object SpeedTestNearbySelection {

    const val PROBES_PER_SERVER = 3
    const val PROBE_TIMEOUT_MS = 1_000L
    const val PROBE_BUDGET_MS = 2_500L
    const val VERIFY_TIMEOUT_MS = 1_500L

    /** Tope total: sondas más comprobación HTTPS. */
    const val TOTAL_BUDGET_MS = PROBE_BUDGET_MS + VERIFY_TIMEOUT_MS

    suspend fun select(
        servers: List<SpeedTestNearbyServer>,
        probesPerServer: Int = PROBES_PER_SERVER,
        probeTimeoutMs: Long = PROBE_TIMEOUT_MS,
        probeBudgetMs: Long = PROBE_BUDGET_MS,
        verifyTimeoutMs: Long = VERIFY_TIMEOUT_MS,
        nowMs: () -> Long = { System.nanoTime() / 1_000_000L },
        probe: suspend (host: String, port: Int, timeoutMs: Long) -> Long?,
        verify: suspend (server: SpeedTestNearbyServer, timeoutMs: Long) -> Boolean = { _, _ -> true },
    ): SpeedTestNearbyServer? {
        if (servers.isEmpty()) return null

        val startedAt = nowMs()
        val probeDeadline = startedAt + probeBudgetMs
        val measured = ArrayList<Pair<SpeedTestNearbyServer, Long>>()

        for (server in servers) {
            val samples = ArrayList<Long>(probesPerServer)
            var attempt = 0
            while (attempt < probesPerServer) {
                currentCoroutineContext().ensureActive()
                val remaining = probeDeadline - nowMs()
                if (remaining <= 0) break

                val timeout = minOf(probeTimeoutMs, remaining)
                val sample = try {
                    probe(server.pingHost, server.pingPort, timeout)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                // Una sonda fallida pasa ya al siguiente servidor.
                if (sample == null) break
                samples.add(sample)
                attempt++
            }

            if (samples.isNotEmpty()) measured.add(server to median(samples))
            if (nowMs() >= probeDeadline) break
        }

        // Los más rápidos primero; se usa el primero que pase la comprobación HTTPS.
        val ordered = measured.sortedBy { (_, latencyMs) -> latencyMs }
        for ((server, _) in ordered) {
            currentCoroutineContext().ensureActive()
            val passed = try {
                verify(server, verifyTimeoutMs)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            if (passed) return server
        }
        return null
    }

    private fun median(samples: List<Long>): Long {
        val sorted = samples.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2
        } else {
            sorted[middle]
        }
    }
}
