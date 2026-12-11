package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alexandersv010.asvtools.data.local.entity.ClientAccountEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las cuentas de clientes, de la más nueva a la más antigua. */
@Dao
interface ClientAccountDao {

    @Insert
    suspend fun insert(account: ClientAccountEntity): Long

    @Update
    suspend fun update(account: ClientAccountEntity)

    @Query("SELECT * FROM client_accounts ORDER BY creadoEn DESC, id DESC")
    fun observeAll(): Flow<List<ClientAccountEntity>>

    @Query("SELECT * FROM client_accounts ORDER BY creadoEn DESC, id DESC")
    suspend fun getAll(): List<ClientAccountEntity>

    @Query("SELECT * FROM client_accounts WHERE id = :accountId")
    suspend fun getById(accountId: Long): ClientAccountEntity?

    @Query(
        "UPDATE client_accounts SET estado = :estado, estadoCambiadoEn = :changedAt " +
            "WHERE id = :accountId",
    )
    suspend fun updateStatus(accountId: Long, estado: String, changedAt: Long)

    @Query("DELETE FROM client_accounts WHERE id = :accountId")
    suspend fun deleteById(accountId: Long)
}
