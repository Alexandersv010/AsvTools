package com.alexandersv010.asvtools.feature.audio.tonegen

import com.alexandersv010.asvtools.feature.calc.parseNumber
import kotlin.math.roundToInt

/** Pestañas del generador. */
enum class ToneTab { TONE, NOISE, SWEEP }

/** Fallo de audio o de foco; la pantalla lo traduce. */
enum class ToneError {
    AUDIO_OPEN_FAILED,
    AUDIO_WRITE_FAILED,
    FOCUS_DENIED,
}

/** Estado visible del generador de tonos, ruido y barrido. */
data class ToneUiState(
    val tab: ToneTab = ToneTab.TONE,
    val frequencyText: String = DEFAULT_FREQUENCY_HZ.toInt().toString(),
    val volume: Float = DEFAULT_VOLUME.toFloat(),
    val noiseKind: NoiseKind = NoiseKind.WHITE,
    val sweepStartText: String = MIN_FREQUENCY_HZ.toInt().toString(),
    val sweepEndText: String = MAX_FREQUENCY_HZ.toInt().toString(),
    val sweepDurationSeconds: Int = 10,
    val sweepLogarithmic: Boolean = true,
    val sweepLoop: Boolean = false,
    val playingMode: ToneMode? = null,
    val sweepCurrentHz: Double? = null,
    val error: ToneError? = null,
    val focusLost: Boolean = false,
) {
    val frequency: Double
        get() = clampFrequency(parseNumber(frequencyText) ?: DEFAULT_FREQUENCY_HZ)

    val volumePercent: Int get() = (volume * 100).roundToInt()

    val sweepConfig: SweepConfig
        get() = SweepConfig(
            startHz = clampFrequency(parseNumber(sweepStartText) ?: MIN_FREQUENCY_HZ),
            endHz = clampFrequency(parseNumber(sweepEndText) ?: MAX_FREQUENCY_HZ),
            durationSeconds = sweepDurationSeconds.toDouble()
                .coerceIn(MIN_SWEEP_SECONDS.toDouble(), MAX_SWEEP_SECONDS.toDouble()),
            logarithmic = sweepLogarithmic,
            loop = sweepLoop,
        )

    val isPlaying: Boolean get() = playingMode != null
}
