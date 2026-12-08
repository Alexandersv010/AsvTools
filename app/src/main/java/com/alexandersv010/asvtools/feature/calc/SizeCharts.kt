package com.alexandersv010.asvtools.feature.calc

import kotlin.math.abs

/**
 * Tablas de tallas con equivalencias publicadas.
 *
 * Cada fila es una talla real: si una combinación no aparece en la tabla se
 * devuelve null y la pantalla lo dice, en vez de inventar un número.
 */

enum class SizeKind { CLOTHING, SHOES }

enum class SizeAudience { MEN, WOMEN, CHILD }

enum class SizeUnit { EU, US, UK, CM }

data class SizeRow(
    val eu: String,
    val us: String?,
    val uk: String?,
    val cm: Double,
) {
    fun value(unit: SizeUnit): String? = when (unit) {
        SizeUnit.EU -> eu
        SizeUnit.US -> us
        SizeUnit.UK -> uk
        SizeUnit.CM -> formatNumber(cm, 1)
    }
}

object SizeCharts {

    private val clothingMen = listOf(
        SizeRow("44", "34", "34", 88.0),
        SizeRow("46", "36", "36", 92.0),
        SizeRow("48", "38", "38", 96.0),
        SizeRow("50", "40", "40", 100.0),
        SizeRow("52", "42", "42", 104.0),
        SizeRow("54", "44", "44", 108.0),
        SizeRow("56", "46", "46", 112.0),
    )

    private val clothingWomen = listOf(
        SizeRow("34", "2", "6", 80.0),
        SizeRow("36", "4", "8", 84.0),
        SizeRow("38", "6", "10", 88.0),
        SizeRow("40", "8", "12", 92.0),
        SizeRow("42", "10", "14", 96.0),
        SizeRow("44", "12", "16", 100.0),
        SizeRow("46", "14", "18", 104.0),
    )

    private val clothingChildren = listOf(
        SizeRow("92", "2T", "2-3", 92.0),
        SizeRow("98", "3T", "3-4", 98.0),
        SizeRow("104", "4T", "4-5", 104.0),
        SizeRow("110", "5", "5-6", 110.0),
        SizeRow("116", "6", "6-7", 116.0),
        SizeRow("122", "7", "7-8", 122.0),
        SizeRow("128", "8", "8-9", 128.0),
        SizeRow("134", "9", "9-10", 134.0),
        SizeRow("140", "10", "10-11", 140.0),
        SizeRow("146", "11", "11-12", 146.0),
        SizeRow("152", "12", "12-13", 152.0),
    )

    private val shoesMen = listOf(
        SizeRow("39", "6.5", "6", 24.5),
        SizeRow("40", "7.5", "6.5", 25.0),
        SizeRow("41", "8", "7.5", 25.5),
        SizeRow("42", "8.5", "8", 26.5),
        SizeRow("43", "9.5", "9", 27.0),
        SizeRow("44", "10.5", "9.5", 27.5),
        SizeRow("45", "11.5", "10.5", 28.5),
        SizeRow("46", "12", "11.5", 29.0),
    )

    private val shoesWomen = listOf(
        SizeRow("35", "5", "2.5", 22.5),
        SizeRow("36", "6", "3.5", 23.0),
        SizeRow("37", "6.5", "4", 23.5),
        SizeRow("38", "7.5", "5", 24.5),
        SizeRow("39", "8", "5.5", 25.0),
        SizeRow("40", "9", "6.5", 25.5),
        SizeRow("41", "10", "7.5", 26.0),
        SizeRow("42", "10.5", "8", 26.5),
    )

    private val shoesChildren = listOf(
        SizeRow("20", "4.5", "3.5", 12.0),
        SizeRow("21", "5.5", "4.5", 12.5),
        SizeRow("22", "6", "5", 13.5),
        SizeRow("23", "7", "6", 14.0),
        SizeRow("24", "7.5", "6.5", 15.0),
        SizeRow("25", "8", "7", 15.5),
        SizeRow("26", "9.5", "8.5", 16.5),
        SizeRow("27", "10", "9", 17.0),
        SizeRow("28", "11", "10", 17.5),
        SizeRow("29", "11.5", "10.5", 18.0),
        SizeRow("30", "12.5", "11.5", 18.5),
    )

    fun rows(kind: SizeKind, audience: SizeAudience): List<SizeRow> = when (kind) {
        SizeKind.CLOTHING -> when (audience) {
            SizeAudience.MEN -> clothingMen
            SizeAudience.WOMEN -> clothingWomen
            SizeAudience.CHILD -> clothingChildren
        }
        SizeKind.SHOES -> when (audience) {
            SizeAudience.MEN -> shoesMen
            SizeAudience.WOMEN -> shoesWomen
            SizeAudience.CHILD -> shoesChildren
        }
    }

    /** Valores disponibles de una unidad, en el orden de la tabla. */
    fun values(kind: SizeKind, audience: SizeAudience, unit: SizeUnit): List<String> =
        rows(kind, audience).mapNotNull { row -> row.value(unit) }.distinct()

    /** Fila que corresponde al valor escrito, o null si no existe. */
    fun find(
        kind: SizeKind,
        audience: SizeAudience,
        unit: SizeUnit,
        value: String,
    ): SizeRow? {
        val needle = value.trim()
        if (needle.isEmpty()) return null
        val table = rows(kind, audience)
        if (unit == SizeUnit.CM) {
            val target = parseNumber(needle) ?: return null
            return table.firstOrNull { row -> abs(row.cm - target) < 0.05 }
        }
        return table.firstOrNull { row ->
            row.value(unit)?.equals(needle, ignoreCase = true) == true
        }
    }

    /** Unidades que tienen equivalencia en esta fila. */
    fun missingUnits(row: SizeRow): List<SizeUnit> = SizeUnit.entries.filter { unit ->
        row.value(unit) == null
    }
}
