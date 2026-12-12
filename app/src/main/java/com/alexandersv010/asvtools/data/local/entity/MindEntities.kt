package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Un registro de ánimo del día. */
@Entity(
    tableName = "mood_entries",
    indices = [Index(value = ["fecha"])],
)
data class MoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fecha: Long,
    val animo: Int,
    val etiqueta: String,
    val nota: String,
    val creadoEn: Long,
)

/** Una sesión de meditación terminada o abandonada. */
@Entity(tableName = "meditation_sessions")
data class MeditationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val inicio: Long,
    val duracionMin: Int,
    val completada: Boolean,
)

/** Hábitos de sueño marcados en un día (máscara de bits). */
@Entity(tableName = "sleep_check")
data class SleepCheckEntity(
    @PrimaryKey val fecha: Long,
    val habitos: Int,
)

/** Una pausa activa hecha. */
@Entity(tableName = "active_breaks")
data class ActiveBreakEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fecha: Long,
    val creadoEn: Long,
)
