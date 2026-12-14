package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una visita a un cliente: cuándo fue, qué se hizo y qué aparato se dejó.
 *
 * Cuelga de `client_accounts` con borrado en cascada: si se borra la cuenta,
 * sus visitas se van con ella y no quedan filas huérfanas.
 */
@Entity(
    tableName = "client_visits",
    foreignKeys = [
        ForeignKey(
            entity = ClientAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["clientId"]),
        Index(value = ["visitAt"]),
    ],
)
data class ClientVisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val clientId: Long,
    val visitAt: Long,
    val work: String,
    val device: String,
    val createdAt: Long,
)
