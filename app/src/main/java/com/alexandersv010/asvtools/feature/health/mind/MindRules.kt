package com.alexandersv010.asvtools.feature.health.mind

import com.alexandersv010.asvtools.core.ui.components.FreeValueRules

/** Límites y lectura de los valores libres de las herramientas de «Mente». */
object MindRules {
    const val MIN_BREAK_MINUTES = 1
    const val MAX_BREAK_MINUTES = 60
    const val MIN_BREAK_INTERVAL = 5
    const val MAX_BREAK_INTERVAL = 240
    const val MIN_NOISE_TIMER_MINUTES = 1
    const val MAX_NOISE_TIMER_MINUTES = 480
    const val MIN_MEDITATION_MINUTES = 1
    const val MAX_MEDITATION_MINUTES = 180
    const val MIN_BREATHING_MINUTES = 1
    const val MAX_BREATHING_MINUTES = 60

    fun parseBreakMinutes(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_BREAK_MINUTES, MAX_BREAK_MINUTES)

    fun parseBreakInterval(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_BREAK_INTERVAL, MAX_BREAK_INTERVAL)

    fun parseNoiseTimerMinutes(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_NOISE_TIMER_MINUTES, MAX_NOISE_TIMER_MINUTES)

    fun parseMeditationMinutes(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_MEDITATION_MINUTES, MAX_MEDITATION_MINUTES)

    fun parseBreathingMinutes(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_BREATHING_MINUTES, MAX_BREATHING_MINUTES)
}
