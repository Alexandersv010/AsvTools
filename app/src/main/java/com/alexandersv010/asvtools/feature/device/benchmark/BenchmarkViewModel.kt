package com.alexandersv010.asvtools.feature.device.benchmark

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.security.MessageDigest
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Estado del benchmark y de la última comparación. */
data class BenchmarkUiState(
    val running: Boolean = false,
    val phase: String = "",
    val progress: Float = 0f,
    val mathOpsPerSecond: Double = 0.0,
    val sortOpsPerSecond: Double = 0.0,
    val hashMbps: Double = 0.0,
    val ramMbps: Double = 0.0,
    val score: Int = 0,
    val previousScore: Int? = null,
    val changePercent: Int? = null,
    val done: Boolean = false,
    val error: String? = null,
)

/**
 * Benchmark ligero de CPU y RAM.
 *
 * Todo corre en segundo plano y sin dependencias: cálculo entero, ordenación de
 * arrays, SHA-256 y bloques de memoria. La nota es orientativa; la última se
 * guarda en memoria del proceso, no en disco.
 */
class BenchmarkViewModel @Inject constructor() : ViewModel() {

    private val mutableUiState = MutableStateFlow(BenchmarkUiState())
    val uiState: StateFlow<BenchmarkUiState> = mutableUiState.asStateFlow()

    private var job: Job? = null

    fun run() {
        if (job?.isActive == true) return
        mutableUiState.update { state ->
            state.copy(
                running = true,
                done = false,
                error = null,
                progress = 0f,
                phase = "Preparando…",
                previousScore = lastScore,
            )
        }
        job = viewModelScope.launch {
            runCatching {
                val math = measureMath()
                setPhase("Ordenando arrays…", 0.3f)
                val sort = measureSort()
                setPhase("Calculando SHA-256…", 0.55f)
                val hash = measureHash()
                setPhase("Midiendo la RAM…", 0.8f)
                val ram = measureRam()

                val score = benchmarkScore(math.ops, sort.ops, hash.mbps, ram)
                val previous = lastScore
                lastScore = score
                mutableUiState.update { state ->
                    state.copy(
                        running = false,
                        phase = "",
                        progress = 1f,
                        mathOpsPerSecond = math.ops,
                        sortOpsPerSecond = sort.ops,
                        hashMbps = hash.mbps,
                        ramMbps = ram,
                        score = score,
                        previousScore = previous,
                        changePercent = scoreChangePercent(score, previous),
                        done = true,
                    )
                }
            }.onFailure { error ->
                mutableUiState.update { state ->
                    state.copy(
                        running = false,
                        phase = "",
                        error = error.message ?: "No se pudo completar la prueba.",
                    )
                }
            }
        }
    }

    private fun setPhase(text: String, progress: Float) {
        mutableUiState.update { state -> state.copy(phase = text, progress = progress) }
    }

    private suspend fun measureMath(): Measurement = withContext(Dispatchers.Default) {
        val operations = 3_000_000L
        val start = System.nanoTime()
        var value = 1L
        var index = 0L
        while (index < operations) {
            value = value * 31 + index
            value = value xor (value ushr 7)
            index++
        }
        // Evita que el compilador elimine el bucle.
        if (value == Long.MIN_VALUE) error("resultado imposible")
        val millis = (System.nanoTime() - start) / 1_000_000L
        Measurement(ops = opsPerSecond(operations, millis), millis = millis)
    }

    private suspend fun measureSort(): Measurement = withContext(Dispatchers.Default) {
        val random = Random(7)
        val rounds = 10
        val size = 30_000
        val start = System.nanoTime()
        repeat(rounds) {
            val array = IntArray(size) { random.nextInt() }
            array.sort()
        }
        val millis = (System.nanoTime() - start) / 1_000_000L
        Measurement(ops = opsPerSecond((rounds * size).toLong(), millis), millis = millis)
    }

    private suspend fun measureHash(): HashMeasurement = withContext(Dispatchers.Default) {
        val buffer = ByteArray(4 * 1_048_576) { index -> (index and 0xFF).toByte() }
        val digest = MessageDigest.getInstance("SHA-256")
        val rounds = 8
        val start = System.nanoTime()
        repeat(rounds) {
            digest.update(buffer)
            digest.digest()
        }
        val millis = (System.nanoTime() - start) / 1_000_000L
        val totalBytes = buffer.size.toDouble() * rounds
        HashMeasurement(
            mbps = if (millis <= 0) 0.0 else (totalBytes / 1_048_576.0) * 1_000.0 / millis,
            millis = millis,
        )
    }

    private suspend fun measureRam(): Double = withContext(Dispatchers.Default) {
        val blocks = 8
        val blockSize = 4 * 1_048_576
        val arrays = Array(blocks) { ByteArray(blockSize) }
        val start = System.nanoTime()
        arrays.forEachIndexed { index, bytes ->
            var position = 0
            while (position < bytes.size) {
                bytes[position] = (index + position).toByte()
                position += 4096
            }
        }
        var sum = 0L
        arrays.forEach { bytes ->
            var position = 0
            while (position < bytes.size) {
                sum += bytes[position].toLong()
                position += 64
            }
        }
        val millis = (System.nanoTime() - start) / 1_000_000L
        if (sum == Long.MIN_VALUE) error("resultado imposible")
        val totalMb = blocks * 4.0 * 2.0
        if (millis <= 0) 0.0 else totalMb * 1_000.0 / millis
    }

    private data class Measurement(val ops: Double, val millis: Long)
    private data class HashMeasurement(val mbps: Double, val millis: Long)

    companion object {
        /** Última nota del proceso, para comparar sin tocar Room. */
        private var lastScore: Int? = null
    }
}
