package com.alexandersv010.asvtools.feature.networktools.carrierquality

import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de calidad por operador. */
interface CarrierQualityRepository {

    fun observeSamples(): Flow<List<CarrierSample>>

    suspend fun save(sample: CarrierSample): Long

    /** Borra todas las muestras. */
    suspend fun deleteAll()

    /** Borra las muestras de un operador con o sin roaming. */
    suspend fun deleteGroup(operator: String, roaming: Boolean)
}
