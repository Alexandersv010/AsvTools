package com.alexandersv010.asvtools.feature.health.mind

/** Fase de la respiración. */
enum class BreathPhase { INHALE, HOLD, EXHALE, REST }

/** Un paso del patrón, en segundos. */
data class BreathStep(val phase: BreathPhase, val seconds: Int)

/** Patrón completo; se repite en bucle. */
data class BreathPattern(
    val id: String,
    val label: String,
    val steps: List<BreathStep>,
) {
    val cycleSeconds: Int = steps.sumOf { step -> step.seconds }
}

/** Dónde está la respiración en un instante. */
data class BreathPosition(
    val fase: BreathPhase,
    val stepIndex: Int,
    val stepElapsed: Int,
    val stepRemaining: Int,
    val cycle: Int,
    val breath: Int,
)

/** Patrones y cuentas de la respiración guiada. */
object BreathingMath {

    val fourSevenEight = BreathPattern(
        id = "478",
        label = "4-7-8",
        steps = listOf(
            BreathStep(BreathPhase.INHALE, 4),
            BreathStep(BreathPhase.HOLD, 7),
            BreathStep(BreathPhase.EXHALE, 8),
        ),
    )

    val box = BreathPattern(
        id = "box",
        label = "Caja 4-4-4-4",
        steps = listOf(
            BreathStep(BreathPhase.INHALE, 4),
            BreathStep(BreathPhase.HOLD, 4),
            BreathStep(BreathPhase.EXHALE, 4),
            BreathStep(BreathPhase.REST, 4),
        ),
    )

    val fourSix = BreathPattern(
        id = "46",
        label = "4-6",
        steps = listOf(
            BreathStep(BreathPhase.INHALE, 4),
            BreathStep(BreathPhase.EXHALE, 6),
        ),
    )

    val patterns: List<BreathPattern> = listOf(fourSevenEight, box, fourSix)

    /** Patrón propio: inhala, mantén y exhala, entre 2 y 20 segundos. */
    fun custom(inhale: Int, hold: Int, exhale: Int): BreathPattern = BreathPattern(
        id = "custom",
        label = "Personalizado",
        steps = listOf(
            BreathStep(BreathPhase.INHALE, inhale.coerceIn(2, 20)),
            BreathStep(BreathPhase.HOLD, hold.coerceIn(0, 20)),
            BreathStep(BreathPhase.EXHALE, exhale.coerceIn(2, 20)),
        ).filter { step -> step.seconds > 0 },
    )

    /** Posición dentro del patrón; null si el patrón está vacío. */
    fun positionAt(pattern: BreathPattern, elapsedSeconds: Int): BreathPosition? {
        if (pattern.cycleSeconds <= 0) return null
        val elapsed = elapsedSeconds.coerceAtLeast(0)
        val cycle = elapsed / pattern.cycleSeconds
        var rest = elapsed % pattern.cycleSeconds
        pattern.steps.forEachIndexed { index, step ->
            if (rest < step.seconds) {
                return BreathPosition(
                    fase = step.phase,
                    stepIndex = index,
                    stepElapsed = rest,
                    stepRemaining = step.seconds - rest,
                    cycle = cycle,
                    breath = cycle + 1,
                )
            }
            rest -= step.seconds
        }
        return null
    }

    /** Ciclos completos en una duración. */
    fun cyclesIn(pattern: BreathPattern, minutes: Int): Int {
        if (pattern.cycleSeconds <= 0 || minutes <= 0) return 0
        return minutes * 60 / pattern.cycleSeconds
    }

    /** Respiraciones completas: una por ciclo. */
    fun breathsIn(pattern: BreathPattern, minutes: Int): Int = cyclesIn(pattern, minutes)

    /** Etiqueta de la fase. */
    fun phaseLabel(phase: BreathPhase): String = when (phase) {
        BreathPhase.INHALE -> "Inhala"
        BreathPhase.HOLD -> "Mantén"
        BreathPhase.EXHALE -> "Exhala"
        BreathPhase.REST -> "Pausa"
    }

    /** Escala del círculo: crece al inhalar, se queda y baja al exhalar. */
    fun circleScale(pattern: BreathPattern, position: BreathPosition?): Float {
        if (position == null || pattern.cycleSeconds <= 0) return 0.6f
        return when (position.fase) {
            BreathPhase.INHALE -> {
                val total = (position.stepElapsed + position.stepRemaining).toFloat().coerceAtLeast(1f)
                0.6f + 0.4f * (position.stepElapsed + 1f) / total
            }

            BreathPhase.HOLD -> 1.0f
            BreathPhase.EXHALE -> {
                val total = (position.stepElapsed + position.stepRemaining).toFloat().coerceAtLeast(1f)
                1.0f - 0.4f * position.stepElapsed / total
            }

            BreathPhase.REST -> 0.6f
        }
    }
}
