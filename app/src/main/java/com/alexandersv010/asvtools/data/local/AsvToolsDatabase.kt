package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 2: escaneos de red, sus dispositivos y resultados del test de
 * velocidad. La migración 1 → 2 está en [DatabaseMigrations] y se registra en
 * el builder de Hilt.
 */
@Database(
    entities = [
        ScanEntity::class,
        DeviceEntity::class,
        SpeedTestResultEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"
    }
}
