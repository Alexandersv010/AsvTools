package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 6: escaneos de red, sus dispositivos, resultados del test de
 * velocidad, sesiones de estabilidad, resultados de bufferbloat y etiquetas
 * NFC. Las migraciones 1 → 2, 2 → 3, 3 → 4, 4 → 5 y 5 → 6 están en
 * [DatabaseMigrations] y se registran en el builder de Hilt.
 */
@Database(
    entities = [
        ScanEntity::class,
        DeviceEntity::class,
        SpeedTestResultEntity::class,
        StabilitySessionEntity::class,
        StabilitySampleEntity::class,
        BufferbloatResultEntity::class,
        NfcTagEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    abstract fun stabilityDao(): StabilityDao

    abstract fun bufferbloatDao(): BufferbloatDao

    abstract fun nfcTagDao(): NfcTagDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"
    }
}
