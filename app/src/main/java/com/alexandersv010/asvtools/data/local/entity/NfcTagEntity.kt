package com.alexandersv010.asvtools.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Etiqueta NFC leída y guardada en el historial.
 *
 * [type] guarda el nombre estable del tipo dominante de la etiqueta (URI,
 * texto, Smart Poster, WiFi, vCard…), así la UI puede traducirlo y el valor no
 * depende del idioma. [content] es la serialización completa y legible de todo
 * lo leído, y [technologies] la lista de tecnologías del `Tag` separada por
 * comas.
 *
 * [isWritable] es null cuando la etiqueta no tiene NDEF: en ese caso no se
 * puede saber si es escribible. [origin] distingue una lectura de una escritura
 * del propio usuario en el historial compartido.
 */
@Entity(tableName = "nfc_tags")
data class NfcTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Momento de la lectura en epoch millis. */
    val timestamp: Long,
    /** Tipo dominante, por nombre de `NfcTagKind`. */
    val type: String,
    /** Resumen corto (URL, texto, SSID…); puede estar vacío. */
    val summary: String,
    /** Contenido completo serializado de todos los registros. */
    val content: String,
    /** Tecnologías del Tag, separadas por comas. */
    val technologies: String,
    /** Capacidad NDEF en bytes; 0 si la etiqueta no tiene NDEF. */
    val capacityBytes: Int,
    /** Si la etiqueta es escribible; null si no tiene NDEF. */
    val isWritable: Boolean?,
    /** UID en hexadecimal con dos puntos entre bytes. */
    val uid: String,
    /** [ORIGIN_READ] si se leyó, [ORIGIN_WRITE] si la grabó esta app. */
    @ColumnInfo(defaultValue = "READ")
    val origin: String = ORIGIN_READ,
) {
    companion object {
        const val ORIGIN_READ = "READ"
        const val ORIGIN_WRITE = "WRITE"
    }
}
