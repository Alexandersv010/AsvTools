package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un punto medido del mapa de calor WiFi.
 *
 * [cellX] y [cellY] son la celda de la cuadrícula (0..columnas-1, 0..filas-1);
 * [rssiDbm] es la señal leída en ese punto. No hay plano real ni imagen: solo
 * una cuadrícula sobre la que se colocan los puntos.
 */
@Entity(
    tableName = "wifi_heat_points",
    indices = [Index(value = ["measuredAt"])],
)
data class WifiHeatPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val cellX: Int,
    val cellY: Int,
    val rssiDbm: Int,
    val measuredAt: Long,
)
