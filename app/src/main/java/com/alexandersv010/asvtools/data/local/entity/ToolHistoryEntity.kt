package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Registro ligero de una acción que no tiene tabla propia.
 *
 * Lo usan las herramientas nuevas de «Batería y sistema» (diagnóstico de carga
 * y test de pantalla). `kind` es un nombre estable; `toolId` guarda el nombre
 * de la herramienta del hub para poder saltar a ella desde el historial.
 */
@Entity(
    tableName = "tool_history",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["kind"]),
    ],
)
data class ToolHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val kind: String,
    val title: String,
    val subtitle: String,
    val timestamp: Long,
    val toolId: String? = null,
)
