package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import kotlinx.coroutines.flow.Flow

/** Repositorio de dispositivos BLE conocidos y sus avistamientos. */
interface BtRepository {

    fun observeDevices(): Flow<List<BtDeviceEntity>>

    suspend fun getDevice(address: String): BtDeviceEntity?

    /** Guarda una sesión de escaneo y recorta los avistamientos de más de 30 días. */
    suspend fun saveScan(devices: List<BleDeviceSnapshot>)

    suspend fun setFavorite(address: String, favorite: Boolean)

    /**
     * Borra todos los avistamientos y los dispositivos no favoritos.
     * Los favoritos se conservan para no perder las marcas del usuario.
     */
    suspend fun clearHistory()
}
