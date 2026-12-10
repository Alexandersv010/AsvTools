package com.alexandersv010.asvtools.feature.networktools.wol

import kotlinx.coroutines.flow.Flow

/** Equipo guardado para despertar por red. */
data class WolDevice(
    val id: Long,
    val name: String,
    val mac: String,
    val broadcast: String,
    val port: Int,
)

/** Repositorio de equipos Wake-on-LAN. */
interface WolRepository {

    fun observeDevices(): Flow<List<WolDevice>>

    /** Inserta o actualiza; [id] 0 crea uno nuevo y devuelve su id. */
    suspend fun save(device: WolDevice): Long

    suspend fun delete(deviceId: Long)
}
