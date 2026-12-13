package com.alexandersv010.asvtools.feature.networktools.report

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF creado en la caché, listo para compartir o borrar. */
data class GeneratedReport(
    val uri: Uri,
    val filePath: String,
    val fileName: String,
)

/**
 * Escribe el informe de red en un PDF A4 de una o dos páginas.
 *
 * El archivo vive en `cache/exports`, la carpeta que ya expone el FileProvider
 * de la app. No se sube a ningún sitio: se comparte con el selector de Android
 * y se puede borrar desde la misma pantalla.
 */
@Singleton
class NetworkReportPdfWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun write(
        entries: List<ReportEntry>,
        title: String,
    ): GeneratedReport? = withContext(Dispatchers.IO) {
        runCatching {
            val directory = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
            if (!directory.isDirectory) return@runCatching null

            val fileName = "informe_red_${fileTimestamp()}.pdf"
            val file = File(directory, fileName)
            val pdf = PdfDocument()

            try {
                var pageNumber = 1
                var page = pdf.startPage(pageInfo(pageNumber))
                var y = MARGIN

                val titlePaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.BLACK
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val headingPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.BLACK
                    textSize = 13f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.BLACK
                    textSize = 10.5f
                }
                val footerPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.DKGRAY
                    textSize = 8f
                }

                page.canvas.drawText(title.take(70), MARGIN, y, titlePaint)
                y += 22f
                page.canvas.drawText(
                    SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())
                        .format(Date()),
                    MARGIN,
                    y,
                    bodyPaint,
                )
                y += 22f

                entries.forEach { entry ->
                    val paint = if (entry.isHeading) headingPaint else bodyPaint
                    val lineHeight = paint.textSize + 5f
                    val lines = wrap(entry.text, paint, PAGE_WIDTH - 2 * MARGIN)
                    if (entry.isHeading) y += 6f

                    lines.forEach { line ->
                        if (y > PAGE_HEIGHT - MARGIN - 16f) {
                            page.canvas.drawText(
                                FOOTER,
                                MARGIN,
                                PAGE_HEIGHT - 20f,
                                footerPaint,
                            )
                            pdf.finishPage(page)
                            pageNumber += 1
                            page = pdf.startPage(pageInfo(pageNumber))
                            y = MARGIN
                        }
                        page.canvas.drawText(line, MARGIN, y, paint)
                        y += lineHeight
                    }
                    if (entry.isHeading) y += 4f
                }

                page.canvas.drawText(FOOTER, MARGIN, PAGE_HEIGHT - 20f, footerPaint)
                if (pageNumber > 1) {
                    page.canvas.drawText(
                        "Página $pageNumber",
                        PAGE_WIDTH - MARGIN - 40f,
                        PAGE_HEIGHT - 20f,
                        footerPaint,
                    )
                }
                pdf.finishPage(page)

                FileOutputStream(file).use { output -> pdf.writeTo(output) }
            } finally {
                pdf.close()
            }

            if (!file.isFile || file.length() <= 0L) {
                file.delete()
                return@runCatching null
            }

            GeneratedReport(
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

    /** Borra un informe ya generado. */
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

    /** Corta el texto por palabras para que quepa en el ancho del papel. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val lines = mutableListOf<String>()
        val current = StringBuilder()

        text.split(' ').forEach { word ->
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

    private fun fileTimestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    private companion object {
        const val EXPORT_DIRECTORY = "exports"
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 44f
        const val FOOTER = "AsvTools · informe generado en el móvil"
    }
}
