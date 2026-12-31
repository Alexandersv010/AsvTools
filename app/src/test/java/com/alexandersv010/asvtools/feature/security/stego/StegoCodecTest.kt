package com.alexandersv010.asvtools.feature.security.stego

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Esteganografía LSB, cifrado opcional y validaciones de capacidad. */
class StegoCodecTest {

    private val width = 64
    private val height = 48

    private fun pixels(): IntArray = IntArray(width * height) { index ->
        val alpha = 0xFF shl 24
        val red = (index * 37 + 11) and 0xFF
        val green = (index * 63 + 29) and 0xFF
        val blue = (index * 17 + 5) and 0xFF
        alpha or (red shl 16) or (green shl 8) or blue
    }

    @Test
    fun `un mensaje plano se oculta y se lee igual`() {
        val source = pixels()
        val message = "Hola, AsvTools. Mensaje corto sin cifrar."
        val encoded = StegoCodec.encode(source, width, height, message, password = null)
        assertTrue(encoded is StegoEncodeResult.Success)
        encoded as StegoEncodeResult.Success

        val decoded = StegoCodec.decode(encoded.pixels, width, height, password = null)
        assertEquals(
            StegoDecodeResult.Success(message = message, encrypted = false),
            decoded,
        )
    }

    @Test
    fun `el texto con acentos y emojis sobrevive en UTF-8`() {
        val source = pixels()
        val message = "Estación 🚀 señal ✓"
        val encoded = StegoCodec.encode(source, width, height, message, password = null)
            as StegoEncodeResult.Success
        val decoded = StegoCodec.decode(encoded.pixels, width, height, null)
        assertEquals(StegoDecodeResult.Success(message, false), decoded)
    }

    @Test
    fun `el mensaje cifrado exige la misma contrasena`() {
        val source = pixels()
        val message = "Clave guardada solo en la imagen"
        val encoded = StegoCodec.encode(source, width, height, message, password = "secreto-123")
            as StegoEncodeResult.Success

        assertEquals(
            StegoDecodeResult.Success(message = message, encrypted = true),
            StegoCodec.decode(encoded.pixels, width, height, "secreto-123"),
        )
        assertEquals(
            StegoDecodeResult.WrongPassword,
            StegoCodec.decode(encoded.pixels, width, height, "otra-clave"),
        )
        assertEquals(
            StegoDecodeResult.PasswordRequired,
            StegoCodec.decode(encoded.pixels, width, height, null),
        )
        assertEquals(
            StegoDecodeResult.PasswordRequired,
            StegoCodec.decode(encoded.pixels, width, height, ""),
        )
    }

    @Test
    fun `solo cambian los bits menos significativos y el alfa queda igual`() {
        val source = pixels()
        val encoded = StegoCodec.encode(source, width, height, "ABC", "pw")
            as StegoEncodeResult.Success
        val encodedPixels = encoded.pixels

        assertEquals(source.size, encodedPixels.size)
        for (index in source.indices) {
            val alpha = (source[index] ushr 24) and 0xFF
            val encodedAlpha = (encodedPixels[index] ushr 24) and 0xFF
            assertEquals(alpha, encodedAlpha)

            val changed = source[index] xor encodedPixels[index]
            assertEquals("El alfa cambió en $index", 0, changed and 0xFF000000.toInt())
            assertEquals("Cambió un bit alto en $index", 0, changed and 0x00FEFEFE)
        }
        assertNotEquals(source.toList(), encodedPixels.toList())
    }

    @Test
    fun `una imagen sin mensaje devuelve NoMessage`() {
        assertEquals(
            StegoDecodeResult.NoMessage,
            StegoCodec.decode(pixels(), width, height, null),
        )
    }

