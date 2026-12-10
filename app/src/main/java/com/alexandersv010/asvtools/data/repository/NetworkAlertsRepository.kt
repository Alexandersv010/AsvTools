package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.feature.networktools.alerts.DeviceSighting
import com.alexandersv010.asvtools.feature.networktools.alerts.KnownDevice
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de los dispositivos conocidos de la red.
 *
 * La pantalla de alertas solo conoce esta interfaz; Room queda detrás.
 */
interface NetworkAlertsRepository {

    /** Dispositivos recordados, sin ordenar (la lógica pura los ordena). */
    fun observeDevices(): Flow<List<KnownDevice>>

    /** Guarda los dispositivos y sus apariciones en una transacción. */
    suspend fun record(devices: List<KnownDevice>, sightings: List<DeviceSighting>)

    /** Marca todos los dispositivos como conocidos. */
    suspend fun markAllKnown()

    /** Marca un dispositivo como conocido. */
    suspend fun markKnown(key: String)

    /** Olvida un dispositivo y borra sus avistamientos. */
    suspend fun forget(key: String)

    /** Olvida todos los dispositivos y su historial. */
    suspend fun forgetAll()
}
