package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.TotpAccountEntity
import com.alexandersv010.asvtools.feature.totp.TotpAccountDraft
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio de cuentas TOTP.
 *
 * El secreto se cifra al guardar y se descifra solo cuando hace falta generar
 * el código. No hay ninguna operación que lo exponga en claro fuera de la app.
 */
interface TotpRepository {

    fun observeAccounts(): Flow<List<TotpAccountEntity>>

    /** Cifra el secreto y guarda la cuenta al final del orden actual. */
    suspend fun add(draft: TotpAccountDraft): Long

    suspend fun delete(accountId: Long)

    /** Mueve una cuenta arriba (-1) o abajo (+1). */
    suspend fun move(accountId: Long, offset: Int)

    /** Descifra el secreto en Base32; lanza si el Keystore falla. */
    suspend fun decryptSecret(account: TotpAccountEntity): String

    // TODO(1.7.0): exportación/importación de cuentas TOTP. Pendiente de
    // diseño y sin implementar a propósito en esta pieza: sería un archivo
    // propio cifrado que el usuario elige guardar y volver a abrir. Nada de
    // copia en la nube ni de sincronización automática.
}
