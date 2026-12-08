package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.TotpAccountDao
import com.alexandersv010.asvtools.data.local.entity.TotpAccountEntity
import com.alexandersv010.asvtools.feature.totp.SecretCipher
import com.alexandersv010.asvtools.feature.totp.TotpAccountDraft
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Implementación de [TotpRepository] sobre Room.
 *
 * Si el Keystore no puede cifrar, la excepción sube tal cual y la cuenta no se
 * inserta: nunca se guarda el secreto en claro ni a medias.
 */
@Singleton
class RoomTotpRepository @Inject constructor(
    private val dao: TotpAccountDao,
    private val cipher: SecretCipher,
) : TotpRepository {

    override fun observeAccounts(): Flow<List<TotpAccountEntity>> = dao.observeAccounts()

    override suspend fun add(draft: TotpAccountDraft): Long = withContext(Dispatchers.IO) {
        val encrypted = cipher.encrypt(draft.secretBase32)
        val nextOrder = dao.maxOrden() + 1
        dao.insert(
            TotpAccountEntity(
                emisor = draft.issuer,
                cuenta = draft.account,
                secretoCifrado = encrypted.cipherText,
                iv = encrypted.iv,
                digitos = draft.config.digits,
                periodo = draft.config.period,
                algoritmo = draft.config.algorithm.token,
                orden = nextOrder,
                creado = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun delete(accountId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(accountId)
    }

    override suspend fun move(accountId: Long, offset: Int) = withContext(Dispatchers.IO) {
        val accounts = dao.getAll()
        val index = accounts.indexOfFirst { account -> account.id == accountId }
        if (index < 0) return@withContext

        val targetIndex = index + offset
        if (targetIndex !in accounts.indices) return@withContext

        val current = accounts[index]
        val target = accounts[targetIndex]
        dao.updateOrden(current.id, target.orden)
        dao.updateOrden(target.id, current.orden)
    }

    override suspend fun decryptSecret(account: TotpAccountEntity): String =
        withContext(Dispatchers.IO) {
            cipher.decrypt(account.secretoCifrado, account.iv)
        }
}
