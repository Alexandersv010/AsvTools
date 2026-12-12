package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.FoodDao
import com.alexandersv010.asvtools.data.local.entity.FastEntity
import com.alexandersv010.asvtools.data.local.entity.FoodEntryEntity
import com.alexandersv010.asvtools.data.local.entity.FoodProductEntity
import com.alexandersv010.asvtools.data.local.entity.MealPlanEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeItemEntity
import com.alexandersv010.asvtools.data.local.entity.ShoppingItemEntity
import com.alexandersv010.asvtools.data.local.entity.WaterLogEntity
import com.alexandersv010.asvtools.feature.health.food.FastingSession
import com.alexandersv010.asvtools.feature.health.food.FoodEntry
import com.alexandersv010.asvtools.feature.health.food.FoodProduct
import com.alexandersv010.asvtools.feature.health.food.MealSlot
import com.alexandersv010.asvtools.feature.health.food.PlannedMeal
import com.alexandersv010.asvtools.feature.health.food.Recipe
import com.alexandersv010.asvtools.feature.health.food.RecipeIngredient
import com.alexandersv010.asvtools.feature.health.food.ShoppingItem
import com.alexandersv010.asvtools.feature.health.food.WaterDay
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Datos de «Alimentación»: diario, productos, agua, plan, compra, recetas y
 * ayunos. Todo en Room, sin red ni cuentas.
 */
interface NutritionRepository {

    fun observeEntries(): Flow<List<FoodEntry>>

    suspend fun entriesForDay(fecha: Long): List<FoodEntry>

    suspend fun addEntry(entry: FoodEntry): Long

    suspend fun deleteEntry(entryId: Long)

    suspend fun product(barcode: String): FoodProduct?

    suspend fun saveProduct(product: FoodProduct)

    suspend fun deleteProduct(barcode: String)

    suspend fun water(fecha: Long): WaterDay?

    fun observeWater(): Flow<List<WaterDay>>

    suspend fun setWater(fecha: Long, vasos: Int, ml: Int)

    fun observePlan(): Flow<List<PlannedMeal>>

    suspend fun planForDay(fecha: Long): List<PlannedMeal>

    suspend fun addPlan(fecha: Long, slot: MealSlot, nombre: String, calorias: Int)

    suspend fun deletePlan(id: Long)

    /** Nombres distintos de comidas ya apuntadas, para reutilizarlas. */
    suspend fun savedMeals(): List<String>

    fun observeShopping(): Flow<List<ShoppingItem>>

    suspend fun addShopping(names: List<String>)

    suspend fun setShoppingMarked(id: Long, marked: Boolean)

    suspend fun deleteShopping(id: Long)

    suspend fun clearMarkedShopping()

    fun observeRecipes(): Flow<List<Recipe>>

    suspend fun recipe(recipeId: Long): Recipe?

    suspend fun saveRecipe(recipe: Recipe): Long

    suspend fun deleteRecipe(recipeId: Long)

    suspend fun setRecipeFavorite(recipeId: Long, favorite: Boolean)

    fun observeFasts(): Flow<List<FastingSession>>

    suspend fun activeFast(): FastingSession?

    suspend fun startFast(inicio: Long, horasObjetivo: Int): Long

    suspend fun endFast(id: Long, fin: Long, completado: Boolean)
}

