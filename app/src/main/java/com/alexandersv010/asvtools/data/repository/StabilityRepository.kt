package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionWithSamples
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio del monitor de estabilidad.
 *
 * La UI y los ViewModels solo conocen esta interfaz; Room queda detrás.
 */
interface StabilityRepository {

    /** Sesiones guardadas, de la más reciente a la más antigua. */
    fun observeSessions(): Flow<List<StabilitySessionEntity>>

    /** Una sesión con sus muestras, o null si no existe. */
    suspend fun getSession(sessionId: Long): StabilitySessionWithSamples?

    /** La sesión anterior al inicio indicado, para comparar en el detalle. */
    suspend fun getPreviousSession(startedAt: Long): StabilitySessionWithSamples?

    /** Guarda la sesión y sus muestras; devuelve el id de la sesión. */
    suspend fun saveSession(
        session: StabilitySessionEntity,
        samples: List<StabilitySampleEntity>,
    ): Long

    /** Borra una sesión concreta y sus muestras. */
    suspend fun deleteSession(sessionId: Long)

    /** Borra todo el historial. */
    suspend fun deleteAll()
}
