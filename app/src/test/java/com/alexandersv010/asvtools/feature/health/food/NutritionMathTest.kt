package com.alexandersv010.asvtools.feature.health.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cuentas de alimentación: IMC, metabolismo, macros y totales. */
class NutritionMathTest {

    private val profile = BodyProfile(
        pesoKg = 75.0,
        alturaCm = 175.0,
        edad = 30,
        sexo = Sex.MALE,
        actividad = ActivityLevel.MODERATE,
        objetivo = MacroGoal.MAINTAIN,
    )

    @Test
    fun `el imc divide el peso entre la altura al cuadrado`() {
        assertEquals(22.857, NutritionMath.imc(70.0, 175.0), 0.001)
        assertEquals(0.0, NutritionMath.imc(0.0, 175.0), 0.0)
    }

    @Test
    fun `el imc se valora por tramos`() {
        assertEquals(ImcLevel.LOW, NutritionMath.imcLevel(17.5))
        assertEquals(ImcLevel.NORMAL, NutritionMath.imcLevel(22.9))
        assertEquals(ImcLevel.OVERWEIGHT, NutritionMath.imcLevel(27.0))
        assertEquals(ImcLevel.OBESE, NutritionMath.imcLevel(31.5))
        assertNull(NutritionMath.imcLevel(0.0))
    }

    @Test
    fun `mifflin st jeor usa mas cinco para hombre`() {
        assertEquals(1699, NutritionMath.bmr(profile))
    }

    @Test
    fun `mifflin st jeor resta ciento sesenta y uno para mujer`() {
        assertEquals(1533, NutritionMath.bmr(profile.copy(sexo = Sex.FEMALE)))
    }

    @Test
    fun `el gasto total aplica el factor de actividad`() {
        assertEquals(2633, NutritionMath.tdee(profile))
        assertEquals(2039, NutritionMath.tdee(profile.copy(actividad = ActivityLevel.SEDENTARY)))
    }

    @Test
    fun `perder grasa quita cuatrocientas y ganar suma trescientas`() {
        assertEquals(2_633, NutritionMath.goalCalories(2_633, MacroGoal.MAINTAIN))
        assertEquals(2_233, NutritionMath.goalCalories(2_633, MacroGoal.LOSE))
        assertEquals(2_933, NutritionMath.goalCalories(2_633, MacroGoal.GAIN))
    }

    @Test
    fun `el objetivo no baja de mil doscientas calorias`() {
        assertEquals(1_200, NutritionMath.goalCalories(1_400, MacroGoal.LOSE))
    }

    @Test
    fun `el reparto de macros cuadra con las calorias`() {
        val split = NutritionMath.macros(2_200, MacroGoal.MAINTAIN)

        assertEquals(165, split.proteinasG)
        assertEquals(73, split.grasasG)
        assertEquals(220, split.carbohidratosG)
    }

    @Test
    fun `perder grasa sube la proteina`() {
        val split = NutritionMath.macros(2_000, MacroGoal.LOSE)

        assertEquals(175, split.proteinasG)
        assertEquals(56, split.grasasG)
        assertEquals(200, split.carbohidratosG)
    }

    @Test
    fun `los totales suman calorias y macros`() {
        val totals = NutritionMath.totals(
            listOf(
                entry(1, MealSlot.BREAKFAST, 300, 20.0, 10.0, 30.0),
                entry(1, MealSlot.LUNCH, 500, 30.0, 20.0, 40.0),
            ),
        )

        assertEquals(800, totals.calorias)
        assertEquals(50.0, totals.proteinas, 0.001)
        assertEquals(30.0, totals.grasas, 0.001)
        assertEquals(70.0, totals.carbohidratos, 0.001)
    }

    @Test
    fun `los totales por dia separan las fechas`() {
        val byDay = NutritionMath.totalsByDay(
            listOf(
                entry(1, MealSlot.LUNCH, 500, 0.0, 0.0, 0.0),
                entry(2, MealSlot.LUNCH, 700, 0.0, 0.0, 0.0),
                entry(2, MealSlot.DINNER, 300, 0.0, 0.0, 0.0),
            ),
        )

        assertEquals(500, byDay[1]?.calorias)
        assertEquals(1_000, byDay[2]?.calorias)
    }

    @Test
    fun `la lista de la compra quita repetidos y vacios`() {
        val names = NutritionMath.shoppingNames(
            listOf(
                planned(1, "Pollo"),
                planned(1, "pollo "),
                planned(2, "Arroz"),
                planned(2, " "),
            ),
        )

        assertEquals(listOf("Pollo", "Arroz"), names)
    }

    @Test
    fun `los macros por racion dividen entre las raciones`() {
        val totals = NutritionTotals(calorias = 2_400, proteinas = 120.0, grasas = 80.0, carbohidratos = 240.0)
        val serving = NutritionMath.perServing(totals, 4)

        assertEquals(600, serving.calorias)
        assertEquals(30.0, serving.proteinas, 0.001)
        assertEquals(60.0, serving.carbohidratos, 0.001)
        assertEquals(2_400, NutritionMath.perServing(totals, 0).calorias)
    }

    @Test
    fun `un producto se convierte en comida segun los gramos`() {
        val product = FoodProduct("8412345678905", "Yogur", 100, 10.0, 3.0, 12.0)
        val entry = NutritionMath.entryFromProduct(product, 150.0, MealSlot.SNACK, 5)

        assertEquals(150, entry.calorias)
        assertEquals(15.0, entry.proteinas, 0.001)
        assertEquals("150 g", entry.cantidad)
        assertEquals(MealSlot.SNACK, entry.comida)
    }

    @Test
    fun `los gramos se escriben con coma y sin ceros de mas`() {
        assertEquals("30", NutritionMath.formatGrams(30.0))
        assertEquals("30,5", NutritionMath.formatGrams(30.46))
        assertTrue(NutritionMath.formatGrams(0.04).startsWith("0"))
    }

    private fun entry(
        fecha: Long,
        slot: MealSlot,
        kcal: Int,
        prot: Double,
        fat: Double,
        carbs: Double,
    ) = FoodEntry(
        fecha = fecha,
        comida = slot,
        nombre = "Comida",
        cantidad = "1",
        calorias = kcal,
        proteinas = prot,
        grasas = fat,
        carbohidratos = carbs,
    )

    private fun planned(fecha: Long, nombre: String) = PlannedMeal(
        id = fecha,
        fecha = fecha,
        comida = MealSlot.LUNCH,
        nombre = nombre,
        calorias = 0,
    )
}
