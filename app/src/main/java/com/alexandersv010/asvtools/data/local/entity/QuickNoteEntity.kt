package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una nota rápida con título, texto y etiquetas.
 *
 * [tags] guarda las etiquetas separadas por comas, ya saneadas al guardar. Las
 * fijadas se ordenan antes que el resto. No hay sincronización: la nota se
 * queda en el móvil.
 */
@Entity(
    tableName = "quick_notes",
    indices = [
        Index(value = ["pinned"]),
        Index(value = ["updatedAt"]),
    ],
)
data class QuickNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val body: String,
    val tags: String,
    val pinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
