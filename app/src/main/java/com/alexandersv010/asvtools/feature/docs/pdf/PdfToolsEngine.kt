package com.alexandersv010.asvtools.feature.docs.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Datos básicos de un PDF elegido. */
data class PdfFileInfo(
    val pageCount: Int,
    val firstPageWidthPt: Int,
    val firstPageHeightPt: Int,
)

/**
 * Trabajo real con PDF usando solo `PdfRenderer` y `PdfDocument` del sistema.
 *
 * Cada página se vuelve a dibujar en un PDF nuevo con `PdfDocument`: es la
 * forma de unir, separar, comprimir (bajando la resolución) y pasar a JPG sin
 * dependencias nuevas. Las salidas van directas a la URI que elige el usuario
 * con SAF (un archivo o una carpeta).
 */
@Singleton
class PdfToolsEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun inspect(uri: Uri): PdfFileInfo? = ioResult<PdfFileInfo?>(default = null) {
        openRenderer(uri)?.use { (_, renderer) ->
            val count = renderer.pageCount
            if (count <= 0) return@use null
            renderer.openPage(0).use { page ->
                PdfFileInfo(
                    pageCount = count,
                    firstPageWidthPt = page.width,
                    firstPageHeightPt = page.height,
                )
            }
        }
    }

    /** Une varios PDF en el orden dado y escribe en [outputUri]. */
    suspend fun mergeTo(
        uris: List<Uri>,
        outputUri: Uri,
        dpi: Int,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Boolean = ioResult(default = false) {
        if (uris.isEmpty()) return@ioResult false
        val pdf = PdfDocument()
        var pageNumber = 1
        try {
            uris.forEachIndexed { fileIndex, uri ->
                currentCoroutineContext().ensureActive()
                openRenderer(uri)?.use { (_, renderer) ->
                    for (pageIndex in 0 until renderer.pageCount) {
                        currentCoroutineContext().ensureActive()
                        if (!appendPage(renderer, pageIndex, dpi, pdf, pageNumber)) {
                            return@ioResult false
                        }
                        pageNumber += 1
                    }
                } ?: return@ioResult false
                onProgress(fileIndex + 1, uris.size)
            }
            if (pageNumber == 1) return@ioResult false
            writePdf(pdf, outputUri)
        } finally {
            pdf.close()
        }
    }

    /** Comprime un PDF volviendo a dibujar cada página a [dpi]. */
    suspend fun compressTo(
        uri: Uri,
        outputUri: Uri,
        dpi: Int,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Boolean = ioResult(default = false) {
        openRenderer(uri)?.use { (_, renderer) ->
            val count = renderer.pageCount
            if (count <= 0) return@ioResult false
            val pdf = PdfDocument()
            try {
                for (pageIndex in 0 until count) {
                    currentCoroutineContext().ensureActive()
                    if (!appendPage(renderer, pageIndex, dpi, pdf, pageIndex + 1)) {
                        return@ioResult false
                    }
                    onProgress(pageIndex + 1, count)
                }
                writePdf(pdf, outputUri)
            } finally {
                pdf.close()
            }
        }
    }

    /** Separa un PDF en los rangos dados y crea un archivo por rango en la carpeta. */
    suspend fun splitTo(
        uri: Uri,
        ranges: List<PageRange>,
        baseName: String,
        treeUri: Uri,
        dpi: Int,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Int = ioResult(default = 0) {
        if (ranges.isEmpty()) return@ioResult 0
        val names = PdfToolsMath.splitFileNames(baseName, ranges)
        openRenderer(uri)?.use { (_, renderer) ->
            val count = renderer.pageCount
            var written = 0
            ranges.forEachIndexed { rangeIndex, range ->
                currentCoroutineContext().ensureActive()
                val start = range.start.coerceIn(1, count)
                val end = range.end.coerceIn(start, count)
                if (start > count) return@forEachIndexed
                val pdf = PdfDocument()
                try {
                    var pageNumber = 1
                    for (page in start..end) {
                        currentCoroutineContext().ensureActive()
                        if (!appendPage(renderer, page - 1, dpi, pdf, pageNumber)) {
                            return@forEachIndexed
                        }
                        pageNumber += 1
                    }
                    if (pageNumber > 1 && writePdfToTree(pdf, treeUri, names[rangeIndex])) {
                        written += 1
                    }
                } finally {
                    pdf.close()
                }
                onProgress(rangeIndex + 1, ranges.size)
            }
            written
        }
    }

    /** Pasa cada página del PDF a un JPG en la carpeta elegida. */
    suspend fun toJpgsTo(
        uri: Uri,
        baseName: String,
        treeUri: Uri,
        dpi: Int,
        jpegQuality: Int,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Int = ioResult(default = 0) {
        val pages = mutableListOf<Int>()
        openRenderer(uri)?.use { (_, renderer) ->
            for (index in 0 until renderer.pageCount) pages += index + 1
        } ?: return@ioResult 0
        if (pages.isEmpty()) return@ioResult 0
        val names = PdfToolsMath.jpgFileNames(baseName, pages)
        var written = 0
        openRenderer(uri)?.use { (_, renderer) ->
            pages.forEachIndexed { index, pageNumber ->
                currentCoroutineContext().ensureActive()
                val pageIndex = pageNumber - 1
                if (pageIndex >= renderer.pageCount) return@forEachIndexed
                renderer.openPage(pageIndex).use { page ->
                    val size = PdfToolsMath.renderSize(page.width, page.height, dpi)
                    val bitmap = Bitmap.createBitmap(size.widthPx, size.heightPx, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.WHITE)
                        val matrix = Matrix().apply {
                            setScale(
                                size.widthPx.toFloat() / page.width,
                                size.heightPx.toFloat() / page.height,
                            )
                        }
                        page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val docUri = createTreeFile(
                            treeUri = treeUri,
                            mimeType = "image/jpeg",
                            fileName = names[index],
                        )
                        if (docUri != null) {
                            val output = context.contentResolver.openOutputStream(docUri, "wt")
                            if (output != null) {
                                val ok = output.use { stream ->
                                    bitmap.compress(
                                        Bitmap.CompressFormat.JPEG,
                                        jpegQuality.coerceIn(40, 100),
                                        stream,
                                    )
                                }
                                if (ok) written += 1
                            }
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
                onProgress(index + 1, pages.size)
            }
        }
        written
    }

    // --- Apoyo ---------------------------------------------------------------

    private fun appendPage(
        renderer: PdfRenderer,
        pageIndex: Int,
        dpi: Int,
        pdf: PdfDocument,
        pageNumber: Int,
    ): Boolean {
        if (pageIndex !in 0 until renderer.pageCount) return false
        return try {
            renderer.openPage(pageIndex).use { page ->
                val size = PdfToolsMath.renderSize(page.width, page.height, dpi)
                val bitmap = Bitmap.createBitmap(size.widthPx, size.heightPx, Bitmap.Config.ARGB_8888)
                try {
                    bitmap.eraseColor(Color.WHITE)
                    val matrix = Matrix().apply {
                        setScale(
                            size.widthPx.toFloat() / page.width,
                            size.heightPx.toFloat() / page.height,
                        )
                    }
                    page.render(bitmap, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val info = PdfDocument.PageInfo.Builder(page.width, page.height, pageNumber).create()
                    val outPage = pdf.startPage(info)
                    outPage.canvas.drawBitmap(
                        bitmap,
                        null,
                        RectF(0f, 0f, page.width.toFloat(), page.height.toFloat()),
                        null,
                    )
                    pdf.finishPage(outPage)
                } finally {
                    bitmap.recycle()
                }
            }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            false
        }
    }

    private fun writePdf(pdf: PdfDocument, outputUri: Uri): Boolean {
        val output = context.contentResolver.openOutputStream(outputUri, "wt") ?: return false
        return output.use { stream ->
            pdf.writeTo(stream)
            true
        }
    }

    private fun writePdfToTree(pdf: PdfDocument, treeUri: Uri, fileName: String): Boolean {
        val docUri = createTreeFile(treeUri, "application/pdf", fileName) ?: return false
        return writePdf(pdf, docUri)
    }

    private fun createTreeFile(treeUri: Uri, mimeType: String, fileName: String): Uri? = runCatching {
        val resolver = context.contentResolver
        val treeId = DocumentsContract.getTreeDocumentId(treeUri)
        val parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeId)
        DocumentsContract.createDocument(resolver, parent, mimeType, fileName)
    }.getOrNull()

    private fun openRenderer(uri: Uri): Pair<ParcelFileDescriptor, PdfRenderer>? {
        val pfd = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")
        }.getOrNull() ?: return null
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

    private suspend fun <T> ioResult(
        default: T,
        block: suspend () -> T?,
    ): T = withContext(Dispatchers.IO) {
        try {
            block() ?: default
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            default
        }
    }
}

/** Calidad JPEG para los JPG exportados. */
const val PDF_JPG_QUALITY = 90

/** Formato de tamaño para mensajes de la pantalla. */
fun formatPdfSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(Locale("es", "ES"), "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024 -> String.format(Locale("es", "ES"), "%.0f kB", bytes / 1_024.0)
    else -> "$bytes B"
}