    @Test
    fun `el texto vacio y las imagenes invalidas se rechazan`() {
        assertEquals(
            StegoEncodeResult.EmptyMessage,
            StegoCodec.encode(pixels(), width, height, "", null),
        )
        assertEquals(
            StegoEncodeResult.InvalidImage,
            StegoCodec.encode(IntArray(4), 0, 0, "hola", null),
        )
        assertEquals(
            StegoEncodeResult.InvalidImage,
            StegoCodec.encode(IntArray(4), 10, 10, "hola", null),
        )
        assertEquals(
            StegoEncodeResult.MessageTooLong,
            StegoCodec.encode(pixels(), width, height, "a".repeat(StegoCodec.MAX_MESSAGE_CHARS + 1), null),
        )
        assertEquals(
            StegoDecodeResult.InvalidImage,
            StegoCodec.decode(IntArray(4), 0, 10, null),
        )
    }

    @Test
    fun `si el texto no cabe se informa del tamano necesario`() {
        val tiny = IntArray(16) { index -> 0xFF000000.toInt() or index }
        val result = StegoCodec.encode(tiny, 4, 4, "mensaje demasiado largo", null)
        assertTrue(result is StegoEncodeResult.TooLarge)
        result as StegoEncodeResult.TooLarge
        assertEquals(StegoCodec.HEADER_BYTES + "mensaje demasiado largo".toByteArray().size, result.requiredBytes)
        assertEquals(StegoCodec.capacityBytes(4, 4), result.availableBytes)
        assertEquals(0, StegoCodec.maxMessageBytes(4, 4, encrypted = false))
    }

    @Test
    fun `la capacidad y el tamano previsto cuadran`() {
        assertEquals((width * height * 3) / 8, StegoCodec.capacityBytes(width, height))
        assertEquals(StegoCodec.capacityBytes(width, height) - StegoCodec.HEADER_BYTES, StegoCodec.maxPayloadBytes(width, height))
        assertEquals(
            "hola".toByteArray().size + StegoCodec.ENCRYPT_OVERHEAD_BYTES,
            StegoCodec.payloadSizeFor("hola", encrypted = true),
        )
        assertEquals("hola".toByteArray().size, StegoCodec.payloadSizeFor("hola", encrypted = false))
        assertEquals(0, StegoCodec.capacityBytes(0, 10))
    }

    @Test
    fun `una cabecera danada o una longitud imposible se detectan`() {
        val encoded = StegoCodec.encode(pixels(), width, height, "hola", null)
            as StegoEncodeResult.Success

        val brokenMagic = encoded.pixels.copyOf()
        brokenMagic[0] = brokenMagic[0] xor (1 shl 16)
        assertEquals(
            StegoDecodeResult.NoMessage,
            StegoCodec.decode(brokenMagic, width, height, null),
        )

        val brokenVersion = encoded.pixels.copyOf()
        // Byte 4 de la cabecera: canal 32 = píxel 10, canal azul (LSB en bit 0).
        brokenVersion[10] = brokenVersion[10] xor 1
        assertEquals(
            StegoDecodeResult.UnsupportedVersion,
            StegoCodec.decode(brokenVersion, width, height, null),
        )

        val hugeLength = encoded.pixels.copyOf()
        // La longitud ocupa los bytes 6..9 (32 bits, MSB primero): se pone a 0x7FFFFFFF.
        for (bit in 1..31) {
            val channel = (6 * 8) + bit
            val pixelIndex = channel / 3
            val channelIndex = channel % 3
            val shift = 16 - channelIndex * 8
            hugeLength[pixelIndex] = hugeLength[pixelIndex] or (1 shl shift)
        }
        assertEquals(
            StegoDecodeResult.Corrupt,
            StegoCodec.decode(hugeLength, width, height, null),
        )
    }

    @Test
    fun `el mensaje cifrado no aparece en claro en los pixeles`() {
        val source = pixels()
        val message = "CONTRASENA-SECRETA"
        val encoded = StegoCodec.encode(source, width, height, message, "clave")
            as StegoEncodeResult.Success
        val decoded = StegoCodec.decode(encoded.pixels, width, height, "clave")
        assertTrue(decoded is StegoDecodeResult.Success)
        assertTrue((decoded as StegoDecodeResult.Success).encrypted)
        assertFalse(encoded.pixels.contentEquals(source))
    }
}
