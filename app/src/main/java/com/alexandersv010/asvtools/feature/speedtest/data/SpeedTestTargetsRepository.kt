package com.alexandersv010.asvtools.feature.speedtest.data

import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargets
import kotlinx.coroutines.flow.Flow

/** Repositorio de los servidores configurados para el test de velocidad. */
interface SpeedTestTargetsRepository {

    /** Servidores guardados, con los de Cloudflare como respaldo. */
    val targets: Flow<SpeedTestTargets>

    /** Guarda los servidores elegidos por el usuario. */
    suspend fun saveTargets(targets: SpeedTestTargets)
}
