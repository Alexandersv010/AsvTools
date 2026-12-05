package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una sesión completa del monitor de estabilidad.
 *
 * Guarda el host medido, el método real usado, el intervalo, las estadísticas
 * calculadas y la calidad. La sesión se escribe junto con sus muestras para
 * poder repintar la gráfica en el historial.
 */
@Entity(tableName = "stability_sessions")
data class StabilitySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Inicio de la sesión en epoch millis. */
    val startedAt: Long,
    /** Fin de la sesión en epoch millis. */
    val endedAt: Long,
    /** Host medido (IP o nombre escrito por el usuario). */
    val host: String,
    /** Método real de la sesión: ICMP, TCP, MIXED o NONE. */
    val method: String,
    /** Intervalo configurado entre muestras, en milisegundos. */
    val intervalMs: Long,
    /** Número total de muestras intentadas. */
    val sampleCount: Int,
    /** Muestras perdidas (sin respuesta dentro del timeout). */
    val lostCount: Int,
    /** Porcentaje de pérdida (0–100). */
    val lossPercent: Double,
    /** Latencia media de las muestras con respuesta. */
    val averageMs: Double?,
    /** Latencia mínima de las muestras con respuesta. */
    val minMs: Long?,
    /** Latencia máxima de las muestras con respuesta. */
    val maxMs: Long?,
    /** Jitter: desviación media entre muestras consecutivas con respuesta. */
    val jitterMs: Double?,
    /** Calidad cualitativa: EXCELLENT, GOOD, FAIR o BAD. */
    val quality: String,
)
