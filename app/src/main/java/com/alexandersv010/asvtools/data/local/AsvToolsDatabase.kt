package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 3: escaneos de red, sus dispositivos y resultados del test de
 * velocidad con el servidor usado. Las migraciones 1 → 2 y 2 → 3 están en
 * [DatabaseMigrations] y se registran en el builder de Hilt.
 */
@Database(
    entities = [
        ScanEntity::class,
        DeviceEntity::class,
        SpeedTestResultEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"
    }
}
