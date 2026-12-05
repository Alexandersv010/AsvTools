package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un escaneo completo de la red local.
 *
 * Guarda cuándo se hizo, desde qué red y con qué datos de conexión, para poder
 * comparar escaneos entre sí más adelante.
 */
@Entity(tableName = "scans")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Momento del escaneo en epoch millis. */
    val timestamp: Long,
    /** Nombre de la red (SSID) o null si no se pudo leer. */
    val networkName: String?,
    /** IP del router de la red. */
    val gatewayIp: String?,
    /** IP del dispositivo que hizo el escaneo. */
    val localIp: String?,
    /** Prefijo de la subred escaneada (por ejemplo, "192.168.1"). */
    val subnetPrefix: String?,
    /** Dispositivos encontrados en este escaneo. */
    val deviceCount: Int,
    /** Duración del escaneo en milisegundos. */
    val durationMs: Long,
)
