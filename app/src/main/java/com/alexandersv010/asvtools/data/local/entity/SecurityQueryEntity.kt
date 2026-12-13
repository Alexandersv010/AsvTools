package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una consulta de «Seguridad práctica» ya hecha.
 *
 * Guarda un resumen corto: tipo de consulta, objetivo, resultado y puntuación.
 * No guarda la clave de VirusTotal, ni archivos, ni la lista de apps.
 */
@Entity(tableName = "security_queries")
data class SecurityQueryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** `APP`, `ENLACE` o `ARCHIVO`. */
    val tipo: String,
    /** App, URL o hash consultado. */
    val objetivo: String,
    /** Resumen corto del resultado, en una línea. */
    val resumen: String,
    /** Puntuación de riesgo de 0 a 100; 0 si no aplica. */
    val puntuacion: Int,
    val creadoEn: Long,
)
