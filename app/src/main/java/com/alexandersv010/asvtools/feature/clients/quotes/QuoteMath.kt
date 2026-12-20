package com.alexandersv010.asvtools.feature.clients.quotes

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Cuentas, numeración y textos de presupuestos y recibos.
 *
 * Todo el dinero se calcula con [BigDecimal] y se guarda en céntimos enteros:
 * nunca se usa coma flotante. El redondeo es al alza o a la baja según el
 * medio céntimo (HALF_UP) en cada paso: línea, descuento, IVA.
 */
object QuoteMath {

    val vatOptions: List<Int> = listOf(21, 10, 4, 0)
    const val MIN_VAT_PERCENT = 0
    const val MAX_VAT_PERCENT = 100

    /** Lee un IVA entero escrito a mano (0 a 100); null si no vale. */
    fun parseVatPercent(raw: String): Int? =
        com.alexandersv010.asvtools.core.ui.components.FreeValueRules.parseInteger(
            raw,
            MIN_VAT_PERCENT,
            MAX_VAT_PERCENT,
        )

    private val decimalPattern = Regex("^\\d+(\\.\\d{1,2})?$")
    private val quantityPattern = Regex("^\\d+(\\.\\d{1,3})?$")
    private val marks = Regex("\\p{M}+")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale("es", "ES"))

    /** Convierte «12,5», «12.50» o «1.234,56» a céntimos; null si no es válido. */
    fun parseCentsOrNull(text: String): Long? = runCatching {
        val normalized = normalizeDecimal(text) ?: return null
        if (!decimalPattern.matches(normalized)) return null
        BigDecimal(normalized)
            .setScale(2, RoundingMode.HALF_UP)
            .movePointRight(2)
            .longValueExact()
    }.getOrNull()

    /** Cantidad positiva con hasta tres decimales; null si no es válida. */
    fun parseQuantityOrNull(text: String): BigDecimal? = runCatching {
        val normalized = normalizeDecimal(text) ?: return null
        if (!quantityPattern.matches(normalized)) return null
        val value = BigDecimal(normalized)
        if (value <= BigDecimal.ZERO) return null
        value
    }.getOrNull()

    /** Importe de una línea: cantidad × precio unitario, redondeado a céntimos. */
    fun lineTotalCents(quantity: BigDecimal, unitPriceCents: Long): Long =
        quantity.multiply(BigDecimal.valueOf(unitPriceCents))
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()

    /** Importe de una línea ya escrita; 0 si la cantidad no es válida. */
    fun lineTotalCents(line: QuoteLine): Long {
        val quantity = parseQuantityOrNull(line.quantity) ?: return 0L
        return lineTotalCents(quantity, line.unitPriceCents)
    }

    /**
     * Calcula subtotal, descuento, base, IVA y total.
     *
     * El descuento se aplica sobre el subtotal y el IVA sobre la base ya
     * descontada. Ambos porcentajes se limitan entre 0 y 100.
     */
    fun calculate(
        lines: List<QuoteLine>,
        discountPercent: Int,
        vatPercent: Int,
    ): QuoteTotals {
        val subtotal = lines.sumOf { line -> lineTotalCents(line) }
        val discountRate = discountPercent.coerceIn(0, 100)
        val vatRate = vatPercent.coerceIn(0, 100)

        val discount = percentOf(subtotal, discountRate)
        val base = subtotal - discount
        val tax = percentOf(base, vatRate)
        return QuoteTotals(
            subtotalCents = subtotal,
            discountCents = discount,
            baseCents = base,
            taxCents = tax,
            totalCents = base + tax,
        )
    }

    /** Porcentaje de un importe en céntimos, redondeado a céntimos. */
    fun percentOf(cents: Long, percent: Int): Long =
        BigDecimal.valueOf(cents)
            .multiply(BigDecimal.valueOf(percent.toLong()))
            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
            .longValueExact()

    /** Siguiente número de una serie: el mayor guardado más uno. */
    fun nextNumber(existingNumbers: List<Int>): Int = (existingNumbers.maxOrNull() ?: 0) + 1

    /** Siguiente número por tipo: cada tipo lleva su propia numeración. */
    fun nextNumberForType(documents: List<QuoteDocument>, type: QuoteType): Int =
        nextNumber(documents.filter { document -> document.type == type }.map { it.number })

    /** Código visible del documento: serie y número a cuatro cifras. */
    fun documentCode(series: String, number: Int): String {
        val cleanSeries = series.trim().uppercase(Locale.ROOT).ifBlank { "DOC" }
        return "$cleanSeries-${number.toString().padStart(4, '0')}"
    }

    /** Formato español: «1.234,56 €». */
    fun formatCents(cents: Long): String {
        val negative = cents < 0
        val absolute = if (negative) -cents else cents
        val euros = absolute / 100
        val decimals = absolute % 100
        val grouped = euros.toString()
            .reversed()
            .chunked(3)
            .joinToString(".")
            .reversed()
        val sign = if (negative) "-" else ""
        return "$sign$grouped,${decimals.toString().padStart(2, '0')} €"
    }

    /** Cantidad sin ceros sobrantes: «2,5». */
    fun formatQuantity(quantity: BigDecimal): String =
        quantity.stripTrailingZeros().toPlainString().replace('.', ',')

    /** Fecha del documento en UTC (el selector del sistema da medianoche UTC). */
    fun formatDate(dateMillis: Long): String =
        Instant.ofEpochMilli(dateMillis).atZone(ZoneOffset.UTC).toLocalDate()
            .format(dateFormatter)

    /** Fecha de hoy a medianoche UTC, como la del selector de Android. */
    fun todayUtcMillis(): Long =
        LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Valida una línea escrita en el formulario. */
    fun validateLine(
        concept: String,
        quantity: String,
        unitPrice: String,
    ): Set<QuoteLineError> {
        val errors = mutableSetOf<QuoteLineError>()
        if (concept.isBlank()) errors += QuoteLineError.CONCEPT
        if (parseQuantityOrNull(quantity) == null) errors += QuoteLineError.QUANTITY
        if (parseCentsOrNull(unitPrice) == null) errors += QuoteLineError.PRICE
        return errors
    }

    /** Búsqueda por cliente, código, NIF, notas o concepto, sin tildes. */
    fun filterDocuments(documents: List<QuoteDocument>, query: String): List<QuoteDocument> {
        val term = normalize(query)
        if (term.isEmpty()) return documents
        return documents.filter { document ->
            val fields = buildList {
                add(document.clientName)
                add(document.clientNif)
                add(document.code)
                add(document.notes)
                document.lines.forEach { line -> add(line.concept) }
            }
            fields.any { field -> normalize(field).contains(term) }
        }
    }

    /** Ordena por fecha del documento, de más reciente a más antigua o al revés. */
    fun sortDocuments(documents: List<QuoteDocument>, newestFirst: Boolean): List<QuoteDocument> =
        if (newestFirst) {
            documents.sortedWith(compareByDescending<QuoteDocument> { it.dateMillis }.thenByDescending { it.id })
        } else {
            documents.sortedWith(compareBy<QuoteDocument> { it.dateMillis }.thenBy { it.id })
        }

    /** Resumen en texto plano para copiar y pegar. */
    fun summaryText(
        document: QuoteDocument,
        totals: QuoteTotals,
        business: QuoteBusiness,
    ): String = buildString {
        if (business.name.isNotBlank()) appendLine(business.name.trim())
        if (business.nif.isNotBlank()) appendLine("NIF: ${business.nif.trim()}")
        if (business.phone.isNotBlank()) appendLine("Tel.: ${business.phone.trim()}")
        if (business.address.isNotBlank()) appendLine(business.address.trim())
        if (business.name.isNotBlank() || business.nif.isNotBlank()) appendLine()
        appendLine("${typeLabel(document.type)} ${document.code}")
        appendLine("Fecha: ${formatDate(document.dateMillis)}")
        appendLine("Estado: ${statusLabel(document.status)}")
        if (document.clientName.isNotBlank()) appendLine("Cliente: ${document.clientName.trim()}")
        if (document.clientNif.isNotBlank()) appendLine("NIF cliente: ${document.clientNif.trim()}")
        if (document.clientAddress.isNotBlank()) appendLine(document.clientAddress.trim())
        appendLine()
        document.lines.forEach { line ->
            val quantity = parseQuantityOrNull(line.quantity)
            val amount = lineTotalCents(line)
            appendLine(
                "${line.concept.trim()} · " +
                    (quantity?.let { formatQuantity(it) } ?: line.quantity) +
                    " × ${formatCents(line.unitPriceCents)} = ${formatCents(amount)}",
            )
        }
        appendLine()
        appendLine("Subtotal: ${formatCents(totals.subtotalCents)}")
        if (totals.discountCents > 0L) {
            appendLine("Descuento (${document.discountPercent} %): -${formatCents(totals.discountCents)}")
        }
        appendLine(
            if (document.vatPercent == 0) {
                "IVA (exento): ${formatCents(totals.taxCents)}"
            } else {
                "IVA (${document.vatPercent} %): ${formatCents(totals.taxCents)}"
            },
        )
        appendLine("Total: ${formatCents(totals.totalCents)}")
        if (document.notes.isNotBlank()) {
            appendLine()
            appendLine(document.notes.trim())
        }
    }.trim()

    fun typeLabel(type: QuoteType): String = when (type) {
        QuoteType.QUOTE -> "Presupuesto"
        QuoteType.RECEIPT -> "Recibo"
    }

    fun statusLabel(status: QuoteStatus): String = when (status) {
        QuoteStatus.DRAFT -> "Borrador"
        QuoteStatus.SENT -> "Enviado"
        QuoteStatus.PAID -> "Cobrado"
    }

    private fun normalizeDecimal(text: String): String? {
        var value = text.trim().replace(" ", "")
        if (value.isEmpty()) return null
        if (value.contains(',') && value.contains('.')) {
            value = value.replace(".", "").replace(',', '.')
        } else {
            value = value.replace(',', '.')
        }
        if (value.length > 12) return null
        return value
    }

    private fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(marks, "")
        .lowercase(Locale.ROOT)
        .trim()
}
