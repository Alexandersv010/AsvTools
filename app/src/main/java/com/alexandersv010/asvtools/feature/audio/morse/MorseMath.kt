package com.alexandersv010.asvtools.feature.audio.morse

import kotlin.math.roundToInt

/**
 * Tabla y tiempos del morse internacional.
 *
 * Lógica pura: no conoce audio ni linterna. La unidad es el punto; la raya
 * dura tres puntos y las pausas son de uno (entre señales), tres (entre
 * letras) y siete (entre palabras). La velocidad se mide en palabras por
 * minuto (ppm) y el punto dura 1.200 / ppm milisegundos.
 */

const val MIN_MORSE_WPM = 5
const val MAX_MORSE_WPM = 25
const val DEFAULT_MORSE_WPM = 12
const val MIN_MORSE_TONE_HZ = 600.0
const val MAX_MORSE_TONE_HZ = 800.0
const val DEFAULT_MORSE_TONE_HZ = 700.0
const val SOS_TEXT = "SOS"

/** Tabla internacional: letras, números y signos habituales. */
val MORSE_TABLE: Map<Char, String> = buildMap {
    put('A', ".-"); put('B', "-..."); put('C', "-.-."); put('D', "-..")
    put('E', "."); put('F', "..-."); put('G', "--."); put('H', "....")
    put('I', ".."); put('J', ".---"); put('K', "-.-"); put('L', ".-..")
    put('M', "--"); put('N', "-."); put('O', "---"); put('P', ".--.")
    put('Q', "--.-"); put('R', ".-."); put('S', "..."); put('T', "-")
    put('U', "..-"); put('V', "...-"); put('W', ".--"); put('X', "-..-")
    put('Y', "-.--"); put('Z', "--..")
    put('0', "-----"); put('1', ".----"); put('2', "..---"); put('3', "...--")
    put('4', "....-"); put('5', "....."); put('6', "-...."); put('7', "--...")
    put('8', "---.."); put('9', "----.")
    put('.', ".-.-.-"); put(',', "--..--"); put('?', "..--.."); put('/', "-..-.")
    put('@', ".--.-."); put('+', ".-.-."); put('=', "-...-")
    put(':', "---..."); put('-', "-....-"); put('\'', ".----.")
    put('"', ".-..-."); put('(', "-.--."); put(')', "-.--.-"); put('&', ".-...")
    put('!', "-.-.--"); put(';', "-.-.-."); put('_', "..--.-"); put('$', "...-..-")
}

/** Símbolo ya resuelto: un carácter y su código. */
data class MorseSymbol(
    val char: Char,
    val code: String,
    val startsWord: Boolean,
)

/** Paso de reproducción: encendido o pausa, con su duración y su carácter. */
data class MorseStep(
    val on: Boolean,
    val millis: Int,
    val charIndex: Int,
)

/** Velocidad dentro de 5–25 ppm. */
fun clampMorseWpm(wpm: Int): Int = wpm.coerceIn(MIN_MORSE_WPM, MAX_MORSE_WPM)

/** Tono de la señal dentro de 600–800 Hz. */
fun clampMorseTone(hz: Double): Double {
    if (!hz.isFinite()) return DEFAULT_MORSE_TONE_HZ
    return hz.coerceIn(MIN_MORSE_TONE_HZ, MAX_MORSE_TONE_HZ)
}

/** Duración del punto en milisegundos para una velocidad dada. */
fun dotMillis(wpm: Int): Int = (1_200.0 / clampMorseWpm(wpm)).roundToInt()

/** Código de un carácter; null si no está en la tabla. */
fun morseFor(char: Char): String? = MORSE_TABLE[char.uppercaseChar()]

/**
 * Convierte el texto en símbolos válidos. Espacios y saltos de línea marcan
 * palabras; los caracteres sin código se ignoran.
 */
fun morseSymbols(text: String): List<MorseSymbol> {
    val symbols = mutableListOf<MorseSymbol>()
    var newWord = true
    for (char in text) {
        if (char.isWhitespace()) {
            newWord = true
            continue
        }
        val code = morseFor(char) ?: continue
        symbols += MorseSymbol(
            char = char.uppercaseChar(),
            code = code,
            startsWord = newWord && symbols.isNotEmpty(),
        )
        newWord = false
    }
    return symbols
}

/** Texto legible: letras separadas por espacio y palabras por «/». */
fun textToMorse(text: String): String {
    val symbols = morseSymbols(text)
    return buildString {
        symbols.forEachIndexed { index, symbol ->
            if (index > 0) append(if (symbol.startsWord) " / " else " ")
            append(symbol.code)
        }
    }
}

/**
 * Pasos completos para reproducir el texto.
 *
 * Cada punto o raya es un paso encendido; las pausas son pasos apagados de
 * uno, tres o siete puntos. El último símbolo no lleva pausa final.
 */
fun morseSteps(text: String, wpm: Int): List<MorseStep> {
    val unit = dotMillis(wpm)
    val symbols = morseSymbols(text)
    val steps = mutableListOf<MorseStep>()
    symbols.forEachIndexed { index, symbol ->
        symbol.code.forEachIndexed { signalIndex, signal ->
            if (signalIndex > 0) {
                steps += MorseStep(on = false, millis = unit, charIndex = index)
            }
            steps += MorseStep(
                on = true,
                millis = if (signal == '-') unit * 3 else unit,
                charIndex = index,
            )
        }
        if (index < symbols.lastIndex) {
            val next = symbols[index + 1]
            val gapUnits = if (next.startsWord) 7 else 3
            steps += MorseStep(on = false, millis = unit * gapUnits, charIndex = index)
        }
    }
    return steps
}

/** Pasos de un SOS: tres puntos, tres rayas y tres puntos. */
fun sosSteps(wpm: Int): List<MorseStep> = morseSteps(SOS_TEXT, wpm)

/** Duración total de una lista de pasos. */
fun morseDurationMillis(steps: List<MorseStep>): Int = steps.sumOf { step -> step.millis }
