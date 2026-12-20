package com.alexandersv010.asvtools.feature.health.food

import com.alexandersv010.asvtools.core.ui.components.FreeValueRules

/** Límites y lectura de los valores libres del recordatorio de agua. */
object WaterMath {
    const val MIN_GOAL = 1
    const val MAX_GOAL = 40
    const val MIN_INTERVAL_HOURS = 1
    const val MAX_INTERVAL_HOURS = 24

    fun parseGoal(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_GOAL, MAX_GOAL)

    fun parseIntervalHours(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_INTERVAL_HOURS, MAX_INTERVAL_HOURS)
}
