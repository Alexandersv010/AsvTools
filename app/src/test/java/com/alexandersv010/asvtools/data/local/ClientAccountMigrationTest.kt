package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 22 → 23 sin emulador.
 *
 * La migración real se ejecuta con un doble de [SupportSQLiteDatabase] que
 * captura cada `execSQL`. Así se comprueba el SQL que Room aplicará al subir
 * de la versión 22 a la 23.
 */
class ClientAccountMigrationTest {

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

        DatabaseMigrations.MIGRATION_22_23.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de cuentas con sus columnas`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `client_accounts`"))
        assertTrue(sql.contains("`cliente` TEXT NOT NULL"))
        assertTrue(sql.contains("`correo` TEXT NOT NULL"))
        assertTrue(sql.contains("`etiqueta` TEXT NOT NULL"))
        assertTrue(sql.contains("`estado` TEXT NOT NULL"))
        assertTrue(sql.contains("`notas` TEXT NOT NULL"))
        assertTrue(sql.contains("`contrasenaCifrada` TEXT NOT NULL"))
        assertTrue(sql.contains("`iv` TEXT NOT NULL"))
        assertTrue(sql.contains("`creadoEn` INTEGER NOT NULL"))
        assertTrue(sql.contains("`estadoCambiadoEn` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea los dos indices`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("index_client_accounts_estado"))
        assertTrue(sql.contains("index_client_accounts_creadoEn"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("ALTER TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
    }
}
