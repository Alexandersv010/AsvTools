package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.ClientAccountDao
import com.alexandersv010.asvtools.data.local.entity.ClientAccountEntity
import com.alexandersv010.asvtools.feature.clients.ClientAccount
import com.alexandersv010.asvtools.feature.clients.ClientAccountInput
import com.alexandersv010.asvtools.feature.clients.ClientAccountStatus
import com.alexandersv010.asvtools.feature.clients.ClientCipherException
import com.alexandersv010.asvtools.feature.clients.ClientPasswordCipher
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Repositorio de cuentas de clientes.
 *
 * La contraseña se cifra al guardar y solo se descifra para mostrarla o
 * copiarla. La lista nunca la incluye.
 */
interface ClientAccountRepository {

    fun observeAll(): Flow<List<ClientAccount>>

    suspend fun get(accountId: Long): ClientAccount?

    /** Correos ya guardados, para no repetir la propuesta. */
    suspend fun emails(): List<String>

    suspend fun add(input: ClientAccountInput): Long

    suspend fun update(accountId: Long, input: ClientAccountInput)

    suspend fun delete(accountId: Long)

    suspend fun setStatus(accountId: Long, status: ClientAccountStatus)

    /** Descifra la contraseña justo cuando el usuario la pide. */
    suspend fun password(accountId: Long): String
}

/** Implementación sobre Room con la contraseña cifrada en el Keystore. */
@Singleton
class RoomClientAccountRepository @Inject constructor(
    private val dao: ClientAccountDao,
    private val cipher: ClientPasswordCipher,
) : ClientAccountRepository {

    override fun observeAll(): Flow<List<ClientAccount>> = dao.observeAll().map { rows ->
        rows.map { row -> row.toModel() }
    }

    override suspend fun get(accountId: Long): ClientAccount? = withContext(Dispatchers.IO) {
        dao.getById(accountId)?.toModel()
    }

    override suspend fun emails(): List<String> = withContext(Dispatchers.IO) {
        dao.getAll().map { row -> row.correo }
    }

    override suspend fun add(input: ClientAccountInput): Long = withContext(Dispatchers.IO) {
        val encrypted = cipher.encrypt(input.password)
        val now = System.currentTimeMillis()
        dao.insert(
            ClientAccountEntity(
                cliente = input.cliente.trim(),
                correo = input.correo.trim(),
                etiqueta = input.etiqueta.trim(),
                estado = ClientAccountStatus.PENDING.token,
                notas = input.notas.trim(),
                contrasenaCifrada = encrypted.cipherText,
                iv = encrypted.iv,
                creadoEn = now,
                estadoCambiadoEn = now,
            ),
        )
    }

    override suspend fun update(accountId: Long, input: ClientAccountInput) =
        withContext(Dispatchers.IO) {
            val current = dao.getById(accountId) ?: return@withContext
            val encrypted = cipher.encrypt(input.password)
            dao.update(
                current.copy(
                    cliente = input.cliente.trim(),
                    correo = input.correo.trim(),
                    etiqueta = input.etiqueta.trim(),
                    notas = input.notas.trim(),
                    contrasenaCifrada = encrypted.cipherText,
                    iv = encrypted.iv,
                ),
            )
        }

    override suspend fun delete(accountId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(accountId)
    }

    override suspend fun setStatus(accountId: Long, status: ClientAccountStatus) =
        withContext(Dispatchers.IO) {
            dao.updateStatus(accountId, status.token, System.currentTimeMillis())
        }

    override suspend fun password(accountId: Long): String = withContext(Dispatchers.IO) {
        val row = dao.getById(accountId) ?: throw ClientCipherException("La cuenta ya no existe.")
        cipher.decrypt(row.contrasenaCifrada, row.iv)
    }

    private fun ClientAccountEntity.toModel(): ClientAccount = ClientAccount(
        id = id,
        cliente = cliente,
        correo = correo,
        etiqueta = etiqueta,
        estado = ClientAccountStatus.fromToken(estado),
        notas = notas,
        password = null,
        creadoEn = creadoEn,
        estadoCambiadoEn = estadoCambiadoEn,
    )
}
