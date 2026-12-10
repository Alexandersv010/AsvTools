package com.alexandersv010.asvtools.feature.audio.emergency

/** Sonidos de la pantalla de emergencia. */
enum class EmergencySound { WHISTLE, SIREN }

/** Frecuencia del silbato: aguda y constante. */
const val WHISTLE_HZ = 3_000.0

/** Frecuencia más baja de la sirena. */
const val SIREN_LOW_HZ = 600.0

/** Frecuencia más alta de la sirena. */
const val SIREN_HIGH_HZ = 1_500.0

/** Duración de un ciclo completo de la sirena (sube y baja). */
const val SIREN_CYCLE_SECONDS = 4.0

/**
 * Frecuencia de la sirena en un instante.
 *
 * Triángulo simétrico: sube durante medio ciclo y baja durante el otro medio.
 * Un ciclo de 0 o negativo devuelve el tono bajo, sin dividir por cero.
 */
fun sirenFrequencyAt(
    elapsedSeconds: Double,
    lowHz: Double = SIREN_LOW_HZ,
    highHz: Double = SIREN_HIGH_HZ,
    cycleSeconds: Double = SIREN_CYCLE_SECONDS,
): Double {
    val low = lowHz.coerceIn(20.0, 20_000.0)
    val high = highHz.coerceIn(20.0, 20_000.0)
    if (cycleSeconds <= 0.0) return low
    val elapsed = if (elapsedSeconds.isFinite() && elapsedSeconds > 0.0) {
        elapsedSeconds
    } else {
        0.0
    }
    val phase = (elapsed % cycleSeconds) / cycleSeconds
    val span = high - low
    return if (phase < 0.5) {
        low + span * (phase * 2.0)
    } else {
        high - span * ((phase - 0.5) * 2.0)
    }
}
