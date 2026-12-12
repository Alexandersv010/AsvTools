package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 24 → 25 sin emulador.
 *
 * Igual que la prueba 23 → 24: un doble de [SupportSQLiteDatabase] captura cada
 * `execSQL` y se revisa el SQL que Room aplicará al subir a la versión 25.
 */
class FoodMigrationTest {

    private fun captureMigrationSql(): List<String> {
        val statements = mutableListOf<String>()
        val database = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL") {
                (args?.firstOrNull() as? String)?.let { sql -> statements += sql }
                null
            } else {
                when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase

        DatabaseMigrations.MIGRATION_24_25.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea las ocho tablas de alimentacion`() {
        val sql = captureMigrationSql().joinToString("\n")

        listOf(
            "food_entries",
            "food_products",
            "water_log",
            "meal_plan",
            "shopping_items",
            "recipes",
            "recipe_items",
            "fasts",
        ).forEach { table ->
            assertTrue("falta la tabla $table", sql.contains("CREATE TABLE IF NOT EXISTS `$table`"))
        }
    }

    @Test
    fun `la migracion crea los indices y la clave foranea en cascada`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("index_food_entries_fecha"))
        assertTrue(sql.contains("index_meal_plan_fecha"))
        assertTrue(sql.contains("index_recipe_items_recipeId"))
        assertTrue(sql.contains("ON DELETE CASCADE"))
    }

    @Test
    fun `la migracion conserva las tablas del diario de entrenamiento`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("WORKOUT_SESSIONS"))
        assertFalse(sql.contains("WORKOUT_SETS"))
    }

    @Test
    fun `las recetas guardan las raciones y los ayunos pueden seguir abiertos`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("`raciones` INTEGER NOT NULL"))
        assertTrue(sql.contains("`fin` INTEGER"))
        assertTrue(sql.contains("`completado` INTEGER NOT NULL"))
    }
}
