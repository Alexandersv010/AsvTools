package com.alexandersv010.asvtools.feature.networktools.topology

import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lógica pura del mapa de topología: grupos, router central y colocación. */
class TopologyMathTest {

    private fun seed(
        ip: String,
        kind: DeviceKind = DeviceKind.UNKNOWN,
        name: String? = null,
        mac: String? = null,
        vendor: String? = null,
    ) = TopologySeed(ip = ip, mac = mac, name = name, vendor = vendor, kind = kind)

    @Test
    fun `mapea todos los tipos del escaner a los seis grupos del mapa`() {
        assertEquals(TopologyGroup.ROUTER, TopologyMath.groupFor(DeviceKind.ROUTER))
        assertEquals(TopologyGroup.MOBILE, TopologyMath.groupFor(DeviceKind.MOBILE))
        assertEquals(TopologyGroup.COMPUTER, TopologyMath.groupFor(DeviceKind.COMPUTER))
        assertEquals(TopologyGroup.PRINTER, TopologyMath.groupFor(DeviceKind.PRINTER))
        listOf(
            DeviceKind.CHROMECAST,
            DeviceKind.APPLE_TV,
            DeviceKind.TV,
            DeviceKind.NAS,
            DeviceKind.CAMERA,
            DeviceKind.IOT,
        ).forEach { kind ->
            assertEquals(TopologyGroup.IOT, TopologyMath.groupFor(kind))
        }
        assertEquals(TopologyGroup.UNKNOWN, TopologyMath.groupFor(DeviceKind.UNKNOWN))
    }

    @Test
    fun `la puerta de enlace queda en el centro y fuera del resto`() {
        val graph = TopologyMath.build(
            listOf(
                seed("192.168.1.1", DeviceKind.UNKNOWN, name = "Casa"),
                seed("192.168.1.20", DeviceKind.MOBILE),
                seed("192.168.1.30", DeviceKind.COMPUTER),
            ),
            gatewayIp = "192.168.1.1",
        )
        assertEquals(TopologyMath.ROUTER_ID, graph.router.id)
        assertEquals("192.168.1.1", graph.router.ip)
        assertEquals(TopologyGroup.ROUTER, graph.router.group)
        assertTrue(graph.router.isGateway)
        assertEquals(0f, graph.router.x, 0f)
        assertEquals(0f, graph.router.y, 0f)
        assertEquals(2, graph.totalDevices)
        assertFalse(graph.devices.any { node -> node.ip == "192.168.1.1" })
    }

    @Test
    fun `sin puerta de enlace usa el primer router o crea uno con la IP`() {
        val withRouter = TopologyMath.build(
            listOf(
                seed("192.168.0.50", DeviceKind.ROUTER, name = "Mikrotik"),
                seed("192.168.0.10", DeviceKind.COMPUTER),
            ),
            gatewayIp = null,
        )
        assertEquals("192.168.0.50", withRouter.router.ip)
        assertEquals(1, withRouter.totalDevices)

        val synthetic = TopologyMath.build(emptyList(), gatewayIp = "10.0.0.1")
        assertEquals("10.0.0.1", synthetic.router.ip)
        assertEquals(TopologyGroup.ROUTER, synthetic.router.group)
        assertEquals(0, synthetic.totalDevices)
        assertEquals(1, synthetic.nodes.size)
    }

    @Test
    fun `agrupa por tipo y ordena las IP dentro de cada grupo`() {
        val graph = TopologyMath.build(
            listOf(
                seed("192.168.1.1"),
                seed("192.168.1.90", DeviceKind.IOT),
                seed("192.168.1.40", DeviceKind.PRINTER),
                seed("192.168.1.30", DeviceKind.MOBILE),
                seed("192.168.1.25", DeviceKind.MOBILE),
                seed("192.168.1.60", DeviceKind.COMPUTER),
                seed("192.168.1.70", DeviceKind.UNKNOWN),
            ),
            gatewayIp = "192.168.1.1",
        )
        assertEquals(
            listOf(
                "192.168.1.25",
                "192.168.1.30",
                "192.168.1.60",
                "192.168.1.40",
                "192.168.1.90",
                "192.168.1.70",
            ),
            graph.devices.map { node -> node.ip },
        )
        val groups = graph.devices.map { node -> node.group }
        assertEquals(groups.sortedBy { group -> group.ordinal }, groups)
    }

