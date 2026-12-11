package com.alexandersv010.asvtools.feature.speedtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas JVM de la validación del servidor propio y del servidor activo. */
class SpeedTestTargetsTest {

    private fun server(
        id: String,
        name: String = id,
        uploadUrl: String? = "https://$id.example/up",
        latencyPort: Int = 443,
    ) = SpeedTestServer(
        id = id,
        name = name,
        region = "Prueba",
        downloadUrl = "https://$id.example/down",
        uploadUrl = uploadUrl,
        pingUrl = "https://$id.example/ping",
        latencyHost = "$id.example",
        latencyPort = latencyPort,
    )

    // --- URL ---

    @Test
    fun `https url with path and query is valid`() {
        assertEquals(
            SpeedTestUrlStatus.VALID,
            SpeedTestTargetsValidation.checkUrl("https://speed.cloudflare.com/__down?bytes=25000000"),
        )
    }

    @Test
    fun `http url is well formed but not secure`() {
        assertEquals(
            SpeedTestUrlStatus.NOT_SECURE,
            SpeedTestTargetsValidation.checkUrl("http://speed.example.com/down"),
        )
        assertFalse(SpeedTestTargetsValidation.isValidUrl("http://speed.example.com/down"))
    }

    @Test
    fun `url without scheme is malformed`() {
        assertEquals(
            SpeedTestUrlStatus.MALFORMED,
            SpeedTestTargetsValidation.checkUrl("speed.example.com/down"),
        )
    }

    @Test
    fun `url without host is malformed`() {
        assertEquals(
            SpeedTestUrlStatus.MALFORMED,
            SpeedTestTargetsValidation.checkUrl("https:///down"),
        )
    }

    @Test
    fun `url with spaces is malformed`() {
        assertEquals(
            SpeedTestUrlStatus.MALFORMED,
            SpeedTestTargetsValidation.checkUrl("https://speed example.com"),
        )
    }

    @Test
    fun `ftp url is malformed`() {
        assertEquals(
            SpeedTestUrlStatus.MALFORMED,
            SpeedTestTargetsValidation.checkUrl("ftp://speed.example.com/down"),
        )
    }

    @Test
    fun `empty url is empty`() {
        assertEquals(SpeedTestUrlStatus.EMPTY, SpeedTestTargetsValidation.checkUrl("   "))
    }

    @Test
    fun `url with surrounding spaces is trimmed before checking`() {
        assertTrue(
            SpeedTestTargetsValidation.isValidUrl("  https://speed.example.com/down  "),
        )
    }

    // --- Host ---

    @Test
    fun `plain host is valid`() {
        assertTrue(SpeedTestTargetsValidation.isValidHost("ams.speedtest.clouvider.net"))
        assertTrue(SpeedTestTargetsValidation.isValidHost("10.0.0.1"))
    }

    @Test
    fun `host with scheme slash colon or spaces is invalid`() {
        assertFalse(SpeedTestTargetsValidation.isValidHost("https://speed.example.com"))
        assertFalse(SpeedTestTargetsValidation.isValidHost("speed.example.com/down"))
        assertFalse(SpeedTestTargetsValidation.isValidHost("speed.example.com:443"))
        assertFalse(SpeedTestTargetsValidation.isValidHost("speed example.com"))
        assertFalse(SpeedTestTargetsValidation.isValidHost(""))
    }

    // --- Puerto ---

    @Test
    fun `port limits are respected`() {
        assertEquals(1, SpeedTestTargetsValidation.parsePort("1"))
        assertEquals(443, SpeedTestTargetsValidation.parsePort(" 443 "))
        assertEquals(65535, SpeedTestTargetsValidation.parsePort("65535"))
        assertNull(SpeedTestTargetsValidation.parsePort("0"))
        assertNull(SpeedTestTargetsValidation.parsePort("65536"))
        assertNull(SpeedTestTargetsValidation.parsePort(""))
        assertNull(SpeedTestTargetsValidation.parsePort("abc"))
    }

    // --- Formulario completo ---

    @Test
    fun `all fields are reported when the form is empty`() {
        val fields = SpeedTestTargetsValidation.invalidFields(
            downloadUrl = "",
            uploadUrl = "",
            latencyHost = "",
            latencyPort = "",
        )
        assertEquals(
            listOf(
                SpeedTestField.DOWNLOAD_URL,
                SpeedTestField.UPLOAD_URL,
                SpeedTestField.LATENCY_HOST,
                SpeedTestField.LATENCY_PORT,
            ),
            fields,
        )
    }

