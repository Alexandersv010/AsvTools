package com.alexandersv010.asvtools.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comprueba la migración 35 → 36 y la tabla `charging_sessions`. */
class ChargingSessionMigrationTest {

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

        DatabaseMigrations.MIGRATION_35_36.migrate(database)
        return statements
    }

    @Test
    fun `la migracion crea la tabla de sesiones de carga con sus columnas`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `charging_sessions`"))
        assertTrue(sql.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(sql.contains("`startedAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`endedAt` INTEGER NOT NULL"))
        assertTrue(sql.contains("`startLevel` INTEGER NOT NULL"))
        assertTrue(sql.contains("`endLevel` INTEGER NOT NULL"))
        assertTrue(sql.contains("`maxTempC` REAL NOT NULL"))
        assertTrue(sql.contains("`plugType` TEXT NOT NULL"))
        assertTrue(sql.contains("`samplesText` TEXT NOT NULL"))
    }

    @Test
    fun `la migracion crea el indice por fecha de inicio`() {
        val sql = captureMigrationSql().joinToString("\n")

        assertTrue(
            sql.contains(
                "CREATE INDEX IF NOT EXISTS `index_charging_sessions_startedAt` " +
                    "ON `charging_sessions` (`startedAt`)",
            ),
        )
    }

    @Test
    fun `la migracion no borra ni cambia tablas anteriores`() {
        val sql = captureMigrationSql().joinToString("\n").uppercase()

        assertFalse(sql.contains("DROP TABLE"))
        assertFalse(sql.contains("DELETE FROM"))
        assertFalse(sql.contains("ALTER TABLE"))
    }
}
