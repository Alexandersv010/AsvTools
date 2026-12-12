package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.WorkoutDao
import com.alexandersv010.asvtools.data.local.entity.WorkoutSessionEntity
import com.alexandersv010.asvtools.data.local.entity.WorkoutSetEntity
import com.alexandersv010.asvtools.feature.health.WorkoutEntry
import com.alexandersv010.asvtools.feature.health.WorkoutType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Una sesión del diario, ya con su tipo convertido. */
data class WorkoutSession(
    val id: Long,
    val fecha: Long,
    val tipo: WorkoutType,
    val duracionMin: Int,
    val notas: String,
)

/** Un ejercicio con la fecha de su sesión, para los récords. */
data class WorkoutEntryRow(
    val entry: WorkoutEntry,
    val fecha: Long,
)

/** Diario de entrenamiento: sesiones y ejercicios. */
interface WorkoutRepository {

    fun observeSessions(): Flow<List<WorkoutSession>>

    fun observeEntryRows(): Flow<List<WorkoutEntryRow>>

    suspend fun getSession(sessionId: Long): WorkoutSession?

    suspend fun getEntries(sessionId: Long): List<WorkoutEntry>

    /** Crea o reemplaza una sesión con sus ejercicios; devuelve su id. */
    suspend fun save(
        sessionId: Long?,
        fecha: Long,
        tipo: WorkoutType,
        duracionMin: Int,
        notas: String,
        entries: List<WorkoutEntry>,
    ): Long

    suspend fun delete(sessionId: Long)
}

/** Implementación sobre Room con la clave foránea en cascada. */
@Singleton
class RoomWorkoutRepository @Inject constructor(
    private val dao: WorkoutDao,
) : WorkoutRepository {

    override fun observeSessions(): Flow<List<WorkoutSession>> = dao.observeSessions()
        .map { rows -> rows.map { row -> row.toModel() } }

    override fun observeEntryRows(): Flow<List<WorkoutEntryRow>> =
        dao.observeSets().map { rows ->
            rows.map { row -> WorkoutEntryRow(entry = row.set.toEntry(), fecha = row.fecha) }
        }

    override suspend fun getSession(sessionId: Long): WorkoutSession? =
        withContext(Dispatchers.IO) {
            dao.getSession(sessionId)?.toModel()
        }

    override suspend fun getEntries(sessionId: Long): List<WorkoutEntry> =
        withContext(Dispatchers.IO) {
            dao.getSets(sessionId).map { row -> row.toEntry() }
        }

    override suspend fun save(
        sessionId: Long?,
        fecha: Long,
        tipo: WorkoutType,
        duracionMin: Int,
        notas: String,
        entries: List<WorkoutEntry>,
    ): Long = withContext(Dispatchers.IO) {
        val entity = WorkoutSessionEntity(
            id = sessionId ?: 0L,
            fecha = fecha,
            tipo = tipo.token,
            duracionMin = duracionMin.coerceAtLeast(0),
            notas = notas.trim(),
            creadoEn = System.currentTimeMillis(),
        )

        val id = if (sessionId != null) {
            dao.updateSession(entity)
            dao.deleteSets(sessionId)
            sessionId
        } else {
            dao.insertSession(entity)
        }

        dao.insertSets(
            entries.mapIndexed { index, entry ->
                WorkoutSetEntity(
                    sessionId = id,
                    ejercicio = entry.ejercicio.trim(),
                    series = entry.series.coerceAtLeast(0),
                    pesoKg = entry.pesoKg.coerceAtLeast(0.0),
                    repeticiones = entry.repeticiones.coerceAtLeast(0),
                    distanciaKm = entry.distanciaKm.coerceAtLeast(0.0),
                    tiempoMin = entry.tiempoMin.coerceAtLeast(0),
                    orden = index,
                )
            },
        )
        id
    }

    override suspend fun delete(sessionId: Long) = withContext(Dispatchers.IO) {
        dao.deleteWithSets(sessionId)
    }

    private fun WorkoutSessionEntity.toModel(): WorkoutSession = WorkoutSession(
        id = id,
        fecha = fecha,
        tipo = WorkoutType.fromToken(tipo),
        duracionMin = duracionMin,
        notas = notas,
    )

    private fun WorkoutSetEntity.toEntry(): WorkoutEntry = WorkoutEntry(
        ejercicio = ejercicio,
        series = series,
        pesoKg = pesoKg,
        repeticiones = repeticiones,
        distanciaKm = distanciaKm,
        tiempoMin = tiempoMin,
    )
}
