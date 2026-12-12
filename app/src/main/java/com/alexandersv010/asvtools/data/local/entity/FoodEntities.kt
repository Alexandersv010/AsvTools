package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Una comida apuntada en el diario. [fecha] es el día en epoch days. */
@Entity(
    tableName = "food_entries",
    indices = [Index(value = ["fecha"])],
)
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fecha: Long,
    val comida: String,
    val nombre: String,
    val cantidad: String,
    val calorias: Int,
    val proteinas: Double,
    val grasas: Double,
    val carbohidratos: Double,
    val creadoEn: Long,
)

/** Producto de código de barras; la base local se llena al escanear. */
@Entity(tableName = "food_products")
data class FoodProductEntity(
    @PrimaryKey val barcode: String,
    val nombre: String,
    val calorias: Int,
    val proteinas: Double,
    val grasas: Double,
    val carbohidratos: Double,
    val creadoEn: Long,
)

/** Vasos y mililitros de agua por día. */
@Entity(tableName = "water_log")
data class WaterLogEntity(
    @PrimaryKey val fecha: Long,
    val vasos: Int,
    val ml: Int,
)

/** Una comida planificada para un día de la semana. */
@Entity(
    tableName = "meal_plan",
    indices = [Index(value = ["fecha"])],
)
data class MealPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fecha: Long,
    val comida: String,
    val nombre: String,
    val calorias: Int,
)

/** Un elemento de la lista de la compra. */
@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nombre: String,
    val marcado: Boolean,
    val creadoEn: Long,
)

/** Una receta propia; [raciones] divide los macros de los ingredientes. */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nombre: String,
    val pasos: String,
    val favorita: Boolean,
    val raciones: Int,
    val creadoEn: Long,
)

/** Un ingrediente de la receta; los macros son del total del ingrediente. */
@Entity(
    tableName = "recipe_items",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["recipeId"])],
)
data class RecipeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recipeId: Long,
    val nombre: String,
    val cantidad: String,
    val calorias: Int,
    val proteinas: Double,
    val grasas: Double,
    val carbohidratos: Double,
    val orden: Int,
)

/** Receta con sus ingredientes para la lista y el detalle. */
data class RecipeWithItems(
    @androidx.room.Embedded val recipe: RecipeEntity,
    @androidx.room.Relation(parentColumn = "id", entityColumn = "recipeId")
    val items: List<RecipeItemEntity>,
)

/** Un ayuno intermitente, abierto o cerrado. */
@Entity(tableName = "fasts")
data class FastEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val inicio: Long,
    val fin: Long?,
    val horasObjetivo: Int,
    val completado: Boolean,
)
