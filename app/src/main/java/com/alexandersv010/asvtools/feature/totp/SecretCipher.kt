package com.alexandersv010.asvtools.feature.totp

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/** Error de cifrado o descifrado; nunca incluye el secreto ni su valor. */
class SecretCipherException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/** Texto cifrado y su IV, ambos en Base64 listos para Room. */
data class EncryptedSecret(
    val cipherText: String,
    val iv: String,
)

/**
 * Cifra el secreto TOTP con AES-GCM y una clave del Android Keystore.
 *
 * La clave se genera en el Keystore del dispositivo, no es exportable y no
 * necesita contraseña maestra: el usuario no tiene que recordar nada. Si el
 * Keystore falla o la clave se invalida, se lanza [SecretCipherException] y
 * quien llama debe mostrar el error; nunca se guarda el secreto en claro.
 */
@Singleton
class SecretCipher @Inject constructor() {

    fun encrypt(plainText: String): EncryptedSecret = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        EncryptedSecret(
            cipherText = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP),
        )
    } catch (error: Exception) {
        throw SecretCipherException("No se pudo cifrar el secreto 2FA.", error)
    }

    fun decrypt(cipherText: String, iv: String): String = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(TAG_BITS, Base64.decode(iv, Base64.NO_WRAP)),
        )
        val decrypted = cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP))
        String(decrypted, Charsets.UTF_8)
    } catch (error: Exception) {
        throw SecretCipherException("No se pudo descifrar el secreto 2FA.", error)
    }

    /** Clave del Keystore; se crea la primera vez y se reutiliza siempre. */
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
        const val KEY_ALIAS = "asvtools_totp_secret"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAG_BITS = 128
        const val KEY_SIZE_BITS = 256
    }
}
