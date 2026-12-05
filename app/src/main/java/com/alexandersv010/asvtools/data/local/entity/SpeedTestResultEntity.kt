package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resultado de un test de velocidad completo.
 *
 * `pingMs` es la latencia medida con el handshake TCP (no ICMP) y `error` queda
 * como null en los tests que terminan bien; se guarda por si en el futuro se
 * quieren registrar intentos fallidos.
 */
@Entity(tableName = "speed_test_results")
data class SpeedTestResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Momento del test en epoch millis. */
    val timestamp: Long,
    /** Latencia media (handshake TCP) en milisegundos. */
    val pingMs: Long,
    /** Jitter: media de la diferencia absoluta entre muestras consecutivas. */
    val jitterMs: Long,
    /** Descarga media de la ventana, en Mbps. */
    val downloadMbps: Double,
    /** Pico de descarga instantánea, en Mbps. */
    val downloadPeakMbps: Double,
    /** Subida media de la ventana, en Mbps. */
    val uploadMbps: Double,
    /** Pico de subida instantánea, en Mbps. */
    val uploadPeakMbps: Double,
    /** Servidor usado (la URL de descarga configurada). */
    val serverUrl: String,
    /** Error del test, o null si terminó bien. */
    val error: String?,
    /** Nombre visible del servidor usado (vacío en resultados anteriores a la 1.0.0). */
    val serverName: String = "",
    /** Host del servidor usado (vacío en resultados anteriores a la 1.0.0). */
    val serverHost: String = "",
)
