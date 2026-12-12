package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una sesión del diario de entrenamiento.
 *
 * [tipo] guarda el token estable (`FUERZA`, `CARDIO`, `BICI`, `NATACION` u
 * `OTRO`) y [fecha] el día elegido, en milisegundos. Los ejercicios viven en
 * [WorkoutSetEntity] y se borran en cascada con la sesión.
 */
@Entity(
    tableName = "workout_sessions",
    indices = [Index(value = ["fecha"])],
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fecha: Long,
    val tipo: String,
    val duracionMin: Int,
    val notas: String,
    val creadoEn: Long,
)

/**
 * Un ejercicio de una sesión.
 *
 * Para fuerza se usan [series], [pesoKg] y [repeticiones]; para cardio,
 * [distanciaKm] y [tiempoMin]. Los campos que no aplican se quedan en 0.
 */
@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val ejercicio: String,
    val series: Int,
    val pesoKg: Double,
    val repeticiones: Int,
    val distanciaKm: Double,
    val tiempoMin: Int,
    val orden: Int,
)

/** Un ejercicio con la fecha de su sesión, para los récords y la gráfica. */
data class WorkoutSetWithDate(
    @Embedded val set: WorkoutSetEntity,
    val fecha: Long,
)
