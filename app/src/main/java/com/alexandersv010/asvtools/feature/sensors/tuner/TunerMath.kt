package com.alexandersv010.asvtools.feature.sensors.tuner

import java.util.Locale
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Instrumento del selector; cromático no tiene cuerdas objetivo. */
enum class Instrument {
    CHROMATIC,
    GUITAR,
    BASS,
}

/** Estado de afinación de la nota detectada respecto a su centro. */
enum class TuningStatus {
    IN_TUNE,
    FLAT,
    SHARP,
}

/** Resultado de la detección de tono en una ventana de audio. */
data class PitchDetection(
    val frequencyHz: Double?,
    val confidence: Double,
    val rms: Double,
)

/** Nota detectada con su octava, frecuencia ideal y desviación. */
data class NoteReading(
    val frequencyHz: Double,
    val noteName: String,
    val octave: Int,
    val cents: Double,
    val targetFrequencyHz: Double,
) {
    /** Nombre compacto, por ejemplo «A4». */
    val displayName: String get() = "$noteName$octave"

    val inTune: Boolean get() = abs(cents) <= TunerMath.CENTS_TOLERANCE
}

/** Cuerda objetivo de un instrumento. */
data class InstrumentString(
    val label: String,
    val frequencyHz: Double,
)

/**
 * Lógica pura del afinador.
 *
 * Detecta el tono con un YIN simplificado (autocorrelación normalizada) y
 * convierte la frecuencia en nota, octava y cents. No usa Android.
 */
object TunerMath {

    const val SAMPLE_RATE = 44_100
    const val WINDOW_SAMPLES = 4096

    const val MIN_FREQUENCY_HZ = 82.0
    const val MAX_FREQUENCY_HZ = 2000.0

    /** Por debajo de este RMS no se intenta afinar: es ruido de fondo. */
    const val MIN_RMS = 0.01

    /** Confianza mínima del YIN para aceptar una nota. */
    const val MIN_CONFIDENCE = 0.82

    /** Umbral del YIN: primera caída por debajo de este valor. */
    private const val YIN_THRESHOLD = 0.15

    const val CENTS_TOLERANCE = 5.0
    const val NEEDLE_RANGE_CENTS = 50.0

    const val DEFAULT_A4_HZ = 440.0
    const val MIN_A4_HZ = 415.0
    const val MAX_A4_HZ = 466.0

