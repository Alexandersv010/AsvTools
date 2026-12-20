package com.alexandersv010.asvtools.feature.networktools.stability

import com.alexandersv010.asvtools.core.ui.components.FreeValueRules

/** Límites y lectura del intervalo libre del monitor de estabilidad. */
object StabilityRules {
    const val MIN_INTERVAL_SECONDS = 1
    const val MAX_INTERVAL_SECONDS = 60

    fun parseIntervalSeconds(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)

    fun intervalMsFor(seconds: Int): Long =
        seconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS) * 1_000L
}
