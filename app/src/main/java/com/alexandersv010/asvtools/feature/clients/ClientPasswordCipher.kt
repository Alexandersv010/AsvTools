package com.alexandersv010.asvtools.feature.clients

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/** Error de cifrado o descifrado; nunca incluye la contraseña. */
class ClientCipherException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/** Contraseña cifrada y su IV, ambos en Base64 listos para Room. */
data class EncryptedPassword(
    val cipherText: String,
    val iv: String,
)

/**
 * Cifra y descifra con AES-256-GCM.
 *
 * La parte pura recibe la clave, así se prueba en JVM con una clave de prueba y
 * el Keystore solo aparece en la app real. Nunca se registra en los logs ni se
 * guarda el texto en claro.
 */
object AesGcmBox {

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_BITS = 128

    fun encrypt(plainText: String, key: SecretKey): EncryptedPassword {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encoder = Base64.getEncoder()
        return EncryptedPassword(
            cipherText = encoder.encodeToString(encrypted),
            iv = encoder.encodeToString(cipher.iv),
        )
    }

    fun decrypt(cipherText: String, iv: String, key: SecretKey): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(TAG_BITS, Base64.getDecoder().decode(iv)),
        )
        val decrypted = cipher.doFinal(Base64.getDecoder().decode(cipherText))
        return String(decrypted, Charsets.UTF_8)
    }
}

/**
 * Cifra la contraseña de una cuenta de cliente con una clave propia del
 * Android Keystore, distinta de la de TOTP.
 *
 * La clave no es exportable y no pide contraseña maestra. Si el Keystore falla,
 * se lanza [ClientCipherException] y la cuenta no se guarda: nunca se escribe
 * la contraseña en claro.
 */
@Singleton
class ClientPasswordCipher @Inject constructor() {

    fun encrypt(plainText: String): EncryptedPassword = try {
        AesGcmBox.encrypt(plainText, secretKey())
    } catch (error: Exception) {
        throw ClientCipherException("No se pudo cifrar la contraseña del cliente.", error)
    }

    fun decrypt(cipherText: String, iv: String): String = try {
        AesGcmBox.decrypt(cipherText, iv, secretKey())
    } catch (error: Exception) {
        throw ClientCipherException("No se pudo descifrar la contraseña del cliente.", error)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { entry ->
            return entry.secretKey
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "asvtools_client_password"
        const val KEY_SIZE_BITS = 256
    }
}
