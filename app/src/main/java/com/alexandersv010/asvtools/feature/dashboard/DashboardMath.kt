package com.alexandersv010.asvtools.feature.dashboard

import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Lógica pura del cuadro de mando.
 *
 * Las rachas se calculan con los días con actividad de salud que devuelve la
 * base de datos (`AAAA-MM-DD`). No depende de Android y se prueba en la JVM.
 */
object DashboardMath {

    /** Racha actual: días seguidos que acaban hoy o ayer. */
    fun currentStreak(days: Iterable<String>, today: LocalDate): Int {
        val dates = parseDays(days)
        if (dates.isEmpty()) return 0
        var cursor = when {
            today in dates -> today
            today.minusDays(1) in dates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in dates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** Racha más larga registrada, sin importar cuándo fue. */
    fun bestStreak(days: Iterable<String>): Int {
        val dates = parseDays(days).toSortedSet()
        if (dates.isEmpty()) return 0
        var best = 1
        var run = 1
        var previous: LocalDate? = null
        dates.forEach { date ->
            val last = previous
            run = if (last != null && last.plusDays(1) == date) run + 1 else 1
            if (run > best) best = run
            previous = date
        }
        return best
    }

    private fun parseDays(days: Iterable<String>): Set<LocalDate> = days
        .mapNotNull { value ->
            try {
                LocalDate.parse(value)
            } catch (_: DateTimeParseException) {
                null
            }
        }
        .toSet()
}
