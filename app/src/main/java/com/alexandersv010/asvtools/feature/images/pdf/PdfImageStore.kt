package com.alexandersv010.asvtools.feature.images.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.alexandersv010.asvtools.feature.images.ImageIo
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

/** PDF generado en la caché, listo para guardar o compartir. */
data class GeneratedPdf(
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val uri: Uri,
)

/**
 * Crea el PDF de varias imágenes con `PdfDocument` y lo guarda o comparte.
 *
 * Se decodifica una imagen cada vez, con muestreo según la calidad, y se
 * recicla antes de pasar a la siguiente: muchas páginas no llenan la memoria.
 * El PDF temporal vive en `cache/exports` (FileProvider). «Guardar» copia el
 * archivo a Descargas/AsvTools, sin permisos en Android 10+.
 */
@Singleton
class PdfImageStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val needsLegacyStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P

    suspend fun generate(
        pageUris: List<String>,
        pageWidthPt: Int,
        pageHeightPt: Int,
        fit: PdfImageFit,
        quality: PdfImageQuality,
        onProgress: (done: Int, total: Int) -> Unit,
    ): GeneratedPdf? = withContext(Dispatchers.IO) {
        if (pageUris.isEmpty()) return@withContext null
        runCatching {
            val directory = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
            if (!directory.isDirectory) return@runCatching null
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "imagenes_$stamp.pdf"
            val file = File(directory, fileName)
            val pdf = PdfDocument()
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

            try {
                pageUris.forEachIndexed { index, uriString ->
                    val uri = Uri.parse(uriString)
                    val orientation = ImageIo.readOrientation(context, uri)
                    val bitmap = ImageIo.decodePreview(
                        context = context,
                        uri = uri,
                        maxPx = quality.maxSidePx,
                        orientation = orientation,
                    )
                    if (bitmap != null) {
                        val info = PdfDocument.PageInfo.Builder(
                            pageWidthPt,
                            pageHeightPt,
                            index + 1,
                        ).create()
                        val page = pdf.startPage(info)
                        page.canvas.drawColor(Color.WHITE)
                        val pageW = pageWidthPt.toFloat()
                        val pageH = pageHeightPt.toFloat()
                        when (fit) {
                            PdfImageFit.FIT -> {
                                val rect = ImagesToPdfMath.fitRect(
                                    imageWidth = bitmap.width,
                                    imageHeight = bitmap.height,
                                    pageWidth = pageW,
                                    pageHeight = pageH,
                                )
                                page.canvas.drawBitmap(
                                    bitmap,
                                    null,
                                    RectF(rect.left, rect.top, rect.right, rect.bottom),
                                    paint,
                                )
                            }

                            PdfImageFit.FILL -> {
                                val source = ImagesToPdfMath.fillSourceRect(
                                    imageWidth = bitmap.width,
                                    imageHeight = bitmap.height,
                                    pageWidth = pageW,
                                    pageHeight = pageH,
                                )
                                val src = Rect(
                                    source.left.toInt(),
                                    source.top.toInt(),
                                    source.right.toInt(),
                                    source.bottom.toInt(),
                                )
                                page.canvas.drawBitmap(
                                    bitmap,
                                    src,
                                    RectF(0f, 0f, pageW, pageH),
                                    paint,
                                )
                            }
                        }
                        pdf.finishPage(page)
                        bitmap.recycle()
                    }
                    onProgress(index + 1, pageUris.size)
                }
                FileOutputStream(file).use { output -> pdf.writeTo(output) }
            } finally {
                pdf.close()
            }

            if (!file.isFile || file.length() <= 0L) {
                file.delete()
                return@runCatching null
            }

            GeneratedPdf(
                fileName = fileName,
                filePath = file.absolutePath,
                sizeBytes = file.length(),
                uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                ),
            )
        }.getOrNull()
    }

    /** Copia el PDF a Descargas/AsvTools. */
    suspend fun saveToDownloads(sourcePath: String, fileName: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = File(sourcePath)
                if (!source.isFile) return@runCatching false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    saveWithScopedStorage(source, fileName)
                } else {
                    saveWithLegacyStorage(source, fileName)
                }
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

    private fun saveWithScopedStorage(source: File, fileName: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, MIME_TYPE)
            put(
                MediaStore.Downloads.RELATIVE_PATH,
                "${Environment.DIRECTORY_DOWNLOADS}/$ALBUM",
            )
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: return false
        val written = runCatching {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            }
        }.getOrNull() != null

        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    private fun saveWithLegacyStorage(source: File, fileName: String): Boolean {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            ALBUM,
        ).apply { mkdirs() }
        if (!directory.isDirectory) return false
        val target = File(directory, fileName)
        source.inputStream().use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        }
        return true
    }

    private companion object {
        const val ALBUM = "AsvTools"
        const val EXPORT_DIRECTORY = "exports"
        const val MIME_TYPE = "application/pdf"
    }
}
