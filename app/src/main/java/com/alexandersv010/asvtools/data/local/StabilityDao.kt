package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.alexandersv010.asvtools.data.local.entity.StabilitySampleEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionWithSamples
import kotlinx.coroutines.flow.Flow

/**
 * Acceso a las sesiones del monitor de estabilidad.
 *
 * La sesión y sus muestras se insertan juntas en una transacción: no puede
 * quedar una sesión guardada a medias si falla la escritura de una muestra.
 */
@Dao
interface StabilityDao {

    @Transaction
    suspend fun insertSessionWithSamples(
        session: StabilitySessionEntity,
        samples: List<StabilitySampleEntity>,
    ): Long {
        val sessionId = insertSession(session)
        insertSamples(samples.map { sample -> sample.copy(sessionId = sessionId) })
        return sessionId
    }

    @Insert
    suspend fun insertSession(session: StabilitySessionEntity): Long

    @Insert
    suspend fun insertSamples(samples: List<StabilitySampleEntity>)

    /** Sesiones del historial, de la más reciente a la más antigua. */
    @Query("SELECT * FROM stability_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<StabilitySessionEntity>>

    /** Una sesión con sus muestras, o null si ya no existe. */
    @Transaction
    @Query("SELECT * FROM stability_sessions WHERE id = :sessionId")
    suspend fun getSessionWithSamples(sessionId: Long): StabilitySessionWithSamples?

    /**
     * La sesión inmediatamente anterior al inicio indicado, con sus muestras.
     * Se usa para la comparación simple del detalle.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM stability_sessions
        WHERE startedAt < :startedAt
        ORDER BY startedAt DESC
        LIMIT 1
        """,
    )
    suspend fun getPreviousSession(startedAt: Long): StabilitySessionWithSamples?

    /** Borra una sesión; sus muestras se borran en cascada. */
    @Query("DELETE FROM stability_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    /** Borra todo el historial; las muestras se borran en cascada. */
    @Query("DELETE FROM stability_sessions")
    suspend fun deleteAll()
}
