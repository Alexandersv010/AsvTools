package com.alexandersv010.asvtools.feature.audio.tonegen

import com.alexandersv010.asvtools.feature.calc.formatNumber
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lógica pura del generador de tonos, ruido y barridos.
 *
 * Aquí se crean las muestras y se traducen frecuencias a posiciones de control.
 * La reproducción con AudioTrack vive en [ToneEngine], fuera de esta capa.
 */

const val TONE_SAMPLE_RATE = 48_000
const val MIN_FREQUENCY_HZ = 20.0
const val MAX_FREQUENCY_HZ = 20_000.0
const val DEFAULT_FREQUENCY_HZ = 440.0
const val DEFAULT_VOLUME = 0.35
const val MIN_SWEEP_SECONDS = 1
const val MAX_SWEEP_SECONDS = 60

private const val TWO_PI = 2.0 * PI
private const val RANGE_RATIO = MAX_FREQUENCY_HZ / MIN_FREQUENCY_HZ
internal const val GAIN_SMOOTHING = 0.001

enum class ToneMode { TONE, WHITE_NOISE, PINK_NOISE, SWEEP }

enum class NoiseKind { WHITE, PINK }

data class SweepConfig(
    val startHz: Double = MIN_FREQUENCY_HZ,
    val endHz: Double = MAX_FREQUENCY_HZ,
    val durationSeconds: Double = 10.0,
    val logarithmic: Boolean = true,
    val loop: Boolean = false,
)

data class AudioSettings(
    val mode: ToneMode,
    val frequency: Double,
    val volume: Double,
    val sweep: SweepConfig,
)

/** Frecuencia dentro de 20 Hz–20 kHz; un valor no finito vuelve a 440 Hz. */
fun clampFrequency(frequency: Double): Double {
    if (!frequency.isFinite()) return DEFAULT_FREQUENCY_HZ
    return frequency.coerceIn(MIN_FREQUENCY_HZ, MAX_FREQUENCY_HZ)
}

/** Posición 0..1 del control deslizante logarítmico para una frecuencia. */
fun frequencyToSliderPosition(frequency: Double): Float {
    val clamped = clampFrequency(frequency)
    return (ln(clamped / MIN_FREQUENCY_HZ) / ln(RANGE_RATIO))
        .coerceIn(0.0, 1.0)
        .toFloat()
}

/** Frecuencia que corresponde a una posición 0..1 del control logarítmico. */
fun sliderPositionToFrequency(position: Float): Double {
    val safe = position.coerceIn(0f, 1f).toDouble()
    return MIN_FREQUENCY_HZ * RANGE_RATIO.pow(safe)
}

/** Texto corto: «440 Hz» por debajo de 1 kHz y «1,5 kHz» a partir de ahí. */
fun formatFrequency(frequency: Double): String {
    if (!frequency.isFinite()) return "—"
    val safe = frequency.coerceAtLeast(0.0)
    return if (safe < 1_000.0) {
        "${formatNumber(safe, 0)} Hz"
    } else {
        "${formatNumber(safe / 1_000.0, 2)} kHz"
    }
}

/** Muestra normalizada a PCM 16 bits, siempre dentro del rango del tipo Short. */
fun sampleToPcm16(sample: Double): Short =
    (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).roundToInt().toShort()

/**
 * Oscilador senoidal de fase continua.
 *
 * Cambiar [frequency] solo cambia el incremento de fase: la onda no se corta
 * ni salta, así que no aparece un clic al mover el control.
 */
class ToneOscillator(private val sampleRate: Int = TONE_SAMPLE_RATE) {

    var frequency: Double = DEFAULT_FREQUENCY_HZ
        set(value) {
            field = clampFrequency(value)
        }

    private var phase = 0.0

    fun nextSample(amplitude: Double = 1.0): Double {
        val value = sin(phase) * amplitude.coerceIn(0.0, 1.0)
        phase += TWO_PI * frequency / sampleRate
        if (phase >= TWO_PI) phase -= TWO_PI
        return value
    }

    fun reset() {
        phase = 0.0
    }
}

/** Ruido blanco: valores independientes y uniformes entre −1 y 1. */
class WhiteNoise(private val random: Random = Random.Default) {
    fun next(): Double = random.nextDouble(-1.0, 1.0)
}

/**
 * Ruido rosa con el filtro de Paul Kellet.
 *
 * Aproxima −3 dB por octava con seis polos. La salida se normaliza y se
 * recorta para que nunca salga del rango de audio.
 */
class PinkNoise(private val random: Random = Random.Default) {

    private var b0 = 0.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var b3 = 0.0
    private var b4 = 0.0
    private var b5 = 0.0
    private var b6 = 0.0

    fun next(): Double {
        val white = random.nextDouble(-1.0, 1.0)
        b0 = 0.99886 * b0 + white * 0.0555179
        b1 = 0.99332 * b1 + white * 0.0750759
        b2 = 0.96900 * b2 + white * 0.1538520
        b3 = 0.86650 * b3 + white * 0.3104856
        b4 = 0.55000 * b4 + white * 0.5329522
        b5 = -0.7616 * b5 - white * 0.0168980
        val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
        b6 = white * 0.115926
        return (pink * 0.11).coerceIn(-1.0, 1.0)
    }
}

/** Frecuencia del barrido en un instante; duración 0 devuelve el final. */
fun sweepFrequencyAt(config: SweepConfig, elapsedSeconds: Double): Double {
    val start = clampFrequency(config.startHz)
    val end = clampFrequency(config.endHz)
    val duration = config.durationSeconds
    val progress = if (duration <= 0.0) {
        1.0
    } else {
        (elapsedSeconds / duration).coerceIn(0.0, 1.0)
    }
    return if (config.logarithmic) {
        start * (end / start).pow(progress)
    } else {
        start + (end - start) * progress
    }
}

/** Indica si el barrido va de una frecuencia menor a una mayor. */
fun isAscendingSweep(config: SweepConfig): Boolean =
    clampFrequency(config.endHz) >= clampFrequency(config.startHz)

/** Nota con su nombre en español y su frecuencia en Hz. */
data class NoteShortcut(val name: String, val frequency: Double)

/** Notas habituales para saltar rápido desde el control de frecuencia. */
val NOTE_SHORTCUTS: List<NoteShortcut> = listOf(
    NoteShortcut("La3", 220.0),
    NoteShortcut("Do4", 261.63),
    NoteShortcut("Mi4", 329.63),
    NoteShortcut("Sol4", 392.0),
    NoteShortcut("La4", 440.0),
    NoteShortcut("Do5", 523.25),
    NoteShortcut("Mi5", 659.25),
)

/** Frecuencia de una nota por semitonos desde La4 (0 = 440 Hz, 12 = 880 Hz). */
fun noteFrequency(semitonesFromA4: Int): Double =
    440.0 * 2.0.pow(semitonesFromA4 / 12.0)

/** Aviso informativo sobre si el altavoz del móvil reproduce la frecuencia. */
enum class AudibilityHint { AUDIBLE, HIGH, VERY_HIGH }

/**
 * Estimación por rango: no consulta el hardware y no bloquea el tono.
 * Sirve solo para avisar de que un tono muy agudo puede no oírse bien.
 */
fun audibilityHint(frequency: Double): AudibilityHint {
    val hz = clampFrequency(frequency)
    return when {
        hz <= 15_000.0 -> AudibilityHint.AUDIBLE
        hz <= 18_000.0 -> AudibilityHint.HIGH
        else -> AudibilityHint.VERY_HIGH
    }
}
