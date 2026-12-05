package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un dispositivo encontrado durante un escaneo.
 *
 * Cada dispositivo pertenece a un escaneo ([scanId]); si se borra el escaneo,
 * sus dispositivos se borran en cascada. La IP identifica al dispositivo dentro
 * de un escaneo y es la clave que se usa para comparar escaneos.
 */
@Entity(
    tableName = "devices",
    foreignKeys = [
        ForeignKey(
            entity = ScanEntity::class,
            parentColumns = ["id"],
            childColumns = ["scanId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["scanId"])],
)
data class DeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Escaneo al que pertenece el dispositivo. */
    val scanId: Long,
    /** Dirección IP del dispositivo. */
    val ip: String,
    /** Dirección MAC, si se pudo resolver. */
    val mac: String?,
    /** Nombre de host, si se pudo resolver. */
    val hostname: String?,
    /** Fabricante, si se puede deducir del MAC. */
    val vendor: String?,
    /** Tipo de dispositivo (router, móvil, impresora, televisor...). */
    val deviceType: String,
    /** Si respondió durante el escaneo. */
    val isOnline: Boolean,
    /** Primera vez que se vio el dispositivo (epoch millis). */
    val firstSeen: Long,
    /** Última vez que se vio el dispositivo (epoch millis). */
    val lastSeen: Long,
    /** Tiempo de respuesta en milisegundos, si se midió. */
    val responseTimeMs: Long?,
)
