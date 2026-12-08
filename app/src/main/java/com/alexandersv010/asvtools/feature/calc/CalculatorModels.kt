package com.alexandersv010.asvtools.feature.calc

/** Pestañas de la calculadora multiuso. */
enum class CalculatorTab { TIP, PERCENT, RULE_OF_THREE, UNITS, SIZES }

/** Operación de la pestaña de porcentajes. */
enum class PercentMode { PERCENT_OF, WHAT_PERCENT, CHANGE, DISCOUNT, INCREASE }

data class PercentResult(
    val primary: Double,
    val secondary: Double? = null,
    val tax: Double? = null,
)

/**
 * Estado completo de la calculadora.
 *
 * Guarda el texto tal cual lo escribe el usuario y el resultado ya calculado.
 * Los composables no hacen cuentas: solo pintan estos campos.
 */
data class CalculatorUiState(
    val tab: CalculatorTab = CalculatorTab.TIP,
    // Propina y cuenta
    val tipAmount: String = "",
    val tipPercent: String = "10",
    val tipPeople: String = "1",
    val tipRoundUp: Boolean = false,
    val tipResult: TipBreakdown? = null,
    val tipError: CalcError? = null,
    // Porcentajes
    val percentMode: PercentMode = PercentMode.PERCENT_OF,
    val percentA: String = "",
    val percentB: String = "",
    val vatEnabled: Boolean = false,
    val vatRate: String = "21",
    val vatCustom: String = "",
    val percentResult: PercentResult? = null,
    val percentError: CalcError? = null,
    // Regla de tres
    val ruleInverse: Boolean = false,
    val ruleA: String = "",
    val ruleB: String = "",
    val ruleC: String = "",
    val ruleResult: Double? = null,
    val ruleError: CalcError? = null,
    // Unidades
    val unitCategory: UnitCategory = UnitCategory.LENGTH,
    val unitFrom: String = LengthUnit.M.symbol,
    val unitTo: String = LengthUnit.KM.symbol,
    val unitFromText: String = "",
    val unitToText: String = "",
    val unitError: CalcError? = null,
    // Tallas
    val sizeKind: SizeKind = SizeKind.CLOTHING,
    val sizeAudience: SizeAudience = SizeAudience.MEN,
    val sizeUnit: SizeUnit = SizeUnit.EU,
    val sizeValue: String = SizeCharts.values(
        SizeKind.CLOTHING,
        SizeAudience.MEN,
        SizeUnit.EU,
    ).firstOrNull().orEmpty(),
    val sizeMatch: SizeRow? = SizeCharts.find(
        SizeKind.CLOTHING,
        SizeAudience.MEN,
        SizeUnit.EU,
        SizeCharts.values(SizeKind.CLOTHING, SizeAudience.MEN, SizeUnit.EU)
            .firstOrNull().orEmpty(),
    ),
) {
    val unitFromDef: UnitDef get() = unitCategory.unitFor(unitFrom)
    val unitToDef: UnitDef get() = unitCategory.unitFor(unitTo)
    val sizeValues: List<String>
        get() = SizeCharts.values(sizeKind, sizeAudience, sizeUnit)

    /** false si el valor escrito no tiene equivalente en la unidad de origen. */
    val unitValueIsValid: Boolean
        get() = unitFromText.isBlank() || parseNumber(unitFromText) != null
}