    @Test
    fun `valid form has no invalid fields`() {
        val fields = SpeedTestTargetsValidation.invalidFields(
            downloadUrl = "https://speed.example.com/down",
            uploadUrl = "https://speed.example.com/up",
            latencyHost = "speed.example.com",
            latencyPort = "443",
        )
        assertTrue(fields.isEmpty())
    }

    @Test
    fun `http download is reported even with a valid host and port`() {
        val fields = SpeedTestTargetsValidation.invalidFields(
            downloadUrl = "http://speed.example.com/down",
            uploadUrl = "https://speed.example.com/up",
            latencyHost = "speed.example.com",
            latencyPort = "443",
        )
        assertEquals(listOf(SpeedTestField.DOWNLOAD_URL), fields)
    }

    // --- Servidor personalizado ---

    @Test
    fun `custom server always exists and uses the saved targets`() {
        val targets = SpeedTestTargets(
            downloadUrl = "https://custom.example/down",
            uploadUrl = "https://custom.example/up",
            latencyHost = "custom.example",
            latencyPort = 8443,
        )
        val custom = SpeedTestServerCatalog.customServer(targets)

        assertTrue(custom.isCustom)
        assertEquals(SpeedTestServerCatalog.CUSTOM_ID, custom.id)
        assertEquals("https://custom.example/down", custom.downloadUrl)
        assertTrue(custom.supportsUpload)
        assertEquals("custom.example:8443", custom.hostLabel)
    }

    @Test
    fun `custom server drops an invalid upload url`() {
        val targets = SpeedTestTargets(uploadUrl = "http://custom.example/up")
        val custom = SpeedTestServerCatalog.customServer(targets)

        assertNull(custom.uploadUrl)
        assertFalse(custom.supportsUpload)
    }

    @Test
    fun `host label hides the default port`() {
        assertEquals("speed.example", server("speed").hostLabel)
    }

    // --- Servidor activo ---

    @Test
    fun `fixed server wins over the best ping`() {
        val slow = server("slow")
        val fast = server("fast")
        val resolved = SpeedTestServerResolver.resolve(
            selectedServerId = slow.id,
            catalog = listOf(slow, fast),
            pingByServerId = mapOf(slow.id to 90L, fast.id to 10L),
            fallback = fast,
        )
        assertEquals(slow, resolved)
    }

    @Test
    fun `auto picks the server with the lowest ping`() {
        val slow = server("slow")
        val fast = server("fast")
        val resolved = SpeedTestServerResolver.resolve(
            selectedServerId = SpeedTestServerCatalog.AUTO_ID,
            catalog = listOf(slow, fast),
            pingByServerId = mapOf(slow.id to 90L, fast.id to 10L),
            fallback = slow,
        )
        assertEquals(fast, resolved)
    }

    @Test
    fun `auto ignores servers that did not answer`() {
        val down = server("down")
        val up = server("up")
        val resolved = SpeedTestServerResolver.resolve(
            selectedServerId = SpeedTestServerCatalog.AUTO_ID,
            catalog = listOf(down, up),
            pingByServerId = mapOf(down.id to null, up.id to 120L),
            fallback = down,
        )
        assertEquals(up, resolved)
    }

    @Test
    fun `auto uses the fallback when no server answered`() {
        val first = server("first")
        val second = server("second")
        val resolved = SpeedTestServerResolver.resolve(
            selectedServerId = SpeedTestServerCatalog.AUTO_ID,
            catalog = listOf(first, second),
            pingByServerId = mapOf(first.id to null, second.id to null),
            fallback = first,
        )
        assertEquals(first, resolved)
    }

    @Test
    fun `unknown saved server falls back to the best ping`() {
        val a = server("a")
        val b = server("b")
        val resolved = SpeedTestServerResolver.resolve(
            selectedServerId = "gone",
            catalog = listOf(a, b),
            pingByServerId = mapOf(a.id to 50L, b.id to 30L),
            fallback = a,
        )
        assertEquals(b, resolved)
    }

    @Test
    fun `custom server can be the active one`() {
        val custom = SpeedTestServerCatalog.customServer(SpeedTestTargets())
        val cloudflare = server("cloudflare")
        val resolved = SpeedTestServerResolver.resolve(
            selectedServerId = SpeedTestServerCatalog.CUSTOM_ID,
            catalog = listOf(cloudflare, custom),
            pingByServerId = mapOf(cloudflare.id to 5L),
            fallback = cloudflare,
        )
        assertEquals(custom, resolved)
    }
}
