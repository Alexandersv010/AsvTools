package com.alexandersv010.asvtools.feature.device.avtest

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Señal del test de altavoz.
 *
 * Barrrido exponencial de 200 a 4.000 Hz con el canal elegido. La generación
 * del PCM vive aquí para poder probar el reparto izquierda/derecha sin audio.
 */
enum class SpeakerChannel(val label: String) {
    LEFT("Izquierdo"),
    RIGHT("Derecho"),
    STEREO("Estéreo"),
}

/** Ganancia de cada canal para el modo elegido. */
fun channelGain(channel: SpeakerChannel): Pair<Float, Float> = when (channel) {
    SpeakerChannel.LEFT -> 1f to 0f
    SpeakerChannel.RIGHT -> 0f to 1f
    SpeakerChannel.STEREO -> 1f to 1f
}

/** Frecuencia del barrido exponencial en el punto [progress] (0..1). */
fun sweepFrequency(progress: Float, startHz: Double = 200.0, endHz: Double = 4_000.0): Double {
    val clamped = progress.coerceIn(0f, 1f).toDouble()
    if (startHz <= 0.0 || endHz <= 0.0 || endHz <= startHz) return startHz.coerceAtLeast(1.0)
    return startHz * exp(ln(endHz / startHz) * clamped)
}

/** Convierte una muestra -1..1 a PCM 16 bits con saturación. */
fun toPcm16(sample: Double): Short =
    (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()

/** Nivel en dBFS de un bloque PCM, entre -60 y 0. */
fun levelDbFs(block: ShortArray, length: Int = block.size): Float {
    if (length <= 0) return MIN_LEVEL_DB
    var sum = 0.0
    for (index in 0 until length.coerceAtMost(block.size)) {
        val value = block[index] / 32_768.0
        sum += value * value
    }
    val rms = kotlin.math.sqrt(sum / length)
    if (rms <= 0.000001) return MIN_LEVEL_DB
    val db = 20.0 * kotlin.math.log10(rms)
    return db.toFloat().coerceIn(MIN_LEVEL_DB, 0f)
}

/** Suelo de la escala del medidor. */
const val MIN_LEVEL_DB = -60f

/** Duración de un barrido completo. */
const val SWEEP_DURATION_SECONDS = 4.0

/** Frecuencia de muestreo del test. */
const val AV_SAMPLE_RATE = 48_000
