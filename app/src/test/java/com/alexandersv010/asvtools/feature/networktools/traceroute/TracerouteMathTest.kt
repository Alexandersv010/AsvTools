package com.alexandersv010.asvtools.feature.networktools.traceroute

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TracerouteMathTest {

    private fun hop(
        number: Int,
        address: String? = null,
        latency: Long? = null,
        status: HopStatus = if (address == null) HopStatus.NO_ANSWER else HopStatus.REACHED,
    ) = TracerouteHop(number = number, address = address, latencyMs = latency, status = status)

    @Test
    fun `el maximo de saltos por defecto se respeta`() {
        assertEquals(30, TracerouteMath.DEFAULT_MAX_HOPS)
        assertEquals(30, TracerouteMath.clampMaxHops(30))
    }

    @Test
    fun `el maximo de saltos se recorta al rango`() {
        assertEquals(1, TracerouteMath.clampMaxHops(0))
        assertEquals(1, TracerouteMath.clampMaxHops(-5))
        assertEquals(64, TracerouteMath.clampMaxHops(999))
    }

    @Test
    fun `el puerto del sondeo sube con el ttl`() {
        assertEquals(33_435, TracerouteMath.probePort(1))
        assertEquals(33_464, TracerouteMath.probePort(30))
        assertTrue(TracerouteMath.probePort(2) > TracerouteMath.probePort(1))
    }

    @Test
    fun `la latencia se muestra en milisegundos o raya`() {
        assertEquals("12 ms", TracerouteMath.formatLatency(12))
        assertEquals("0 ms", TracerouteMath.formatLatency(0))
        assertEquals("—", TracerouteMath.formatLatency(null))
    }

    @Test
    fun `el progreso se queda entre cero y uno`() {
        assertEquals(0.5f, TracerouteMath.progress(15, 30), 0.001f)
        assertEquals(1f, TracerouteMath.progress(40, 30), 0.001f)
        assertEquals(0f, TracerouteMath.progress(3, 0), 0f)
    }

    @Test
    fun `un salto con ip se muestra tal cual`() {
        assertEquals("192.168.1.1", TracerouteMath.hopLabel(hop(1, "192.168.1.1")))
    }

    @Test
    fun `un salto sin ip dice sin respuesta`() {
        assertEquals("Sin respuesta", TracerouteMath.hopLabel(hop(2)))
        assertEquals("Sin respuesta", TracerouteMath.hopLabel(hop(2, "  ")))
    }

    @Test
    fun `el resumen marca el salto donde se llego`() {
        val summary = TracerouteMath.summary(
            hops = listOf(hop(1), hop(2, "8.8.8.8", 15)),
            maxHops = 30,
        )

        assertEquals(TraceOutcome.REACHED, summary.outcome)
        assertEquals(2, summary.reachedHop)
        assertEquals(2, summary.hopCount)
    }

    @Test
    fun `sin respuesta y sin llegar al tope el resumen es sin respuesta`() {
        val summary = TracerouteMath.summary(
            hops = listOf(hop(1), hop(2), hop(3)),
            maxHops = 30,
        )

        assertEquals(TraceOutcome.NO_ANSWER, summary.outcome)
        assertNull(summary.reachedHop)
    }

    @Test
    fun `al llegar al tope el resumen es limite`() {
        val summary = TracerouteMath.summary(
            hops = (1..5).map { number -> hop(number) },
            maxHops = 5,
        )

        assertEquals(TraceOutcome.LIMIT, summary.outcome)
    }

    @Test
    fun `un dominio normal es valido`() {
        assertTrue(TracerouteMath.isValidHost("example.com"))
        assertTrue(TracerouteMath.isValidHost("8.8.8.8"))
        assertTrue(TracerouteMath.isValidHost("2001:db8::1"))
        assertTrue(TracerouteMath.isValidHost("router-casa.local"))
    }

    @Test
    fun `un destino con espacios o barras no vale`() {
        assertFalse(TracerouteMath.isValidHost(""))
        assertFalse(TracerouteMath.isValidHost("dos palabras.com"))
        assertFalse(TracerouteMath.isValidHost("http://example.com"))
        assertFalse(TracerouteMath.isValidHost("a/b"))
    }

    @Test
    fun `la busqueda del mtu avanza hacia el punto medio`() {
        assertEquals(1038, TracerouteMath.nextMtuProbe(576, 1500))
        assertEquals(576, TracerouteMath.nextMtuProbe(576, 576))
        assertNull(TracerouteMath.nextMtuProbe(700, 699))
    }

    @Test
    fun `el resumen del mtu distingue el maximo`() {
        assertEquals(
            "Al menos 1500 bytes",
            TracerouteMath.mtuSummary(MtuEstimate(1500, atLeastMaximum = true, testedUpTo = 1500)),
        )
        assertEquals(
            "Unos 1400 bytes",
            TracerouteMath.mtuSummary(MtuEstimate(1400, atLeastMaximum = false, testedUpTo = 1500)),
        )
        assertEquals(
            "No se pudo estimar",
            TracerouteMath.mtuSummary(MtuEstimate(null, atLeastMaximum = false, testedUpTo = 576)),
        )
    }
}
