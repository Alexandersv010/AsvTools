package com.alexandersv010.asvtools.feature.speedtest.data

import com.alexandersv010.asvtools.feature.speedtest.SpeedTestNearbyRefreshResult
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestNearbyServer
import kotlinx.coroutines.flow.Flow

/** Lista de servidores propios del test de velocidad, con caché local. */
interface SpeedTestNearbyServersRepository {

    /** Servidores de la caché local, ya validados. */
    val servers: Flow<List<SpeedTestNearbyServer>>

    /** Momento de la última descarga correcta, o null si nunca se descargó. */
    val lastUpdatedAt: Flow<Long?>

    /**
     * Descarga la lista de la URL fija del repositorio y la guarda en la caché.
     * Si la descarga falla, la caché anterior queda igual.
     */
    suspend fun refresh(): SpeedTestNearbyRefreshResult
}
