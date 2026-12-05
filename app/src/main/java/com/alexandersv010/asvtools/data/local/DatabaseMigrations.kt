package com.alexandersv010.asvtools.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migraciones explícitas de la base de datos de AsvTools.
 *
 * Nunca se usa `fallbackToDestructiveMigration`: los escaneos del analizador de
 * red y los resultados de velocidad del usuario se conservan al actualizar.
 */
object DatabaseMigrations {

    /**
     * Versión 1 → 2: añade la tabla `speed_test_results` del test de velocidad.
     *
     * El SQL debe coincidir exactamente con lo que genera Room para
     * [com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity]:
     * si cambia, Room detecta la diferencia de esquema al abrir la base.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `speed_test_results` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `timestamp` INTEGER NOT NULL,
                    `pingMs` INTEGER NOT NULL,
                    `jitterMs` INTEGER NOT NULL,
                    `downloadMbps` REAL NOT NULL,
                    `downloadPeakMbps` REAL NOT NULL,
                    `uploadMbps` REAL NOT NULL,
                    `uploadPeakMbps` REAL NOT NULL,
                    `serverUrl` TEXT NOT NULL,
                    `error` TEXT
                )
                """.trimIndent(),
            )
        }
    }
}
