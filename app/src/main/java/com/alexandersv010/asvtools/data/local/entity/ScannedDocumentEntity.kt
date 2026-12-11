package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Documento PDF creado con el escáner.
 *
 * Solo guarda metadatos: el PDF vive en el almacenamiento propio de la app
 * (`files/documents`) y se abre o comparte con FileProvider. `name` no lleva
 * extensión; la biblioteca la añade al mostrarla.
 */
@Entity(
    tableName = "scanned_documents",
    indices = [Index(value = ["createdAt"])],
)
data class ScannedDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val filePath: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAt: Long,
)
