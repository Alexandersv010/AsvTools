package com.alexandersv010.asvtools.feature.networktools.routerdiagnosis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del doble NAT, el semáforo, el puerto y la lectura de UPnP. */
class RouterDiagnosisMathTest {

    // --- Rangos ---

    @Test
    fun `los rangos privados y cgnat se reconocen`() {
        assertTrue(RouterDiagnosisMath.isPrivateIpv4("10.0.0.1"))
        assertTrue(RouterDiagnosisMath.isPrivateIpv4("172.16.5.4"))
        assertTrue(RouterDiagnosisMath.isPrivateIpv4("192.168.1.1"))
        assertFalse(RouterDiagnosisMath.isPrivateIpv4("8.8.8.8"))
        assertTrue(RouterDiagnosisMath.isCgnatIpv4("100.64.0.1"))
        assertTrue(RouterDiagnosisMath.isCgnatIpv4("100.127.255.254"))
        assertFalse(RouterDiagnosisMath.isCgnatIpv4("100.128.0.1"))
    }

    @Test
    fun `la misma subred se compara en la tercera parte`() {
        assertTrue(RouterDiagnosisMath.sameSubnet("192.168.1.20", "192.168.1.1"))
        assertFalse(RouterDiagnosisMath.sameSubnet("192.168.1.20", "192.168.2.1"))
        assertFalse(RouterDiagnosisMath.sameSubnet("192.168.1.20", null))
    }

    // --- Doble NAT ---

    @Test
    fun `una ip publica privada es doble nat`() {
        val check = RouterDiagnosisMath.natCheck(
            localIp = "192.168.1.20",
            gatewayIp = "192.168.1.1",
            publicIp = "192.168.0.10",
        )

        assertEquals(CheckState.PROBLEM, check.state)
        assertTrue(check.title.contains("Doble NAT"))
    }

    @Test
    fun `una ip publica en cgnat es un aviso del operador`() {
        val check = RouterDiagnosisMath.natCheck(
            localIp = "192.168.1.20",
            gatewayIp = "192.168.1.1",
            publicIp = "100.70.10.5",
        )

        assertEquals(CheckState.WARNING, check.state)
        assertTrue(check.detail.contains("operador"))
    }

    @Test
    fun `una ip publica normal con la misma subred esta bien`() {
        val check = RouterDiagnosisMath.natCheck(
            localIp = "192.168.1.20",
            gatewayIp = "192.168.1.1",
            publicIp = "88.12.34.56",
        )

        assertEquals(CheckState.OK, check.state)
        assertTrue(check.detail.contains("88.12.34.56"))
    }

    @Test
    fun `una puerta de enlace en otra subred avisa`() {
        val check = RouterDiagnosisMath.natCheck(
            localIp = "192.168.1.20",
            gatewayIp = "10.0.0.1",
            publicIp = "88.12.34.56",
        )

        assertEquals(CheckState.WARNING, check.state)
        assertTrue(check.title.contains("Puerta de enlace"))
    }

    @Test
    fun `sin ip publica no hay datos`() {
        val check = RouterDiagnosisMath.natCheck(
            localIp = "192.168.1.20",
            gatewayIp = "192.168.1.1",
            publicIp = null,
        )

        assertEquals(CheckState.UNKNOWN, check.state)
    }

    // --- Semáforo ---

    @Test
    fun `el peor estado manda en el resumen`() {
        assertEquals(
            CheckState.PROBLEM,
            RouterDiagnosisMath.overallState(
                listOf(CheckState.OK, CheckState.WARNING, CheckState.PROBLEM),
            ),
        )
        assertEquals(
            CheckState.WARNING,
            RouterDiagnosisMath.overallState(listOf(CheckState.OK, CheckState.WARNING)),
        )
        assertEquals(
            CheckState.OK,
            RouterDiagnosisMath.overallState(listOf(CheckState.OK, CheckState.UNKNOWN)),
        )
        assertEquals(CheckState.UNKNOWN, RouterDiagnosisMath.overallState(emptyList()))
    }

    @Test
    fun `el texto del resumen explica cada estado`() {
        assertTrue(RouterDiagnosisMath.overallText(CheckState.OK).contains("Todo en orden"))
        assertTrue(RouterDiagnosisMath.overallText(CheckState.WARNING).contains("revisar"))
        assertTrue(RouterDiagnosisMath.overallText(CheckState.PROBLEM).contains("problema"))
        assertEquals("Bien", RouterDiagnosisMath.stateLabel(CheckState.OK))
    }

