package com.alexandersv010.asvtools.feature.codes.barcode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Validación de los cinco formatos de código de barras. */
class BarcodeRulesTest {

    @Test
    fun `code 128 acepta ascii imprimible y rechaza caracteres de control`() {
        assertNull(BarcodeRules.validate(BarcodeType.CODE_128, "Pedido-2026/07"))
        assertEquals(BarcodeError.EMPTY, BarcodeRules.validate(BarcodeType.CODE_128, "   "))
        assertEquals(
            BarcodeError.INVALID_CHARS,
            BarcodeRules.validate(BarcodeType.CODE_128, "hola\u0007mundo"),
        )
        assertEquals(
            BarcodeError.TOO_LONG,
            BarcodeRules.validate(BarcodeType.CODE_128, "A".repeat(BarcodeRules.MAX_LENGTH + 1)),
        )
    }

    @Test
    fun `code 39 admite mayusculas digitos y signos y pasa a mayusculas`() {
        assertNull(BarcodeRules.validate(BarcodeType.CODE_39, "abc-123 $/+%."))
        assertEquals("ABC-123", BarcodeRules.content(BarcodeType.CODE_39, "  abc-123 "))
        assertEquals(
            BarcodeError.INVALID_CHARS,
            BarcodeRules.validate(BarcodeType.CODE_39, "abc_123"),
        )
        assertEquals(BarcodeError.EMPTY, BarcodeRules.validate(BarcodeType.CODE_39, ""))
    }

    @Test
    fun `ean 13 valida longitud y digito de control`() {
        assertNull(BarcodeRules.validate(BarcodeType.EAN_13, "4006381333931"))
        assertEquals("4006381333931", BarcodeRules.content(BarcodeType.EAN_13, "4006381333931"))
        assertEquals(
            BarcodeError.EAN13_CHECK,
            BarcodeRules.validate(BarcodeType.EAN_13, "4006381333932"),
        )
        assertEquals(
            BarcodeError.EAN13_LENGTH,
            BarcodeRules.validate(BarcodeType.EAN_13, "12345"),
        )
        assertEquals(
            BarcodeError.INVALID_CHARS,
            BarcodeRules.validate(BarcodeType.EAN_13, "40063813339A1"),
        )
    }

    @Test
    fun `ean 13 completa el digito de control cuando se escriben doce cifras`() {
        assertNull(BarcodeRules.validate(BarcodeType.EAN_13, "400638133393"))
        assertEquals("4006381333931", BarcodeRules.content(BarcodeType.EAN_13, "400638133393"))
        assertEquals(1, BarcodeRules.checkDigit("400638133393"))
    }

    @Test
    fun `ean 8 valida longitud y digito de control`() {
        assertNull(BarcodeRules.validate(BarcodeType.EAN_8, "96385074"))
        assertEquals(
            BarcodeError.EAN8_CHECK,
            BarcodeRules.validate(BarcodeType.EAN_8, "96385075"),
        )
        assertEquals(
            BarcodeError.EAN8_LENGTH,
            BarcodeRules.validate(BarcodeType.EAN_8, "123456"),
        )
        assertEquals("96385074", BarcodeRules.content(BarcodeType.EAN_8, "9638507"))
        assertEquals(4, BarcodeRules.checkDigit("9638507"))
    }

    @Test
    fun `itf exige cifras en numero par y dentro del limite`() {
        assertNull(BarcodeRules.validate(BarcodeType.ITF, "123456"))
        assertEquals(
            BarcodeError.ITF_LENGTH,
            BarcodeRules.validate(BarcodeType.ITF, "12345"),
        )
        assertEquals(
            BarcodeError.ITF_LENGTH,
            BarcodeRules.validate(BarcodeType.ITF, "1".repeat(16)),
        )
        assertEquals(
            BarcodeError.INVALID_CHARS,
            BarcodeRules.validate(BarcodeType.ITF, "12A4"),
        )
        assertEquals(BarcodeError.EMPTY, BarcodeRules.validate(BarcodeType.ITF, ""))
    }

    @Test
    fun `content devuelve null si el texto no es valido`() {
        assertNull(BarcodeRules.content(BarcodeType.EAN_13, "123"))
        assertNull(BarcodeRules.content(BarcodeType.ITF, "123"))
    }
}