/** Implementación sobre Room. */
@Singleton
class RoomNutritionRepository @Inject constructor(
    private val dao: FoodDao,
) : NutritionRepository {

    override fun observeEntries(): Flow<List<FoodEntry>> = dao.observeEntries()
        .map { rows -> rows.map { row -> row.toModel() } }

    override suspend fun entriesForDay(fecha: Long): List<FoodEntry> =
        withContext(Dispatchers.IO) { dao.entriesForDay(fecha).map { row -> row.toModel() } }

    override suspend fun addEntry(entry: FoodEntry): Long = withContext(Dispatchers.IO) {
        dao.insertEntry(
            FoodEntryEntity(
                fecha = entry.fecha,
                comida = entry.comida.token,
                nombre = entry.nombre.trim(),
                cantidad = entry.cantidad.trim(),
                calorias = entry.calorias.coerceAtLeast(0),
                proteinas = entry.proteinas.coerceAtLeast(0.0),
                grasas = entry.grasas.coerceAtLeast(0.0),
                carbohidratos = entry.carbohidratos.coerceAtLeast(0.0),
                creadoEn = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun deleteEntry(entryId: Long) = withContext(Dispatchers.IO) {
        dao.deleteEntry(entryId)
    }

    override suspend fun product(barcode: String): FoodProduct? = withContext(Dispatchers.IO) {
        dao.product(barcode)?.let { row ->
            FoodProduct(
                barcode = row.barcode,
                nombre = row.nombre,
                calorias = row.calorias,
                proteinas = row.proteinas,
                grasas = row.grasas,
                carbohidratos = row.carbohidratos,
            )
        }
    }

    override suspend fun saveProduct(product: FoodProduct) = withContext(Dispatchers.IO) {
        dao.upsertProduct(
            FoodProductEntity(
                barcode = product.barcode,
                nombre = product.nombre.trim(),
                calorias = product.calorias.coerceAtLeast(0),
                proteinas = product.proteinas.coerceAtLeast(0.0),
                grasas = product.grasas.coerceAtLeast(0.0),
                carbohidratos = product.carbohidratos.coerceAtLeast(0.0),
                creadoEn = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun deleteProduct(barcode: String) = withContext(Dispatchers.IO) {
        dao.deleteProduct(barcode)
    }

    override suspend fun water(fecha: Long): WaterDay? = withContext(Dispatchers.IO) {
        dao.water(fecha)?.let { row -> WaterDay(row.fecha, row.vasos, row.ml) }
    }

    override fun observeWater(): Flow<List<WaterDay>> = dao.observeWater().map { rows ->
        rows.map { row -> WaterDay(row.fecha, row.vasos, row.ml) }
    }

    override suspend fun setWater(fecha: Long, vasos: Int, ml: Int) =
        withContext(Dispatchers.IO) {
            dao.upsertWater(
                WaterLogEntity(
                    fecha = fecha,
                    vasos = vasos.coerceAtLeast(0),
                    ml = ml.coerceAtLeast(0),
                ),
            )
        }

    override fun observePlan(): Flow<List<PlannedMeal>> = dao.observePlan().map { rows ->
        rows.map { row -> row.toModel() }
    }

    override suspend fun planForDay(fecha: Long): List<PlannedMeal> =
        withContext(Dispatchers.IO) { dao.planForDay(fecha).map { row -> row.toModel() } }

    override suspend fun addPlan(fecha: Long, slot: MealSlot, nombre: String, calorias: Int) =
        withContext(Dispatchers.IO) {
            dao.insertPlan(
                MealPlanEntity(
                    fecha = fecha,
                    comida = slot.token,
                    nombre = nombre.trim(),
                    calorias = calorias.coerceAtLeast(0),
                ),
            )
            Unit
        }

    override suspend fun deletePlan(id: Long) = withContext(Dispatchers.IO) {
        dao.deletePlan(id)
    }

    override suspend fun savedMeals(): List<String> = withContext(Dispatchers.IO) {
        dao.allEntries().map { entry -> entry.nombre }.distinct()
    }

    override fun observeShopping(): Flow<List<ShoppingItem>> = dao.observeShopping()
        .map { rows -> rows.map { row -> ShoppingItem(row.id, row.nombre, row.marcado) } }

    override suspend fun addShopping(names: List<String>) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val items = names
            .map { name -> name.trim() }
            .filter { name -> name.isNotEmpty() }
            .distinctBy { name -> name.lowercase() }
            .map { name -> ShoppingItemEntity(nombre = name, marcado = false, creadoEn = now) }
        if (items.isNotEmpty()) dao.insertShopping(items)
    }

    override suspend fun setShoppingMarked(id: Long, marked: Boolean) =
        withContext(Dispatchers.IO) { dao.setShoppingMarked(id, marked) }

    override suspend fun deleteShopping(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteShopping(id)
    }

    override suspend fun clearMarkedShopping() = withContext(Dispatchers.IO) {
        dao.clearMarkedShopping()
    }

    override fun observeRecipes(): Flow<List<Recipe>> = dao.observeRecipes().map { rows ->
        rows.map { row -> row.toModel() }
    }

    override suspend fun recipe(recipeId: Long): Recipe? = withContext(Dispatchers.IO) {
        dao.recipe(recipeId)?.toModel()
    }

    override suspend fun saveRecipe(recipe: Recipe): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = if (recipe.id > 0) {
            dao.updateRecipe(
                RecipeEntity(
                    id = recipe.id,
                    nombre = recipe.nombre.trim(),
                    pasos = recipe.pasos.trim(),
                    favorita = recipe.favorita,
                    raciones = recipe.raciones.coerceAtLeast(1),
                    creadoEn = now,
                ),
            )
            dao.deleteRecipeItems(recipe.id)
            recipe.id
        } else {
            dao.insertRecipe(
                RecipeEntity(
                    nombre = recipe.nombre.trim(),
                    pasos = recipe.pasos.trim(),
                    favorita = recipe.favorita,
                    raciones = recipe.raciones.coerceAtLeast(1),
                    creadoEn = now,
                ),
            )
        }

        dao.insertRecipeItems(
            recipe.items.mapIndexed { index, item ->
                RecipeItemEntity(
                    recipeId = id,
                    nombre = item.nombre.trim(),
                    cantidad = item.cantidad.trim(),
                    calorias = item.calorias.coerceAtLeast(0),
                    proteinas = item.proteinas.coerceAtLeast(0.0),
                    grasas = item.grasas.coerceAtLeast(0.0),
                    carbohidratos = item.carbohidratos.coerceAtLeast(0.0),
                    orden = index,
                )
            },
        )
        id
    }

    override suspend fun deleteRecipe(recipeId: Long) = withContext(Dispatchers.IO) {
        dao.deleteRecipeItems(recipeId)
        dao.deleteRecipe(recipeId)
    }

    override suspend fun setRecipeFavorite(recipeId: Long, favorite: Boolean) =
        withContext(Dispatchers.IO) {
            val current = dao.recipe(recipeId)?.recipe ?: return@withContext
            dao.updateRecipe(current.copy(favorita = favorite))
        }

    override fun observeFasts(): Flow<List<FastingSession>> = dao.observeFasts().map { rows ->
        rows.map { row -> row.toModel() }
    }

    override suspend fun activeFast(): FastingSession? = withContext(Dispatchers.IO) {
        dao.activeFast()?.let { row -> row.toModel() }
    }

    override suspend fun startFast(inicio: Long, horasObjetivo: Int): Long =
        withContext(Dispatchers.IO) {
            dao.insertFast(
                FastEntity(
                    inicio = inicio,
                    fin = null,
                    horasObjetivo = horasObjetivo,
                    completado = false,
                ),
            )
        }

    override suspend fun endFast(id: Long, fin: Long, completado: Boolean) =
        withContext(Dispatchers.IO) { dao.closeFast(id, fin, completado) }

    private fun FoodEntryEntity.toModel(): FoodEntry = FoodEntry(
        id = id,
        fecha = fecha,
        comida = MealSlot.fromToken(comida),
        nombre = nombre,
        cantidad = cantidad,
        calorias = calorias,
        proteinas = proteinas,
        grasas = grasas,
        carbohidratos = carbohidratos,
    )

    private fun MealPlanEntity.toModel(): PlannedMeal = PlannedMeal(
        id = id,
        fecha = fecha,
        comida = MealSlot.fromToken(comida),
        nombre = nombre,
        calorias = calorias,
    )

    private fun com.alexandersv010.asvtools.data.local.entity.RecipeWithItems.toModel(): Recipe =
        Recipe(
            id = recipe.id,
            nombre = recipe.nombre,
            pasos = recipe.pasos,
            favorita = recipe.favorita,
            raciones = recipe.raciones,
            items = items.map { item ->
                RecipeIngredient(
                    nombre = item.nombre,
                    cantidad = item.cantidad,
                    calorias = item.calorias,
                    proteinas = item.proteinas,
                    grasas = item.grasas,
                    carbohidratos = item.carbohidratos,
                )
            },
        )

    private fun FastEntity.toModel(): FastingSession = FastingSession(
        id = id,
        inicio = inicio,
        fin = fin,
        horasObjetivo = horasObjetivo,
        completado = completado,
    )
}
