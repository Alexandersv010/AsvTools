package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 5: escaneos de red, sus dispositivos, resultados del test de
 * velocidad, sesiones de estabilidad y resultados de bufferbloat. Las
 * migraciones 1 → 2, 2 → 3, 3 → 4 y 4 → 5 están en [DatabaseMigrations] y
 * se registran en el builder de Hilt.
 */
@Database(
    entities = [
        ScanEntity::class,
        DeviceEntity::class,
        SpeedTestResultEntity::class,
        StabilitySessionEntity::class,
        StabilitySampleEntity::class,
        BufferbloatResultEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    abstract fun stabilityDao(): StabilityDao

    abstract fun bufferbloatDao(): BufferbloatDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"
    }
}