    @Test
    fun `coloca todos los nodos dentro del mapa sin repetir posiciones`() {
        val graph = TopologyMath.build(
            listOf(
                seed("192.168.1.1"),
                seed("192.168.1.10", DeviceKind.MOBILE),
                seed("192.168.1.11", DeviceKind.MOBILE),
                seed("192.168.1.12", DeviceKind.COMPUTER),
                seed("192.168.1.13", DeviceKind.PRINTER),
                seed("192.168.1.14", DeviceKind.IOT),
                seed("192.168.1.15", DeviceKind.UNKNOWN),
            ),
            gatewayIp = "192.168.1.1",
        )
        graph.nodes.forEach { node ->
            assertTrue(node.x in -1f..1f)
            assertTrue(node.y in -1f..1f)
            assertTrue(node.radius in 0f..1f)
        }
        val positions = graph.devices.map { node -> node.x to node.y }
        assertEquals(positions.size, positions.distinct().size)
        graph.devices.forEach { node ->
            assertTrue(node.angleDegrees in 0.0..360.0)
            val distance = kotlin.math.sqrt(node.x * node.x + node.y * node.y)
            assertEquals(node.radius, distance, 0.0001f)
        }
    }

    @Test
    fun `con mas de ocho dispositivos reparte en varios anillos`() {
        val medium = listOf(seed("192.168.1.1")) +
            (10..25).map { octet -> seed("192.168.1.$octet", DeviceKind.COMPUTER) }
        val graph = TopologyMath.build(medium, gatewayIp = "192.168.1.1")
        assertEquals(16, graph.totalDevices)
        assertEquals(setOf(0, 1), graph.devices.map { node -> node.ring }.toSet())

        val large = listOf(seed("192.168.1.1")) +
            (10..40).map { octet -> seed("192.168.1.$octet", DeviceKind.IOT) }
        val largeGraph = TopologyMath.build(large, gatewayIp = "192.168.1.1")
        assertEquals(setOf(0, 1, 2), largeGraph.devices.map { node -> node.ring }.toSet())
    }

    @Test
    fun `descarta IP vacias y repetidas`() {
        val graph = TopologyMath.build(
            listOf(
                seed("  "),
                seed("192.168.1.10", name = "Uno"),
                seed("192.168.1.10", name = "Dos"),
                seed(" 192.168.1.11 "),
            ),
            gatewayIp = "192.168.1.1",
        )
        assertEquals(2, graph.totalDevices)
        assertTrue(graph.devices.any { node -> node.ip == "192.168.1.10" })
        assertTrue(graph.devices.any { node -> node.ip == "192.168.1.11" })
    }

    @Test
    fun `resume los grupos con sus recuentos en orden`() {
        val graph = TopologyMath.build(
            listOf(
                seed("192.168.1.1"),
                seed("192.168.1.10", DeviceKind.MOBILE),
                seed("192.168.1.11", DeviceKind.MOBILE),
                seed("192.168.1.12", DeviceKind.PRINTER),
                seed("192.168.1.13", DeviceKind.IOT),
            ),
            gatewayIp = "192.168.1.1",
        )
        assertEquals(
            listOf(
                TopologyGroupCount(TopologyGroup.ROUTER, 1),
                TopologyGroupCount(TopologyGroup.MOBILE, 2),
                TopologyGroupCount(TopologyGroup.PRINTER, 1),
                TopologyGroupCount(TopologyGroup.IOT, 1),
            ),
            graph.groups,
        )
    }

    @Test
    fun `etiqueta corta usa nombre fabricante o IP y recorta`() {
        val graph = TopologyMath.build(
            listOf(
                seed("192.168.1.1"),
                seed("192.168.1.10", name = "Salon", vendor = "Samsung"),
                seed("192.168.1.11", vendor = "Brother"),
                seed("192.168.1.12"),
                seed("192.168.1.13", name = "Impresora del despacho"),
            ),
            gatewayIp = "192.168.1.1",
        )
        fun node(ip: String) = graph.devices.first { item -> item.ip == ip }
        assertEquals("Salon", TopologyMath.shortLabel(node("192.168.1.10")))
        assertEquals("Brother", TopologyMath.shortLabel(node("192.168.1.11")))
        assertEquals("192.168.1.12", TopologyMath.shortLabel(node("192.168.1.12")))
        val cut = TopologyMath.shortLabel(node("192.168.1.13"))
        assertTrue(cut.length <= TopologyMath.MAX_LABEL_LENGTH)
        assertTrue(cut.endsWith("…"))
    }

    @Test
    fun `busca nodos por identificador y conoce el router`() {
        val graph = TopologyMath.build(
            listOf(
                seed("192.168.1.1", name = "Casa"),
                seed("192.168.1.20", DeviceKind.MOBILE),
            ),
            gatewayIp = "192.168.1.1",
        )
        assertNotNull(graph.node(TopologyMath.ROUTER_ID))
        assertNotNull(graph.node("192.168.1.20"))
        assertNull(graph.node("192.168.1.99"))
        assertNull(graph.node(null))
        assertEquals(2, graph.nodes.size)
        assertEquals(graph.router, graph.nodes.first())
    }
}
