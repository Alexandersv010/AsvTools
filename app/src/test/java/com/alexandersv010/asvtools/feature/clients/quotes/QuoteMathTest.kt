package com.alexandersv010.asvtools.feature.clients.quotes

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Totales, IVA, descuento, redondeo y numeración de presupuestos y recibos. */
class QuoteMathTest {

    private fun line(concept: String, quantity: String, priceCents: Long) =
        QuoteLine(concept, quantity, priceCents)

    @Test
    fun `convierte precios escritos a céntimos exactos`() {
        assertEquals(1250L, QuoteMath.parseCentsOrNull("12,50"))
        assertEquals(1250L, QuoteMath.parseCentsOrNull("12.5"))
        assertEquals(123456L, QuoteMath.parseCentsOrNull("1.234,56"))
        assertEquals(0L, QuoteMath.parseCentsOrNull("0"))
        assertNull(QuoteMath.parseCentsOrNull("12,345"))
        assertNull(QuoteMath.parseCentsOrNull("-2"))
        assertNull(QuoteMath.parseCentsOrNull("abc"))
        assertNull(QuoteMath.parseCentsOrNull(""))
    }

    @Test
    fun `valida cantidades positivas con hasta tres decimales`() {
        assertEquals(0, BigDecimal("2.5").compareTo(QuoteMath.parseQuantityOrNull("2,5")))
        assertNull(QuoteMath.parseQuantityOrNull("0"))
        assertNull(QuoteMath.parseQuantityOrNull("-1"))
        assertNull(QuoteMath.parseQuantityOrNull("1,2345"))
    }

    @Test
    fun `redondea cada linea al medio céntimo hacia arriba`() {
        assertEquals(2498L, QuoteMath.lineTotalCents(BigDecimal("2.5"), 999L))
        assertEquals(152L, QuoteMath.lineTotalCents(BigDecimal("1.5"), 101L))
        assertEquals(
            152L,
            QuoteMath.lineTotalCents(line("Tornillo", "1,5", 101L)),
        )
    }

    @Test
    fun `calcula subtotal descuento iva y total con redondeo`() {
        val lines = listOf(
            line("Visita", "2", 1000L),
            line("Cable", "1", 555L),
        )
        val totals = QuoteMath.calculate(lines, discountPercent = 10, vatPercent = 21)

        assertEquals(2555L, totals.subtotalCents)
        assertEquals(256L, totals.discountCents)
        assertEquals(2299L, totals.baseCents)
        assertEquals(483L, totals.taxCents)
        assertEquals(2782L, totals.totalCents)
    }

    @Test
    fun `iva por defecto del veintiuno y tipos reducidos o exentos`() {
        val lines = listOf(line("Servicio", "1", 10000L))
        val normal = QuoteMath.calculate(lines, 0, 21)
        assertEquals(2100L, normal.taxCents)
        assertEquals(12100L, normal.totalCents)

        val reducido = QuoteMath.calculate(lines, 0, 10)
        assertEquals(1000L, reducido.taxCents)
        val superreducido = QuoteMath.calculate(lines, 0, 4)
        assertEquals(400L, superreducido.taxCents)
        val exento = QuoteMath.calculate(lines, 0, 0)
        assertEquals(0L, exento.taxCents)
        assertEquals(10000L, exento.totalCents)
    }

    @Test
    fun `descuento total o mayor que cien se limita`() {
        val lines = listOf(line("Servicio", "1", 10000L))
        val full = QuoteMath.calculate(lines, 100, 21)
        assertEquals(0L, full.baseCents)
        assertEquals(0L, full.taxCents)
        assertEquals(0L, full.totalCents)

        val clamped = QuoteMath.calculate(lines, 150, 21)
        assertEquals(0L, clamped.baseCents)
        val negative = QuoteMath.calculate(lines, -10, 21)
        assertEquals(0L, negative.discountCents)
    }

    @Test
    fun `el iva se aplica sobre la base ya descontada`() {
        val lines = listOf(line("Servicio", "1", 10000L))
        val totals = QuoteMath.calculate(lines, 50, 21)
        assertEquals(5000L, totals.discountCents)
        assertEquals(5000L, totals.baseCents)
        assertEquals(1050L, totals.taxCents)
        assertEquals(6050L, totals.totalCents)
    }

