package com.alexandersv010.asvtools.feature.printers.cost

/** Datos de entrada del cálculo de coste de una impresión. */
data class PrintCostInput(
    val grams: Double,
    val pricePerKg: Double,
    val hours: Double,
    val averageWatts: Double,
    val pricePerKwh: Double,
    val machineCostPerHour: Double,
    val marginPercent: Double,
    val units: Int,
)

/** Resultado del cálculo, en euros. */
data class PrintCostResult(
    val materialCost: Double,
    val energyCost: Double,
    val machineCost: Double,
    val totalCost: Double,
    val salePriceWithMargin: Double,
    val costPerUnit: Double,
    val pricePerUnit: Double,
    val profitTotal: Double,
)

/** Cálculo guardado en Room con sus datos de entrada y el resultado. */
data class PrintCostEstimate(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val input: PrintCostInput,
    val result: PrintCostResult,
)

enum class PrintCostField {
    GRAMS,
    PRICE_PER_KG,
    HOURS,
    WATTS,
    PRICE_PER_KWH,
    MACHINE_COST,
    MARGIN,
    UNITS,
}

/** Textos del formulario tal y como se escriben. */
data class PrintCostDraft(
    val grams: String = "",
    val pricePerKg: String = "",
    val hours: String = "",
    val watts: String = "",
    val pricePerKwh: String = "",
    val machineCostPerHour: String = "",
    val marginPercent: String = "",
    val units: String = "",
)

data class PrintCostEvaluation(
    val invalid: Set<PrintCostField>,
    val input: PrintCostInput?,
    val result: PrintCostResult?,
)

/** Cálculo puro del coste de impresión y su validación. */
object PrintCostMath {

    fun calculate(input: PrintCostInput): PrintCostResult {
        val material = input.grams / 1000.0 * input.pricePerKg
        val energy = input.hours * input.averageWatts / 1000.0 * input.pricePerKwh
        val machine = input.hours * input.machineCostPerHour
        val total = material + energy + machine
        val saleTotal = total * (1.0 + input.marginPercent / 100.0)
        val safeUnits = input.units.coerceAtLeast(1)
        return PrintCostResult(
            materialCost = material,
            energyCost = energy,
            machineCost = machine,
            totalCost = total,
            salePriceWithMargin = saleTotal,
            costPerUnit = total / safeUnits,
            pricePerUnit = saleTotal / safeUnits,
            profitTotal = saleTotal - total,
        )
    }

    fun evaluate(draft: PrintCostDraft): PrintCostEvaluation {
        val invalid = mutableSetOf<PrintCostField>()
        val grams = parseNonNegative(draft.grams) ?: run { invalid += PrintCostField.GRAMS; 0.0 }
        val pricePerKg = parseNonNegative(draft.pricePerKg)
            ?: run { invalid += PrintCostField.PRICE_PER_KG; 0.0 }
        val hours = parseNonNegative(draft.hours) ?: run { invalid += PrintCostField.HOURS; 0.0 }
        val watts = parseNonNegative(draft.watts) ?: run { invalid += PrintCostField.WATTS; 0.0 }
        val pricePerKwh = parseNonNegative(draft.pricePerKwh)
            ?: run { invalid += PrintCostField.PRICE_PER_KWH; 0.0 }
        val machine = parseNonNegative(draft.machineCostPerHour)
            ?: run { invalid += PrintCostField.MACHINE_COST; 0.0 }
        val margin = parseNonNegative(draft.marginPercent)
            ?: run { invalid += PrintCostField.MARGIN; 0.0 }
        val units = draft.units.trim().toIntOrNull()?.takeIf { it >= 1 }
            ?: run { invalid += PrintCostField.UNITS; 1 }

        if (invalid.isNotEmpty()) {
            return PrintCostEvaluation(invalid = invalid, input = null, result = null)
        }
        val input = PrintCostInput(
            grams = grams,
            pricePerKg = pricePerKg,
            hours = hours,
            averageWatts = watts,
            pricePerKwh = pricePerKwh,
            machineCostPerHour = machine,
            marginPercent = margin,
            units = units,
        )
        return PrintCostEvaluation(
            invalid = emptySet(),
            input = input,
            result = calculate(input),
        )
    }

    /** Número sin ceros sobrantes para rellenar un campo. */
    fun formatInput(value: Double): String {
        if (!value.isFinite()) return ""
        val text = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        return if (text == "-0") "0" else text
    }

    private fun parseNonNegative(text: String): Double? {
        val clean = text.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        val value = clean.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value < 0.0) return null
        return value
    }
}
