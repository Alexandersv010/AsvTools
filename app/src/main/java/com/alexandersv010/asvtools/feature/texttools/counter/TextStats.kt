package com.alexandersv010.asvtools.feature.texttools.counter

data class TextStats(
    val charactersWithSpaces: Int,
    val charactersWithoutSpaces: Int,
    val words: Int,
    val lines: Int,
    val readingSeconds: Int,
)

/** Estadísticas de un texto; se recalculan en cada pulsación. */
object TextStatsCounter {

    fun compute(text: String): TextStats {
        val words = Regex("\\S+").findAll(text).count()
        return TextStats(
            charactersWithSpaces = text.length,
            charactersWithoutSpaces = text.count { !it.isWhitespace() },
            words = words,
            lines = if (text.isEmpty()) 0 else text.lines().size,
            readingSeconds = if (words == 0) 0 else ((words / 200.0) * 60).toInt().coerceAtLeast(1),
        )
    }
}