    private const val MIN_WINDOW_SAMPLES = 512

    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B",
    )

    /** Guitarras y bajos con la afinación estándar, en MIDI. */
    private val GUITAR_MIDI = intArrayOf(40, 45, 50, 55, 59, 64)
    private val BASS_MIDI = intArrayOf(28, 33, 38, 43)

    fun isValidFrequency(frequencyHz: Double): Boolean =
        frequencyHz.isFinite() && frequencyHz in MIN_FREQUENCY_HZ..MAX_FREQUENCY_HZ

    fun clampReferenceA4(value: Double): Double =
        if (value.isFinite()) value.coerceIn(MIN_A4_HZ, MAX_A4_HZ) else DEFAULT_A4_HZ

    /** Frecuencia de una nota MIDI (69 = A4). */
    fun frequencyForMidi(midi: Int, a4Hz: Double = DEFAULT_A4_HZ): Double {
        val reference = if (a4Hz.isFinite() && a4Hz > 0.0) a4Hz else DEFAULT_A4_HZ
        return reference * 2.0.pow((midi - 69) / 12.0)
    }

    /** Nota MIDI (con decimales) de una frecuencia. */
    fun midiForFrequency(frequencyHz: Double, a4Hz: Double = DEFAULT_A4_HZ): Double {
        val reference = if (a4Hz.isFinite() && a4Hz > 0.0) a4Hz else DEFAULT_A4_HZ
        if (!frequencyHz.isFinite() || frequencyHz <= 0.0) return 0.0
        return 69.0 + 12.0 * log2(frequencyHz / reference)
    }

    /**
     * Nota más cercana, octava y desviación en cents.
     *
     * Devuelve null si la frecuencia no es válida o está fuera del rango del
     * afinador.
     */
    fun noteForFrequency(frequencyHz: Double, a4Hz: Double = DEFAULT_A4_HZ): NoteReading? {
        if (!isValidFrequency(frequencyHz)) return null
        val midi = midiForFrequency(frequencyHz, a4Hz)
        val nearestMidi = midi.roundToInt()
        val target = frequencyForMidi(nearestMidi, a4Hz)
        val cents = 1200.0 * log2(frequencyHz / target)
        val nameIndex = ((nearestMidi % 12) + 12) % 12
        val octave = nearestMidi / 12 - 1
        return NoteReading(
            frequencyHz = frequencyHz,
            noteName = NOTE_NAMES[nameIndex],
            octave = octave,
            cents = cents,
            targetFrequencyHz = target,
        )
    }

    /** Cents entre dos frecuencias. */
    fun centsBetween(frequencyHz: Double, targetHz: Double): Double {
        if (!frequencyHz.isFinite() || !targetHz.isFinite()) return 0.0
        if (frequencyHz <= 0.0 || targetHz <= 0.0) return 0.0
        return 1200.0 * log2(frequencyHz / targetHz)
    }

    /** Cuerdas del instrumento, de grave a agudo. Cromático devuelve vacío. */
    fun stringsFor(instrument: Instrument, a4Hz: Double = DEFAULT_A4_HZ): List<InstrumentString> {
        val midi = when (instrument) {
            Instrument.GUITAR -> GUITAR_MIDI
            Instrument.BASS -> BASS_MIDI
            Instrument.CHROMATIC -> intArrayOf()
        }
        return midi.map { note ->
            val frequency = frequencyForMidi(note, a4Hz)
            val name = NOTE_NAMES[((note % 12) + 12) % 12]
            val octave = note / 12 - 1
            InstrumentString(label = "$name$octave", frequencyHz = frequency)
        }
    }

    /** Cuerda más cercana a la frecuencia, o null en modo cromático. */
    fun nearestString(
        frequencyHz: Double,
        instrument: Instrument,
        a4Hz: Double = DEFAULT_A4_HZ,
    ): InstrumentString? {
        val strings = stringsFor(instrument, a4Hz)
        if (strings.isEmpty() || !frequencyHz.isFinite() || frequencyHz <= 0.0) return null
        return strings.minByOrNull { string -> abs(centsBetween(frequencyHz, string.frequencyHz)) }
    }

    fun tuningStatus(cents: Double): TuningStatus {
        val safe = if (cents.isFinite()) cents else 0.0
        return when {
            abs(safe) <= CENTS_TOLERANCE -> TuningStatus.IN_TUNE
            safe < 0.0 -> TuningStatus.FLAT
            else -> TuningStatus.SHARP
        }
    }

    /** Posición de la aguja de 0 a 1, con 0,5 en el centro. */
    fun needleFraction(cents: Double): Float {
        val safe = if (cents.isFinite()) cents else 0.0
        val clamped = safe.coerceIn(-NEEDLE_RANGE_CENTS, NEEDLE_RANGE_CENTS)
        return ((clamped + NEEDLE_RANGE_CENTS) / (NEEDLE_RANGE_CENTS * 2.0)).toFloat()
    }

    /** Volumen normalizado 0..1 para la barra de entrada. */
    fun volumeFraction(rms: Double): Float {
        if (!rms.isFinite() || rms <= 0.0) return 0f
        val db = 20.0 * kotlin.math.log10(rms)
        return ((db + 60.0) / 60.0).coerceIn(0.0, 1.0).toFloat()
    }

    /** RMS normalizado (0..1) de una ventana PCM de 16 bits. */
    fun rmsOf(samples: ShortArray): Double {
        if (samples.isEmpty()) return 0.0
        var sum = 0.0
        for (sample in samples) {
            val normalized = sample / 32_768.0
            sum += normalized * normalized
        }
        return sqrt(sum / samples.size)
    }

    /**
     * Detección de tono YIN simplificada.
     *
     * Calcula la función de diferencia, la normaliza acumulada y busca la
     * primera caída por debajo del umbral. La confianza es 1 menos ese valor
     * normalizado. Devuelve frecuencia null si el volumen o la confianza son
     * bajos, o si la frecuencia queda fuera de rango.
     */
    fun detectPitch(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): PitchDetection {
        val level = rmsOf(samples)
        if (samples.size < MIN_WINDOW_SAMPLES || sampleRate <= 0) {
            return PitchDetection(null, 0.0, level)
        }
        if (level < MIN_RMS) return PitchDetection(null, 0.0, level)

        val minLag = (sampleRate / MAX_FREQUENCY_HZ).toInt().coerceAtLeast(2)
        val maxLag = (sampleRate / MIN_FREQUENCY_HZ).toInt().coerceAtMost(samples.size / 2)
        if (maxLag <= minLag + 2) return PitchDetection(null, 0.0, level)

        val difference = DoubleArray(maxLag + 1)
        for (tau in 1..maxLag) {
            var sum = 0.0
            var index = 0
            val limit = samples.size - tau
            while (index < limit) {
                val delta = (samples[index] - samples[index + tau]).toDouble()
                sum += delta * delta
                index++
            }
            difference[tau] = sum
        }

        val normalized = DoubleArray(maxLag + 1)
        normalized[0] = 1.0
        var running = 0.0
        for (tau in 1..maxLag) {
            running += difference[tau]
            normalized[tau] = if (running <= 0.0) 1.0 else {
                difference[tau] * tau / running
            }
        }

        var candidate = -1
        var tau = minLag
        while (tau <= maxLag) {
            if (normalized[tau] < YIN_THRESHOLD) {
                while (tau + 1 <= maxLag && normalized[tau + 1] < normalized[tau]) tau++
                candidate = tau
                break
            }
            tau++
        }

        if (candidate < 0) {
            var best = minLag
            for (index in minLag..maxLag) {
                if (normalized[index] < normalized[best]) best = index
            }
            candidate = best
        }

        val confidence = (1.0 - normalized[candidate]).coerceIn(0.0, 1.0)
        if (confidence < MIN_CONFIDENCE) {
            return PitchDetection(null, confidence, level)
        }

        var refinedTau = candidate.toDouble()
        if (candidate > minLag && candidate < maxLag) {
            val left = normalized[candidate - 1]
            val center = normalized[candidate]
            val right = normalized[candidate + 1]
            val denominator = 2.0 * (2.0 * center - left - right)
            if (abs(denominator) > 1e-9) {
                val shift = (right - left) / denominator
                if (abs(shift) < 1.0) refinedTau = candidate + shift
            }
        }

        if (refinedTau <= 0.0) return PitchDetection(null, confidence, level)
        val frequency = sampleRate / refinedTau
        return if (isValidFrequency(frequency)) {
            PitchDetection(frequency, confidence, level)
        } else {
            PitchDetection(null, confidence, level)
        }
    }

    fun formatFrequency(frequencyHz: Double): String {
        val safe = if (frequencyHz.isFinite()) frequencyHz else 0.0
        return "${String.format(Locale.ROOT, "%.1f", safe).replace('.', ',')} Hz"
    }

    fun formatCents(cents: Double): String {
        val safe = if (cents.isFinite()) cents else 0.0
        val value = String.format(Locale.ROOT, "%.1f", abs(safe)).replace('.', ',')
        val sign = when {
            safe > 0.05 -> "+"
            safe < -0.05 -> "-"
            else -> ""
        }
        return "$sign$value cents"
    }
}
