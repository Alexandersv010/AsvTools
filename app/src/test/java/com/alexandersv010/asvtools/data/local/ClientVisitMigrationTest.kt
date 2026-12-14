package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de la migración 29 → 30 sin emulador.
 *
 * La migración real se ejecuta con un doble de [SupportSQLiteDatabase] que
 * captura cada `execSQL`. Así se comprueba el SQL que Room aplicará al subir de
 * la versión 29 a la 30.
 */
class ClientVisitMigrationTest {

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

        DatabaseMigrations.MIGRATION_29_30.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea las visitas con su clave foranea`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `client_visits`"))
        assertTrue(sql.contains("`clientId` INTEGER NOT NULL"))
        assertTrue(sql.contains("`visitAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`work` TEXT NOT NULL"))
        assertTrue(sql.contains("`device` TEXT NOT NULL"))
        assertTrue(sql.contains("FOREIGN KEY(`clientId`) REFERENCES `client_accounts`(`id`)"))
        assertTrue(sql.contains("ON DELETE CASCADE"))
    }

    @Test
    fun `la migracion crea los recordatorios`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `reminders`"))
        assertTrue(sql.contains("`note` TEXT NOT NULL"))
        assertTrue(sql.contains("`dueAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`createdAt` INTEGER NOT NULL"))
    }

    @Test
    fun `la migracion crea los indices`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("index_client_visits_clientId"))
        assertTrue(sql.contains("index_client_visits_visitAt"))
        assertTrue(sql.contains("index_reminders_dueAt"))
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("ALTER TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
    }
}
