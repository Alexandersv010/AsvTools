package com.alexandersv010.asvtools.feature.texttools.converter

import java.text.Normalizer
import java.util.Locale

/** Conversiones de texto disponibles en el conversor. */
enum class TextConversion {
    UPPERCASE,
    LOWERCASE,
    TITLE_CASE,
    SENTENCE_CASE,
    ALTERNATING_CASE,
    REVERSE,
    COLLAPSE_SPACES,
    REMOVE_ACCENTS,
}

/**
 * Conversiones de texto con soporte real de Unicode.
 *
 * Trabajan con puntos de código y con Locale.ROOT para no depender del idioma
 * del móvil ni romper emoji, caracteres compuestos o alfabetos no latinos.
 */
object TextConverter {

    private const val ZWJ = 0x200D

    private val horizontalSpaces = Regex("[\\p{Zs}\\t]+")

    /** Aplica las opciones del panel después de una conversión. */
    fun applyOptions(text: String, stripAccents: Boolean, collapseSpaces: Boolean): String {
        var out = text
        if (stripAccents) out = removeAccents(out)
        if (collapseSpaces) out = this.collapseSpaces(out)
        return out
    }

    fun convert(text: String, conversion: TextConversion): String = when (conversion) {
        TextConversion.UPPERCASE -> uppercase(text)
        TextConversion.LOWERCASE -> lowercase(text)
        TextConversion.TITLE_CASE -> titleCase(text)
        TextConversion.SENTENCE_CASE -> sentenceCase(text)
        TextConversion.ALTERNATING_CASE -> alternatingCase(text)
        TextConversion.REVERSE -> reverse(text)
        TextConversion.COLLAPSE_SPACES -> collapseSpaces(text)
        TextConversion.REMOVE_ACCENTS -> removeAccents(text)
    }

    fun uppercase(text: String): String = text.uppercase(Locale.ROOT)

    fun lowercase(text: String): String = text.lowercase(Locale.ROOT)

    /** Primera letra de cada palabra en mayúscula y el resto en minúscula. */
    fun titleCase(text: String): String {
        val out = StringBuilder(text.length)
        var newWord = true
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            if (isCombiningMark(cp)) {
                out.appendCodePoint(cp)
                continue
            }
            if (Character.isLetterOrDigit(cp)) {
                val piece = String(Character.toChars(cp))
                if (newWord) {
                    out.append(piece.uppercase(Locale.ROOT))
                    newWord = false
                } else {
                    out.append(piece.lowercase(Locale.ROOT))
                }
            } else {
                out.appendCodePoint(cp)
                newWord = true
            }
        }
        return out.toString()
    }

    /**
     * Primera letra de cada frase en mayúscula y el resto en minúscula.
     *
     * Una frase termina con . ! ? … o un salto de línea. Los signos de apertura
     * (¿ ¡ « " ...) no se comen la mayúscula de la palabra que abren.
     */
    fun sentenceCase(text: String): String {
        val out = StringBuilder(text.length)
        var startOfSentence = true
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            if (isCombiningMark(cp)) {
                out.appendCodePoint(cp)
                continue
            }
            when {
                cp == '\n'.code || cp == '\r'.code || isSentenceEnd(cp) -> {
                    out.appendCodePoint(cp)
                    startOfSentence = true
                }

                Character.isLetter(cp) -> {
                    val piece = String(Character.toChars(cp))
                    out.append(
                        if (startOfSentence) {
                            piece.uppercase(Locale.ROOT)
                        } else {
                            piece.lowercase(Locale.ROOT)
                        },
                    )
                    startOfSentence = false
                }

                Character.isDigit(cp) -> {
                    out.appendCodePoint(cp)
                    startOfSentence = false
                }

                else -> out.appendCodePoint(cp)
            }
        }
        return out.toString()
    }

    /** Alterna minúscula y mayúscula letra a letra: hOlA mUnDo. */
    fun alternatingCase(text: String): String {
        val out = StringBuilder(text.length)
        var upper = false
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            val piece = String(Character.toChars(cp))
            val asUpper = piece.uppercase(Locale.ROOT)
            val asLower = piece.lowercase(Locale.ROOT)
            when {
                isCombiningMark(cp) || asUpper == asLower -> out.append(piece)
                upper -> {
                    out.append(asUpper)
                    upper = false
                }

                else -> {
                    out.append(asLower)
                    upper = true
                }
            }
        }
        return out.toString()
    }

    /**
     * Invierte el texto por puntos de código y por grupos visibles.
     *
     * Mantiene juntos los emoji con modificadores, las banderas de dos letras
     * regionales, las secuencias con ZWJ (familias) y las marcas combinantes.
     */
    fun reverse(text: String): String {
        val clusters = ArrayList<String>(text.length)
        val current = StringBuilder()
        var joinNext = false
        var regionalCount = 0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            val regional = isRegionalIndicator(cp)
            val attaches = current.isNotEmpty() && (
                joinNext ||
                    cp == ZWJ ||
                    isCombiningMark(cp) ||
                    isVariationSelector(cp) ||
                    isEmojiModifier(cp) ||
                    (regional && regionalCount == 1)
                )
            if (!attaches && current.isNotEmpty()) {
                clusters.add(current.toString())
                current.setLength(0)
                regionalCount = 0
            }
            current.appendCodePoint(cp)
            joinNext = cp == ZWJ
            if (regional) {
                regionalCount += 1
            } else if (cp != ZWJ && !isCombiningMark(cp)) {
                regionalCount = 0
            }
        }
        if (current.isNotEmpty()) clusters.add(current.toString())
        clusters.reverse()
        return clusters.joinToString(separator = "")
    }

    /** Quita espacios duplicados, tabuladores y espacios de los extremos. */
    fun collapseSpaces(text: String): String {
        if (text.isEmpty()) return ""
        val lines = text.lines().map { line -> line.replace(horizontalSpaces, " ").trim() }
        val first = lines.indexOfFirst { it.isNotEmpty() }
        if (first == -1) return ""
        val last = lines.indexOfLast { it.isNotEmpty() }
        return lines.subList(first, last + 1).joinToString(separator = "\n")
    }

    /** Quita tildes y diéresis (á, é, í, ó, ú, ü, ñ, ç) sin tocar el resto. */
    fun removeAccents(text: String): String {
        if (text.isEmpty()) return ""
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val out = StringBuilder(decomposed.length)
        var i = 0
        while (i < decomposed.length) {
            val cp = decomposed.codePointAt(i)
            i += Character.charCount(cp)
            if (!isCombiningMark(cp)) {
                out.appendCodePoint(cp)
            }
        }
        return Normalizer.normalize(out.toString(), Normalizer.Form.NFC)
    }

    private fun isSentenceEnd(cp: Int): Boolean = when (cp) {
        '.'.code, '!'.code, '?'.code, 0x2026, 0x3002, 0xFF01, 0xFF1F -> true
        else -> false
    }

    private fun isCombiningMark(cp: Int): Boolean = when (Character.getType(cp)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt(),
        -> true

        else -> false
    }

    private fun isVariationSelector(cp: Int): Boolean =
        cp in 0xFE00..0xFE0F || cp in 0xE0100..0xE01EF

    private fun isEmojiModifier(cp: Int): Boolean = cp in 0x1F3FB..0x1F3FF

    private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF
}
