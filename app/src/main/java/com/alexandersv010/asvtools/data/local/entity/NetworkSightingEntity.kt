package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una aparición de un dispositivo de la red local.
 *
 * Cada escaneo añade una fila por dispositivo visto. Si se olvida el
 * dispositivo, sus avistamientos se borran en cascada. Los índices aceleran el
 * historial por dispositivo y la purga por fecha.
 */
@Entity(
    tableName = "network_sightings",
    foreignKeys = [
        ForeignKey(
            entity = KnownNetworkDeviceEntity::class,
            parentColumns = ["deviceKey"],
            childColumns = ["deviceKey"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["deviceKey"]),
        Index(value = ["seenAt"]),
    ],
)
data class NetworkSightingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val deviceKey: String,
    val ip: String,
    val seenAt: Long,
)
