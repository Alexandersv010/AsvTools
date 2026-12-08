package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una cuenta TOTP guardada.
 *
 * El secreto nunca se guarda en claro: [secretoCifrado] son los bytes de
 * AES-GCM en Base64 y [iv] el vector de inicialización de ese cifrado, con la
 * clave en el Android Keystore. [algoritmo] guarda el token estable
 * (`SHA1`, `SHA256` o `SHA512`) y [orden] el puesto elegido por el usuario.
 */
@Entity(tableName = "totp_accounts")
data class TotpAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val emisor: String,
    val cuenta: String,
    val secretoCifrado: String,
    val iv: String,
    val digitos: Int,
    val periodo: Int,
    val algoritmo: String,
    val orden: Int,
    val creado: Long,
)
