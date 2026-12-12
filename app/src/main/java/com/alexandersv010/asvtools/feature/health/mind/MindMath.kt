package com.alexandersv010.asvtools.feature.health.mind

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Cuentas de «Mente».
 *
 * Medias del ánimo, racha de meditación, calendario de días, ciclos de sueño
 * de 90 minutos y hábitos del sueño.
 */
object MindMath {

    const val FALL_ASLEEP_MINUTES = 15
    const val CYCLE_MINUTES = 90

    /** Media del ánimo de los últimos [days] días; 0 si no hay datos. */
    fun moodAverage(entries: List<MoodEntry>, days: Int, today: LocalDate = LocalDate.now()): Double {
        if (days <= 0) return 0.0
        val from = today.minusDays((days - 1).toLong()).toEpochDay()
        val values = entries.filter { entry -> entry.fecha in from..today.toEpochDay() }
            .map { entry -> entry.animo }
        if (values.isEmpty()) return 0.0
        return values.average()
    }

    /** Ánimo de cada uno de los últimos 7 días; null si no hay registro. */
    fun weekMood(entries: List<MoodEntry>, today: LocalDate = LocalDate.now()): List<Int?> =
        (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong()).toEpochDay()
            entries.filter { entry -> entry.fecha == date }
                .map { entry -> entry.animo }
                .average()
                .takeIf { value -> !value.isNaN() }
                ?.let { value -> value.roundToInt() }
        }

    /** Ánimo medio de los últimos 30 días, en barras. */
    fun monthMood(entries: List<MoodEntry>, today: LocalDate = LocalDate.now()): List<Int?> =
        (29 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong()).toEpochDay()
            entries.filter { entry -> entry.fecha == date }
                .map { entry -> entry.animo }
                .average()
                .takeIf { value -> !value.isNaN() }
                ?.let { value -> value.roundToInt() }
        }

    /** Etiqueta que más aparece, o null si no hay registros. */
    fun topTag(entries: List<MoodEntry>): MoodTag? = entries
        .groupingBy { entry -> entry.etiqueta }
        .eachCount()
        .maxByOrNull { (_, count) -> count }
        ?.key

    /** Días con meditación completada, en epoch days de la zona del móvil. */
    fun meditationDays(sessions: List<MeditationSession>): Set<Long> = sessions
        .filter { session -> session.completada }
        .map { session ->
            Instant.ofEpochMilli(session.inicio)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toEpochDay()
        }
        .toSet()

    /** Días de meditación seguidos, contando desde hoy o ayer. */
    fun meditationStreak(
        sessions: List<MeditationSession>,
        today: LocalDate = LocalDate.now(),
    ): Int {
        val days = meditationDays(sessions)
        if (days.isEmpty()) return 0
        var cursor = today
        if (!days.contains(cursor.toEpochDay())) {
            cursor = cursor.minusDays(1)
            if (!days.contains(cursor.toEpochDay())) return 0
        }
        var streak = 0
        while (days.contains(cursor.toEpochDay())) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** Horas buenas para dormir si te levantas a [wakeMinute] (0..1439). */
    fun bedtimes(wakeMinute: Int, cycles: List<Int> = listOf(6, 5, 4)): List<Int> =
        cycles.map { count ->
            ((wakeMinute - count * CYCLE_MINUTES - FALL_ASLEEP_MINUTES) % 1_440 + 1_440) % 1_440
        }

    /** Horas buenas para despertar si te acuestas a [bedMinute] (0..1439). */
    fun wakeTimes(bedMinute: Int, cycles: List<Int> = listOf(4, 5, 6)): List<Int> =
        cycles.map { count ->
            (bedMinute + count * CYCLE_MINUTES + FALL_ASLEEP_MINUTES) % 1_440
        }

    /** Minutos a texto HH:MM. */
    fun formatMinute(minute: Int): String {
        val normalized = ((minute % 1_440) + 1_440) % 1_440
        return "%02d:%02d".format(normalized / 60, normalized % 60)
    }

    /** ¿Está marcado el hábito [index] en la máscara? */
    fun habitDone(mask: Int, index: Int): Boolean = mask and (1 shl index) != 0

    /** Marca o desmarca un hábito. */
    fun toggleHabit(mask: Int, index: Int): Int = mask xor (1 shl index)

    /** Cuántos hábitos hay marcados. */
    fun habitsDone(mask: Int): Int = Integer.bitCount(mask)
}
