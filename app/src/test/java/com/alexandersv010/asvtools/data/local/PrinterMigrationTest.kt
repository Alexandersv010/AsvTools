package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 31 → 32 sin emulador.
 *
 * Un doble de [SupportSQLiteDatabase] captura el SQL real de la migración:
 * así se comprueba la tabla `printers` y sus columnas sin tocar datos.
 */
class PrinterMigrationTest {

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

        DatabaseMigrations.MIGRATION_31_32.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de impresoras con la clave cifrada aparte`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `printers`"))
        assertTrue(sql.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(sql.contains("`name` TEXT NOT NULL"))
        assertTrue(sql.contains("`type` TEXT NOT NULL"))
        assertTrue(sql.contains("`baseUrl` TEXT NOT NULL"))
        assertTrue(sql.contains("`apiKeyCipher` TEXT NOT NULL"))
        assertTrue(sql.contains("`apiKeyIv` TEXT NOT NULL"))
        assertTrue(sql.contains("`webcamUrl` TEXT NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`updatedAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion no guarda la clave de api en claro`() {
        val sql = captureMigrationSql().joinToString("\n").lowercase()

        assertFalse(sql.contains("apikey` text"))
        assertTrue(sql.contains("apikeycipher"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
        assertFalse(sql.contains("ALTER TABLE"))
    }
}
