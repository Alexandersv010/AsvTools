package com.alexandersv010.asvtools.feature.printers

import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Cifrado AES-256-GCM de la clave de API con una clave de prueba, sin Keystore. */
class PrinterKeyBoxTest {

    private fun testKey(): SecretKey = KeyGenerator
        .getInstance("AES")
        .apply { init(256) }
        .generateKey()

    @Test
    fun `la clave de api vuelve igual tras cifrar y descifrar`() {
        val key = testKey()
        val apiKey = "a1b2c3d4e5f6a7b8c9d0e1f2a3b4c5d6"

        val encrypted = PrinterKeyBox.encrypt(apiKey, key)
        val decrypted = PrinterKeyBox.decrypt(encrypted, key)

        assertEquals(apiKey, decrypted)
    }

    @Test
    fun `el texto cifrado no contiene la clave de api`() {
        val encrypted = PrinterKeyBox.encrypt("clave-octoprint-1234", testKey())

        assertFalse(encrypted.cipherText.contains("clave-octoprint-1234"))
        assertNotEquals("clave-octoprint-1234", encrypted.cipherText)
        assertTrue(encrypted.iv.isNotBlank())
    }

    @Test
    fun `dos cifrados de la misma clave usan iv distinto`() {
        val key = testKey()

        val first = PrinterKeyBox.encrypt("clave-octoprint-1234", key)
        val second = PrinterKeyBox.encrypt("clave-octoprint-1234", key)

        assertNotEquals(first.iv, second.iv)
        assertNotEquals(first.cipherText, second.cipherText)
    }

    @Test
    fun `un texto cifrado alterado no se descifra`() {
        val key = testKey()
        val encrypted = PrinterKeyBox.encrypt("clave-octoprint-1234", key)
        val tampered = EncryptedPrinterKey(
            cipherText = encrypted.cipherText.dropLast(4) + "AAAA",
            iv = encrypted.iv,
        )

        try {
            PrinterKeyBox.decrypt(tampered, key)
            fail("El texto alterado no debe descifrarse")
        } catch (_: Exception) {
            // Esperado: GCM detecta la manipulación.
        }
    }

    @Test
    fun `otra clave no descifra la clave de api`() {
        val encrypted = PrinterKeyBox.encrypt("clave-octoprint-1234", testKey())

        try {
            PrinterKeyBox.decrypt(encrypted, testKey())
            fail("Otra clave no debe descifrar")
        } catch (_: Exception) {
            // Esperado.
        }
    }
}
