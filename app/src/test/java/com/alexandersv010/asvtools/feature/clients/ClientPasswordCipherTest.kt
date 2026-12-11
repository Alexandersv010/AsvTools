package com.alexandersv010.asvtools.feature.clients

import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Cifrado y descifrado AES-256-GCM con una clave de prueba, sin Keystore. */
class ClientPasswordCipherTest {

    private fun testKey(): SecretKey = KeyGenerator
        .getInstance("AES")
        .apply { init(256) }
        .generateKey()

    @Test
    fun `la contrasena vuelve igual tras cifrar y descifrar`() {
        val key = testKey()
        val plain = "faro-mesa-73"

        val encrypted = AesGcmBox.encrypt(plain, key)
        val decrypted = AesGcmBox.decrypt(encrypted.cipherText, encrypted.iv, key)

        assertEquals(plain, decrypted)
    }

    @Test
    fun `el texto cifrado no contiene la contrasena`() {
        val encrypted = AesGcmBox.encrypt("rojo-luna-42", testKey())

        assertTrue(encrypted.cipherText.isNotEmpty())
        assertTrue(encrypted.iv.isNotEmpty())
        assertNotEquals("rojo-luna-42", encrypted.cipherText)
    }

    @Test
    fun `dos cifrados de la misma contrasena usan IV distinto`() {
        val key = testKey()

        val first = AesGcmBox.encrypt("faro-mesa-73", key)
        val second = AesGcmBox.encrypt("faro-mesa-73", key)

        assertNotEquals(first.iv, second.iv)
        assertNotEquals(first.cipherText, second.cipherText)
    }

    @Test
    fun `un texto cifrado alterado no se descifra`() {
        val key = testKey()
        val encrypted = AesGcmBox.encrypt("faro-mesa-73", key)
        val tampered = encrypted.cipherText.dropLast(4) + "AAAA"

        try {
            AesGcmBox.decrypt(tampered, encrypted.iv, key)
            fail("El texto alterado no debe descifrarse")
        } catch (_: Exception) {
            // Esperado: GCM detecta la manipulación.
        }
    }

    @Test
    fun `otra clave no descifra el texto`() {
        val encrypted = AesGcmBox.encrypt("faro-mesa-73", testKey())

        try {
            AesGcmBox.decrypt(encrypted.cipherText, encrypted.iv, testKey())
            fail("Otra clave no debe descifrar")
        } catch (_: Exception) {
            // Esperado.
        }
    }
}
