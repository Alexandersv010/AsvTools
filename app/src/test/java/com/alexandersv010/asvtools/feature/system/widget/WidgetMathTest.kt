package com.alexandersv010.asvtools.feature.system.widget

import com.alexandersv010.asvtools.core.tools.ToolId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Reglas puras del widget: tamaño, límites, modos y enlaces. */
class WidgetMathTest {

    @Test
    fun `one cell is one column and one row`() {
        assertEquals(1, widgetColumns(40))
        assertEquals(1, widgetRows(40))
        assertEquals(1, widgetSlotCount(1, 1))
    }

    @Test
    fun `two cells are two columns and two rows`() {
        assertEquals(2, widgetColumns(110))
        assertEquals(2, widgetRows(110))
        assertEquals(4, widgetSlotCount(2, 2))
    }

    @Test
    fun `four cells wide gives two content columns and eight slots at four rows`() {
        assertEquals(4, widgetColumns(250))
        assertEquals(4, widgetRows(250))
        assertEquals(2, widgetContentColumns(4))
        assertEquals(8, widgetSlotCount(4, 4))
    }

    @Test
    fun `wide but short widget shows four slots`() {
        assertEquals(4, widgetColumns(250))
        assertEquals(2, widgetRows(110))
        assertEquals(4, widgetSlotCount(4, 2))
    }

    @Test
    fun `sizes never leave the one to four range`() {
        assertEquals(1, widgetColumns(0))
        assertEquals(4, widgetColumns(2000))
        assertEquals(1, widgetRows(-50))
        assertEquals(4, widgetRows(2000))
    }

    @Test
    fun `single mode keeps one tool`() {
        val ids = listOf(ToolId.NFC, ToolId.CODES, ToolId.AUDIO)
        assertEquals(listOf(ToolId.NFC), limitWidgetTools(WidgetMode.SINGLE, ids))
    }

    @Test
    fun `list mode keeps eight tools and removes repeats`() {
        val ids = ToolId.entries + ToolId.NFC
        val limited = limitWidgetTools(WidgetMode.LIST, ids)
        assertEquals(MAX_WIDGET_TOOLS, limited.size)
        assertEquals(ToolId.entries.take(MAX_WIDGET_TOOLS), limited)
    }

    @Test
    fun `saved ids ignore unknown names and keep the order`() {
        assertEquals(
            listOf(ToolId.CODES, ToolId.NFC),
            parseWidgetToolIds("CODES, NO_EXISTE, NFC, CODES"),
        )
        assertEquals(emptyList<ToolId>(), parseWidgetToolIds(null))
    }

    @Test
    fun `serialized ids round trip`() {
        val ids = listOf(ToolId.NFC, ToolId.HEALTH, ToolId.CODES)
        assertEquals(ids, parseWidgetToolIds(serializeWidgetToolIds(ids)))
    }

    @Test
    fun `tool is read from name and from uri`() {
        assertEquals(ToolId.COMPASS, parseWidgetToolTarget("COMPASS"))
        assertEquals(ToolId.COMPASS, parseWidgetToolTarget("asvtools://tool/COMPASS"))
        assertEquals(ToolId.COMPASS, parseWidgetToolTarget(" asvtools://tool/COMPASS/ "))
        assertEquals(ToolId.COMPASS, parseWidgetToolTarget(widgetToolUri(ToolId.COMPASS)))
    }

    @Test
    fun `unknown tool falls back to hub`() {
        assertNull(parseWidgetToolTarget("NO_EXISTE"))
        assertNull(parseWidgetToolTarget("asvtools://tool/NO_EXISTE"))
        assertNull(parseWidgetToolTarget(""))
        assertNull(parseWidgetToolTarget(null))
    }

    @Test
    fun `mode is read from storage and defaults to list`() {
        assertEquals(WidgetMode.SINGLE, WidgetMode.from("SINGLE"))
        assertEquals(WidgetMode.LIST, WidgetMode.from("LIST"))
        assertEquals(WidgetMode.LIST, WidgetMode.from(null))
        assertEquals(WidgetMode.LIST, WidgetMode.from("OTRO"))
    }

    @Test
    fun `one by one cell shows only the icon`() {
        assertEquals(WidgetLayout.ICON, widgetLayout(40, 40))
        assertEquals(WidgetLayout.ICON, widgetLayout(58, 58))
        assertEquals(1, widgetStripSlots(40, 40, WidgetLayout.ICON))
    }

    @Test
    fun `short strip is a row of at least four icons`() {
        assertEquals(WidgetLayout.STRIP_ROW, widgetLayout(250, 40))
        assertEquals(4, widgetStripSlots(250, 40, WidgetLayout.STRIP_ROW))
        assertEquals(4, widgetStripSlots(110, 40, WidgetLayout.STRIP_ROW))
        assertEquals(4, widgetStripSlots(180, 40, WidgetLayout.STRIP_ROW))
        assertEquals(8, widgetStripSlots(900, 40, WidgetLayout.STRIP_ROW))
    }

    @Test
    fun `narrow strip is a column of at least four icons`() {
        assertEquals(WidgetLayout.STRIP_COLUMN, widgetLayout(40, 250))
        assertEquals(4, widgetStripSlots(40, 250, WidgetLayout.STRIP_COLUMN))
        assertEquals(4, widgetStripSlots(40, 110, WidgetLayout.STRIP_COLUMN))
        assertEquals(8, widgetStripSlots(40, 900, WidgetLayout.STRIP_COLUMN))
    }

    @Test
    fun `square blocks keep the icon and the name`() {
        assertEquals(WidgetLayout.GRID, widgetLayout(110, 110))
        assertEquals(WidgetLayout.GRID, widgetLayout(250, 250))
        assertEquals(WidgetLayout.GRID, widgetLayout(250, 110))
        assertEquals(4, widgetStripSlots(110, 110, WidgetLayout.GRID))
        assertEquals(8, widgetStripSlots(250, 250, WidgetLayout.GRID))
    }

    @Test
    fun `strip fills configured tools then favorites then hub`() {
        val configured = listOf(ToolId.NFC)
        val favorites = listOf(ToolId.CODES, ToolId.NFC, ToolId.AUDIO)
        val filled = fillWidgetTools(configured, favorites, 4)
        assertEquals(listOf(ToolId.NFC, ToolId.CODES, ToolId.AUDIO), filled.take(3))
        assertEquals(4, filled.size)
        assertEquals(4, filled.distinct().size)
        assertEquals(4, fillWidgetTools(emptyList(), emptyList(), 4).size)
        assertEquals(MAX_WIDGET_TOOLS, fillWidgetTools(ToolId.entries, ToolId.entries, 8).size)
        assertEquals(listOf(ToolId.NFC), fillWidgetTools(listOf(ToolId.NFC), favorites, 1))
    }

    @Test
    fun `config is ready only with enough tools`() {
        assertEquals(false, WidgetConfig().isReady)
        assertEquals(true, WidgetConfig(WidgetMode.SINGLE, listOf(ToolId.NFC)).isReady)
        assertEquals(false, WidgetConfig(WidgetMode.LIST, listOf(ToolId.NFC)).isReady)
        assertEquals(
            true,
            WidgetConfig(WidgetMode.LIST, listOf(ToolId.NFC, ToolId.CODES)).isReady,
        )
    }
}
