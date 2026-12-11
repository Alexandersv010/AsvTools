package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 20 → 21 sin emulador.
 *
 * La migración real se ejecuta con un doble de [SupportSQLiteDatabase] que
 * captura cada `execSQL`. Así se comprueba el SQL que Room aplicará al subir
 * de la versión 20 a la 21.
 */
class ToolHistoryMigrationTest {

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

        DatabaseMigrations.MIGRATION_20_21.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla y sus dos indices`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `tool_history`"))
        assertTrue(sql.contains("`kind` TEXT NOT NULL"))
        assertTrue(sql.contains("`title` TEXT NOT NULL"))
        assertTrue(sql.contains("`subtitle` TEXT NOT NULL"))
        assertTrue(sql.contains("`timestamp` INTEGER NOT NULL"))
        assertTrue(sql.contains("`toolId` TEXT"))
        assertTrue(sql.contains("index_tool_history_timestamp"))
        assertTrue(sql.contains("index_tool_history_kind"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("ALTER TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
    }
}
