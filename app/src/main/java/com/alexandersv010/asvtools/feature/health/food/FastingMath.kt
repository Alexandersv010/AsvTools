package com.alexandersv010.asvtools.feature.health.food

import kotlin.math.roundToInt

/** Ventanas de ayuno listas. */
data class FastingPlan(val label: String, val hours: Int)

/**
 * Cuentas del temporizador de ayuno.
 *
 * Todo con la hora del móvil: progreso de la ventana actual, horas de un ayuno
 * cerrado y racha de ayunos completados seguidos.
 */
object FastingMath {

    val plans: List<FastingPlan> = listOf(
        FastingPlan("14:10", 14),
        FastingPlan("16:8", 16),
        FastingPlan("18:6", 18),
    )

    const val MIN_HOURS = 4
    const val MAX_HOURS = 48

    /** Progreso de 0 a 1 de la ventana actual. */
    fun progress(startMillis: Long, nowMillis: Long, targetHours: Int): Float {
        if (targetHours <= 0) return 0f
        val target = targetHours * 3_600_000.0
        val elapsed = (nowMillis - startMillis).coerceAtLeast(0L)
        return (elapsed / target).coerceIn(0.0, 1.0).toFloat()
    }

    /** Horas transcurridas con un decimal. */
    fun elapsedHours(startMillis: Long, nowMillis: Long): Double =
        ((nowMillis - startMillis).coerceAtLeast(0L) / 3_600_000.0 * 10).roundToInt() / 10.0

    /** Duración en horas de un ayuno cerrado; null si sigue abierto. */
    fun durationHours(session: FastingSession): Double? {
        val fin = session.fin ?: return null
        return ((fin - session.inicio) / 3_600_000.0 * 10).roundToInt() / 10.0
    }

    /** Horas objetivo saneadas entre 4 y 48. */
    fun sanitizeHours(hours: Int): Int = hours.coerceIn(MIN_HOURS, MAX_HOURS)

    /** Lee las horas escritas a mano (4 a 48); null si no valen. */
    fun parseHours(raw: String): Int? =
        com.alexandersv010.asvtools.core.ui.components.FreeValueRules.parseInteger(
            raw,
            MIN_HOURS,
            MAX_HOURS,
        )

    /** Ayunos completados seguidos, del más reciente al más antiguo. */
    fun streak(sessions: List<FastingSession>): Int = sessions
        .sortedByDescending { session -> session.inicio }
        .takeWhile { session -> session.completado }
        .size
}
