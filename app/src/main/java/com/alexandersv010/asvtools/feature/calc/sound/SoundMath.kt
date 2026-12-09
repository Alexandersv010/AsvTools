package com.alexandersv010.asvtools.feature.calc.sound

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Lógica pura del sonómetro.
 *
 * Un bloque de PCM de 16 bits se resume en su valor eficaz (RMS). Ese RMS pasa
 * a dBFS y de ahí a un nivel aproximado en dB, con un desfase de calibración
 * que ajusta el usuario. La referencia 0 dBFS = 94 dB es una convención de
 * micrófonos de móvil: por eso la pantalla avisa de que el valor no es de un
 * instrumento profesional.
 */

const val SOUND_SAMPLE_RATE = 44_100
const val SOUND_BLOCK_MS = 50
const val SOUND_BLOCK_SAMPLES = SOUND_SAMPLE_RATE * SOUND_BLOCK_MS / 1_000
const val SOUND_WINDOW_BLOCKS = 30_000 / SOUND_BLOCK_MS
const val SOUND_CHART_SECONDS = 30

/** Nivel de referencia aproximado de un micrófono de móvil a fondo de escala. */
const val SOUND_REFERENCE_DB_SPL = 94.0

/** Suelo digital: cualquier RMS menor se trata como silencio. */
const val SOUND_SILENCE_DBFS = -120.0

const val SOUND_MIN_DISPLAY_DB = 0.0
const val SOUND_MAX_DISPLAY_DB = 120.0

const val SOUND_CALIBRATION_MIN_DB = -30.0
const val SOUND_CALIBRATION_MAX_DB = 30.0

/** Umbrales orientativos: conversación, tráfico y nivel que conviene evitar. */
const val SOUND_QUIET_MAX_DB = 60.0
const val SOUND_MODERATE_MAX_DB = 85.0

enum class SoundBand { QUIET, MODERATE, LOUD }

/** RMS normalizado (0..1) de un bloque PCM 16 bits. Vacío o nulo da 0. */
fun rmsOf(samples: ShortArray): Double {
    if (samples.isEmpty()) return 0.0
    var sum = 0.0
    for (sample in samples) {
        val normalized = sample / 32_768.0
        sum += normalized * normalized
    }
    return sqrt(sum / samples.size)
}

/** Pico normalizado (0..1) del bloque: la muestra de mayor valor absoluto. */
fun peakRmsOf(samples: ShortArray): Double {
    if (samples.isEmpty()) return 0.0
    var peak = 0
    for (sample in samples) {
        val magnitude = abs(sample.toInt())
        if (magnitude > peak) peak = magnitude
    }
    return peak / 32_768.0
}

/** RMS normalizado a dBFS, con suelo para el silencio digital. */
fun dbFsFromRms(rms: Double): Double {
    if (!rms.isFinite() || rms <= 0.0) return SOUND_SILENCE_DBFS
    return max(SOUND_SILENCE_DBFS, 20.0 * log10(rms))
}

/** Nivel aproximado en dB a partir del RMS normalizado y el desfase. */
fun soundLevelFromRms(rms: Double, calibrationOffset: Double): Double {
    val db = dbFsFromRms(rms) + SOUND_REFERENCE_DB_SPL + calibrationOffset
    return db.coerceIn(SOUND_MIN_DISPLAY_DB, SOUND_MAX_DISPLAY_DB)
}

/** Pico aproximado en dB de un bloque. */
fun soundPeakFromSamples(samples: ShortArray, calibrationOffset: Double): Double =
    soundLevelFromRms(peakRmsOf(samples), calibrationOffset)

/** Desfase dentro del rango permitido por el control de calibración. */
fun clampCalibration(value: Double): Double {
    if (!value.isFinite()) return 0.0
    return value.coerceIn(SOUND_CALIBRATION_MIN_DB, SOUND_CALIBRATION_MAX_DB)
}

fun soundBand(levelDb: Double): SoundBand = when {
    levelDb <= SOUND_QUIET_MAX_DB -> SoundBand.QUIET
    levelDb <= SOUND_MODERATE_MAX_DB -> SoundBand.MODERATE
    else -> SoundBand.LOUD
}

/** Altura del punto en la gráfica, con el eje fijo de 0 a 120 dB. */
fun soundChartFraction(levelDb: Double): Float {
    val range = SOUND_MAX_DISPLAY_DB - SOUND_MIN_DISPLAY_DB
    return ((levelDb - SOUND_MIN_DISPLAY_DB) / range).coerceIn(0.0, 1.0).toFloat()
}
