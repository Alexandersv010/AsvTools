package com.alexandersv010.asvtools.feature.texttools.lorem

import kotlin.random.Random

enum class LoremUnit { PARAGRAPHS, SENTENCES, WORDS }

/**
 * Lorem ipsum local y configurable.
 *
 * No usa red ni librerías: una lista fija de palabras latinas y un generador
 * con semilla propia. El texto clásico se puede anteponer si se pide.
 */
object LoremIpsum {

    private const val CLASSIC =
        "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor."

    private val words = listOf(
        "lorem", "ipsum", "dolor", "sit", "amet", "consectetur", "adipiscing", "elit",
        "sed", "do", "eiusmod", "tempor", "incididunt", "ut", "labore", "et", "dolore",
        "magna", "aliqua", "enim", "ad", "minim", "veniam", "quis", "nostrud",
        "exercitation", "ullamco", "laboris", "nisi", "aliquip", "ex", "ea", "commodo",
        "consequat", "duis", "aute", "irure", "in", "reprehenderit", "voluptate",
        "velit", "esse", "cillum", "fugiat", "nulla", "pariatur", "excepteur", "sint",
        "occaecat", "cupidatat", "non", "proident", "sunt", "culpa", "qui", "officia",
        "deserunt", "mollit", "anim", "id", "est", "laborum", "curabitur", "pretium",
        "tincidunt", "lacus", "nulla", "gravida", "orci", "a", "odio", "nullam",
        "varius", "turpis", "commodo", "condimentum", "lobortis", "feugiat", "vivamus",
    )

    fun generate(
        unit: LoremUnit,
        count: Int,
        startClassic: Boolean,
        random: Random = Random.Default,
    ): String {
        val safeCount = count.coerceIn(minFor(unit), maxFor(unit))
        return when (unit) {
            LoremUnit.PARAGRAPHS -> generateParagraphs(safeCount, startClassic, random)
            LoremUnit.SENTENCES -> generateSentences(safeCount, startClassic, random)
            LoremUnit.WORDS -> generateWords(safeCount, startClassic, random)
        }
    }

    fun minFor(unit: LoremUnit): Int = when (unit) {
        LoremUnit.PARAGRAPHS -> 1
        LoremUnit.SENTENCES -> 1
        LoremUnit.WORDS -> 5
    }

    fun maxFor(unit: LoremUnit): Int = when (unit) {
        LoremUnit.PARAGRAPHS -> 8
        LoremUnit.SENTENCES -> 20
        LoremUnit.WORDS -> 200
    }

    private fun generateParagraphs(count: Int, startClassic: Boolean, random: Random): String {
        val paragraphs = mutableListOf<String>()
        if (startClassic) paragraphs += CLASSIC
        while (paragraphs.size < count) {
            paragraphs += List(random.nextInt(3, 7)) { sentence(random) }.joinToString(" ")
        }
        return paragraphs.take(count).joinToString("\n\n")
    }

    private fun generateSentences(count: Int, startClassic: Boolean, random: Random): String {
        val sentences = mutableListOf<String>()
        if (startClassic) sentences += CLASSIC
        while (sentences.size < count) sentences += sentence(random)
        return sentences.take(count).joinToString(" ")
    }

    private fun generateWords(count: Int, startClassic: Boolean, random: Random): String {
        val result = mutableListOf<String>()
        if (startClassic) result += CLASSIC.removeSuffix(".").split(" ")
        while (result.size < count) result += words[random.nextInt(words.size)]
        return result.take(count).joinToString(" ")
    }

    private fun sentence(random: Random): String {
        val length = random.nextInt(8, 19)
        val text = List(length) { words[random.nextInt(words.size)] }.joinToString(" ")
        return text.replaceFirstChar { char -> char.uppercase() } + "."
    }
}
