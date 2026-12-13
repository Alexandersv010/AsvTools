package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Un test de velocidad guardado con la red en la que se hizo.
 *
 * Es la tabla nueva de la 1.19.0: `speed_tests`. No sustituye a
 * `speed_test_results` (historial antiguo, sin red); a partir de esta versión
 * cada test completo se guarda también aquí. Solo guarda el SSID y las cifras:
 * nada de la red sale del móvil.
 */
@Entity(
    tableName = "speed_tests",
    indices = [Index(value = ["timestamp"]), Index(value = ["network"])],
)
data class SpeedTestRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Momento del test en epoch millis. */
    val timestamp: Long,
    /** SSID de la red, «Ethernet», «Datos móviles» o «Red sin nombre». */
    val network: String,
    /** Descarga media en Mbps. */
    val downloadMbps: Double,
    /** Subida media en Mbps; 0 si el servidor no admite subida. */
    val uploadMbps: Double,
    /** Latencia media en milisegundos. */
    val pingMs: Long,
    /** Jitter medio en milisegundos. */
    val jitterMs: Long,
    /** Nombre del servidor usado, si se conoce. */
    val serverName: String,
    /** Host del servidor usado, si se conoce. */
    val serverHost: String,
    /** True si el test se hizo con datos móviles. */
    val isMobile: Boolean,
)
