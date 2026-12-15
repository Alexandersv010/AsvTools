package com.alexandersv010.asvtools.feature.printers

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.alexandersv010.asvtools.feature.clients.AesGcmBox
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

/** Clave de API cifrada tal y como se guarda en Room. */
data class EncryptedPrinterKey(
    val cipherText: String,
    val iv: String,
)

class PrinterCipherException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Cifrado de la clave de API de las impresoras con AES-256-GCM y una clave
 * propia en Android Keystore (alias [KEY_ALIAS]), igual que se hace con el
 * TOTP. Room solo guarda el texto cifrado y el IV en Base64.
 */
@Singleton
class PrinterKeyCipher @Inject constructor() {

    fun encrypt(apiKey: String): EncryptedPrinterKey = try {
        PrinterKeyBox.encrypt(apiKey, secretKey())
    } catch (e: Exception) {
        throw PrinterCipherException("No se pudo cifrar la clave de la impresora.", e)
    }

    fun decrypt(cipherText: String, iv: String): String = try {
        PrinterKeyBox.decrypt(EncryptedPrinterKey(cipherText, iv), secretKey())
    } catch (e: Exception) {
        throw PrinterCipherException("No se pudo descifrar la clave de la impresora.", e)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(specification)
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "asvtools_printer_api_key"
    }
}

/** Lógica pura de cifrado AES-256-GCM de la clave de API, probada en JVM. */
object PrinterKeyBox {

    fun encrypt(apiKey: String, key: SecretKey): EncryptedPrinterKey {
        val encrypted = AesGcmBox.encrypt(apiKey, key)
        return EncryptedPrinterKey(cipherText = encrypted.cipherText, iv = encrypted.iv)
    }

    fun decrypt(encrypted: EncryptedPrinterKey, key: SecretKey): String =
        AesGcmBox.decrypt(encrypted.cipherText, encrypted.iv, key)
}
