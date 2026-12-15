package com.alexandersv010.asvtools.feature.printers

import com.alexandersv010.asvtools.feature.printers.cost.PrintCostDraft
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostField
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostInput
import com.alexandersv010.asvtools.feature.printers.cost.PrintCostMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del cálculo de coste de impresión y de la validación del formulario. */
class PrintCostMathTest {

    private val input = PrintCostInput(
        grams = 100.0,
        pricePerKg = 25.0,
        hours = 10.0,
        averageWatts = 100.0,
        pricePerKwh = 0.20,
        machineCostPerHour = 0.30,
        marginPercent = 30.0,
        units = 2,
    )

    @Test
    fun `calcula material, luz, maquina, total, margen y precio por pieza`() {
        val result = PrintCostMath.calculate(input)

        assertEquals(2.5, result.materialCost, 1e-9)
        assertEquals(0.2, result.energyCost, 1e-9)
        assertEquals(3.0, result.machineCost, 1e-9)
        assertEquals(5.7, result.totalCost, 1e-9)
        assertEquals(7.41, result.salePriceWithMargin, 1e-9)
        assertEquals(2.85, result.costPerUnit, 1e-9)
        assertEquals(3.705, result.pricePerUnit, 1e-9)
        assertEquals(1.71, result.profitTotal, 1e-9)
    }

    @Test
    fun `sin margen ni maquina el total es solo material y luz`() {
        val result = PrintCostMath.calculate(
            input.copy(
                marginPercent = 0.0,
                machineCostPerHour = 0.0,
                units = 1,
            ),
        )

        assertEquals(2.7, result.totalCost, 1e-9)
        assertEquals(2.7, result.salePriceWithMargin, 1e-9)
        assertEquals(2.7, result.pricePerUnit, 1e-9)
        assertEquals(0.0, result.profitTotal, 1e-9)
    }

    @Test
    fun `evalua un formulario valido con coma decimal`() {
        val evaluation = PrintCostMath.evaluate(
            PrintCostDraft(
                grams = "100",
                pricePerKg = "25,5",
                hours = "10",
                watts = "100",
                pricePerKwh = "0,20",
                machineCostPerHour = "0,30",
                marginPercent = "30",
                units = "2",
            ),
        )

        assertTrue(evaluation.invalid.isEmpty())
        assertNotNull(evaluation.input)
        assertNotNull(evaluation.result)
        assertEquals(25.5, evaluation.input!!.pricePerKg, 1e-9)
        assertEquals(0.20, evaluation.input!!.pricePerKwh, 1e-9)
        assertEquals(2, evaluation.input!!.units)
    }

    @Test
    fun `rechaza negativos, textos y unidades menores que uno`() {
        val evaluation = PrintCostMath.evaluate(
            PrintCostDraft(
                grams = "-5",
                pricePerKg = "veinticinco",
                hours = "",
                watts = "-1",
                pricePerKwh = "",
                machineCostPerHour = "abc",
                marginPercent = "-3",
                units = "0",
            ),
        )

        assertEquals(
            setOf(
                PrintCostField.GRAMS,
                PrintCostField.PRICE_PER_KG,
                PrintCostField.HOURS,
                PrintCostField.WATTS,
                PrintCostField.PRICE_PER_KWH,
                PrintCostField.MACHINE_COST,
                PrintCostField.MARGIN,
                PrintCostField.UNITS,
            ),
            evaluation.invalid,
        )
        assertNull(evaluation.input)
        assertNull(evaluation.result)
    }

    @Test
    fun `rechaza unidades decimales o no enteras`() {
        val draft = PrintCostDraft(
            grams = "10",
            pricePerKg = "20",
            hours = "1",
            watts = "50",
            pricePerKwh = "0.2",
            machineCostPerHour = "0.1",
            marginPercent = "10",
            units = "1.5",
        )

        val evaluation = PrintCostMath.evaluate(draft)

        assertEquals(setOf(PrintCostField.UNITS), evaluation.invalid)
        assertNull(evaluation.result)
    }

    @Test
    fun `permite ceros en los campos numericos`() {
        val evaluation = PrintCostMath.evaluate(
            PrintCostDraft(
                grams = "0",
                pricePerKg = "0",
                hours = "0",
                watts = "0",
                pricePerKwh = "0",
                machineCostPerHour = "0",
                marginPercent = "0",
                units = "1",
            ),
        )

        assertTrue(evaluation.invalid.isEmpty())
        assertEquals(0.0, evaluation.result!!.totalCost, 1e-9)
    }

    @Test
    fun `formatea los numeros de entrada sin ceros sobrantes`() {
        assertEquals("25", PrintCostMath.formatInput(25.0))
        assertEquals("0.2", PrintCostMath.formatInput(0.20))
        assertEquals("1.75", PrintCostMath.formatInput(1.75))
        assertEquals("0", PrintCostMath.formatInput(0.0))
        assertEquals("100", PrintCostMath.formatInput(100.0))
        assertEquals("", PrintCostMath.formatInput(Double.NaN))
    }
}
