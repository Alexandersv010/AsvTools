package com.alexandersv010.asvtools.feature.totp

import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Vectores de la RFC 6238 (apéndice B).
 *
 * Los secretos son las cadenas ASCII de 20, 32 y 64 bytes que usa la RFC y los
 * códigos son de 8 dígitos, como en sus tablas.
 */
class TotpGeneratorTest {

    private val sha1Secret = "12345678901234567890".toByteArray(StandardCharsets.US_ASCII)
    private val sha256Secret = "12345678901234567890123456789012".toByteArray(StandardCharsets.US_ASCII)
    private val sha512Secret =
        "1234567890123456789012345678901234567890123456789012345678901234"
            .toByteArray(StandardCharsets.US_ASCII)

    private fun config(algorithm: TotpAlgorithm) = TotpConfig(
        digits = 8,
        period = 30,
        algorithm = algorithm,
    )

    @Test
    fun `SHA-1 con los vectores de la RFC`() {
        val config = config(TotpAlgorithm.SHA1)
        val expected = mapOf(
            59L to "94287082",
            1111111109L to "07081804",
            1111111111L to "14050471",
            1234567890L to "89005924",
            2000000000L to "69279037",
            20000000000L to "65353130",
        )

        expected.forEach { (time, code) ->
            assertEquals(
                "tiempo $time",
                code,
                TotpGenerator.generate(sha1Secret, time, config),
            )
        }
    }

    @Test
    fun `SHA-256 con los vectores de la RFC`() {
        val config = config(TotpAlgorithm.SHA256)
        val expected = mapOf(
            59L to "46119246",
            1111111109L to "68084774",
            1111111111L to "67062674",
            1234567890L to "91819424",
            2000000000L to "90698825",
            20000000000L to "77737706",
        )

        expected.forEach { (time, code) ->
            assertEquals(
                "tiempo $time",
                code,
                TotpGenerator.generate(sha256Secret, time, config),
            )
        }
    }

    @Test
    fun `SHA-512 con los vectores de la RFC`() {
        val config = config(TotpAlgorithm.SHA512)
        val expected = mapOf(
            59L to "90693936",
            1111111109L to "25091201",
            1111111111L to "99943326",
            1234567890L to "93441116",
            2000000000L to "38618901",
            20000000000L to "47863826",
        )

        expected.forEach { (time, code) ->
            assertEquals(
                "tiempo $time",
                code,
                TotpGenerator.generate(sha512Secret, time, config),
            )
        }
    }

    @Test
    fun `seis digitos son los ultimos del vector de ocho`() {
        val six = TotpConfig(digits = 6, period = 30, algorithm = TotpAlgorithm.SHA1)
        assertEquals("287082", TotpGenerator.generate(sha1Secret, 59L, six))
    }

    @Test
    fun `el contador usa la ventana del periodo`() {
        assertEquals(1L, TotpGenerator.counterFor(59L, 30))
        assertEquals(2L, TotpGenerator.counterFor(60L, 30))
        assertEquals(1L, TotpGenerator.counterFor(90L, 60))
    }

    @Test
    fun `la cuenta atras va de periodo a uno`() {
        assertEquals(30, TotpGenerator.secondsRemaining(0L, 30))
        assertEquals(1, TotpGenerator.secondsRemaining(29_000L, 30))
        assertEquals(30, TotpGenerator.secondsRemaining(30_000L, 30))
        assertEquals(60, TotpGenerator.secondsRemaining(0L, 60))
        assertEquals(45, TotpGenerator.secondsRemaining(15_000L, 60))
    }

    @Test
    fun `el progreso del periodo va de cero a uno`() {
        assertEquals(0f, TotpGenerator.periodProgress(0L, 30), 0.0001f)
        assertEquals(0.5f, TotpGenerator.periodProgress(15_000L, 30), 0.0001f)
        assertEquals(0.5f, TotpGenerator.periodProgress(30_000L, 60), 0.0001f)
    }
}
