package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.MindDao
import com.alexandersv010.asvtools.data.local.entity.ActiveBreakEntity
import com.alexandersv010.asvtools.data.local.entity.MeditationSessionEntity
import com.alexandersv010.asvtools.data.local.entity.MoodEntryEntity
import com.alexandersv010.asvtools.data.local.entity.SleepCheckEntity
import com.alexandersv010.asvtools.feature.health.mind.ActiveBreak
import com.alexandersv010.asvtools.feature.health.mind.MeditationSession
import com.alexandersv010.asvtools.feature.health.mind.MoodEntry
import com.alexandersv010.asvtools.feature.health.mind.MoodTag
import com.alexandersv010.asvtools.feature.health.mind.SleepCheck
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Datos del grupo «Mente»: ánimo, meditación, sueño y pausas. */
interface MindRepository {

    fun observeMood(): Flow<List<MoodEntry>>

    suspend fun addMood(entry: MoodEntry): Long

    suspend fun deleteMood(id: Long)

    fun observeMeditation(): Flow<List<MeditationSession>>

    suspend fun addMeditation(session: MeditationSession): Long

    suspend fun sleepCheck(fecha: Long): SleepCheck?

    fun observeSleepChecks(): Flow<List<SleepCheck>>

    suspend fun saveSleepCheck(fecha: Long, habitos: Int)

    fun observeBreaks(): Flow<List<ActiveBreak>>

    suspend fun addBreak(fecha: Long)

    suspend fun breakCount(fecha: Long): Int
}

/** Implementación sobre Room. */
@Singleton
class RoomMindRepository @Inject constructor(
    private val dao: MindDao,
) : MindRepository {

    override fun observeMood(): Flow<List<MoodEntry>> = dao.observeMood().map { rows ->
        rows.map { row ->
            MoodEntry(
                id = row.id,
                fecha = row.fecha,
                animo = row.animo,
                etiqueta = MoodTag.fromToken(row.etiqueta),
                nota = row.nota,
            )
        }
    }

    override suspend fun addMood(entry: MoodEntry): Long = withContext(Dispatchers.IO) {
        dao.insertMood(
            MoodEntryEntity(
                fecha = entry.fecha,
                animo = entry.animo.coerceIn(1, 5),
                etiqueta = entry.etiqueta.token,
                nota = entry.nota.trim(),
                creadoEn = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun deleteMood(id: Long) = withContext(Dispatchers.IO) { dao.deleteMood(id) }

    override fun observeMeditation(): Flow<List<MeditationSession>> =
        dao.observeMeditation().map { rows ->
            rows.map { row ->
                MeditationSession(
                    id = row.id,
                    inicio = row.inicio,
                    duracionMin = row.duracionMin,
                    completada = row.completada,
                )
            }
        }

    override suspend fun addMeditation(session: MeditationSession): Long =
        withContext(Dispatchers.IO) {
            dao.insertMeditation(
                MeditationSessionEntity(
                    inicio = session.inicio,
                    duracionMin = session.duracionMin,
                    completada = session.completada,
                ),
            )
        }

    override suspend fun sleepCheck(fecha: Long): SleepCheck? = withContext(Dispatchers.IO) {
        dao.sleepCheck(fecha)?.let { row -> SleepCheck(row.fecha, row.habitos) }
    }

    override fun observeSleepChecks(): Flow<List<SleepCheck>> = dao.observeSleepChecks()
        .map { rows -> rows.map { row -> SleepCheck(row.fecha, row.habitos) } }

    override suspend fun saveSleepCheck(fecha: Long, habitos: Int) =
        withContext(Dispatchers.IO) {
            dao.upsertSleepCheck(SleepCheckEntity(fecha = fecha, habitos = habitos))
        }

    override fun observeBreaks(): Flow<List<ActiveBreak>> = dao.observeBreaks().map { rows ->
        rows.map { row -> ActiveBreak(row.id, row.fecha, row.creadoEn) }
    }

    override suspend fun addBreak(fecha: Long) = withContext(Dispatchers.IO) {
        dao.insertBreak(
            ActiveBreakEntity(fecha = fecha, creadoEn = System.currentTimeMillis()),
        )
        Unit
    }

    override suspend fun breakCount(fecha: Long): Int = withContext(Dispatchers.IO) {
        dao.breakCount(fecha)
    }
}