    // --- Puerto ---

    @Test
    fun `el puerto se valida entre uno y 65535`() {
        assertEquals(80, RouterDiagnosisMath.parsePort("80"))
        assertNull(RouterDiagnosisMath.parsePort("0"))
        assertNull(RouterDiagnosisMath.parsePort("65536"))
        assertNull(RouterDiagnosisMath.parsePort("abc"))
    }

    @Test
    fun `un puerto abierto se explica tal cual`() {
        val check = RouterDiagnosisMath.portCheck(port = 8080, publicIp = "88.1.2.3", open = true)

        assertEquals(PortTestResult.OPEN, check.result)
        assertTrue(check.detail.contains("Está abierto"))
    }

    @Test
    fun `un puerto cerrado avisa del hairpin`() {
        val check = RouterDiagnosisMath.portCheck(port = 80, publicIp = "88.1.2.3", open = false)

        assertEquals(PortTestResult.CLOSED_OR_NO_LOOPBACK, check.result)
        assertTrue(check.detail.contains("hairpin"))
    }

    @Test
    fun `sin ip publica el puerto queda sin datos`() {
        val check = RouterDiagnosisMath.portCheck(port = 80, publicIp = null, open = true)

        assertEquals(PortTestResult.UNKNOWN, check.result)
    }

    @Test
    fun `los pasos nombran la redireccion y el puerto`() {
        val steps = RouterDiagnosisMath.portForwardingSteps(25565)
        assertTrue(steps.any { step -> step.contains("Redirección") })
        assertTrue(steps.any { step -> step.contains("25565") })
        assertTrue(steps.any { step -> step.contains("no puede cambiar") })
    }

    // --- Lectura de UPnP ---

    private val description = """
        <root>
          <device>
            <serviceList>
              <service>
                <serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType>
                <controlURL>/ctl/IPConn</controlURL>
              </service>
            </serviceList>
          </device>
        </root>
    """.trimIndent()

    @Test
    fun `se lee la url de control y el tipo de servicio`() {
        assertEquals("/ctl/IPConn", RouterDiagnosisMath.parseControlUrl(description))
        assertEquals(
            "urn:schemas-upnp-org:service:WANIPConnection:1",
            RouterDiagnosisMath.parseServiceType(description),
        )
    }

    @Test
    fun `la url relativa se resuelve con la del xml`() {
        assertEquals(
            "http://192.168.1.1:5000/ctl/IPConn",
            RouterDiagnosisMath.resolveUrl(
                "http://192.168.1.1:5000/rootDesc.xml",
                "/ctl/IPConn",
            ),
        )
    }

    @Test
    fun `se lee la ip externa que declara el router`() {
        val soap = "<NewExternalIPAddress>88.1.2.3</NewExternalIPAddress>"
        assertEquals("88.1.2.3", RouterDiagnosisMath.parseExternalIp(soap))
        assertNull(RouterDiagnosisMath.parseExternalIp("<NewExternalIPAddress>x</NewExternalIPAddress>"))
    }

    @Test
    fun `se lee una redireccion de puertos`() {
        val soap = """
            <NewRemoteHost></NewRemoteHost>
            <NewExternalPort>8080</NewExternalPort>
            <NewProtocol>TCP</NewProtocol>
            <NewInternalPort>80</NewInternalPort>
            <NewInternalClient>192.168.1.50</NewInternalClient>
            <NewEnabled>1</NewEnabled>
            <NewPortMappingDescription>camara</NewPortMappingDescription>
        """.trimIndent()

        val mapping = RouterDiagnosisMath.parsePortMapping(soap)!!

        assertEquals(8080, mapping.externalPort)
        assertEquals("TCP", mapping.protocol)
        assertEquals(80, mapping.internalPort)
        assertEquals("192.168.1.50", mapping.internalClient)
        assertEquals("camara", mapping.description)
        assertTrue(mapping.enabled)
    }

    @Test
    fun `una respuesta sin puerto externo no es una redireccion`() {
        assertNull(RouterDiagnosisMath.parsePortMapping("<errorCode>713</errorCode>"))
    }
}
