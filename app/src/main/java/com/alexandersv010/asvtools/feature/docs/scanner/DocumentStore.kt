package com.alexandersv010.asvtools.feature.docs.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.alexandersv010.asvtools.feature.docs.sanitizeDocumentName
import com.alexandersv010.asvtools.feature.docs.uniqueFileName
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** PDF recién escrito y sus metadatos. */
data class StoredDocument(
    val name: String,
    val filePath: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val thumbnailPath: String?,
)

/**
 * Escribe y borra los PDF del escáner.
 *
 * Todo vive en `files/documents`, dentro del almacenamiento propio: no hace
 * falta ningún permiso de almacenamiento y el FileProvider expone solo esa
 * carpeta para abrir o compartir. El nombre del archivo se limpia y se hace
 * único para no sobrescribir nada.
 */
@Singleton
class DocumentStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val documentsDirectory: File
        get() = File(context.filesDir, DOCUMENTS_DIR).apply { mkdirs() }

    private val thumbnailsDirectory: File
        get() = File(documentsDirectory, THUMBS_DIR).apply { mkdirs() }

    /**
     * Crea el PDF multipágina y su miniatura.
     *
     * [pages] son JPEG temporales: se decodifican de uno en uno y se reciclan,
     * así un documento de muchas páginas no llena la memoria.
     */
    suspend fun savePdf(
        pages: List<String>,
        desiredName: String,
    ): StoredDocument? = withContext(Dispatchers.IO) {
        if (pages.isEmpty()) return@withContext null
        runCatching {
            val existing = documentsDirectory.list()?.toSet().orEmpty()
            val fileName = uniqueFileName(desiredName, "pdf", existing)
            val file = File(documentsDirectory, fileName)
            var firstPage: Bitmap? = null

            val pdf = PdfDocument()
            try {
                pages.forEachIndexed { index, path ->
                    val page = android.graphics.BitmapFactory.decodeFile(path)
                        ?: return@runCatching null
                    if (index == 0) firstPage = page

                    val info = PdfDocument.PageInfo.Builder(
                        A4_WIDTH_POINTS,
                        A4_HEIGHT_POINTS,
                        index + 1,
                    ).create()
                    val pdfPage = pdf.startPage(info)
                    pdfPage.canvas.drawColor(Color.WHITE)
                    val rect = fitRectToA4(
                        page.width,
                        page.height,
                        A4_WIDTH_POINTS,
                        A4_HEIGHT_POINTS,
                    )
                    pdfPage.canvas.drawBitmap(
                        page,
                        null,
                        android.graphics.RectF(rect.left, rect.top, rect.right, rect.bottom),
                        Paint(Paint.FILTER_BITMAP_FLAG),
                    )
                    pdf.finishPage(pdfPage)
                    if (page !== firstPage) page.recycle()
                }
                FileOutputStream(file).use { output -> pdf.writeTo(output) }
            } finally {
                pdf.close()
            }

            if (!file.isFile || file.length() <= 0L) {
                file.delete()
                firstPage?.recycle()
                return@runCatching null
            }

            val thumbnailPath = runCatching {
                val page = firstPage ?: return@runCatching null
                val thumbnail = DocImageProcessor.thumbnail(page)
                val thumbFile = File(thumbnailsDirectory, fileName.removeSuffix(".pdf") + ".jpg")
                FileOutputStream(thumbFile).use { output ->
                    thumbnail.compress(Bitmap.CompressFormat.JPEG, 85, output)
                }
                thumbnail.recycle()
                thumbFile.absolutePath
            }.getOrNull()
            firstPage?.recycle()

            StoredDocument(
                name = fileName.removeSuffix(".pdf"),
                filePath = file.absolutePath,
                pageCount = pages.size,
                sizeBytes = file.length(),
                thumbnailPath = thumbnailPath,
            )
        }.getOrNull()
    }

    /** Borra el PDF y su miniatura. */
    suspend fun delete(filePath: String) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (file.parentFile == documentsDirectory) file.delete()
            File(thumbnailsDirectory, file.name.removeSuffix(".pdf") + ".jpg").delete()
        }
        Unit
    }

    /**
     * Renombra el PDF y su miniatura. Devuelve la ruta nueva o null si falla.
     * El nombre visible se guarda sin extensión.
     */
    suspend fun renameFile(filePath: String, desiredName: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val current = File(filePath)
                if (!current.isFile || current.parentFile != documentsDirectory) {
                    return@runCatching null
                }
                val existing = documentsDirectory.list()?.toMutableSet() ?: mutableSetOf()
                existing.remove(current.name)
                val newFileName = uniqueFileName(desiredName, "pdf", existing)
                val target = File(documentsDirectory, newFileName)
                if (!current.renameTo(target)) return@runCatching null

                val oldThumb = File(thumbnailsDirectory, current.name.removeSuffix(".pdf") + ".jpg")
                if (oldThumb.isFile) {
                    val newThumb = File(
                        thumbnailsDirectory,
                        newFileName.removeSuffix(".pdf") + ".jpg",
                    )
                    oldThumb.renameTo(newThumb)
                }
                target.absolutePath
            }.getOrNull()
        }

    /** URI de FileProvider para abrir o compartir el PDF. */
    fun uriFor(filePath: String): Uri? = runCatching {
        val file = File(filePath)
        if (!file.isFile) return@runCatching null
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    /** Lee la miniatura guardada, a tamaño de lista. */
    suspend fun thumbnail(filePath: String, maxSize: Int = 160): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val thumbFile = File(
                    thumbnailsDirectory,
                    File(filePath).name.removeSuffix(".pdf") + ".jpg",
                )
                if (!thumbFile.isFile) return@runCatching null
                val options = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = 2
                }
                android.graphics.BitmapFactory.decodeFile(thumbFile.absolutePath, options)
            }.getOrNull()
        }

    /** Nombres ya usados, sin extensión, para avisar de duplicados. */
    suspend fun existingNames(): Set<String> = withContext(Dispatchers.IO) {
        documentsDirectory.listFiles()
            ?.filter { file -> file.isFile && file.extension.equals("pdf", ignoreCase = true) }
            ?.map { file -> file.name.removeSuffix(".pdf") }
            ?.toSet()
            .orEmpty()
    }

    /** Comprueba que un nombre limpio no se queda vacío. */
    fun safeName(raw: String): String = sanitizeDocumentName(raw)

    private companion object {
        const val DOCUMENTS_DIR = "documents"
        const val THUMBS_DIR = "thumbs"

        /** A4 en puntos PDF (72 por pulgada): 210 × 297 mm. */
        const val A4_WIDTH_POINTS = 595
        const val A4_HEIGHT_POINTS = 842
    }
}
