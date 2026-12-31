package com.alexandersv010.asvtools.feature.hub

import com.alexandersv010.asvtools.core.tools.ToolId
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** El grupo abierto se recuerda por sección durante la sesión. */
class HubGroupMemoryTest {

    @Before
    fun clear() {
        HubGroupMemory.clear()
    }

    @Test
    fun `por defecto abre el primer grupo`() {
        assertEquals(0, HubGroupMemory.openIndex(ToolId.NETWORK_TOOLS, 5))
    }

    @Test
    fun `recuerda el grupo abierto de cada seccion`() {
        HubGroupMemory.remember(ToolId.NETWORK_TOOLS, 2)
        HubGroupMemory.remember(ToolId.HEALTH, 1)

        assertEquals(2, HubGroupMemory.openIndex(ToolId.NETWORK_TOOLS, 5))
        assertEquals(1, HubGroupMemory.openIndex(ToolId.HEALTH, 3))
    }

    @Test
    fun `recuerda el cierre y ajusta si cambia el numero de grupos`() {
        HubGroupMemory.remember(ToolId.STLS, -1)
        assertEquals(-1, HubGroupMemory.openIndex(ToolId.STLS, 3))

        HubGroupMemory.remember(ToolId.STLS, 9)
        assertEquals(2, HubGroupMemory.openIndex(ToolId.STLS, 3))
        assertEquals(-1, HubGroupMemory.openIndex(ToolId.STLS, 0))
    }
}
