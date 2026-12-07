package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Resumen de un dispositivo durante una vigilancia completa.
 *
 * [scanSessions] cuenta las ventanas de 30 s en las que el dispositivo fue
 * visto; [presentMs] es el tiempo entre su primera y su última aparición.
 * [movementHits] guarda los cambios de tendencia observados mientras el
 * teléfono se movía y [movementWindows] las ventanas con movimiento.
 */
@Entity(
    tableName = "bt_watch_sessions",
    indices = [Index(value = ["address"])],
)
data class BtWatchSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val address: String,
    val label: String,
    val startedAt: Long,
    val endedAt: Long,
    val scanSessions: Int,
    val presentMs: Long,
    val meanRssi: Double,
    val maxRssi: Int,
    val lastSeen: Long,
    val sampleCount: Int,
    val movementHits: Int,
    val movementWindows: Int,
)
