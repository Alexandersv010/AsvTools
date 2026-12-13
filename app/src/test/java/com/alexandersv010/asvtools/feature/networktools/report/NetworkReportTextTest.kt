package com.alexandersv010.asvtools.feature.networktools.report

import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del texto del informe: datos, secciones y huecos explicados. */
class NetworkReportTextTest {

    private val data = NetworkReportData(
        generatedAt = 1_700_000_000_000,
        title = "Cliente",
        networkName = "Casa",
        localIp = "192.168.1.20",
        gatewayIp = "192.168.1.1",
        devices = listOf(
            ReportDevice(
                ip = "192.168.1.2",
                name = "Salón",
                kind = DeviceKind.CHROMECAST,
                mac = "AA:BB:CC:DD:EE:FF",
                isNew = true,
            ),
            ReportDevice(
                ip = "192.168.1.3",
                name = null,
                kind = DeviceKind.UNKNOWN,
                mac = null,
                isNew = false,
            ),
        ),
        routerPorts = listOf(ReportPort(port = 80, service = "HTTP")),
        dns = ReportDns(
            servers = listOf("192.168.1.1"),
            responds = true,
            latencyMs = 25,
        ),
        speed = ReportSpeed(
            timestamp = 1_700_000_000_000,
            downloadMbps = 300.0,
            uploadMbps = 100.0,
            pingMs = 12,
            serverName = "Servidor",
            network = "Casa",
        ),
    )

    private fun text(sections: ReportSections = ReportSections()): String =
        NetworkReportText.entries(data, sections).joinToString("\n") { entry -> entry.text }

    @Test
    fun `el informe incluye la red y la puerta de enlace`() {
        val text = text()
        assertTrue(text.contains("Nombre: Casa"))
        assertTrue(text.contains("IP del móvil: 192.168.1.20"))
        assertTrue(text.contains("Puerta de enlace: 192.168.1.1"))
    }

    @Test
    fun `el informe lista los dispositivos con su tipo`() {
        val text = text()
        assertTrue(text.contains("192.168.1.2"))
        assertTrue(text.contains("Chromecast"))
        assertTrue(text.contains("AA:BB:CC:DD:EE:FF"))
        assertTrue(text.contains("nuevo"))
        assertTrue(text.contains("Sin identificar"))
    }

    @Test
    fun `quitar una seccion la deja fuera del texto`() {
        val text = text(
            ReportSections(devices = false, ports = false, dns = false, speed = false),
        )
        assertFalse(text.contains("Dispositivos detectados"))
        assertFalse(text.contains("Puertos abiertos del router"))
        assertFalse(text.contains("Último test de velocidad"))
        assertTrue(text.contains("Red"))
    }

    @Test
    fun `sin test de velocidad se dice en el informe`() {
        val text = NetworkReportText.entries(
            data.copy(speed = null),
            ReportSections(),
        ).joinToString("\n") { entry -> entry.text }

        assertTrue(text.contains("No hay ningún test de velocidad guardado"))
    }

    @Test
    fun `sin puertos abiertos se dice en el informe`() {
        val text = NetworkReportText.entries(
            data.copy(routerPorts = emptyList()),
            ReportSections(),
        ).joinToString("\n") { entry -> entry.text }

        assertTrue(text.contains("No se encontró ningún puerto abierto"))
    }

    @Test
    fun `si el router no responde se dice en el informe`() {
        val text = NetworkReportText.entries(
            data.copy(routerPorts = null),
            ReportSections(),
        ).joinToString("\n") { entry -> entry.text }

        assertTrue(text.contains("No se pudo revisar el router"))
    }

    @Test
    fun `sin dispositivos guardados se explica como llenarlo`() {
        val text = NetworkReportText.entries(
            data.copy(devices = emptyList()),
            ReportSections(),
        ).joinToString("\n") { entry -> entry.text }

        assertTrue(text.contains("No hay dispositivos guardados"))
    }

    @Test
    fun `el dns y el ultimo test llevan sus cifras`() {
        val text = text()
        assertTrue(text.contains("respondió en 25 ms"))
        assertTrue(text.contains("300.0 Mbps de bajada"))
        assertTrue(text.contains("Servidor"))
    }

    @Test
    fun `la mac que falta no escribe null`() {
        val text = text()
        assertFalse(text.contains("null"))
    }
}
