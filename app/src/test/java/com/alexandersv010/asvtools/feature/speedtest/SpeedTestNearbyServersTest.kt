package com.alexandersv010.asvtools.feature.speedtest

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas JVM de la lista cercana: validación, JSON, selección, caché y refresco. */
class SpeedTestNearbyServersTest {

    private fun entry(
        id: String = "madrid",
        name: String = "Propio · Madrid",
        country: String = "España",
        downloadUrl: String = "https://speed.example.com/down",
        uploadUrl: String = "https://speed.example.com/up",
        pingHost: String = "speed.example.com",
        pingPort: Int = 443,
    ) = SpeedTestNearbyServer(id, name, country, downloadUrl, uploadUrl, pingHost, pingPort)

    private fun entryJson(
        id: String = "madrid",
        name: String = "Propio · Madrid",
        country: String = "España",
        downloadUrl: String = "https://speed.example.com/down",
        uploadUrl: String = "https://speed.example.com/up",
        pingHost: String = "speed.example.com",
        pingPort: String = "443",
    ): String = """{"id":"$id","name":"$name","country":"$country",""" +
        """"downloadUrl":"$downloadUrl","uploadUrl":"$uploadUrl",""" +
        """"pingHost":"$pingHost","pingPort":$pingPort}"""

    private fun json(vararg entries: String): String =
        """{"format":1,"servers":[${entries.joinToString(",")}]}"""

    private class FakeCache(initial: String? = null) {
        var text: String? = initial
        var updatedAt: Long? = null
    }

    private fun core(
        cache: FakeCache,
        now: Long = 1_000L,
        fetch: suspend () -> String?,
    ) = SpeedTestNearbyServersCore(
        fetch = fetch,
        readCache = { cache.text },
        writeCache = { text, updatedAt ->
            cache.text = text
            cache.updatedAt = updatedAt
        },
        now = { now },
    )

    // --- Validación ---

