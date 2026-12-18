package com.alexandersv010.asvtools.feature.health

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/** Una fila de la tabla de porcentajes. */
data class PercentRow(val percent: Int, val weightKg: Double)

/**
 * Calculadora de fuerza: 1RM estimado, tabla de porcentajes y discos.
 *
 * Todo son cuentas locales sobre kilos. Las repeticiones se limitan a 1–12:
 * por encima, las fórmulas dejan de ser razonables.
 */
object StrengthMath {

    const val MIN_REPS = 1
    const val MAX_REPS = 12
    val BAR_WEIGHTS = listOf(20.0, 15.0, 10.0, 5.0)
    val PLATES = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    /** Fórmula de Epley: `peso × (1 + reps / 30)`. */
    fun epley(weightKg: Double, reps: Int): Double {
        val safeReps = reps.coerceIn(MIN_REPS, MAX_REPS)
        if (weightKg <= 0) return 0.0
        return weightKg * (1 + safeReps / 30.0)
    }

    /** Fórmula de Brzycki: `peso × 36 / (37 − reps)`. */
    fun brzycki(weightKg: Double, reps: Int): Double {
        val safeReps = reps.coerceIn(MIN_REPS, MAX_REPS)
        if (weightKg <= 0) return 0.0
        return weightKg * 36.0 / (37.0 - safeReps)
    }

    /** Media de las dos estimaciones, redondeada a 0,5 kg. */
    fun averageEstimate(weightKg: Double, reps: Int): Double {
        val average = (epley(weightKg, reps) + brzycki(weightKg, reps)) / 2
        return (average * 2).roundToInt() / 2.0
    }

    /** Tabla del 50 al 100 % del 1RM, de 5 en 5. */
    fun percentTable(oneRepMaxKg: Double): List<PercentRow> {
        if (oneRepMaxKg <= 0) return emptyList()
        return (50..100 step 5).map { percent ->
            PercentRow(
                percent = percent,
                weightKg = (oneRepMaxKg * percent / 100.0 * 2).roundToInt() / 2.0,
            )
        }
    }

    /**
     * Discos por lado para llegar a [targetKg] con la [barKg] elegida.
     *
     * Greedy con discos de 25, 20, 15, 10, 5, 2.5 y 1.25 kg. Devuelve null si
     * el objetivo no se puede montar con esos discos.
     */
    fun platesPerSide(targetKg: Double, barKg: Double): List<Double>? {
        if (targetKg <= barKg) return emptyList()
        var remaining = (targetKg - barKg) / 2.0
        val result = mutableListOf<Double>()
        for (plate in PLATES) {
            while (remaining + 0.001 >= plate) {
                result += plate
                remaining -= plate
            }
        }
        if (remaining > 0.01) return null
        return result
    }

    /** Peso para un número de repeticiones, a partir del 1RM (Epley inversa). */
    fun weightForReps(oneRepMaxKg: Double, reps: Int): Double {
        val safeReps = reps.coerceIn(MIN_REPS, MAX_REPS)
        if (oneRepMaxKg <= 0) return 0.0
        return oneRepMaxKg / (1 + safeReps / 30.0)
    }

    /** Barra estándar más cercana a un peso escrito a mano. */
    fun nearestBar(barKg: Double): Double =
        BAR_WEIGHTS.minByOrNull { candidate -> abs(candidate - barKg) } ?: barKg

    /**
     * Pesos montables más cercanos por abajo y por arriba cuando el objetivo
     * no se puede montar exacto. Cada disco suma 2,5 kg entre los dos lados.
     */
    fun nearestLoads(targetKg: Double, barKg: Double): Pair<Double, Double>? {
        if (targetKg <= barKg) return null
        val step = 2.0 * (PLATES.minOrNull() ?: 1.25)
        val steps = (targetKg - barKg) / step
        val lowerSteps = floor(steps)
        val lower = barKg + lowerSteps * step
        val upper = if (abs(lower - targetKg) < 0.001) lower else lower + step
        return lower to upper
    }

    /** Texto corto de los discos: «20 + 10 + 2,5». */
    fun formatPlates(plates: List<Double>): String = plates.joinToString(" + ") { plate ->
        if (plate == plate.toInt().toDouble()) {
            plate.toInt().toString()
        } else {
            plate.toString().replace('.', ',')
        }
    }
}
