package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 23 → 24 sin emulador.
 *
 * La migración real se ejecuta con un doble de [SupportSQLiteDatabase] que
 * captura cada `execSQL`. Así se comprueba el SQL que Room aplicará al subir
 * de la versión 23 a la 24.
 */
class WorkoutMigrationTest {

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

        DatabaseMigrations.MIGRATION_23_24.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea las dos tablas del diario`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `workout_sessions`"))
        assertTrue(sql.contains("`fecha` INTEGER NOT NULL"))
        assertTrue(sql.contains("`tipo` TEXT NOT NULL"))
        assertTrue(sql.contains("`duracionMin` INTEGER NOT NULL"))
        assertTrue(sql.contains("`notas` TEXT NOT NULL"))
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `workout_sets`"))
        assertTrue(sql.contains("`sessionId` INTEGER NOT NULL"))
        assertTrue(sql.contains("`ejercicio` TEXT NOT NULL"))
        assertTrue(sql.contains("`pesoKg` REAL NOT NULL"))
        assertTrue(sql.contains("`distanciaKm` REAL NOT NULL"))
    }

    @Test
    fun `la migracion crea los indices y la clave foranea`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("index_workout_sessions_fecha"))
        assertTrue(sql.contains("index_workout_sets_sessionId"))
        assertTrue(sql.contains("ON DELETE CASCADE"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("ALTER TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
    }
}
