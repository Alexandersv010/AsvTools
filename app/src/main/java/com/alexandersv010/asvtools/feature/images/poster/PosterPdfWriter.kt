package com.alexandersv010.asvtools.feature.images.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import com.alexandersv010.asvtools.feature.images.ImageIo
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF del póster generado en la caché, listo para guardar. */
data class PosterPdfOutput(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val uri: Uri,
)

/** Datos de la página de un PDF elegida como origen. */
data class PosterPdfPage(val pageCount: Int, val pageIndex: Int, val widthPt: Int, val heightPt: Int)

/** Escribe el PDF del póster: una página por hoja, con solape, marcas y etiqueta. */
@Singleton
class PosterPdfWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun write(
        bitmap: Bitmap,
        plan: PosterPlan,
        labelPattern: String,
        sourceName: String,
        onProgress: (done: Int, total: Int) -> Unit,
    ): PosterPdfOutput? = withContext(Dispatchers.IO) {
        runCatching {
            val directory = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
            val base = sourceName.substringBeforeLast('.').ifBlank { "poster" }
                .replace(Regex("[^A-Za-z0-9áéíóúÁÉÍÓÚñÑ_-]"), "_")
                .take(40)
                .ifBlank { "poster" }
            val fileName = "poster_$base.pdf"
            val file = File(directory, fileName)
            val pdf = PdfDocument()
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                strokeWidth = 0.6f
                style = Paint.Style.STROKE
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 8f
                textAlign = Paint.Align.CENTER
            }

            try {
                val pageW = PosterMath.mmToPoints(plan.pageWidthMm).toInt()
                val pageH = PosterMath.mmToPoints(plan.pageHeightMm).toInt()
                val marginPt = PosterMath.mmToPoints(plan.marginMm).toFloat()
                val printableW = PosterMath.mmToPoints(plan.printableWidthMm).toFloat()
                val printableH = PosterMath.mmToPoints(plan.printableHeightMm).toFloat()
                val imageW = PosterMath.mmToPoints(plan.imageWidthMm).toFloat()
                val imageH = PosterMath.mmToPoints(plan.imageHeightMm).toFloat()

                plan.tiles.forEachIndexed { index, tile ->
                    val info = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                    val page = pdf.startPage(info)
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    // Cada hoja ve solo su trozo imprimible del póster entero.
                    val tileX = PosterMath.mmToPoints(tile.posterLeftMm).toFloat()
                    val tileY = PosterMath.mmToPoints(tile.posterTopMm).toFloat()
                    canvas.save()
                    canvas.clipRect(marginPt, marginPt, marginPt + printableW, marginPt + printableH)
                    val left = marginPt + PosterMath.mmToPoints(plan.imageLeftMm).toFloat() - tileX
                    val top = marginPt + PosterMath.mmToPoints(plan.imageTopMm).toFloat() - tileY
                    canvas.drawBitmap(bitmap, null, RectF(left, top, left + imageW, top + imageH), paint)
                    canvas.restore()

                    if (plan.settings.cutMarks) {
                        drawCutMarks(
                            canvas = canvas,
                            left = marginPt,
                            top = marginPt,
                            width = printableW,
                            height = printableH,
                            pageW = pageW.toFloat(),
                            pageH = pageH.toFloat(),
                            paint = markPaint,
                        )
                    }
                    if (plan.settings.labels) {
                        val label = String.format(
                            Locale("es", "ES"),
                            labelPattern,
                            tile.rowLabel,
                            tile.colLabel,
                        )
                        val baseline = if (marginPt >= 12f) {
                            pageH - marginPt / 2f + 3f
                        } else {
                            10f
                        }
                        canvas.drawText(label, pageW / 2f, baseline, textPaint)
                    }
                    pdf.finishPage(page)
                    onProgress(index + 1, plan.sheetCount)
                }
                FileOutputStream(file).use { output -> pdf.writeTo(output) }
            } finally {
                pdf.close()
            }

            if (!file.isFile || file.length() <= 0L) {
                file.delete()
                return@runCatching null
            }

            PosterPdfOutput(
                fileName = fileName,
                filePath = file.absolutePath,
                sizeBytes = file.length(),
                pageCount = plan.sheetCount,
                uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                ),
            )
        }.getOrNull()
    }

    /** Copia el PDF al destino que el usuario elige con el selector del sistema. */
    suspend fun copyToUri(sourcePath: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(sourcePath)
            if (!source.isFile) return@runCatching false
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: return@runCatching false
            output.use { stream -> source.inputStream().use { input -> input.copyTo(stream) } }
            true
        }.getOrDefault(false)
    }

    /** Borra el PDF temporal de la caché. */
    suspend fun discard(filePath: String?) = withContext(Dispatchers.IO) {
        if (filePath.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(filePath)
            if (file.parentFile?.name == EXPORT_DIRECTORY) file.delete()
        }
        Unit
    }

    private fun drawCutMarks(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        pageW: Float,
        pageH: Float,
        paint: Paint,
    ) {
        val length = 8f
        val gap = 1.5f
        val corners = listOf(
            Triple(left, top, -1f to -1f),
            Triple(left + width, top, 1f to -1f),
            Triple(left, top + height, -1f to 1f),
            Triple(left + width, top + height, 1f to 1f),
        )
        corners.forEach { (x, y, directions) ->
            val dirX = directions.first
            val dirY = directions.second
            val endX = (x + dirX * (gap + length)).coerceIn(0f, pageW)
            canvas.drawLine(x + dirX * gap, y, endX, y, paint)
            val endY = (y + dirY * (gap + length)).coerceIn(0f, pageH)
            canvas.drawLine(x, y + dirY * gap, x, endY, paint)
        }
    }

    private companion object {
        const val EXPORT_DIRECTORY = "exports"
    }
}

