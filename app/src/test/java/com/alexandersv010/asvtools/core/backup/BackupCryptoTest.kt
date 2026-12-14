package com.alexandersv010.asvtools.core.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cifrado y descifrado de la copia, sin Android ni emulador. */
class BackupCryptoTest {

    private val password = "asvtools-2026".toCharArray()

    private fun encrypt(text: String): ByteArray {
        val output = ByteArrayOutputStream()
        BackupCrypto.encrypt(
            plain = ByteArrayInputStream(text.toByteArray()),
            target = output,
            password = password.copyOf(),
        )
        return output.toByteArray()
    }

    @Test
    fun `ida y vuelta devuelve el mismo contenido`() {
        val source = """{"format":1,"tables":{"client_accounts":[]}}""" + "\n".repeat(5000)
        val encrypted = encrypt(source)
        val decrypted = ByteArrayOutputStream()

        BackupCrypto.decrypt(
            source = ByteArrayInputStream(encrypted),
            plain = decrypted,
            password = password.copyOf(),
        )

        assertArrayEquals(source.toByteArray(), decrypted.toByteArray())
    }

    @Test
    fun `el archivo empieza por la magia de AsvTools`() {
        val encrypted = encrypt("hola")

        assertTrue(encrypted.size > BackupCrypto.HEADER_SIZE)
        assertTrue(String(encrypted.copyOfRange(0, 8), Charsets.US_ASCII) == "ASVTBK01")
    }

    @Test
    fun `una contrasena distinta no abre la copia`() {
        val encrypted = encrypt("secreto")

        assertThrows(BackupPasswordException::class.java) {
            BackupCrypto.decrypt(
                source = ByteArrayInputStream(encrypted),
                plain = ByteArrayOutputStream(),
                password = "otra-clave".toCharArray(),
            )
        }
    }

    @Test
    fun `un archivo que no es una copia se rechaza`() {
        val bytes = "esto no es una copia".toByteArray()

        assertThrows(BackupFormatException::class.java) {
            BackupCrypto.decrypt(
                source = ByteArrayInputStream(bytes),
                plain = ByteArrayOutputStream(),
                password = password.copyOf(),
            )
        }
    }

    @Test
    fun `un archivo danado no se abre`() {
        val encrypted = encrypt("datos")
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 0x4F).toByte()

        assertThrows(BackupPasswordException::class.java) {
            BackupCrypto.decrypt(
                source = ByteArrayInputStream(encrypted),
                plain = ByteArrayOutputStream(),
                password = password.copyOf(),
            )
        }
    }
}
