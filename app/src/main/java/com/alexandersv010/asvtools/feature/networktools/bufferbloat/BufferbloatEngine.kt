package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import android.os.SystemClock
import com.alexandersv010.asvtools.feature.networktools.stability.StabilityProbe
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Mide bufferbloat en tres fases:
 *
 * 1. Reposo (~10 s): latencia cada 500 ms contra un host estable.
 * 2. Carga (~15 s): 6 descargas HTTP en paralelo y latencia cada 500 ms.
 * 3. Recuperación (~5 s): latencia otra vez sin carga.
 *
 * La nota se calcula con el aumento de la media bajo carga frente al reposo.
 * Si no se descargan al menos 1 MB, el resultado se marca poco fiable.
 */
@Singleton
class BufferbloatEngine @Inject constructor(
    private val probe: StabilityProbe,
    private val load: BufferbloatLoad,
) {

    /** Corta las descargas activas al cancelar; la fase de latencia se cancela con el job. */
    fun cancel() {
        load.cancelActiveLoads()
    }

    suspend fun measure(
        host: String,
        loadUrl: String,
        onProgress: (BufferbloatProgress) -> Unit,
    ): BufferbloatMeasurement = withContext(Dispatchers.IO) {
        if (host.isBlank()) {
            throw BufferbloatException(BufferbloatError.NO_LATENCY)
        }

        val baseline = sampleLatency(
            host = host,
            durationMs = BufferbloatThresholds.BASELINE_DURATION_MS,
            phase = BufferbloatPhase.BASELINE,
            onProgress = onProgress,
            fixedBaselineMs = null,
            fixedLoadedMs = null,
        )
        if (baseline.size < BufferbloatThresholds.MIN_VALID_SAMPLES) {
            throw BufferbloatException(BufferbloatError.NO_LATENCY)
        }
        val baselineMs = mean(baseline)

        var loaded: List<Long> = emptyList()
        kotlinx.coroutines.coroutineScope {
            val loadJob = launch(Dispatchers.IO) {
                load.run(
                    url = loadUrl,
                    durationMs = BufferbloatThresholds.LOAD_DURATION_MS,
                    streams = BufferbloatThresholds.LOAD_STREAMS,
                )
            }
            try {
                loaded = sampleLatency(
                    host = host,
                    durationMs = BufferbloatThresholds.LOAD_DURATION_MS,
                    phase = BufferbloatPhase.LOAD,
                    onProgress = onProgress,
                    fixedBaselineMs = baselineMs,
                    fixedLoadedMs = null,
                )
            } finally {
                // Cerrar primero las conexiones bloqueadas y después esperar
                // al job: cancelAndJoin solo no interrumpe una lectura HTTP.
                load.cancelActiveLoads()
                loadJob.cancelAndJoin()
                load.cancelActiveLoads()
            }
        }

        if (loaded.size < BufferbloatThresholds.MIN_VALID_SAMPLES) {
            throw BufferbloatException(BufferbloatError.NO_LATENCY)
        }

        val loadedMs = mean(loaded)
        val recovery = sampleLatency(
            host = host,
            durationMs = BufferbloatThresholds.RECOVERY_DURATION_MS,
            phase = BufferbloatPhase.RECOVERY,
            onProgress = onProgress,
            fixedBaselineMs = baselineMs,
            fixedLoadedMs = loadedMs,
        )

        val deltaMs = loadedMs - baselineMs
        val increasePercent = if (baselineMs > 0.0) (deltaMs / baselineMs) * 100.0 else 0.0
        val loadBytes = load.bytes

        BufferbloatMeasurement(
            baselineMs = baselineMs,
            loadedMs = loadedMs,
            recoveryMs = recovery.takeIf { it.isNotEmpty() }?.let(::mean),
            baselineP95Ms = percentile95(baseline),
            loadedP95Ms = percentile95(loaded),
            deltaMs = deltaMs,
            increasePercent = increasePercent,
            grade = bufferbloatGradeFor(deltaMs),
            reliable = loadBytes >= BufferbloatThresholds.MIN_LOAD_BYTES,
            loadBytes = loadBytes,
            baselineSamples = baseline.size,
            loadedSamples = loaded.size,
        )
    }

    private suspend fun sampleLatency(
        host: String,
        durationMs: Long,
        phase: BufferbloatPhase,
        onProgress: (BufferbloatProgress) -> Unit,
        fixedBaselineMs: Double?,
        fixedLoadedMs: Double?,
    ): List<Long> {
        val samples = mutableListOf<Long>()
        val startedAt = SystemClock.elapsedRealtime()
        var nextSampleAt = startedAt

        onProgress(
            BufferbloatProgress(
                phase = phase,
                fraction = 0f,
                remainingMs = durationMs,
                baselineMs = fixedBaselineMs,
                loadedMs = fixedLoadedMs,
            ),
        )

        while (currentCoroutineContext().isActive) {
            val now = SystemClock.elapsedRealtime()
            val elapsed = now - startedAt
            if (elapsed >= durationMs) break

            val sample = probe.measure(
                host = host,
                timeoutMs = BufferbloatThresholds.LATENCY_PROBE_TIMEOUT_MS,
            ).latencyMs
            if (sample != null) samples.add(sample)

            val after = SystemClock.elapsedRealtime()
            val phaseElapsed = (after - startedAt).coerceAtMost(durationMs)
            onProgress(
                BufferbloatProgress(
                    phase = phase,
                    fraction = (phaseElapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                    remainingMs = (durationMs - phaseElapsed).coerceAtLeast(0L),
                    baselineMs = fixedBaselineMs
                        ?: samples.takeIf { it.isNotEmpty() }?.let(::mean),
                    loadedMs = fixedLoadedMs
                        ?: if (phase == BufferbloatPhase.LOAD) {
                            samples.takeIf { it.isNotEmpty() }?.let(::mean)
                        } else {
                            null
                        },
                ),
            )

            nextSampleAt += BufferbloatThresholds.SAMPLE_INTERVAL_MS
            val wait = nextSampleAt - SystemClock.elapsedRealtime()
            if (wait > 0) delay(wait)
        }

        onProgress(
            BufferbloatProgress(
                phase = phase,
                fraction = 1f,
                remainingMs = 0L,
                baselineMs = fixedBaselineMs
                    ?: samples.takeIf { it.isNotEmpty() }?.let(::mean),
                loadedMs = fixedLoadedMs
                    ?: if (phase == BufferbloatPhase.LOAD) {
                        samples.takeIf { it.isNotEmpty() }?.let(::mean)
                    } else {
                        null
                    },
            ),
        )

        return samples
    }

    private fun mean(values: List<Long>): Double =
        values.average()

    /** Percentil 95 simple por índice, suficiente para mostrar la cola. */
    private fun percentile95(values: List<Long>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val index = ((sorted.size - 1) * 0.95).roundToInt().coerceIn(0, sorted.lastIndex)
        return sorted[index].toDouble()
    }
}
