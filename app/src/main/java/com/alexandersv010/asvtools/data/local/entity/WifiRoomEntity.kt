package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Habitación del mapa de cobertura WiFi. */
@Entity(tableName = "wifi_rooms")
data class WifiRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long,
)
