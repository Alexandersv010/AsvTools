package com.alexandersv010.asvtools.feature.health.reaction

import kotlin.math.roundToInt

/** Valoración orientativa de un tiempo de reacción táctil. */
enum class ReactionRating {
    EXCELLENT,
    GOOD,
    AVERAGE,
    SLOW,
}

/** Estadísticas de los intentos válidos de una sesión. */
data class ReactionStats(
    val attempts: Int,
    val averageMs: Int?,
    val bestMs: Int?,
    val lastMs: Int?,
    val rating: ReactionRating?,
)

/** Lógica pura del test de reacción. */
object ReactionMath {

    fun averageMs(attempts: List<Long>): Int? {
        if (attempts.isEmpty()) return null
        return (attempts.sum().toDouble() / attempts.size).roundToInt()
    }

    fun bestMs(attempts: List<Long>): Int? = attempts.minOrNull()?.toInt()

    fun rating(ms: Int?): ReactionRating? = when {
        ms == null -> null
        ms < 200 -> ReactionRating.EXCELLENT
        ms < 280 -> ReactionRating.GOOD
        ms < 380 -> ReactionRating.AVERAGE
        else -> ReactionRating.SLOW
    }

    fun stats(attempts: List<Long>): ReactionStats = ReactionStats(
        attempts = attempts.size,
        averageMs = averageMs(attempts),
        bestMs = bestMs(attempts),
        lastMs = attempts.lastOrNull()?.toInt(),
        rating = rating(averageMs(attempts)),
    )
}
