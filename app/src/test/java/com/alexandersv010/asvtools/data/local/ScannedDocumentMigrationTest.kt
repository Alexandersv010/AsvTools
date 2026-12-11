package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 21 → 22 sin emulador.
 *
 * La migración real se ejecuta con un doble de [SupportSQLiteDatabase] que
 * captura cada `execSQL`. Así se comprueba el SQL que Room aplicará al subir
 * de la versión 21 a la 22.
 */
class ScannedDocumentMigrationTest {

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

        DatabaseMigrations.MIGRATION_21_22.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla y su indice`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `scanned_documents`"))
        assertTrue(sql.contains("`name` TEXT NOT NULL"))
        assertTrue(sql.contains("`filePath` TEXT NOT NULL"))
        assertTrue(sql.contains("`pageCount` INTEGER NOT NULL"))
        assertTrue(sql.contains("`sizeBytes` INTEGER NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("index_scanned_documents_createdAt"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("ALTER TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
    }
}
