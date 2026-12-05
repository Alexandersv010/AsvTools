package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 4: escaneos de red, sus dispositivos, resultados del test de
 * velocidad y sesiones del monitor de estabilidad con sus muestras. Las
 * migraciones 1 → 2, 2 → 3 y 3 → 4 están en [DatabaseMigrations] y se
 * registran en el builder de Hilt.
 */
@Database(
    entities = [
        ScanEntity::class,
        DeviceEntity::class,
        SpeedTestResultEntity::class,
        StabilitySessionEntity::class,
        StabilitySampleEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    abstract fun stabilityDao(): StabilityDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"
    }
}
