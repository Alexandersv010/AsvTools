package com.alexandersv010.asvtools.feature.totp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Parseo de enlaces `otpauth://totp/...` y sus errores. */
class OtpauthParserTest {

    private val secret = "JBSWY3DPEHPK3PXP"

    private fun success(raw: String): TotpAccountDraft {
        val result = OtpauthParser.parse(raw)
        assertTrue("Se esperaba un enlace válido: $raw", result is OtpauthResult.Success)
        return (result as OtpauthResult.Success).account
    }

    private fun error(raw: String): OtpauthError {
        val result = OtpauthParser.parse(raw)
        assertTrue("Se esperaba un error: $raw", result is OtpauthResult.Failure)
        return (result as OtpauthResult.Failure).error
    }

    @Test
    fun `lee emisor, cuenta y parametros completos`() {
        val account = success(
            "otpauth://totp/Example:alice@example.com?secret=$secret" +
                "&issuer=Example&digits=8&period=60&algorithm=SHA256",
        )

        assertEquals("Example", account.issuer)
        assertEquals("alice@example.com", account.account)
        assertEquals(secret, account.secretBase32)
        assertEquals(8, account.config.digits)
        assertEquals(60, account.config.period)
        assertEquals(TotpAlgorithm.SHA256, account.config.algorithm)
    }

    @Test
    fun `aplica los valores por defecto`() {
        val account = success("otpauth://totp/alice@example.com?secret=$secret")

        assertEquals("", account.issuer)
        assertEquals("alice@example.com", account.account)
        assertEquals(6, account.config.digits)
        assertEquals(30, account.config.period)
        assertEquals(TotpAlgorithm.SHA1, account.config.algorithm)
    }

    @Test
    fun `decodifica el emisor y la cuenta codificados en la URL`() {
        val account = success(
            "otpauth://totp/My%20App:alice%40example.com?secret=$secret&issuer=My%20App",
        )

        assertEquals("My App", account.issuer)
        assertEquals("alice@example.com", account.account)
    }

    @Test
    fun `acepta el esquema en mayusculas y el secreto con espacios`() {
        val account = success("OTPAUTH://TOTP/Example:alice?secret=jbswy3dpehpk3pxp")

        assertEquals("Example", account.issuer)
        assertEquals("alice", account.account)
        assertEquals(secret, account.secretBase32)
    }

    @Test
    fun `el parametro issuer manda sobre la etiqueta`() {
        val account = success(
            "otpauth://totp/Old:alice@example.com?secret=$secret&issuer=Nuevo",
        )

        assertEquals("Nuevo", account.issuer)
        assertEquals("alice@example.com", account.account)
    }

    @Test
    fun `rechaza HOTP`() {
        assertEquals(
            OtpauthError.NOT_TOTP,
            error("otpauth://hotp/alice?secret=$secret&counter=1"),
        )
    }

    @Test
    fun `rechaza lo que no es otpauth`() {
        assertEquals(OtpauthError.NOT_OTPAUTH, error("https://example.com/totp"))
        assertEquals(OtpauthError.NOT_OTPAUTH, error(""))
    }

    @Test
    fun `rechaza la falta de secreto`() {
        assertEquals(OtpauthError.MISSING_SECRET, error("otpauth://totp/alice?issuer=Example"))
    }

    @Test
    fun `rechaza un secreto Base32 invalido`() {
        assertEquals(OtpauthError.INVALID_SECRET, error("otpauth://totp/alice?secret=1111!!"))
        assertEquals(OtpauthError.INVALID_SECRET, error("otpauth://totp/alice?secret="))
        assertEquals(OtpauthError.INVALID_SECRET, error("otpauth://totp/alice?secret=ABC"))
    }

    @Test
    fun `rechaza digitos no admitidos`() {
        assertEquals(
            OtpauthError.INVALID_DIGITS,
            error("otpauth://totp/alice?secret=$secret&digits=7"),
        )
        assertEquals(
            OtpauthError.INVALID_DIGITS,
            error("otpauth://totp/alice?secret=$secret&digits=ocho"),
        )
    }

    @Test
    fun `rechaza periodos no admitidos`() {
        assertEquals(
            OtpauthError.INVALID_PERIOD,
            error("otpauth://totp/alice?secret=$secret&period=45"),
        )
        assertEquals(
            OtpauthError.INVALID_PERIOD,
            error("otpauth://totp/alice?secret=$secret&period=x"),
        )
    }

    @Test
    fun `rechaza algoritmos no admitidos`() {
        assertEquals(
            OtpauthError.INVALID_ALGORITHM,
            error("otpauth://totp/alice?secret=$secret&algorithm=MD5"),
        )
    }

    @Test
    fun `sin etiqueta usa el emisor como cuenta`() {
        val account = success("otpauth://totp/?secret=$secret&issuer=Example")

        assertEquals("Example", account.issuer)
        assertEquals("Example", account.account)
    }

    @Test
    fun `el nombre visible no repite el emisor`() {
        val account = success("otpauth://totp/Example:Example?secret=$secret")

        assertEquals("Example", account.label)
    }

    @Test
    fun `el Base32 acepta relleno y minusculas`() {
        val account = success("otpauth://totp/Example:alice?secret=jbswy3dpehpk3pxp====")

        assertEquals(secret, account.secretBase32)
        assertEquals(10, Base32.decode(account.secretBase32)?.size)
    }
}
