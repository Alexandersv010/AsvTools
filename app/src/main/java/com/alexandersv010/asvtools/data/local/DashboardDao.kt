package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Query

/**
 * Consultas de lectura del cuadro de mando.
 *
 * Solo cuenta días con actividad de salud (entrenamiento, meditación, ánimo o
 * pausa activa) y no cambia ninguna tabla. La racha se calcula en
 * [com.alexandersv010.asvtools.feature.dashboard.DashboardMath] para poder
 * probarla sin emulador.
 */
@Dao
interface DashboardDao {

    /** Días con actividad de salud en formato `AAAA-MM-DD`, del más nuevo al más antiguo. */
    @Query(
        """
        SELECT DISTINCT day FROM (
            SELECT strftime('%Y-%m-%d', fecha / 1000, 'unixepoch', 'localtime') AS day
                FROM workout_sessions
            UNION ALL
            SELECT strftime('%Y-%m-%d', inicio / 1000, 'unixepoch', 'localtime')
                FROM meditation_sessions
            UNION ALL
            SELECT strftime('%Y-%m-%d', fecha / 1000, 'unixepoch', 'localtime')
                FROM mood_entries
            UNION ALL
            SELECT strftime('%Y-%m-%d', fecha / 1000, 'unixepoch', 'localtime')
                FROM active_breaks
        )
        WHERE day IS NOT NULL
        ORDER BY day DESC
        LIMIT 400
        """,
    )
    suspend fun healthDays(): List<String>
}
