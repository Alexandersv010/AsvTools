package com.alexandersv010.asvtools.feature.health

/** Valoración del índice de Harvard. */
enum class HarvardLevel { EXCELLENT, GOOD, AVERAGE, LOW }

/**
 * Cuentas de la prueba de forma física.
 *
 * La marcha de 6 minutos estima el VO2 máx con la ecuación de Ross a partir de
 * la distancia recorrida. El escalón de Harvard usa el índice clásico con las
 * pulsaciones tomadas al terminar y a los 3 minutos.
 */
object FitnessMath {

    /** Longitud media de un paso al caminar, en metros. */
    const val STEP_LENGTH_METERS = 0.7

    const val WALK_SECONDS = 6 * 60

    /** Distancia en metros: la escrita a mano manda sobre los pasos. */
    fun walkDistanceMeters(steps: Int, manualMeters: Double): Double {
        if (manualMeters > 0) return manualMeters
        return steps.coerceAtLeast(0) * STEP_LENGTH_METERS
    }

    /** VO2 máx estimado (ml/kg/min) según Ross: `4,948 + 0,023 × metros`. */
    fun walkVo2Max(distanceMeters: Double): Double {
        if (distanceMeters <= 0) return 0.0
        return 4.948 + 0.023 * distanceMeters
    }

    /**
     * Índice de Harvard: `duración (s) × 100 / (2 × suma de pulsaciones)`.
     *
     * Con dos tomas (al terminar y a los 3 minutos) el índice es una
     * aproximación; se avisa en la pantalla.
     */
    fun harvardIndex(durationSeconds: Int, pulses: List<Int>): Double? {
        val valid = pulses.filter { pulse -> pulse > 0 }
        if (durationSeconds <= 0 || valid.size < 2) return null
        return durationSeconds * 100.0 / (2.0 * valid.sum())
    }

    /** Valoración orientativa del índice de Harvard. */
    fun harvardLevel(index: Double?): HarvardLevel? = when {
        index == null -> null
        index >= 90 -> HarvardLevel.EXCELLENT
        index >= 80 -> HarvardLevel.GOOD
        index >= 55 -> HarvardLevel.AVERAGE
        else -> HarvardLevel.LOW
    }
}
