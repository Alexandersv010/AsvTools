package com.alexandersv010.asvtools.feature.health.food

/** Comida del día. El token no depende del texto visible. */
enum class MealSlot(val token: String) {
    BREAKFAST("DESAYUNO"),
    LUNCH("COMIDA"),
    DINNER("CENA"),
    SNACK("TENTEMPIE"),
    ;

    companion object {
        fun fromToken(token: String?): MealSlot =
            entries.firstOrNull { slot -> slot.token == token } ?: BREAKFAST
    }
}

/** Sexo para el metabolismo basal; solo cambia el término de la fórmula. */
enum class Sex(val token: String) {
    MALE("HOMBRE"),
    FEMALE("MUJER"),
    ;

    companion object {
        fun fromToken(token: String?): Sex =
            entries.firstOrNull { sex -> sex.token == token } ?: MALE
    }
}

/** Factor de actividad del gasto total. */
enum class ActivityLevel(val token: String, val factor: Double) {
    SEDENTARY("SEDENTARIO", 1.2),
    LIGHT("LIGERO", 1.375),
    MODERATE("MODERADO", 1.55),
    HIGH("ALTO", 1.725),
    VERY_HIGH("MUY_ALTO", 1.9),
    ;

    companion object {
        fun fromToken(token: String?): ActivityLevel =
            entries.firstOrNull { level -> level.token == token } ?: MODERATE
    }
}

/** Objetivo del reparto de macros. */
enum class MacroGoal(val token: String) {
    MAINTAIN("MANTENER"),
    LOSE("PERDER"),
    GAIN("GANAR"),
    ;

    companion object {
        fun fromToken(token: String?): MacroGoal =
            entries.firstOrNull { goal -> goal.token == token } ?: MAINTAIN
    }
}

/** Una comida del diario. */
data class FoodEntry(
    val id: Long = 0L,
    val fecha: Long,
    val comida: MealSlot,
    val nombre: String,
    val cantidad: String,
    val calorias: Int,
    val proteinas: Double,
    val grasas: Double,
    val carbohidratos: Double,
)

/** Producto de código de barras, con macros por 100 g. */
data class FoodProduct(
    val barcode: String,
    val nombre: String,
    val calorias: Int,
    val proteinas: Double,
    val grasas: Double,
    val carbohidratos: Double,
)

/** Agua de un día. */
data class WaterDay(
    val fecha: Long,
    val vasos: Int,
    val ml: Int,
)

/** Comida planificada. */
data class PlannedMeal(
    val id: Long,
    val fecha: Long,
    val comida: MealSlot,
    val nombre: String,
    val calorias: Int,
)

/** Elemento de la lista de la compra. */
data class ShoppingItem(
    val id: Long,
    val nombre: String,
    val marcado: Boolean,
)

/** Ingrediente de una receta, con los macros del total del ingrediente. */
data class RecipeIngredient(
    val nombre: String,
    val cantidad: String,
    val calorias: Int,
    val proteinas: Double,
    val grasas: Double,
    val carbohidratos: Double,
)

/** Receta con sus ingredientes. */
data class Recipe(
    val id: Long,
    val nombre: String,
    val pasos: String,
    val favorita: Boolean,
    val raciones: Int,
    val items: List<RecipeIngredient>,
)

/** Ayuno registrado. */
data class FastingSession(
    val id: Long,
    val inicio: Long,
    val fin: Long?,
    val horasObjetivo: Int,
    val completado: Boolean,
)

/** Perfil guardado para los cálculos. */
data class BodyProfile(
    val pesoKg: Double = 75.0,
    val alturaCm: Double = 175.0,
    val edad: Int = 30,
    val sexo: Sex = Sex.MALE,
    val actividad: ActivityLevel = ActivityLevel.MODERATE,
    val objetivo: MacroGoal = MacroGoal.MAINTAIN,
    /** Objetivo diario del diario de comidas. */
    val objetivoCalorias: Int = 2_200,
)

/** Totales de un día. */
data class NutritionTotals(
    val calorias: Int = 0,
    val proteinas: Double = 0.0,
    val grasas: Double = 0.0,
    val carbohidratos: Double = 0.0,
)

/** Reparto diario de macros en gramos. */
data class MacroSplit(
    val calorias: Int,
    val proteinasG: Int,
    val grasasG: Int,
    val carbohidratosG: Int,
)
