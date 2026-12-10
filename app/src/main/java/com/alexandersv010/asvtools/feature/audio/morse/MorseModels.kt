package com.alexandersv010.asvtools.feature.audio.morse

import kotlin.math.roundToInt

/** Cómo se transmite el morse. */
enum class MorseMode { LIGHT, TONE, BOTH }

/** Estado visible de la pantalla de morse. */
data class MorseUiState(
    val text: String = "",
    val mode: MorseMode = MorseMode.BOTH,
    val wpm: Int = DEFAULT_MORSE_WPM,
    val toneHz: Double = DEFAULT_MORSE_TONE_HZ,
    val preview: String = "",
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentChar: Char? = null,
    val stepsDone: Int = 0,
    val stepsTotal: Int = 0,
    val needsCameraPermission: Boolean = false,
    val audioError: Boolean = false,
    val finished: Boolean = false,
    val emptyText: Boolean = false,
) {
    val wpmLabel: Int get() = clampMorseWpm(wpm)

    val toneLabel: Int get() = clampMorseTone(toneHz).roundToInt()
}
