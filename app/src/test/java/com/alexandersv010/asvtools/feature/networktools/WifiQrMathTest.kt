package com.alexandersv010.asvtools.feature.networktools

import com.alexandersv010.asvtools.feature.networktools.wifiqr.WifiQrError
import com.alexandersv010.asvtools.feature.networktools.wifiqr.WifiQrMath
import com.alexandersv010.asvtools.feature.networktools.wifiqr.WifiQrSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pruebas del formato `WIFI:T:...;S:...;P:...;;` y de su validación. */
class WifiQrMathTest {

    @Test
    fun `genera el texto WPA basico`() {
        val text = WifiQrMath.format("MiRed", "secreto123", WifiQrSecurity.WPA)

        assertEquals("WIFI:T:WPA;S:MiRed;P:secreto123;;", text)
    }

    @Test
    fun `escapa punto y coma, coma, dos puntos, comillas y barra invertida`() {
        val text = WifiQrMath.format("Mi;Red", "a,b:c\"d\\e", WifiQrSecurity.WPA)

        assertEquals("WIFI:T:WPA;S:Mi\\;Red;P:a\\,b\\:c\\\"d\\\\e;;", text)
        assertEquals("a\\;b\\,c\\:d\\\"e\\\\f", WifiQrMath.escape("a;b,c:d\"e\\f"))
    }

    @Test
    fun `genera WEP sin minimo de ocho caracteres`() {
        val text = WifiQrMath.format("Taller", "clave1", WifiQrSecurity.WEP)

        assertEquals("WIFI:T:WEP;S:Taller;P:clave1;;", text)
    }

    @Test
    fun `genera red abierta sin contrasena`() {
        val text = WifiQrMath.format("Invitados", "", WifiQrSecurity.OPEN)

        assertEquals("WIFI:T:nopass;S:Invitados;;", text)
    }

    @Test
    fun `recorta espacios del SSID pero no de la contrasena`() {
        val text = WifiQrMath.format("  MiRed  ", " secreto1", WifiQrSecurity.WPA)

        assertEquals("WIFI:T:WPA;S:MiRed;P: secreto1;;", text)
    }

    @Test
    fun `valida SSID y contrasena segun la seguridad`() {
        assertEquals(WifiQrError.SSID_EMPTY, WifiQrMath.validate("   ", "secreto123", WifiQrSecurity.WPA))
        assertEquals(WifiQrError.PASSWORD_EMPTY, WifiQrMath.validate("MiRed", "", WifiQrSecurity.WPA))
        assertEquals(WifiQrError.PASSWORD_SHORT, WifiQrMath.validate("MiRed", "1234567", WifiQrSecurity.WPA))
        assertNull(WifiQrMath.validate("MiRed", "12345678", WifiQrSecurity.WPA))
        assertNull(WifiQrMath.validate("MiRed", "clave", WifiQrSecurity.WEP))
        assertEquals(WifiQrError.PASSWORD_EMPTY, WifiQrMath.validate("MiRed", "", WifiQrSecurity.WEP))
        assertNull(WifiQrMath.validate("MiRed", "", WifiQrSecurity.OPEN))
    }

    @Test
    fun `no genera texto si los datos no son validos`() {
        assertNull(WifiQrMath.format("", "secreto123", WifiQrSecurity.WPA))
        assertNull(WifiQrMath.format("MiRed", "corta", WifiQrSecurity.WPA))
        assertNull(WifiQrMath.format("MiRed", "", WifiQrSecurity.WEP))
    }

    @Test
    fun `incluye la marca de red oculta`() {
        assertEquals(
            "WIFI:T:WPA;S:MiRed;P:secreto123;H:true;;",
            WifiQrMath.format("MiRed", "secreto123", WifiQrSecurity.WPA, hidden = true),
        )
        assertEquals(
            "WIFI:T:nopass;S:Oculta;H:true;;",
            WifiQrMath.format("Oculta", "", WifiQrSecurity.OPEN, hidden = true),
        )
    }

    @Test
    fun `lee un QR de WiFi generado con red oculta`() {
        val parsed = WifiQrMath.parse("WIFI:T:WPA;S:MiRed;P:secreto123;H:true;;")
        assertEquals("MiRed", parsed?.ssid)
        assertEquals("secreto123", parsed?.password)
        assertEquals(WifiQrSecurity.WPA, parsed?.security)
        assertEquals(true, parsed?.hidden)
        val open = WifiQrMath.parse("WIFI:T:nopass;S:Invitados;;")
        assertEquals(WifiQrSecurity.OPEN, open?.security)
        assertEquals("", open?.password)
        assertEquals(false, open?.hidden)
    }

    @Test
    fun `lee QR con campos en otro orden y caracteres escapados`() {
        val parsed = WifiQrMath.parse("WIFI:S:Mi\\;Red;P:a,b:c;T:WEP;;")
        assertEquals("Mi;Red", parsed?.ssid)
        assertEquals("a,b:c", parsed?.password)
        assertEquals(WifiQrSecurity.WEP, parsed?.security)
    }

    @Test
    fun `rechaza textos que no son un QR de WiFi valido`() {
        assertNull(WifiQrMath.parse("https://ejemplo.com"))
        assertNull(WifiQrMath.parse("WIFI:T:WPA;S:;;"))
        assertNull(WifiQrMath.parse("WIFI:T:WPA;S:MiRed;;"))
        assertNull(WifiQrMath.parse(""))
    }
}
