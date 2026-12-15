package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Perfil de una impresora 3D.
 *
 * La clave de API nunca se guarda en claro: [apiKeyCipher] y [apiKeyIv] son el
 * resultado de cifrarla con AES-GCM y una clave del Android Keystore.
 */
@Entity(tableName = "printers")
data class PrinterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: String,
    val baseUrl: String,
    val apiKeyCipher: String,
    val apiKeyIv: String,
    val webcamUrl: String,
    val createdAt: Long,
    val updatedAt: Long,
)
