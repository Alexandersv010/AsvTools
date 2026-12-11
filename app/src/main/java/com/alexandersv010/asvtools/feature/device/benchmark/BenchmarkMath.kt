package com.alexandersv010.asvtools.feature.device.benchmark

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Puntuación del benchmark ligero.
 *
 * La nota es orientativa: normaliza cada medida contra una referencia fija y
 * la limita a 250 puntos por prueba, así el máximo es 1000. No es una medida
 * científica ni comparable entre móviles distintos.
 */

/** Referencias usadas para normalizar; solo dan una escala estable. */
const val REFERENCE_MATH_OPS = 40_000_000.0
const val REFERENCE_SORT_OPS = 2_000_000.0
const val REFERENCE_HASH_MBPS = 120.0
const val REFERENCE_RAM_MBPS = 2_000.0

/** Operaciones por segundo a partir de un recuento y su tiempo. */
fun opsPerSecond(operations: Long, millis: Long): Double {
    if (operations <= 0L || millis <= 0L) return 0.0
    return operations * 1_000.0 / millis
}

/** Puntos de una prueba: 250 cuando alcanza la referencia. */
fun componentScore(value: Double, reference: Double): Int {
    if (value <= 0.0 || reference <= 0.0) return 0
    return ((value / reference) * 250.0).roundToInt().coerceIn(0, 250)
}

/** Nota total de 0 a 1000 a partir de las cuatro medidas. */
fun benchmarkScore(
    mathOpsPerSecond: Double,
    sortOpsPerSecond: Double,
    hashMbps: Double,
    ramMbps: Double,
): Int = componentScore(mathOpsPerSecond, REFERENCE_MATH_OPS) +
    componentScore(sortOpsPerSecond, REFERENCE_SORT_OPS) +
    componentScore(hashMbps, REFERENCE_HASH_MBPS) +
    componentScore(ramMbps, REFERENCE_RAM_MBPS)

/** Etiqueta cualitativa de la nota. */
fun scoreLabel(score: Int): String = when {
    score >= 800 -> "Muy rápido"
    score >= 600 -> "Rápido"
    score >= 400 -> "Normal"
    score >= 200 -> "Lento"
    else -> "Muy lento"
}

/** Diferencia porcentual con la última ejecución; null si no hay anterior. */
fun scoreChangePercent(current: Int, previous: Int?): Int? {
    if (previous == null || previous <= 0) return null
    return (((current - previous).toDouble() / previous) * 100.0).roundToInt()
}

/** Texto con signo de la diferencia: «+8 %» o «-3 %». */
fun formatScoreChange(percent: Int?): String = when {
    percent == null -> "Sin ejecución anterior"
    percent > 0 -> "+$percent %"
    percent < 0 -> "$percent %"
    else -> "Igual"
}

/** Velocidad de memoria legible. */
fun formatMemorySpeed(mbPerSecond: Double): String =
    String.format(Locale("es", "ES"), "%,.0f MB/s", mbPerSecond)

/** Aviso fijo del benchmark. */
const val BENCHMARK_DISCLAIMER =
    "Nota orientativa, no científica. La temperatura, el ahorro de energía y las apps en segundo plano cambian el resultado."
