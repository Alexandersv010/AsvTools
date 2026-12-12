package com.alexandersv010.asvtools.feature.health

/** Fase de un entrenamiento por intervalos. */
enum class IntervalPhase { WORK, REST, DONE }

/** Perfil de intervalos: trabajo, descanso, series y series extra. */
data class IntervalProfile(
    val id: String,
    val label: String,
    val workSeconds: Int,
    val restSeconds: Int,
    val rounds: Int,
    val extraRounds: Int = 0,
)

/** Un tramo de la secuencia, con su serie y si es la última. */
data class IntervalStep(
    val phase: IntervalPhase,
    val seconds: Int,
    val round: Int,
    val isLast: Boolean,
)

/**
 * Lógica pura del temporizador de intervalos.
 *
 * Los perfiles listos salen de aquí y el personalizado se sanea antes de
 * guardarse. La secuencia termina en un paso [IntervalPhase.DONE] para que la
 * pantalla sepa que ha acabado.
 */
object IntervalMath {

    const val CUSTOM_ID = "custom"
    const val MIN_WORK_SECONDS = 5
    const val MAX_WORK_SECONDS = 3600
    const val MAX_ROUNDS = 50

    val HIIT = IntervalProfile(
        id = "hiit",
        label = "HIIT 40/20",
        workSeconds = 40,
        restSeconds = 20,
        rounds = 8,
    )

    val TABATA = IntervalProfile(
        id = "tabata",
        label = "Tabata 20/10",
        workSeconds = 20,
        restSeconds = 10,
        rounds = 8,
    )

    /** 4 minutos fuerte y 3 suaves, cuatro veces. */
    val FOUR_BY_FOUR = IntervalProfile(
        id = "4x4",
        label = "4x4",
        workSeconds = 240,
        restSeconds = 180,
        rounds = 4,
    )

    val presets: List<IntervalProfile> = listOf(HIIT, TABATA, FOUR_BY_FOUR)

    /** Perfil guardado o por defecto; nunca devuelve valores imposibles. */
    fun sanitize(profile: IntervalProfile): IntervalProfile = profile.copy(
        label = profile.label.trim().ifEmpty { "Personalizado" },
        workSeconds = profile.workSeconds.coerceIn(MIN_WORK_SECONDS, MAX_WORK_SECONDS),
        restSeconds = profile.restSeconds.coerceIn(0, MAX_WORK_SECONDS),
        rounds = profile.rounds.coerceIn(1, MAX_ROUNDS),
        extraRounds = profile.extraRounds.coerceIn(0, MAX_ROUNDS),
    )

    /** Series totales: las pedidas más las extra. */
    fun totalRounds(profile: IntervalProfile): Int =
        sanitize(profile).let { clean -> clean.rounds + clean.extraRounds }

    /**
     * Secuencia completa: trabajo y descanso por serie. La última serie no
     * lleva descanso y se marca con `isLast`.
     */
    fun steps(profile: IntervalProfile): List<IntervalStep> {
        val clean = sanitize(profile)
        val total = clean.rounds + clean.extraRounds
        val result = mutableListOf<IntervalStep>()
        for (round in 1..total) {
            val last = round == total
            result += IntervalStep(
                phase = IntervalPhase.WORK,
                seconds = clean.workSeconds,
                round = round,
                isLast = last,
            )
            if (!last && clean.restSeconds > 0) {
                result += IntervalStep(
                    phase = IntervalPhase.REST,
                    seconds = clean.restSeconds,
                    round = round,
                    isLast = false,
                )
            }
        }
        result += IntervalStep(phase = IntervalPhase.DONE, seconds = 0, round = total, isLast = true)
        return result
    }

    /** Duración total en segundos, sin contar el paso final. */
    fun totalSeconds(profile: IntervalProfile): Int =
        steps(profile).filter { step -> step.phase != IntervalPhase.DONE }
            .sumOf { step -> step.seconds }

    /** Texto «trabajo», «descanso» o «última serie» para voz y pantalla. */
    fun voiceText(step: IntervalStep): String = when (step.phase) {
        IntervalPhase.WORK -> if (step.isLast) "última serie" else "trabajo"
        IntervalPhase.REST -> "descanso"
        IntervalPhase.DONE -> "fin"
    }

    /** Reloj `mm:ss`, o `h:mm:ss` si pasa de una hora. */
    fun formatClock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, secs)
        } else {
            "%02d:%02d".format(minutes, secs)
        }
    }
}
