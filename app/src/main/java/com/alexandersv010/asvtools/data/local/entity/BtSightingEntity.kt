package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un avistamiento BLE de una sesión de escaneo.
 *
 * La clave foránea borra los avistamientos si se elimina el dispositivo. El
 * índice compuesto acelera las consultas por dispositivo y fecha.
 */
@Entity(
    tableName = "bt_sightings",
    foreignKeys = [
        ForeignKey(
            entity = BtDeviceEntity::class,
            parentColumns = ["address"],
            childColumns = ["address"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["address", "timestamp"])],
)
data class BtSightingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val address: String,
    val timestamp: Long,
    val rssi: Int,
)
