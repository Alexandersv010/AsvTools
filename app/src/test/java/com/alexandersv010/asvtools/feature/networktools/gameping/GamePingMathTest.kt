package com.alexandersv010.asvtools.feature.networktools.gameping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamePingMathTest {

    private fun server(id: String, name: String = id) = GameServer(
        id = id,
        name = name,
        host = "example.com",
        port = 443,
        zone = "Global",
    )

    private fun result(id: String, median: Long?) = GamePingResult(
        server = server(id),
        stats = median?.let { value ->
            GamePingStats(
                minMs = value,
                medianMs = value,
                meanMs = value,
                jitterMs = 0,
                lossPercent = 0.0,
                sent = 5,
                received = 5,
            )
        },
    )

    @Test
    fun `el numero de intentos por defecto es cinco`() {
        assertEquals(5, GamePingMath.DEFAULT_ATTEMPTS)
        assertEquals(5, GamePingMath.clampAttempts(5))
    }

    @Test
    fun `los intentos se recortan entre tres y veinte`() {
        assertEquals(3, GamePingMath.clampAttempts(0))
        assertEquals(3, GamePingMath.clampAttempts(-4))
        assertEquals(20, GamePingMath.clampAttempts(99))
    }

    @Test
    fun `un host normal es valido`() {
        assertTrue(GamePingMath.isValidHost("auth.riotgames.com"))
        assertTrue(GamePingMath.isValidHost("8.8.8.8"))
        assertFalse(GamePingMath.isValidHost(""))
        assertFalse(GamePingMath.isValidHost("dos palabras.com"))
        assertFalse(GamePingMath.isValidHost("host:443"))
    }

    @Test
    fun `el puerto va de uno a 65535`() {
        assertTrue(GamePingMath.isValidPort(443))
        assertTrue(GamePingMath.isValidPort(25565))
        assertFalse(GamePingMath.isValidPort(0))
        assertFalse(GamePingMath.isValidPort(70000))
        assertFalse(GamePingMath.isValidPort(null))
    }

    @Test
    fun `las estadisticas de cinco respuestas`() {
        val stats = GamePingMath.stats(listOf(20L, 30L, 40L, 50L, 60L), attempts = 5)!!

        assertEquals(20L, stats.minMs)
        assertEquals(40L, stats.medianMs)
        assertEquals(40L, stats.meanMs)
        assertEquals(5, stats.received)
        assertEquals(0.0, stats.lossPercent, 0.001)
    }

    @Test
    fun `la mediana de un numero par promedia el centro`() {
        assertEquals(25L, GamePingMath.median(listOf(10L, 20L, 30L, 40L)))
        assertEquals(20L, GamePingMath.median(listOf(10L, 20L, 30L)))
        assertEquals(0L, GamePingMath.median(emptyList()))
    }

    @Test
    fun `el jitter es la media de las diferencias`() {
        assertEquals(10L, GamePingMath.jitter(listOf(10L, 20L, 10L, 20L)))
        assertEquals(0L, GamePingMath.jitter(listOf(50L)))
        assertEquals(0L, GamePingMath.jitter(emptyList()))
    }

    @Test
    fun `la perdida cuenta los intentos sin respuesta`() {
        val stats = GamePingMath.stats(listOf(25L, 35L, 45L), attempts = 6)!!

        assertEquals(3, stats.received)
        assertEquals(50.0, stats.lossPercent, 0.001)
    }

    @Test
    fun `sin respuestas no hay estadisticas`() {
        assertNull(GamePingMath.stats(emptyList(), attempts = 5))
        assertNull(GamePingMath.stats(listOf(10L), attempts = 0))
    }

    @Test
    fun `la tabla pone primero los que responden y de menor latencia`() {
        val ranked = GamePingMath.rank(
            listOf(result("lento", 90), result("sin", null), result("rapido", 20)),
        )

        assertEquals(listOf("rapido", "lento", "sin"), ranked.map { item -> item.server.id })
    }

    @Test
    fun `el mejor es el de menor mediana`() {
        val best = GamePingMath.best(listOf(result("a", 40), result("b", 15), result("c", null)))

        assertEquals("b", best?.server?.id)
        assertNull(GamePingMath.best(listOf(result("c", null))))
    }

    @Test
    fun `la latencia se formatea o dice sin respuesta`() {
        assertEquals("24 ms", GamePingMath.formatMs(24))
        assertEquals("Sin respuesta", GamePingMath.formatMs(null))
        assertEquals("12.5 %", GamePingMath.formatLoss(12.5))
    }

    @Test
    fun `el progreso se queda entre cero y uno`() {
        assertEquals(0.5f, GamePingMath.progress(5, 10), 0.001f)
        assertEquals(1f, GamePingMath.progress(20, 10), 0.001f)
        assertEquals(0f, GamePingMath.progress(1, 0), 0f)
    }

    @Test
    fun `el id de un servidor propio es estable`() {
        assertEquals(
            GamePingMath.customId("Mi servidor", "MiHost.com"),
            GamePingMath.customId("  Mi servidor ", "mihost.com"),
        )
        assertTrue(GamePingMath.customId("A", "b.com").startsWith("custom:"))
    }
}