/** Lee el origen del póster: una imagen o una página de un PDF. */
object PosterSourceReader {

    const val MAX_SOURCE_PX = 3_200

    suspend fun imageSize(context: Context, uri: Uri): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = ImageIo.readBounds(context, uri) ?: return@runCatching null
            val orientation = ImageIo.readOrientation(context, uri)
            if (orientation in 5..8) {
                bounds.height to bounds.width
            } else {
                bounds.width to bounds.height
            }
        }.getOrNull()
    }

    suspend fun pdfPage(context: Context, uri: Uri, pageIndex: Int): PosterPdfPage? =
        withContext(Dispatchers.IO) {
            runCatching {
                openPdf(context, uri)?.use { (pfd, renderer) ->
                    val count = renderer.pageCount
                    if (count <= 0) return@runCatching null
                    val index = pageIndex.coerceIn(0, count - 1)
                    renderer.openPage(index).use { page ->
                        PosterPdfPage(
                            pageCount = count,
                            pageIndex = index,
                            widthPt = page.width,
                            heightPt = page.height,
                        )
                    }
                }
            }.getOrNull()
        }

    suspend fun renderSource(
        context: Context,
        uri: Uri,
        isPdf: Boolean,
        pageIndex: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (!isPdf) {
                val orientation = ImageIo.readOrientation(context, uri)
                ImageIo.decodePreview(
                    context = context,
                    uri = uri,
                    maxPx = MAX_SOURCE_PX,
                    orientation = orientation,
                )
            } else {
                openPdf(context, uri)?.use { (_, renderer) ->
                    val count = renderer.pageCount
                    if (count <= 0) return@runCatching null
                    renderer.openPage(pageIndex.coerceIn(0, count - 1)).use { page ->
                        val maxSide = maxOf(page.width, page.height).coerceAtLeast(1)
                        val scale = MAX_SOURCE_PX.toFloat() / maxSide.toFloat()
                        val widthPx = (page.width * scale).toInt().coerceAtLeast(1)
                        val heightPx = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        val matrix = Matrix().apply {
                            setScale(
                                widthPx.toFloat() / page.width,
                                heightPx.toFloat() / page.height,
                            )
                        }
                        page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }

    private fun openPdf(
        context: Context,
        uri: Uri,
    ): Pair<ParcelFileDescriptor, PdfRenderer>? {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        val renderer = runCatching { PdfRenderer(pfd) }.getOrNull()
        if (renderer == null) {
            runCatching { pfd.close() }
            return null
        }
        return pfd to renderer
    }

    private inline fun <T> Pair<ParcelFileDescriptor, PdfRenderer>.use(
        block: (Pair<ParcelFileDescriptor, PdfRenderer>) -> T,
    ): T {
        try {
            return block(this)
        } finally {
            runCatching { second.close() }
            runCatching { first.close() }
        }
    }
}
