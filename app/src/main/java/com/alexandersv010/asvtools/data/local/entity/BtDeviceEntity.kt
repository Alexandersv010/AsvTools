package com.alexandersv010.asvtools.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un dispositivo BLE conocido.
 *
 * [address] es la dirección MAC que reporta el sistema y actúa como clave.
 * [avgRssi] se recalcula a partir de los avistamientos guardados; [maxRssi] se
 * conserva entre sesiones.
 */
@Entity(tableName = "bt_devices")
data class BtDeviceEntity(
    @PrimaryKey val address: String,
    val name: String,
    /** Nombre estable de `BleDeviceKind`; no depende del idioma. */
    val type: String,
    val firstSeen: Long,
    val lastSeen: Long,
    val maxRssi: Int,
    val avgRssi: Double,
    val manufacturer: String?,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
)
