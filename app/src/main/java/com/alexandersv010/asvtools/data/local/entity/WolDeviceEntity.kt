package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Equipo guardado para Wake-on-LAN.
 *
 * [mac] se guarda normalizada (AA:BB:CC:DD:EE:FF) y [broadcast] es la
 * dirección de difusión; [port] el puerto UDP, 9 por defecto.
 */
@Entity(tableName = "wol_devices")
data class WolDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val mac: String,
    val broadcast: String,
    val port: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
