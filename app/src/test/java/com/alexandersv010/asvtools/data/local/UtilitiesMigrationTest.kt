package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 30 → 31 sin emulador.
 *
 * Un doble de [SupportSQLiteDatabase] captura el SQL de la migración real. Así
 * se comprueba lo que Room aplicará al subir de la 30 a la 31 sin tocar datos.
 */
class UtilitiesMigrationTest {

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

        DatabaseMigrations.MIGRATION_30_31.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea las notas rapidas`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `quick_notes`"))
        assertTrue(sql.contains("`title` TEXT NOT NULL"))
        assertTrue(sql.contains("`body` TEXT NOT NULL"))
        assertTrue(sql.contains("`tags` TEXT NOT NULL"))
        assertTrue(sql.contains("`pinned` INTEGER NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`updatedAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea los puntos del mapa de calor`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `wifi_heat_points`"))
        assertTrue(sql.contains("`label` TEXT NOT NULL"))
        assertTrue(sql.contains("`cellX` INTEGER NOT NULL"))
        assertTrue(sql.contains("`cellY` INTEGER NOT NULL"))
        assertTrue(sql.contains("`rssiDbm` INTEGER NOT NULL"))
        assertTrue(sql.contains("`measuredAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea los indices`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("index_quick_notes_pinned"))
        assertTrue(sql.contains("index_quick_notes_updatedAt"))
        assertTrue(sql.contains("index_wifi_heat_points_measuredAt"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
        assertFalse(sql.contains("ALTER TABLE"))
    }
}