    @Test
    fun `numeracion automatica por tipo de documento`() {
        assertEquals(1, QuoteMath.nextNumber(emptyList()))
        assertEquals(5, QuoteMath.nextNumber(listOf(1, 2, 4)))
        assertEquals(4, QuoteMath.nextNumber(listOf(3)))

        fun document(type: QuoteType, number: Int) = QuoteDocument(
            type = type,
            series = type.defaultSeries,
            number = number,
            dateMillis = 0L,
            status = QuoteStatus.DRAFT,
            clientName = "",
            clientNif = "",
            clientAddress = "",
            notes = "",
            lines = emptyList(),
            discountPercent = 0,
            vatPercent = 21,
            subtotalCents = 0,
            discountCents = 0,
            taxCents = 0,
            totalCents = 0,
            createdAt = 0L,
            updatedAt = 0L,
        )
        val documents = listOf(
            document(QuoteType.QUOTE, 1),
            document(QuoteType.QUOTE, 2),
            document(QuoteType.RECEIPT, 7),
        )
        assertEquals(3, QuoteMath.nextNumberForType(documents, QuoteType.QUOTE))
        assertEquals(8, QuoteMath.nextNumberForType(documents, QuoteType.RECEIPT))
    }

    @Test
    fun `codigo visible con serie y numero a cuatro cifras`() {
        assertEquals("PRE-0001", QuoteMath.documentCode("pre", 1))
        assertEquals("REC-0024", QuoteMath.documentCode("REC", 24))
        assertEquals("DOC-0007", QuoteMath.documentCode("  ", 7))
    }

    @Test
    fun `formato de importes en espanol`() {
        assertEquals("0,00 €", QuoteMath.formatCents(0))
        assertEquals("12,50 €", QuoteMath.formatCents(1250))
        assertEquals("1.234,56 €", QuoteMath.formatCents(123456))
        assertEquals("-10,50 €", QuoteMath.formatCents(-1050))
    }

    @Test
    fun `valida lineas y busca por cliente o concepto sin tildes`() {
        assertTrue(QuoteMath.validateLine("", "0", "x").containsAll(
            listOf(QuoteLineError.CONCEPT, QuoteLineError.QUANTITY, QuoteLineError.PRICE),
        ))
        assertTrue(QuoteMath.validateLine("Visita", "2", "12,50").isEmpty())

        val document = QuoteDocument(
            id = 1,
            type = QuoteType.QUOTE,
            series = "PRE",
            number = 1,
            dateMillis = QuoteMath.todayUtcMillis(),
            status = QuoteStatus.DRAFT,
            clientName = "José Pérez",
            clientNif = "12345678A",
            clientAddress = "Calle Mayor 1",
            notes = "",
            lines = listOf(line("Revisión de antena", "1", 5000L)),
            discountPercent = 0,
            vatPercent = 21,
            subtotalCents = 5000,
            discountCents = 0,
            taxCents = 1050,
            totalCents = 6050,
            createdAt = 0,
            updatedAt = 0,
        )
        assertEquals(1, QuoteMath.filterDocuments(listOf(document), "jose").size)
        assertEquals(1, QuoteMath.filterDocuments(listOf(document), "revision").size)
        assertEquals(1, QuoteMath.filterDocuments(listOf(document), "PRE-0001").size)
        assertTrue(QuoteMath.filterDocuments(listOf(document), "recibo").isEmpty())
    }

    @Test
    fun `resumen de texto incluye total y cliente`() {
        val document = QuoteDocument(
            id = 1,
            type = QuoteType.RECEIPT,
            series = "REC",
            number = 3,
            dateMillis = QuoteMath.todayUtcMillis(),
            status = QuoteStatus.PAID,
            clientName = "Ana",
            clientNif = "1A",
            clientAddress = "",
            notes = "Pagado en mano",
            lines = listOf(line("Instalación", "1", 10000L)),
            discountPercent = 0,
            vatPercent = 21,
            subtotalCents = 10000,
            discountCents = 0,
            taxCents = 2100,
            totalCents = 12100,
            createdAt = 0,
            updatedAt = 0,
        )
        val totals = QuoteMath.calculate(document.lines, 0, 21)
        val summary = QuoteMath.summaryText(
            document,
            totals,
            QuoteBusiness(name = "AsvTools", nif = "123", phone = "600", address = "Madrid"),
        )
        assertTrue(summary.contains("Recibo REC-0003"))
        assertTrue(summary.contains("Cliente: Ana"))
        assertTrue(summary.contains("Total: 121,00 €"))
        assertTrue(summary.contains("Pagado en mano"))
    }
}
