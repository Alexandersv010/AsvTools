package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.ClientVisitEntity
import kotlinx.coroutines.flow.Flow

/** Visita con el nombre del cliente, ya unida para la lista global. */
data class ClientVisitWithClient(
    val id: Long,
    val clientId: Long,
    val clientName: String,
    val visitAt: Long,
    val work: String,
    val device: String,
)

/** Acceso a las visitas de los clientes, de la más reciente a la más antigua. */
@Dao
interface ClientVisitDao {

    @Insert
    suspend fun insert(visit: ClientVisitEntity): Long

    @Query(
        """
        SELECT v.`id` AS `id`, v.`clientId` AS `clientId`, c.`cliente` AS `clientName`,
            v.`visitAt` AS `visitAt`, v.`work` AS `work`, v.`device` AS `device`
        FROM `client_visits` v
        INNER JOIN `client_accounts` c ON c.`id` = v.`clientId`
        ORDER BY v.`visitAt` DESC, v.`id` DESC
        """,
    )
    fun observeAll(): Flow<List<ClientVisitWithClient>>

    @Query("DELETE FROM client_visits WHERE id = :visitId")
    suspend fun deleteById(visitId: Long)
}
