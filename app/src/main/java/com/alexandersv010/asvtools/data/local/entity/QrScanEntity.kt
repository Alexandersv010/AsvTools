package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un código QR o de barras leído.
 *
 * [format] guarda el nombre estable del formato (QR_CODE, EAN_13…), [value] el
 * contenido crudo y [detectedType] el tipo interpretado (URL, WIFI, VCARD…).
 * Los tres son independientes del idioma de la interfaz.
 */
@Entity(tableName = "qr_scans")
data class QrScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Momento de la lectura en epoch millis. */
    val timestamp: Long,
    /** Formato del código, por nombre estable (QR_CODE, EAN_13…). */
    val format: String,
    /** Contenido crudo tal cual lo devolvió el lector. */
    val value: String,
    /** Tipo interpretado, por nombre de `QrContentType`. */
    val detectedType: String,
)
