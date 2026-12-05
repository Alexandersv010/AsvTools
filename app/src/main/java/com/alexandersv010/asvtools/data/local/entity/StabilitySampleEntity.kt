package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una muestra del monitor de estabilidad.
 *
 * `latencyMs` es null cuando no hubo respuesta dentro del timeout: una muestra
 * perdida nunca se guarda como error fatal de la app.
 */
@Entity(
    tableName = "stability_samples",
    foreignKeys = [
        ForeignKey(
            entity = StabilitySessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"])],
)
data class StabilitySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Sesión a la que pertenece la muestra. */
    val sessionId: Long,
    /** Momento de la muestra en epoch millis. */
    val timestamp: Long,
    /** Latencia en milisegundos, o null si la muestra se perdió. */
    val latencyMs: Long?,
    /** Método usado en esta muestra: ICMP, TCP o NONE. */
    val method: String,
)
