package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 26 → 27 sin emulador.
 *
 * Captura el SQL con un doble de [SupportSQLiteDatabase] y revisa la tabla
 * `security_queries` y que no se borre nada de las piezas anteriores.
 */
class SecurityMigrationTest {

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

        DatabaseMigrations.MIGRATION_26_27.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de consultas de seguridad`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(
            sql.contains("CREATE TABLE IF NOT EXISTS `security_queries`"),
        )
        assertTrue(sql.contains("`tipo` TEXT NOT NULL"))
        assertTrue(sql.contains("`objetivo` TEXT NOT NULL"))
        assertTrue(sql.contains("`resumen` TEXT NOT NULL"))
        assertTrue(sql.contains("`puntuacion` INTEGER NOT NULL"))
        assertTrue(sql.contains("`creadoEn` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion no borra las tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("MOOD_ENTRIES"))
        assertFalse(sql.contains("FOOD_ENTRIES"))
        assertFalse(sql.contains("WORKOUT_SESSIONS"))
    }
}
