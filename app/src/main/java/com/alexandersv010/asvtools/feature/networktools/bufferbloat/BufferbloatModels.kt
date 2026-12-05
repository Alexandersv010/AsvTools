package com.alexandersv010.asvtools.feature.networktools.bufferbloat

/** Fase visible del test de bufferbloat. */
enum class BufferbloatPhase {
    IDLE,
    BASELINE,
    LOAD,
    RECOVERY,
    FINISHED,
    CANCELLED,
    FAILED,
}

/** Nota A–F del aumento de latencia bajo carga. */
enum class BufferbloatGrade { A, B, C, D, E, F }

/** Errores que la UI traduce a mensajes claros. */
enum class BufferbloatError {
    NO_NETWORK,
    NO_LATENCY,
    UNEXPECTED,
}

/** Error tipado del test de bufferbloat. */
class BufferbloatException(val error: BufferbloatError) : Exception(error.name)

/**
 * Umbrales y duraciones visibles del test.
 *
 * La UI explica estos valores; si cambian, cambia también la explicación.
 */
object BufferbloatThresholds {
    const val BASELINE_DURATION_MS = 10_000L
    const val LOAD_DURATION_MS = 15_000L
    const val RECOVERY_DURATION_MS = 5_000L
    const val SAMPLE_INTERVAL_MS = 500L

    /**
     * Tiempo máximo de cada intento de latencia (ICMP y cada puerto TCP).
     * 150 ms × 3 deja margen para programar una muestra cada 500 ms.
     */
    const val LATENCY_PROBE_TIMEOUT_MS = 150

    /** Descargas HTTP simultáneas durante la fase de carga (4–8). */
    const val LOAD_STREAMS = 6

    /**
     * Si en 15 s no se descargan al menos 1 MB, la carga no llegó a saturar
     * el enlace y el resultado se marca como poco fiable.
     */
    const val MIN_LOAD_BYTES = 1_000_000L

    /** Menos de dos muestras válidas no permiten calcular una media. */
    const val MIN_VALID_SAMPLES = 2

    const val GRADE_A_MAX_DELTA_MS = 30.0
    const val GRADE_B_MAX_DELTA_MS = 60.0
    const val GRADE_C_MAX_DELTA_MS = 100.0
    const val GRADE_D_MAX_DELTA_MS = 200.0
    const val GRADE_E_MAX_DELTA_MS = 400.0
}

/** Progreso de una fase, para la barra y el tiempo restante. */
data class BufferbloatProgress(
    val phase: BufferbloatPhase,
    val fraction: Float,
    val remainingMs: Long,
    /** Media parcial en reposo, o la final si ya se calculó. */
    val baselineMs: Double? = null,
    /** Media parcial bajo carga. */
    val loadedMs: Double? = null,
)

/** Resultado completo de las tres fases. */
data class BufferbloatMeasurement(
    val baselineMs: Double,
    val loadedMs: Double,
    val recoveryMs: Double?,
    val baselineP95Ms: Double,
    val loadedP95Ms: Double,
    val deltaMs: Double,
    val increasePercent: Double,
    val grade: BufferbloatGrade,
    val reliable: Boolean,
    val loadBytes: Long,
    val baselineSamples: Int,
    val loadedSamples: Int,
)

/** Estado de la pantalla del test de bufferbloat. */
data class BufferbloatUiState(
    val phase: BufferbloatPhase = BufferbloatPhase.IDLE,
    val host: String = "",
    val loadServer: String = "",
    val progress: BufferbloatProgress = BufferbloatProgress(
        phase = BufferbloatPhase.IDLE,
        fraction = 0f,
        remainingMs = 0L,
    ),
    val baselineMs: Double? = null,
    val loadedMs: Double? = null,
    val deltaMs: Double? = null,
    val increasePercent: Double? = null,
    val grade: BufferbloatGrade? = null,
    val reliable: Boolean = true,
    val loadBytes: Long = 0L,
    val error: BufferbloatError? = null,
    val savedResultId: Long? = null,
) {
    val isRunning: Boolean
        get() = phase == BufferbloatPhase.BASELINE ||
            phase == BufferbloatPhase.LOAD ||
            phase == BufferbloatPhase.RECOVERY

    val canStart: Boolean
        get() = !isRunning

    /** Segundos restantes de la fase actual, redondeados hacia arriba. */
    val remainingSeconds: Long
        get() = if (progress.remainingMs <= 0L) 0L else (progress.remainingMs + 999L) / 1_000L
}

/** Calcula la nota a partir del aumento absoluto de latencia. */
fun bufferbloatGradeFor(deltaMs: Double): BufferbloatGrade = when {
    deltaMs < BufferbloatThresholds.GRADE_A_MAX_DELTA_MS -> BufferbloatGrade.A
    deltaMs < BufferbloatThresholds.GRADE_B_MAX_DELTA_MS -> BufferbloatGrade.B
    deltaMs < BufferbloatThresholds.GRADE_C_MAX_DELTA_MS -> BufferbloatGrade.C
    deltaMs < BufferbloatThresholds.GRADE_D_MAX_DELTA_MS -> BufferbloatGrade.D
    deltaMs < BufferbloatThresholds.GRADE_E_MAX_DELTA_MS -> BufferbloatGrade.E
    else -> BufferbloatGrade.F
}
