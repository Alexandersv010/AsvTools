package com.alexandersv010.asvtools.feature.audio.hearing

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/** Estado de la búsqueda binaria del límite audible. */
data class HearingState(
    val lowHz: Double = HearingMath.MIN_HZ,
    val highHz: Double = HearingMath.MAX_HZ,
    val currentHz: Double = 1_000.0,
    val done: Boolean = false,
) {
    /** Límite confirmado: la frecuencia más alta que la persona dice oír. */
    val resultHz: Double get() = lowHz
    val rangeHz: Double get() = highHz - lowHz
}

/** Lógica pura del barrido de tono para estimar el límite audible. */
object HearingMath {

    const val MIN_HZ = 20.0
    const val MAX_HZ = 20_000.0
    const val RESOLUTION_HZ = 50.0
    const val MAX_VOLUME = 0.4f

    fun initial(): HearingState = HearingState()

    /** Aplica la respuesta «lo oigo» o «no lo oigo» y calcula el siguiente tono. */
    fun answer(state: HearingState, heard: Boolean): HearingState {
        if (state.done) return state
        val nextLow = if (heard) max(state.lowHz, state.currentHz) else state.lowHz
        val nextHigh = if (heard) state.highHz else min(state.highHz, state.currentHz)
        val done = nextHigh - nextLow <= RESOLUTION_HZ
        val nextCurrent = if (done) {
            (nextLow + nextHigh) / 2.0
        } else {
            (nextLow + nextHigh) / 2.0
        }
        return state.copy(
            lowHz = nextLow,
            highHz = nextHigh,
            currentHz = nextCurrent,
            done = done,
        )
    }

    /** Volumen limitado para proteger el oído; nunca pasa del 40 %. */
    fun safeVolume(volume: Float): Float = volume.coerceIn(0f, MAX_VOLUME)

    /** Posición 0..1 en escala logarítmica para el control de frecuencia. */
    fun logProgress(hz: Double): Float {
        val clamped = hz.coerceIn(MIN_HZ, MAX_HZ)
        val value = (ln(clamped) - ln(MIN_HZ)) / (ln(MAX_HZ) - ln(MIN_HZ))
        return value.toFloat().coerceIn(0f, 1f)
    }

    /** Frecuencia correspondiente a una posición 0..1 en escala logarítmica. */
    fun frequencyForProgress(progress: Float): Double {
        val p = progress.coerceIn(0f, 1f).toDouble()
        return MIN_HZ * Math.pow(MAX_HZ / MIN_HZ, p)
    }
}
