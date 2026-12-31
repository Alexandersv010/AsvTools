package com.alexandersv010.asvtools.feature.audio.spectrum

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Lógica pura del analizador de espectro.
 *
 * Toma muestras PCM de 16 bits, aplica una ventana de Hann, calcula la FFT
 * radix-2 y devuelve la magnitud de cada bin hasta Nyquist. La frecuencia
 * dominante se interpola con una parábola entre los bins vecinos y la escala
 * logarítmica agrupa los bins en barras de frecuencia creciente.
 */
object SpectrumMath {

    const val SAMPLE_RATE = 44_100
    const val DEFAULT_BARS = 64
    const val MIN_FREQUENCY_HZ = 40.0

    private const val HANN_COHERENT_GAIN = 0.5
    private const val MAGNITUDE_FLOOR = 1e-7

    /** Magnitudes lineales (0..1 respecto al fondo de escala) de los bins 0..N/2-1. */
    fun magnitudes(samples: ShortArray, windowSize: Int): DoubleArray {
        require(windowSize >= 2 && (windowSize and (windowSize - 1)) == 0) {
            "La ventana debe ser una potencia de dos"
        }
        val n = windowSize
        val re = DoubleArray(n)
        val im = DoubleArray(n)
        val count = min(samples.size, n)
        for (i in 0 until count) {
            val window = 0.5 * (1.0 - cos(2.0 * PI * i / (n - 1)))
            re[i] = (samples[i].toDouble() / 32_768.0) * window
        }
        fft(re, im)
        val half = n / 2
        return DoubleArray(half) { bin ->
            hypot(re[bin], im[bin]) * 2.0 / (n * HANN_COHERENT_GAIN)
        }
    }

    /** Frecuencia del bin con más energía, con interpolación parabólica. */
    fun dominantFrequency(
        magnitudes: DoubleArray,
        sampleRate: Int = SAMPLE_RATE,
        windowSize: Int,
    ): Double? {
        if (magnitudes.size <= 1 || windowSize <= 0) return null
        var peak = 1
        for (bin in 2 until magnitudes.size) {
            if (magnitudes[bin] > magnitudes[peak]) peak = bin
        }
        var refined = peak.toDouble()
        if (peak in 1 until magnitudes.size - 1) {
            val left = magnitudes[peak - 1]
            val center = magnitudes[peak]
            val right = magnitudes[peak + 1]
            val denominator = left - 2.0 * center + right
            if (abs(denominator) > 1e-12) {
                val delta = 0.5 * (left - right) / denominator
                if (delta in -0.5..0.5) refined += delta
            }
        }
        return refined * sampleRate / windowSize
    }

    /** Pico del espectro en dBFS; null si no hay bins útiles. */
    fun peakDb(magnitudes: DoubleArray): Double? {
        if (magnitudes.size <= 1) return null
        var max = 0.0
        for (bin in 1 until magnitudes.size) {
            if (magnitudes[bin] > max) max = magnitudes[bin]
        }
        return toDb(max)
    }

    /**
     * Agrupa los bins en [bars] barras de frecuencia logarítmica entre
     * [minFrequencyHz] y Nyquist. Cada barra devuelve 0..1 según los dB.
     */
    fun logBuckets(
        magnitudes: DoubleArray,
        sampleRate: Int = SAMPLE_RATE,
        windowSize: Int,
        bars: Int = DEFAULT_BARS,
        minFrequencyHz: Double = MIN_FREQUENCY_HZ,
        minDb: Double = -90.0,
        maxDb: Double = 0.0,
    ): List<Float> {
        if (bars <= 0 || magnitudes.size <= 1 || windowSize <= 0 || sampleRate <= 0) {
            return emptyList()
        }
        val nyquist = sampleRate / 2.0
        val low = minFrequencyHz.coerceIn(1.0, (nyquist - 1.0).coerceAtLeast(1.0))
        val span = (maxDb - minDb).coerceAtLeast(1.0)
        val ratio = nyquist / low
        val result = FloatArray(bars)
        for (bar in 0 until bars) {
            val f0 = low * ratio.pow(bar.toDouble() / bars)
            val f1 = low * ratio.pow((bar + 1).toDouble() / bars)
            val firstBin = (f0 * windowSize / sampleRate).toInt()
                .coerceIn(1, magnitudes.size - 1)
            val lastBin = (f1 * windowSize / sampleRate).toInt()
                .coerceIn(firstBin, magnitudes.size - 1)
            var peak = 0.0
            for (bin in firstBin..lastBin) {
                if (magnitudes[bin] > peak) peak = magnitudes[bin]
            }
            result[bar] = ((toDb(peak) - minDb) / span).toFloat().coerceIn(0f, 1f)
        }
        return result.toList()
    }

    /** Texto corto de frecuencia con coma decimal. */
    fun formatFrequency(hz: Double): String {
        if (!hz.isFinite() || hz < 0.0) return "—"
        return if (hz < 1000.0) {
            "${hz.roundToInt()} Hz"
        } else {
            String.format(Locale.ROOT, "%.2f kHz", hz / 1000.0).replace('.', ',')
        }
    }

    /** Texto de nivel en dB con un decimal y coma decimal. */
    fun formatDb(db: Double): String {
        if (!db.isFinite()) return "—"
        val text = String.format(Locale.ROOT, "%.1f", db).replace('.', ',')
        return "$text dB"
    }

    private fun toDb(magnitude: Double): Double =
        20.0 * log10(magnitude.coerceAtLeast(MAGNITUDE_FLOOR))

    private fun fft(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tempRe = re[i]
                re[i] = re[j]
                re[j] = tempRe
                val tempIm = im[i]
                im[i] = im[j]
                im[j] = tempIm
            }
        }

        var length = 2
        while (length <= n) {
            val angle = -2.0 * PI / length
            val wRe = cos(angle)
            val wIm = sin(angle)
            var start = 0
            while (start < n) {
                var curRe = 1.0
                var curIm = 0.0
                val half = length / 2
                for (k in 0 until half) {
                    val aRe = re[start + k]
                    val aIm = im[start + k]
                    val bRe = re[start + k + half] * curRe - im[start + k + half] * curIm
                    val bIm = re[start + k + half] * curIm + im[start + k + half] * curRe
                    re[start + k] = aRe + bRe
                    im[start + k] = aIm + bIm
                    re[start + k + half] = aRe - bRe
                    im[start + k + half] = aIm - bIm
                    val nextRe = curRe * wRe - curIm * wIm
                    curIm = curRe * wIm + curIm * wRe
                    curRe = nextRe
                }
                start += length
            }
            length = length shl 1
        }
    }
}