    @Test
    fun `valid nearby server passes validation`() {
        assertTrue(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio · Madrid",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 443,
            ),
        )
        assertTrue(SpeedTestTargetsValidation.isValidPort(1))
        assertTrue(SpeedTestTargetsValidation.isValidPort(65535))
    }

    @Test
    fun `nearby server requires https in both urls`() {
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio",
                downloadUrl = "http://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 443,
            ),
        )
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 443,
            ),
        )
    }

    @Test
    fun `nearby server rejects host with scheme and port out of range`() {
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "https://speed.example.com",
                pingPort = 443,
            ),
        )
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 0,
            ),
        )
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 65536,
            ),
        )
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "Propio",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = null,
            ),
        )
    }

    @Test
    fun `nearby server requires id and name`() {
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "  ",
                name = "Propio",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 443,
            ),
        )
        assertFalse(
            SpeedTestTargetsValidation.isValidNearbyServer(
                id = "madrid",
                name = "",
                downloadUrl = "https://speed.example.com/down",
                uploadUrl = "https://speed.example.com/up",
                pingHost = "speed.example.com",
                pingPort = 443,
            ),
        )
    }

    // --- JSON ---

    @Test
    fun `parse reads a valid entry with all fields`() {
        val parsed = SpeedTestNearbyServersJson.parse(json(entryJson()))
        assertNotNull(parsed)
        assertEquals(listOf(entry()), parsed)
    }

    @Test
    fun `parse accepts the documented file with description and empty list`() {
        val parsed = SpeedTestNearbyServersJson.parse(
            """{"format":1,"description":"Lista propia","servers":[]}""",
        )
        assertEquals(emptyList<SpeedTestNearbyServer>(), parsed)
    }

    @Test
    fun `parse skips invalid entries and keeps valid ones`() {
        val parsed = SpeedTestNearbyServersJson.parse(
            json(
                entryJson(id = "ok"),
                entryJson(id = "http", downloadUrl = "http://speed.example.com/down"),
                entryJson(id = "scheme", uploadUrl = "speed.example.com/up"),
                entryJson(id = "host", pingHost = "https://speed.example.com"),
                entryJson(id = "port", pingPort = "70000"),
                entryJson(id = "ok2", pingHost = "otro.example.com"),
            ),
        )
        assertEquals(listOf("ok", "ok2"), parsed?.map { server -> server.id })
    }

    @Test
    fun `parse keeps the first entry when the id is repeated`() {
        val parsed = SpeedTestNearbyServersJson.parse(
            json(
                entryJson(id = "madrid", name = "Primero"),
                entryJson(id = "madrid", name = "Segundo"),
            ),
        )
        assertEquals(1, parsed?.size)
        assertEquals("Primero", parsed?.first()?.name)
    }

    @Test
    fun `parse returns null when json is broken or has no servers array`() {
        assertNull(SpeedTestNearbyServersJson.parse("<html>no es json</html>"))
        assertNull(SpeedTestNearbyServersJson.parse("""{"format":1}"""))
        assertNull(SpeedTestNearbyServersJson.parse("""[]"""))
        assertNull(SpeedTestNearbyServersJson.parse("""{"servers":"nada"}"""))
        assertNull(SpeedTestNearbyServersJson.parse(""))
    }

    @Test
    fun `parse accepts pingPort written as text and trims fields`() {
        val parsed = SpeedTestNearbyServersJson.parse(
            json(entryJson(id = " madrid ", pingHost = " speed.example.com ", pingPort = "\"8443\"")),
        )
        assertEquals(1, parsed?.size)
        assertEquals("madrid", parsed?.first()?.id)
        assertEquals("speed.example.com", parsed?.first()?.pingHost)
        assertEquals(8443, parsed?.first()?.pingPort)
    }

    @Test
    fun `encode and parse roundtrip`() {
        val servers = listOf(
            entry(id = "madrid", pingPort = 443),
            entry(id = "barna", name = "Propio · Barcelona", pingHost = "bcn.example.com", pingPort = 8443),
        )
        val decoded = SpeedTestNearbyServersJson.parse(SpeedTestNearbyServersJson.encode(servers))
        assertEquals(servers, decoded)
    }

    @Test
    fun `nearby server converts to the test protocol`() {
        val server = entry().toSpeedTestServer()
        assertTrue(server.isNearby)
        assertFalse(server.isCustom)
        assertEquals("nearby:madrid", server.id)
        assertTrue(server.supportsUpload)
        assertEquals("https://speed.example.com/down", server.downloadUrl)
        assertEquals("https://speed.example.com/up", server.uploadUrl)
        assertEquals("speed.example.com", server.latencyHost)
        assertEquals(443, server.latencyPort)
    }

    // --- Selección por latencia ---

    @Test
    fun `select picks the server with the lowest median latency`() = runBlocking {
        val slow = entry(id = "slow", pingHost = "slow.example")
        val fast = entry(id = "fast", pingHost = "fast.example")
        val samples = mapOf(
            "slow.example" to mutableListOf(120L, 110L, 130L),
            "fast.example" to mutableListOf(90L, 15L, 25L),
        )
        val chosen = SpeedTestNearbySelection.select(
            servers = listOf(slow, fast),
            nowMs = { 0L },
            probe = { host, _, _ -> samples.getValue(host).removeAt(0) },
        )
        assertEquals(fast, chosen)
    }

    @Test
    fun `select makes three probes per server with the default timeout`() = runBlocking {
        val server = entry(pingHost = "a.example.com", pingPort = 8443)
        val calls = mutableListOf<Triple<String, Int, Long>>()
        val chosen = SpeedTestNearbySelection.select(
            servers = listOf(server),
            nowMs = { 0L },
            probe = { host, port, timeout ->
                calls.add(Triple(host, port, timeout))
                30L
            },
        )
        assertEquals(server, chosen)
        assertEquals(3, calls.size)
        assertTrue(calls.all { call -> call.first == "a.example.com" && call.second == 8443 })
        assertTrue(calls.all { call -> call.third == SpeedTestNearbySelection.PROBE_TIMEOUT_MS })
    }

    @Test
    fun `select skips a server when a probe fails`() = runBlocking {
        val broken = entry(id = "broken", pingHost = "broken.example")
        val ok = entry(id = "ok", pingHost = "ok.example")
        val failedHosts = mutableListOf<String>()
        val chosen = SpeedTestNearbySelection.select(
            servers = listOf(broken, ok),
            nowMs = { 0L },
            probe = { host, _, _ ->
                failedHosts.add(host)
                if (host == "broken.example") null else 40L
            },
        )
        assertEquals(ok, chosen)
        assertEquals(1, failedHosts.count { host -> host == "broken.example" })
    }

    @Test
    fun `select returns null when no server answers so the test falls back to Cloudflare`() =
        runBlocking {
            val chosen = SpeedTestNearbySelection.select(
                servers = listOf(entry(id = "a"), entry(id = "b")),
                nowMs = { 0L },
                probe = { _, _, _ -> null },
            )
            assertNull(chosen)
            assertEquals("cloudflare", SpeedTestServerCatalog.cloudflare.id)
        }

    @Test
    fun `select tries the next candidate when https verification fails`() = runBlocking {
        val fast = entry(id = "fast", pingHost = "fast.example")
        val slow = entry(id = "slow", pingHost = "slow.example")
        val verified = mutableListOf<String>()
        val chosen = SpeedTestNearbySelection.select(
            servers = listOf(slow, fast),
            nowMs = { 0L },
            probe = { host, _, _ -> if (host == "fast.example") 10L else 50L },
            verify = { server, _ ->
                verified.add(server.id)
                server.id != "fast"
            },
        )
        assertEquals(slow, chosen)
        assertEquals(listOf("fast", "slow"), verified)
    }

    @Test
    fun `select returns null when no candidate passes https verification`() = runBlocking {
        val chosen = SpeedTestNearbySelection.select(
            servers = listOf(entry(id = "a"), entry(id = "b")),
            nowMs = { 0L },
            probe = { _, _, _ -> 25L },
            verify = { _, _ -> false },
        )
        assertNull(chosen)
    }

    @Test
    fun `select stops probing at the time cap`() = runBlocking {
        var clock = 0L
        val servers = listOf(
            entry(id = "a", pingHost = "a.example"),
            entry(id = "b", pingHost = "b.example"),
            entry(id = "c", pingHost = "c.example"),
        )
        val probedHosts = mutableListOf<String>()
        val timeouts = mutableListOf<Long>()
        val chosen = SpeedTestNearbySelection.select(
            servers = servers,
            probesPerServer = 3,
            probeTimeoutMs = 1_000L,
            probeBudgetMs = 2_500L,
            nowMs = { clock },
            probe = { host, _, timeout ->
                probedHosts.add(host)
                timeouts.add(timeout)
                clock += 1_000L
                50L
            },
        )
        assertEquals(servers.first(), chosen)
        assertEquals(listOf("a.example", "a.example", "a.example"), probedHosts)
        assertEquals(listOf(1_000L, 1_000L, 500L), timeouts)
    }

    @Test
    fun `select does not probe when the budget is already gone`() = runBlocking {
        var probes = 0
        var clockCalls = 0
        val chosen = SpeedTestNearbySelection.select(
            servers = listOf(entry()),
            nowMs = { if (clockCalls++ == 0) 0L else 3_000L },
            probe = { _, _, _ ->
                probes++
                10L
            },
        )
        assertNull(chosen)
        assertEquals(0, probes)
    }

    @Test
    fun `select returns null for an empty list`() = runBlocking {
        val chosen = SpeedTestNearbySelection.select(
            servers = emptyList(),
            probe = { _, _, _ -> 10L },
        )
        assertNull(chosen)
    }

    // --- Caché y refresco ---

    @Test
    fun `refresh downloads validates and saves the list in cache`() = runBlocking {
        val cache = FakeCache()
        val result = core(cache) { json(entryJson(id = "madrid")) }.refresh()

        assertEquals(SpeedTestNearbyRefreshResult.Updated(1), result)
        val saved = SpeedTestNearbyServersJson.parse(cache.text.orEmpty())
        assertEquals(listOf(entry(id = "madrid")), saved)
        assertEquals(1_000L, cache.updatedAt)
    }

    @Test
    fun `refresh keeps the previous cache when the download fails`() = runBlocking {
        val previous = SpeedTestNearbyServersJson.encode(listOf(entry(id = "old")))
        val cache = FakeCache(initial = previous)

        val result = core(cache) { null }.refresh()

        assertEquals(SpeedTestNearbyRefreshResult.Failed(cachedCount = 1), result)
        assertEquals(previous, cache.text)
        assertNull(cache.updatedAt)
    }

    @Test
    fun `refresh keeps the cache when the downloaded json is broken`() = runBlocking {
        val previous = SpeedTestNearbyServersJson.encode(listOf(entry(id = "old")))
        val cache = FakeCache(initial = previous)

        val result = core(cache) { "<html>error 404</html>" }.refresh()

        assertEquals(SpeedTestNearbyRefreshResult.Failed(cachedCount = 1), result)
        assertEquals(previous, cache.text)
    }

    @Test
    fun `refresh keeps the cache when the fetch throws`() = runBlocking {
        val previous = SpeedTestNearbyServersJson.encode(listOf(entry(id = "old")))
        val cache = FakeCache(initial = previous)

        val result = core(cache) { error("sin red") }.refresh()

        assertEquals(SpeedTestNearbyRefreshResult.Failed(cachedCount = 1), result)
        assertEquals(previous, cache.text)
    }

    @Test
    fun `refresh replaces the cache with an empty list when the config is empty`() = runBlocking {
        val previous = SpeedTestNearbyServersJson.encode(listOf(entry(id = "old")))
        val cache = FakeCache(initial = previous)

        val result = core(cache) { """{"format":1,"servers":[]}""" }.refresh()

        assertEquals(SpeedTestNearbyRefreshResult.Updated(0), result)
        assertEquals(emptyList<SpeedTestNearbyServer>(), SpeedTestNearbyServersJson.parse(cache.text.orEmpty()))
        assertEquals(1_000L, cache.updatedAt)
    }

    @Test
    fun `refresh filters invalid entries before saving`() = runBlocking {
        val cache = FakeCache()
        val result = core(cache) {
            json(
                entryJson(id = "ok"),
                entryJson(id = "bad", downloadUrl = "http://speed.example.com/down"),
            )
        }.refresh()

        assertEquals(SpeedTestNearbyRefreshResult.Updated(1), result)
        val saved = SpeedTestNearbyServersJson.parse(cache.text.orEmpty())
        assertEquals(listOf("ok"), saved?.map { server -> server.id })
    }

    @Test
    fun `cached reads valid entries from cache and skips invalid ones`() = runBlocking {
        val cache = FakeCache(
            initial = json(
                entryJson(id = "ok"),
                entryJson(id = "bad", pingHost = "speed.example.com:443"),
            ),
        )
        assertEquals(listOf("ok"), core(cache) { null }.cached().map { server -> server.id })
    }

    @Test
    fun `cached is empty when the cache is empty or broken`() = runBlocking {
        assertTrue(core(FakeCache(initial = null)) { null }.cached().isEmpty())
        assertTrue(core(FakeCache(initial = "no es json")) { null }.cached().isEmpty())
    }
}
