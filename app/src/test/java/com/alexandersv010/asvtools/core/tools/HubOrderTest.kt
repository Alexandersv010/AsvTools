package com.alexandersv010.asvtools.core.tools

import org.junit.Assert.assertEquals
import org.junit.Test

/** Orden de secciones del hub: saneado, serialización y movimiento. */
class HubOrderTest {

    private val available = listOf(
        ToolId.NETWORK_TOOLS,
        ToolId.NFC,
        ToolId.CODES,
        ToolId.TEXT_TOOLS,
        ToolId.BLUETOOTH,
        ToolId.COMPASS,
        ToolId.IMAGES_PRIVACY,
        ToolId.CALC_MEASURE,
        ToolId.MAPS_GPS,
        ToolId.SENSORS,
        ToolId.AUDIO,
        ToolId.SYSTEM,
        ToolId.DOCUMENTS,
        ToolId.DEVICE,
    )

    @Test
    fun `sin nada guardado se usa el orden por defecto`() {
        assertEquals(available, HubOrder.sanitize(emptyList(), available))
        assertEquals(available, HubOrder.parse(null, available))
    }

    @Test
    fun `los ids desconocidos se ignoran`() {
        val order = HubOrder.sanitize(
            listOf("NFC", "NO_EXISTE", "DOCUMENTS"),
            available,
        )
        assertEquals(ToolId.NFC, order.first())
        assertEquals(ToolId.DOCUMENTS, order[1])
        assertEquals(available.size, order.size)
    }

    @Test
    fun `los duplicados se quedan en su primera posicion`() {
        val order = HubOrder.sanitize(
            listOf("AUDIO", "NFC", "AUDIO", "NFC"),
            available,
        )
        assertEquals(listOf(ToolId.AUDIO, ToolId.NFC), order.take(2))
        assertEquals(available.size, order.size)
    }

    @Test
    fun `una seccion nueva se anade al final sin perder el orden`() {
        val stored = available
            .filter { id -> id != ToolId.DOCUMENTS }
            .map { id -> id.name }
            .shuffled()

        val order = HubOrder.sanitize(stored, available)

        assertEquals(stored.size + 1, order.size)
        assertEquals(ToolId.DOCUMENTS, order.last())
        assertEquals(stored, order.dropLast(1).map { id -> id.name })
    }

    @Test
    fun `el orden guardado completo se respeta`() {
        val custom = available.reversed()
        assertEquals(custom, HubOrder.sanitize(custom.map { id -> id.name }, available))
    }

    @Test
    fun `serializar y parsear conserva el orden`() {
        val custom = listOf(ToolId.DOCUMENTS, ToolId.NETWORK_TOOLS, ToolId.NFC)
        val text = HubOrder.serialize(custom)
        val parsed = HubOrder.parse(text, available)
        assertEquals(custom, parsed.take(3))
    }

    @Test
    fun `el texto con espacios o comas de mas se sanea`() {
        val text = " NFC , , CODES ,NFC, "
        val parsed = HubOrder.parse(text, available)
        assertEquals(listOf(ToolId.NFC, ToolId.CODES), parsed.take(2))
        assertEquals(available.size, parsed.size)
    }

    @Test
    fun `mover abajo intercambia con la siguiente`() {
        val moved = HubOrder.move(available, ToolId.NFC, 1)
        assertEquals(listOf(ToolId.NETWORK_TOOLS, ToolId.CODES, ToolId.NFC), moved.take(3))
    }

    @Test
    fun `mover arriba funciona y se detiene en el borde`() {
        val moved = HubOrder.move(available, ToolId.CODES, -1)
        assertEquals(listOf(ToolId.NETWORK_TOOLS, ToolId.CODES, ToolId.NFC), moved.take(3))

        val top = HubOrder.move(available, ToolId.NETWORK_TOOLS, -1)
        assertEquals(available, top)
        val bottom = HubOrder.move(available, ToolId.DEVICE, 1)
        assertEquals(available, bottom)
    }

    @Test
    fun `restablecer devuelve el orden por defecto`() {
        // Restablecer borra la clave guardada; al leer sin nada vuelve el orden base.
        assertEquals(available, HubOrder.parse(null, available))
    }
}
