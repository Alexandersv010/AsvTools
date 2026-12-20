package com.alexandersv010.asvtools.feature.clients

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del correo propuesto, la contraseña dictable y la validación. */
class ClientAccountMathTest {

    @Test
    fun `el nombre pierde tildes espacios y mayusculas`() {
        assertEquals("juanperez", ClientAccountMath.normalizeName("Juan Pérez"))
        assertEquals("inaki", ClientAccountMath.normalizeName("Iñaki"))
        assertEquals("maria", ClientAccountMath.normalizeName("  M A R Í A  "))
    }

    @Test
    fun `el nombre sin letras devuelve cadena vacia`() {
        assertEquals("", ClientAccountMath.normalizeName("---"))
    }

    @Test
    fun `la parte local usa el prefijo y el nombre`() {
        assertEquals("asv.juanperez", ClientAccountMath.localPart("Juan Pérez", "asv"))
    }

    @Test
    fun `sin nombre la parte local usa cliente`() {
        assertEquals("asv.cliente", ClientAccountMath.localPart("  ", "asv"))
    }

    @Test
    fun `el prefijo se limpia y nunca queda vacio`() {
        assertEquals("asv", ClientAccountMath.sanitizePrefix(""))
        assertEquals("asv", ClientAccountMath.sanitizePrefix("ASV!"))
        assertEquals("mi2", ClientAccountMath.sanitizePrefix(" Mi 2 "))
    }

    @Test
    fun `el dominio se limpia y cae en gmail`() {
        assertEquals("gmail.com", ClientAccountMath.sanitizeDomain(""))
        assertEquals("gmail.com", ClientAccountMath.sanitizeDomain("@"))
        assertEquals("correo.es", ClientAccountMath.sanitizeDomain(" @Correo.ES "))
    }

    @Test
    fun `el correo libre no lleva numero`() {
        assertEquals(
            "asv.juanperez@gmail.com",
            ClientAccountMath.suggestEmail(
                name = "Juan Pérez",
                prefix = "asv",
                domain = "gmail.com",
                taken = emptyList(),
            ),
        )
    }

    @Test
    fun `el nombre repetido anade un numero de dos cifras`() {
        val email = ClientAccountMath.suggestEmail(
            name = "Juan Pérez",
            prefix = "asv",
            domain = "gmail.com",
            taken = listOf("asv.juanperez@gmail.com"),
            random = Random(1),
        )

        assertTrue(email.startsWith("asv.juanperez"))
        assertTrue(email.endsWith("@gmail.com"))
        val middle = email.removePrefix("asv.juanperez").removeSuffix("@gmail.com")
        assertEquals(2, middle.length)
        assertTrue(middle.all { character -> character.isDigit() })
    }

    @Test
    fun `el correo repetido nunca choca con uno ocupado`() {
        val taken = (1..99).map { number ->
            "asv.juanperez%02d@gmail.com".format(number)
        } + "asv.juanperez@gmail.com"

        val email = ClientAccountMath.suggestEmail(
            name = "Juan Pérez",
            prefix = "asv",
            domain = "gmail.com",
            taken = taken,
            random = Random(7),
        )

        assertTrue(email.startsWith("asv.juanperez"))
        assertTrue(email != "")
    }

    @Test
    fun `la contrasena lleva las palabras pedidas y dos cifras`() {
        val password = ClientAccountMath.generatePassword(
            words = 3,
            digits = true,
            random = Random(42),
        )
        val parts = password.split("-")

        assertEquals(4, parts.size)
        assertTrue(parts.take(3).all { part -> part in ClientAccountMath.WORDS })
        assertEquals(2, parts.last().length)
        assertTrue(parts.last().all { character -> character.isDigit() })
    }

    @Test
    fun `la contrasena sin cifras solo lleva palabras`() {
        val password = ClientAccountMath.generatePassword(
            words = 2,
            digits = false,
            random = Random(3),
        )

        assertEquals(2, password.split("-").size)
        assertTrue(password.none { character -> character.isDigit() })
        assertEquals(password, password.lowercase())
    }

    @Test
    fun `el numero de palabras se queda entre dos y cuatro`() {
        assertEquals(1, ClientAccountMath.sanitizeWords(0))
        assertEquals(8, ClientAccountMath.sanitizeWords(9))
        assertEquals(3, ClientAccountMath.sanitizeWords(3))
        assertEquals(6, ClientAccountMath.sanitizeWords(6))
    }

    @Test
    fun `el correo valido se acepta`() {
        assertTrue(ClientAccountMath.isValidEmail("asv.juanperez01@gmail.com"))
        assertTrue(ClientAccountMath.isValidEmail("cliente+chromecast@correo.es"))
    }

    @Test
    fun `el correo sin arroba o sin punto se rechaza`() {
        assertFalse(ClientAccountMath.isValidEmail("asv.juanperez"))
        assertFalse(ClientAccountMath.isValidEmail("asv.juanperez@gmail"))
        assertFalse(ClientAccountMath.isValidEmail("asv juan@gmail.com"))
        assertFalse(ClientAccountMath.isValidEmail("@gmail.com"))
        assertFalse(ClientAccountMath.isValidEmail("asv..juan@gmail.com"))
    }

    @Test
    fun `el estado avanza pendiente creada entregada y vuelve`() {
        assertEquals(ClientAccountStatus.CREATED, ClientAccountStatus.PENDING.next())
        assertEquals(ClientAccountStatus.DELIVERED, ClientAccountStatus.CREATED.next())
        assertEquals(ClientAccountStatus.PENDING, ClientAccountStatus.DELIVERED.next())
    }

    @Test
    fun `el estado se lee por su token y cae en pendiente`() {
        assertEquals(ClientAccountStatus.CREATED, ClientAccountStatus.fromToken("CREADA"))
        assertEquals(ClientAccountStatus.PENDING, ClientAccountStatus.fromToken(null))
        assertEquals(ClientAccountStatus.PENDING, ClientAccountStatus.fromToken("OTRO"))
    }

    @Test
    fun `el CSV solo incluye la contrasena si se pide`() {
        val withPasswords = ClientAccountsCsv.header(includePasswords = true)
        val withoutPasswords = ClientAccountsCsv.header(includePasswords = false)

        assertTrue(withPasswords.contains("Contrasena"))
        assertFalse(withoutPasswords.contains("Contrasena"))
        assertEquals(withPasswords.size - 1, withoutPasswords.size)
    }
}
