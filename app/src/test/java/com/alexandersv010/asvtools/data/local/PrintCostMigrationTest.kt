package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 32 → 33 sin emulador.
 *
 * Un doble de [SupportSQLiteDatabase] captura el SQL real de la migración:
 * así se comprueba la tabla `print_cost_estimates`, sus columnas y su índice.
 */
class PrintCostMigrationTest {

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

        DatabaseMigrations.MIGRATION_32_33.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de calculos de coste con todas sus columnas`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `print_cost_estimates`"))
        assertTrue(sql.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(sql.contains("`name` TEXT NOT NULL"))
        assertTrue(sql.contains("`grams` REAL NOT NULL"))
        assertTrue(sql.contains("`pricePerKg` REAL NOT NULL"))
        assertTrue(sql.contains("`hours` REAL NOT NULL"))
        assertTrue(sql.contains("`watts` REAL NOT NULL"))
        assertTrue(sql.contains("`pricePerKwh` REAL NOT NULL"))
        assertTrue(sql.contains("`machineCostPerHour` REAL NOT NULL"))
        assertTrue(sql.contains("`marginPercent` REAL NOT NULL"))
        assertTrue(sql.contains("`units` INTEGER NOT NULL"))
        assertTrue(sql.contains("`materialCost` REAL NOT NULL"))
        assertTrue(sql.contains("`energyCost` REAL NOT NULL"))
        assertTrue(sql.contains("`machineCost` REAL NOT NULL"))
        assertTrue(sql.contains("`totalCost` REAL NOT NULL"))
        assertTrue(sql.contains("`salePriceWithMargin` REAL NOT NULL"))
        assertTrue(sql.contains("`costPerUnit` REAL NOT NULL"))
        assertTrue(sql.contains("`pricePerUnit` REAL NOT NULL"))
        assertTrue(sql.contains("`profitTotal` REAL NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea el indice por fecha`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(
            sql.contains(
                "CREATE INDEX IF NOT EXISTS `index_print_cost_estimates_createdAt` " +
                    "ON `print_cost_estimates` (`createdAt`)",
            ),
        )
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
        assertFalse(sql.contains("ALTER TABLE"))
    }
}
