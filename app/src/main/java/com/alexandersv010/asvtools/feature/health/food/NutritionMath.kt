package com.alexandersv010.asvtools.feature.health.food

import kotlin.math.roundToInt

/** Valoración del IMC. */
enum class ImcLevel { LOW, NORMAL, OVERWEIGHT, OBESE }

/**
 * Cuentas de alimentación.
 *
 * IMC, metabolismo basal (Mifflin-St Jeor), gasto total, reparto de macros,
 * totales del diario, lista de la compra y macros por ración. Todo local y sin
 * tablas de alimentos: los datos los pone el usuario.
 */
object NutritionMath {

    const val MIN_CALORIES = 1_200

    /** IMC = peso / altura². */
    fun imc(pesoKg: Double, alturaCm: Double): Double {
        if (pesoKg <= 0 || alturaCm <= 0) return 0.0
        val meters = alturaCm / 100.0
        return pesoKg / (meters * meters)
    }

    /** Valoración orientativa del IMC. */
    fun imcLevel(imc: Double): ImcLevel? = when {
        imc <= 0 -> null
        imc < 18.5 -> ImcLevel.LOW
        imc < 25 -> ImcLevel.NORMAL
        imc < 30 -> ImcLevel.OVERWEIGHT
        else -> ImcLevel.OBESE
    }

    /** Metabolismo basal con Mifflin-St Jeor, en kcal. */
    fun bmr(profile: BodyProfile): Int {
        if (profile.pesoKg <= 0 || profile.alturaCm <= 0 || profile.edad <= 0) return 0
        val base = 10 * profile.pesoKg + 6.25 * profile.alturaCm - 5 * profile.edad
        val sexTerm = if (profile.sexo == Sex.MALE) 5 else -161
        return (base + sexTerm).roundToInt()
    }

    /** Gasto total: basal por el factor de actividad. */
    fun tdee(profile: BodyProfile): Int =
        (bmr(profile) * profile.actividad.factor).roundToInt()

    /** Calorías del objetivo: mantener, perder 400 o ganar 300, sin bajar de 1200. */
    fun goalCalories(profile: BodyProfile): Int =
        goalCalories(tdee(profile), profile.objetivo)

    fun goalCalories(tdee: Int, goal: MacroGoal): Int = when (goal) {
        MacroGoal.MAINTAIN -> tdee
        MacroGoal.LOSE -> (tdee - 400).coerceAtLeast(MIN_CALORIES)
        MacroGoal.GAIN -> tdee + 300
    }.coerceAtLeast(0)

    /** Reparto de macros en gramos según el objetivo. */
    fun macros(calorias: Int, goal: MacroGoal): MacroSplit {
        val kcal = calorias.coerceAtLeast(0)
        val (proteinPercent, fatPercent) = when (goal) {
            MacroGoal.MAINTAIN -> 30 to 30
            MacroGoal.LOSE -> 35 to 25
            MacroGoal.GAIN -> 30 to 25
        }
        val carbsPercent = 100 - proteinPercent - fatPercent
        return MacroSplit(
            calorias = kcal,
            proteinasG = (kcal * proteinPercent / 100.0 / 4).roundToInt(),
            grasasG = (kcal * fatPercent / 100.0 / 9).roundToInt(),
            carbohidratosG = (kcal * carbsPercent / 100.0 / 4).roundToInt(),
        )
    }

    /** Totales de una lista de comidas. */
    fun totals(entries: List<FoodEntry>): NutritionTotals = NutritionTotals(
        calorias = entries.sumOf { entry -> entry.calorias },
        proteinas = entries.sumOf { entry -> entry.proteinas },
        grasas = entries.sumOf { entry -> entry.grasas },
        carbohidratos = entries.sumOf { entry -> entry.carbohidratos },
    )

    /** Totales por día, sin los días vacíos. */
    fun totalsByDay(entries: List<FoodEntry>): Map<Long, NutritionTotals> =
        entries.groupBy { entry -> entry.fecha }
            .mapValues { (_, dayEntries) -> totals(dayEntries) }

    /** Media de calorías de los últimos [days] días con datos; 0 si no hay. */
    fun dailyAverage(entries: List<FoodEntry>, days: Int = 7): Int {
        if (days <= 0) return 0
        val byDay = totalsByDay(entries)
        if (byDay.isEmpty()) return 0
        val window = byDay.entries.sortedByDescending { (fecha, _) -> fecha }.take(days)
        return (window.sumOf { (_, totals) -> totals.calorias } / window.size)
    }

    /**
     * Lista de la compra a partir del plan: un nombre por comida planificada,
     * sin repetir y sin vacíos.
     */
    fun shoppingNames(plan: List<PlannedMeal>): List<String> = plan
        .map { meal -> meal.nombre.trim() }
        .filter { name -> name.isNotEmpty() }
        .distinctBy { name -> name.lowercase() }

    /** Totales de los ingredientes de una receta. */
    fun recipeTotals(items: List<RecipeIngredient>): NutritionTotals = NutritionTotals(
        calorias = items.sumOf { item -> item.calorias },
        proteinas = items.sumOf { item -> item.proteinas },
        grasas = items.sumOf { item -> item.grasas },
        carbohidratos = items.sumOf { item -> item.carbohidratos },
    )

    /** Totales por ración; nunca divide por cero. */
    fun perServing(totals: NutritionTotals, raciones: Int): NutritionTotals {
        val divisor = raciones.coerceAtLeast(1).toDouble()
        return NutritionTotals(
            calorias = (totals.calorias / divisor).roundToInt(),
            proteinas = totals.proteinas / divisor,
            grasas = totals.grasas / divisor,
            carbohidratos = totals.carbohidratos / divisor,
        )
    }

    /** Comida del diario a partir de un producto y los gramos. */
    fun entryFromProduct(
        product: FoodProduct,
        grams: Double,
        slot: MealSlot,
        fecha: Long,
    ): FoodEntry {
        val portion = (grams.coerceAtLeast(0.0)) / 100.0
        return FoodEntry(
            fecha = fecha,
            comida = slot,
            nombre = product.nombre,
            cantidad = "${grams.roundToInt()} g",
            calorias = (product.calorias * portion).roundToInt(),
            proteinas = product.proteinas * portion,
            grasas = product.grasas * portion,
            carbohidratos = product.carbohidratos * portion,
        )
    }

    /** Texto con gramos y sin ceros de más. */
    fun formatGrams(value: Double): String {
        val rounded = (value * 10).roundToInt() / 10.0
        return if (rounded == rounded.toInt().toDouble()) {
            rounded.toInt().toString()
        } else {
            rounded.toString().replace('.', ',')
        }
    }
}
