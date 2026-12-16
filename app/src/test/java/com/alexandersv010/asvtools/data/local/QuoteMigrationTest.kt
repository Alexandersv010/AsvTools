package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 33 → 34 sin emulador.
 *
 * Un doble de [SupportSQLiteDatabase] captura el SQL real: así se comprueban
 * las tablas `quote_documents` y `quote_clients`, sus columnas y sus índices.
 */
class QuoteMigrationTest {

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

        DatabaseMigrations.MIGRATION_33_34.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de documentos con todas sus columnas`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `quote_documents`"))
        assertTrue(sql.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(sql.contains("`docType` TEXT NOT NULL"))
        assertTrue(sql.contains("`series` TEXT NOT NULL"))
        assertTrue(sql.contains("`number` INTEGER NOT NULL"))
        assertTrue(sql.contains("`dateMillis` INTEGER NOT NULL"))
        assertTrue(sql.contains("`status` TEXT NOT NULL"))
        assertTrue(sql.contains("`clientName` TEXT NOT NULL"))
        assertTrue(sql.contains("`clientNif` TEXT NOT NULL"))
        assertTrue(sql.contains("`clientAddress` TEXT NOT NULL"))
        assertTrue(sql.contains("`notes` TEXT NOT NULL"))
        assertTrue(sql.contains("`linesJson` TEXT NOT NULL"))
        assertTrue(sql.contains("`discountPercent` INTEGER NOT NULL"))
        assertTrue(sql.contains("`vatPercent` INTEGER NOT NULL"))
        assertTrue(sql.contains("`subtotalCents` INTEGER NOT NULL"))
        assertTrue(sql.contains("`discountCents` INTEGER NOT NULL"))
        assertTrue(sql.contains("`taxCents` INTEGER NOT NULL"))
        assertTrue(sql.contains("`totalCents` INTEGER NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`updatedAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea los indices de documentos`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(
            sql.contains(
                "CREATE INDEX IF NOT EXISTS `index_quote_documents_docType` " +
                    "ON `quote_documents` (`docType`)",
            ),
        )
        assertTrue(
            sql.contains(
                "CREATE INDEX IF NOT EXISTS `index_quote_documents_dateMillis` " +
                    "ON `quote_documents` (`dateMillis`)",
            ),
        )
        assertTrue(
            sql.contains(
                "CREATE INDEX IF NOT EXISTS `index_quote_documents_updatedAt` " +
                    "ON `quote_documents` (`updatedAt`)",
            ),
        )
    }

    @Test
    fun `la migracion crea la tabla de clientes guardados`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `quote_clients`"))
        assertTrue(sql.contains("`name` TEXT NOT NULL"))
        assertTrue(sql.contains("`nif` TEXT NOT NULL"))
        assertTrue(sql.contains("`address` TEXT NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
        assertFalse(sql.contains("ALTER TABLE"))
    }
}
