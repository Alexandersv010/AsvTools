package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Dispositivo recordado de la red local, para las alertas de red.
 *
 * La clave es la MAC normalizada o, si no se conoce, la IP; así un mismo
 * aparato no se duplica entre escaneos. `isKnown` en false significa que el
 * dueño todavía no lo ha marcado como conocido, y la pantalla lo pinta como
 * nuevo.
 */
@Entity(tableName = "network_known_devices")
data class KnownNetworkDeviceEntity(
    @PrimaryKey val deviceKey: String,
    val name: String,
    val ip: String,
    val mac: String?,
    val vendor: String?,
    val deviceType: String,
    val firstSeen: Long,
    val lastSeen: Long,
    val seenCount: Int,
    val isKnown: Boolean,
)
