package com.alexandersv010.asvtools.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.BtIgnoredEntity
import com.alexandersv010.asvtools.data.local.entity.BtSightingEntity
import com.alexandersv010.asvtools.data.local.entity.BtWatchSessionEntity
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity

/**
 * Base de datos local de AsvTools.
 *
 * Versión 11: escaneos de red, sus dispositivos, resultados del test de
 * velocidad, sesiones de estabilidad, resultados de bufferbloat, etiquetas NFC,
 * códigos leídos, códigos generados, dispositivos BLE con sus avistamientos y
 * las tablas del detector de rastreadores (`bt_ignored` y
 * `bt_watch_sessions`). Las migraciones 1 → 2 … 10 → 11 están en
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
        QrScanEntity::class,
        QrGeneratedEntity::class,
        BtDeviceEntity::class,
        BtSightingEntity::class,
        BtIgnoredEntity::class,
        BtWatchSessionEntity::class,
    ],
    version = 11,
    exportSchema = true,
)
abstract class AsvToolsDatabase : RoomDatabase() {

    abstract fun scanDao(): ScanDao

    abstract fun speedTestDao(): SpeedTestDao

    abstract fun stabilityDao(): StabilityDao

    abstract fun bufferbloatDao(): BufferbloatDao

    abstract fun nfcTagDao(): NfcTagDao

    abstract fun qrScanDao(): QrScanDao

    abstract fun qrGeneratedDao(): QrGeneratedDao

    abstract fun btDao(): BtDao

    companion object {
        const val DATABASE_NAME = "asvtools.db"
    }
}
