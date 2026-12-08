package com.alexandersv010.asvtools.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alexandersv010.asvtools.data.local.entity.TotpAccountEntity
import kotlinx.coroutines.flow.Flow

/** Acceso a las cuentas TOTP, siempre ordenadas por el puesto elegido. */
@Dao
interface TotpAccountDao {

    @Insert
    suspend fun insert(account: TotpAccountEntity): Long

    @Query("SELECT * FROM totp_accounts ORDER BY orden ASC, id ASC")
    fun observeAccounts(): Flow<List<TotpAccountEntity>>

    @Query("SELECT * FROM totp_accounts ORDER BY orden ASC, id ASC")
    suspend fun getAll(): List<TotpAccountEntity>

    @Query("SELECT COALESCE(MAX(orden), -1) FROM totp_accounts")
    suspend fun maxOrden(): Int

    @Query("UPDATE totp_accounts SET orden = :orden WHERE id = :accountId")
    suspend fun updateOrden(accountId: Long, orden: Int)

    @Query("DELETE FROM totp_accounts WHERE id = :accountId")
    suspend fun deleteById(accountId: Long)
}
