package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un código QR generado y guardado.
 *
 * [type] es el nombre estable del tipo de contenido, [label] la etiqueta legible
 * que también da nombre al PNG, [value] el contenido exacto codificado y
 * [errorCorrection] la letra L/M/Q/H usada al generarlo.
 */
@Entity(tableName = "qr_generated")
data class QrGeneratedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestamp: Long,
    val type: String,
    val label: String,
    val value: String,
    val errorCorrection: String,
)
