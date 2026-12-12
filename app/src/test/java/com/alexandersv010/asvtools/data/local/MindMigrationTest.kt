package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 25 → 26 sin emulador.
 *
 * Captura el SQL con un doble de [SupportSQLiteDatabase] y revisa las tablas
 * del grupo «Mente» y que no se toque nada de las piezas anteriores.
 */
class MindMigrationTest {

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

        DatabaseMigrations.MIGRATION_25_26.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea las cuatro tablas de mente`() {
        val sql = captureMigrationSql().joinToString("\n")

        listOf(
            "mood_entries",
            "meditation_sessions",
            "sleep_check",
            "active_breaks",
        ).forEach { table ->
            assertTrue("falta la tabla $table", sql.contains("CREATE TABLE IF NOT EXISTS `$table`"))
        }
    }

    @Test
    fun `la migracion crea el indice del animo`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("index_mood_entries_fecha"))
        assertTrue(sql.contains("`habitos` INTEGER NOT NULL"))
        assertTrue(sql.contains("`completada` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion no borra las tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("FOOD_ENTRIES"))
        assertFalse(sql.contains("WORKOUT_SESSIONS"))
        assertFalse(sql.contains("FASTS"))
    }
}
