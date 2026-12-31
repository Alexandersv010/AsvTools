package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comprueba la migración 34 → 35 y la tabla `filament_spools`. */
class FilamentSpoolMigrationTest {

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

        DatabaseMigrations.MIGRATION_34_35.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de bobinas con todas sus columnas`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `filament_spools`"))
        assertTrue(sql.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(sql.contains("`brand` TEXT NOT NULL"))
        assertTrue(sql.contains("`material` TEXT NOT NULL"))
        assertTrue(sql.contains("`colorName` TEXT NOT NULL"))
        assertTrue(sql.contains("`colorHex` TEXT NOT NULL"))
        assertTrue(sql.contains("`diameterMm` REAL NOT NULL"))
        assertTrue(sql.contains("`initialGrams` REAL NOT NULL"))
        assertTrue(sql.contains("`remainingGrams` REAL NOT NULL"))
        assertTrue(sql.contains("`price` REAL NOT NULL"))
        assertTrue(sql.contains("`purchaseDate` TEXT NOT NULL"))
        assertTrue(sql.contains("`minTempC` INTEGER NOT NULL"))
        assertTrue(sql.contains("`maxTempC` INTEGER NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`updatedAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea el indice por fecha de edicion`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(
            sql.contains(
                "CREATE INDEX IF NOT EXISTS `index_filament_spools_updatedAt` " +
                    "ON `filament_spools` (`updatedAt`)",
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
