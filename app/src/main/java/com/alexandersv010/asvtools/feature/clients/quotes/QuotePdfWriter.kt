package com.alexandersv010.asvtools.feature.clients.quotes

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF de un presupuesto o recibo en la caché, listo para compartir. */
data class GeneratedQuotePdf(
    val uri: Uri,
    val filePath: String,
    val fileName: String,
)

/**
 * Escribe un presupuesto o recibo en PDF A4 con `PdfDocument`.
 *
 * Reparte las líneas en varias páginas si no caben. El archivo queda en
 * `cache/exports` (la carpeta que expone el FileProvider) y no se sube a
 * ningún sitio.
 */
@Singleton
class QuotePdfWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun write(
        document: QuoteDocument,
        totals: QuoteTotals,
        business: QuoteBusiness,
    ): GeneratedQuotePdf? = withContext(Dispatchers.IO) {
        runCatching {
            val directory = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
            if (!directory.isDirectory) return@runCatching null
            val safeCode = document.code.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val fileName = "${safeCode}_${System.currentTimeMillis()}.pdf"
            val file = File(directory, fileName)
            val pdf = PdfDocument()

            val titlePaint = Paint().apply {
                isAntiAlias = true
                color = Color.BLACK
                textSize = 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headingPaint = Paint().apply {
                isAntiAlias = true
                color = Color.BLACK
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                isAntiAlias = true
                color = Color.BLACK
                textSize = 9.5f
            }
            val smallPaint = Paint().apply {
                isAntiAlias = true
                color = Color.DKGRAY
                textSize = 8.5f
            }
            val totalPaint = Paint().apply {
                isAntiAlias = true
                color = Color.BLACK
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rightBody = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
            val rightHeading = Paint(headingPaint).apply { textAlign = Paint.Align.RIGHT }
            val rightTotal = Paint(totalPaint).apply { textAlign = Paint.Align.RIGHT }
            val linePaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 0.7f
            }

            var pageNumber = 1
            var page = pdf.startPage(pageInfo(pageNumber))
            var y = MARGIN

            fun finishCurrentPage() {
                page.canvas.drawText(
                    FOOTER,
                    MARGIN,
                    PAGE_HEIGHT - 20f,
                    smallPaint,
                )
                if (pageNumber > 1) {
                    page.canvas.drawText(
                        pageNumber.toString(),
                        PAGE_WIDTH - MARGIN,
                        PAGE_HEIGHT - 20f,
                        rightBody,
                    )
                }
                pdf.finishPage(page)
            }

            fun startNextPage() {
                finishCurrentPage()
                pageNumber += 1
                page = pdf.startPage(pageInfo(pageNumber))
                y = MARGIN
            }

            // Cabecera: negocio a la izquierda y documento a la derecha.
            page.canvas.drawText(
                business.name.trim().ifBlank { "AsvTools" }.take(42),
                MARGIN,
                y + 14f,
                titlePaint,
            )
            var leftY = y + 30f
            listOfNotNull(
                business.nif.trim().takeIf { it.isNotBlank() }?.let { "NIF: $it" },
                business.phone.trim().takeIf { it.isNotBlank() }?.let { "Tel.: $it" },
                business.address.trim().takeIf { it.isNotBlank() },
            ).forEach { line ->
                wrap(line, smallPaint, 260f).forEach { wrapped ->
                    page.canvas.drawText(wrapped, MARGIN, leftY, smallPaint)
                    leftY += 11f
                }
            }

            page.canvas.drawText(
                QuoteMath.typeLabel(document.type).uppercase(Locale("es", "ES")),
                PAGE_WIDTH - MARGIN,
                y + 14f,
                rightHeading,
            )
            page.canvas.drawText(document.code, PAGE_WIDTH - MARGIN, y + 28f, bodyPaint)
            page.canvas.drawText(
                "Fecha: ${QuoteMath.formatDate(document.dateMillis)}",
                PAGE_WIDTH - MARGIN,
                y + 40f,
                smallPaint,
            )
            page.canvas.drawText(
                "Estado: ${QuoteMath.statusLabel(document.status)}",
                PAGE_WIDTH - MARGIN,
                y + 52f,
                smallPaint,
            )

            y = maxOf(leftY, y + 58f) + 6f
            page.canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 18f

            // Cliente.
            page.canvas.drawText("Cliente", MARGIN, y, headingPaint)
            y += 14f
            page.canvas.drawText(
                document.clientName.trim().ifBlank { "Sin nombre" }.take(60),
                MARGIN,
                y,
                bodyPaint,
            )
            y += 13f
            if (document.clientNif.isNotBlank()) {
                page.canvas.drawText("NIF: ${document.clientNif.trim()}", MARGIN, y, bodyPaint)
                y += 13f
            }
            if (document.clientAddress.isNotBlank()) {
                wrap(document.clientAddress.trim(), bodyPaint, PAGE_WIDTH - 2 * MARGIN).forEach { line ->
                    page.canvas.drawText(line, MARGIN, y, bodyPaint)
                    y += 12f
                }
            }
            y += 10f

            // Tabla de líneas.
            val conceptX = MARGIN
            val qtyX = 372f
            val priceX = 462f
            val amountX = PAGE_WIDTH - MARGIN
            val conceptWidth = qtyX - conceptX - 10f

            fun drawTableHeader() {
                page.canvas.drawText("Concepto", conceptX, y, headingPaint)
                page.canvas.drawText("Cant.", qtyX, y, rightHeading)
                page.canvas.drawText("Precio", priceX, y, rightHeading)
                page.canvas.drawText("Importe", amountX, y, rightHeading)
                y += 6f
                page.canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                y += 14f
            }
            drawTableHeader()

            document.lines.forEach { line ->
                val conceptLines = wrap(line.concept.trim(), bodyPaint, conceptWidth)
                val quantity = QuoteMath.parseQuantityOrNull(line.quantity)
                val qtyText = quantity?.let { QuoteMath.formatQuantity(it) } ?: line.quantity
                val amount = QuoteMath.lineTotalCents(line)

                conceptLines.forEachIndexed { index, text ->
                    if (y > PAGE_HEIGHT - MARGIN - 60f) {
                        startNextPage()
                        drawTableHeader()
                    }
                    page.canvas.drawText(text, conceptX, y, bodyPaint)
                    if (index == 0) {
                        page.canvas.drawText(qtyText, qtyX, y, rightBody)
                        page.canvas.drawText(QuoteMath.formatCents(line.unitPriceCents), priceX, y, rightBody)
                        page.canvas.drawText(QuoteMath.formatCents(amount), amountX, y, rightBody)
                    }
                    y += 13f
                }
                y += 2f
            }

            y += 6f
            if (y > PAGE_HEIGHT - MARGIN - 130f) startNextPage()
            page.canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 18f

            // Totales a la derecha.
            val labelX = 330f
            fun totalRow(label: String, value: String, paint: Paint = bodyPaint) {
                page.canvas.drawText(label, labelX, y, paint)
                page.canvas.drawText(value, amountX, y, rightBody)
                y += 15f
            }
            totalRow("Subtotal", QuoteMath.formatCents(totals.subtotalCents))
            if (totals.discountCents > 0L) {
                totalRow(
                    "Descuento (${document.discountPercent} %)",
                    "-${QuoteMath.formatCents(totals.discountCents)}",
                )
            }
            totalRow(
                if (document.vatPercent == 0) "IVA (exento)" else "IVA (${document.vatPercent} %)",
                QuoteMath.formatCents(totals.taxCents),
            )
            page.canvas.drawLine(labelX, y - 7f, amountX, y - 7f, linePaint)
            y += 8f
            page.canvas.drawText("Total", labelX, y, totalPaint)
            page.canvas.drawText(QuoteMath.formatCents(totals.totalCents), amountX, y, rightTotal)
            y += 24f

            if (document.notes.isNotBlank()) {
                if (y > PAGE_HEIGHT - MARGIN - 60f) startNextPage()
                page.canvas.drawText("Notas", MARGIN, y, headingPaint)
                y += 14f
                wrap(document.notes.trim(), bodyPaint, PAGE_WIDTH - 2 * MARGIN).forEach { line ->
                    if (y > PAGE_HEIGHT - MARGIN - 20f) startNextPage()
                    page.canvas.drawText(line, MARGIN, y, bodyPaint)
                    y += 12f
                }
            }

            try {
                finishCurrentPage()
                FileOutputStream(file).use { output -> pdf.writeTo(output) }
            } finally {
                pdf.close()
            }
            if (!file.isFile || file.length() <= 0L) {
                file.delete()
                return@runCatching null
            }
            GeneratedQuotePdf(
                uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                ),
                filePath = file.absolutePath,
                fileName = fileName,
            )
        }.getOrNull()
    }

    /** Borra un PDF ya compartido. */
    suspend fun delete(filePath: String?) = withContext(Dispatchers.IO) {
        if (filePath.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(filePath)
            if (file.parentFile?.name == EXPORT_DIRECTORY) file.delete()
        }
        Unit
    }

    private fun pageInfo(pageNumber: Int): PdfDocument.PageInfo =
        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()

    /** Corta el texto por palabras para que quepa en el ancho dado. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val lines = mutableListOf<String>()
        val current = StringBuilder()
        text.split(Regex("\\s+")).forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current.clear()
                current.append(candidate)
            } else {
                if (current.isNotEmpty()) lines += current.toString()
                current.clear()
                current.append(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines.ifEmpty { listOf(text) }
    }

    private companion object {
        const val EXPORT_DIRECTORY = "exports"
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 38f
        const val FOOTER = "AsvTools · documento generado en el móvil"
    }
}
