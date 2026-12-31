package com.alexandersv010.asvtools.core.tools

import com.alexandersv010.asvtools.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Grupos por intención: todas las entradas existen y no se pierde ninguna sección. */
class HubIntentGroupsTest {

    @Test
    fun `hay cinco grupos con dieciocho chips`() {
        assertEquals(5, HubIntentGroups.groups.size)
        val chips = HubIntentGroups.groups.flatMap { group -> group.chips }
        assertEquals(18, chips.size)
        assertTrue(chips.map { chip -> chip.labelRes }.toSet().size == chips.size)
    }

    @Test
    fun `cada chip de herramienta existe en el catalogo`() {
        val toolChips = HubIntentGroups.groups
            .flatMap { group -> group.chips }
            .filter { chip -> chip.target is HubIntentTarget.Tool }
        assertEquals(16, toolChips.size)
        toolChips.forEach { chip ->
            val ref = HubIntentGroups.resolve(chip.target)
            assertNotNull("No existe ${chip.target}", ref)
            assertEquals(chip.target, HubIntentTarget.Tool(ref!!.sectionId, ref.tool.titleRes))
        }
    }

    @Test
    fun `cada chip de seccion apunta a una seccion del hub`() {
        val sectionChips = HubIntentGroups.groups
            .flatMap { group -> group.chips }
            .filter { chip -> chip.target is HubIntentTarget.Section }
        assertEquals(2, sectionChips.size)
        sectionChips.forEach { chip ->
            val target = chip.target as HubIntentTarget.Section
            assertTrue(target.sectionId in HubCatalog.byId)
        }
    }

    @Test
    fun `los cinco grupos cubren las veinte secciones del hub`() {
        assertEquals(20, HubCatalog.sections.size)
        val sections = HubIntentGroups.groups
            .flatMap { group -> group.chips }
            .map { chip ->
                when (val target = chip.target) {
                    is HubIntentTarget.Section -> target.sectionId
                    is HubIntentTarget.Tool -> target.sectionId
                }
            }
            .toSet()
        assertEquals(10, sections.size)
        val expected = setOf(
            ToolId.NETWORK_TOOLS,
            ToolId.CODES,
            ToolId.NFC,
            ToolId.BLUETOOTH,
            ToolId.STLS,
            ToolId.IMAGES_PRIVACY,
            ToolId.TEXT_TOOLS,
            ToolId.HEALTH,
            ToolId.DEVICE,
            ToolId.SYSTEM,
        )
        assertEquals(expected, sections)
    }

    @Test
    fun `los grupos tienen los titulos esperados`() {
        assertEquals(
            listOf(
                R.string.hub_intent_group_check,
                R.string.hub_intent_group_scan,
                R.string.hub_intent_group_create,
                R.string.hub_intent_group_health,
                R.string.hub_intent_group_system,
            ),
            HubIntentGroups.groups.map { group -> group.titleRes },
        )
    }
}
