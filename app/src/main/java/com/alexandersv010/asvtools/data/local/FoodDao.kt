package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.FastEntity
import com.alexandersv010.asvtools.data.local.entity.FoodEntryEntity
import com.alexandersv010.asvtools.data.local.entity.FoodProductEntity
import com.alexandersv010.asvtools.data.local.entity.MealPlanEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeItemEntity
import com.alexandersv010.asvtools.data.local.entity.RecipeWithItems
import com.alexandersv010.asvtools.data.local.entity.ShoppingItemEntity
import com.alexandersv010.asvtools.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.Flow

/** Diario, productos, agua, plan y lista de la compra. */
@Dao
interface FoodDao {

    @Insert
    suspend fun insertEntry(entry: FoodEntryEntity): Long

    @Query("SELECT * FROM food_entries ORDER BY fecha DESC, creadoEn DESC")
    fun observeEntries(): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE fecha = :fecha ORDER BY creadoEn ASC")
    suspend fun entriesForDay(fecha: Long): List<FoodEntryEntity>

    @Query("SELECT * FROM food_entries ORDER BY creadoEn DESC")
    suspend fun allEntries(): List<FoodEntryEntity>

    @Query("DELETE FROM food_entries WHERE id = :entryId")
    suspend fun deleteEntry(entryId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: FoodProductEntity)

    @Query("SELECT * FROM food_products WHERE barcode = :barcode")
    suspend fun product(barcode: String): FoodProductEntity?

    @Query("DELETE FROM food_products WHERE barcode = :barcode")
    suspend fun deleteProduct(barcode: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWater(water: WaterLogEntity)

    @Query("SELECT * FROM water_log WHERE fecha = :fecha")
    suspend fun water(fecha: Long): WaterLogEntity?

    @Query("SELECT * FROM water_log ORDER BY fecha DESC LIMIT 14")
    fun observeWater(): Flow<List<WaterLogEntity>>

    @Insert
    suspend fun insertPlan(meal: MealPlanEntity): Long

    @Query("SELECT * FROM meal_plan ORDER BY fecha ASC, id ASC")
    fun observePlan(): Flow<List<MealPlanEntity>>

    @Query("SELECT * FROM meal_plan WHERE fecha = :fecha ORDER BY id ASC")
    suspend fun planForDay(fecha: Long): List<MealPlanEntity>

    @Query("DELETE FROM meal_plan WHERE id = :id")
    suspend fun deletePlan(id: Long)

    @Insert
    suspend fun insertShopping(items: List<ShoppingItemEntity>)

    @Query("SELECT * FROM shopping_items ORDER BY marcado ASC, creadoEn ASC")
    fun observeShopping(): Flow<List<ShoppingItemEntity>>

    @Query("UPDATE shopping_items SET marcado = :marked WHERE id = :id")
    suspend fun setShoppingMarked(id: Long, marked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteShopping(id: Long)

    @Query("DELETE FROM shopping_items WHERE marcado = 1")
    suspend fun clearMarkedShopping()

    @Insert
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Query("SELECT * FROM recipes ORDER BY nombre ASC")
    fun observeRecipes(): Flow<List<RecipeWithItems>>

    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun recipe(recipeId: Long): RecipeWithItems?

    @Query("DELETE FROM recipe_items WHERE recipeId = :recipeId")
    suspend fun deleteRecipeItems(recipeId: Long)

    @Insert
    suspend fun insertRecipeItems(items: List<RecipeItemEntity>)

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipe(recipeId: Long)

    @Insert
    suspend fun insertFast(fast: FastEntity): Long

    @Update
    suspend fun updateFast(fast: FastEntity)

    @Query("SELECT * FROM fasts ORDER BY inicio DESC")
    fun observeFasts(): Flow<List<FastEntity>>

    @Query("SELECT * FROM fasts WHERE fin IS NULL ORDER BY inicio DESC LIMIT 1")
    suspend fun activeFast(): FastEntity?

    @Query("UPDATE fasts SET fin = :fin, completado = :completado WHERE id = :id")
    suspend fun closeFast(id: Long, fin: Long, completado: Boolean)
}
