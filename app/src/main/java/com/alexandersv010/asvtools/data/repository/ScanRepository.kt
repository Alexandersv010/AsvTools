package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices
import kotlinx.coroutines.flow.Flow

/**
 * Resultado de comparar dos escaneos, por IP de dispositivo.
 */
data class ScanComparison(
    /** IPs que aparecen en el segundo escaneo pero no en el primero. */
    val newDevices: List<String>,
    /** IPs que estaban en el primero y ya no aparecen en el segundo. */
    val missingDevices: List<String>,
    /** IPs presentes en los dos escaneos. */
    val unchangedDevices: List<String>,
)

/**
 * Repositorio de escaneos de red.
 *
 * La UI y los ViewModels solo conocen esta interfaz; Room queda detrás.
 */
interface ScanRepository {

    /** Escaneos guardados, del más reciente al más antiguo. */
    fun observeScans(): Flow<List<ScanWithDevices>>

    /** El escaneo más reciente, para el estado del hub. */
    fun observeLatestScan(): Flow<ScanEntity?>

    /** Un escaneo con sus dispositivos, o null si no existe. */
    suspend fun getScan(scanId: Long): ScanWithDevices?

    /** Guarda un escaneo con sus dispositivos y devuelve su id. */
    suspend fun saveScan(scan: ScanEntity, devices: List<DeviceEntity>): Long

    /** Compara los dispositivos de dos escaneos. */
    suspend fun compareScans(firstScanId: Long, secondScanId: Long): ScanComparison

    /**
     * Primera vez que se vio una MAC en el historial, o null si es nueva.
     * Se usa para conservar `firstSeen` al guardar un escaneo.
     */
    suspend fun findFirstSeenByMac(mac: String): Long?
}
