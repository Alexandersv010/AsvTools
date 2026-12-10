package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Medida de una red WiFi en una habitación.
 *
 * La clave foránea en cascada borra las medidas al borrar la habitación.
 */
@Entity(
    tableName = "wifi_room_scans",
    foreignKeys = [
        ForeignKey(
            entity = WifiRoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["roomId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("roomId")],
)
data class WifiRoomScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val roomId: Long,
    val ssid: String,
    val bssid: String,
    /** Señal en dBm (negativa). */
    val rssi: Int,
    val channel: Int?,
    val band: String,
    val createdAt: Long,
)
