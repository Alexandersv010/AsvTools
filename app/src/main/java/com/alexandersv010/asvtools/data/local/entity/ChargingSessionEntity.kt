package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una sesión de carga guardada en local.
 *
 * Guarda el nivel al empezar y al acabar, la duración, el tipo de enchufe, la
 * temperatura máxima y las muestras (nivel y temperatura con marca de tiempo)
 * en texto compacto para dibujar las gráficas de la sesión. Nada sale del
 * móvil.
 */
@Entity(
    tableName = "charging_sessions",
    indices = [Index(value = ["startedAt"])],
)
data class ChargingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startedAt: Long,
    val endedAt: Long,
    val startLevel: Int,
    val endLevel: Int,
    val maxTempC: Double,
    val plugType: String,
    val samplesText: String,
)
