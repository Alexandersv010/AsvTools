package com.alexandersv010.asvtools.feature.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.alexandersv010.asvtools.feature.images.resize.ImageDimensions
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Lectura de bajo nivel de las imágenes elegidas o compartidas.
 *
 * Todo pasa por el `ContentResolver` (el selector de fotos entrega una URI con
 * permiso temporal), así que no hace falta ningún permiso de almacenamiento
 * para leer. Es un objeto de apoyo: no guarda estado.
 */
internal object ImageIo {

    /** Ancho y alto reales del archivo, sin decodificar los píxeles. */
    fun readBounds(context: Context, uri: Uri): ImageDimensions? = runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            null
        } else {
            ImageDimensions(options.outWidth, options.outHeight)
        }
    }.getOrNull()

    /** Orientación EXIF (1–8); 1 si no hay etiqueta. */
    fun readOrientation(context: Context, uri: Uri): Int = runCatching {
        openExif(context, uri)?.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        ) ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    /** Abre el bloque EXIF del archivo para leer etiquetas. */
    fun openExif(context: Context, uri: Uri): ExifInterface? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream -> ExifInterface(stream) }
    }.getOrNull()

    /** Contenido completo del archivo. */
    fun readAll(context: Context, uri: Uri): ByteArray? = runCatching {
        context.contentResolver.openInputStream(uri)?.use(InputStream::readBytes)
    }.getOrNull()

    /** Tamaño que declara el proveedor del documento, si lo dice. */
    fun querySize(context: Context, uri: Uri): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) {
                    cursor.getLong(index)
                } else {
                    null
                }
            }
    }.getOrNull()

    /** Nombre original del archivo, solo para mostrarlo. */
    fun queryName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) {
                    cursor.getString(index)
                } else {
                    null
                }
            }
    }.getOrNull()

    /** Cuenta los bytes si el proveedor no declara el tamaño. */
    fun countBytes(context: Context, uri: Uri): Long = runCatching {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        context.contentResolver.openInputStream(uri)?.use { stream ->
            while (true) {
                val read = stream.read(buffer)
                if (read <= 0) break
                total += read
            }
        }
        total
    }.getOrDefault(0L)

    /** Decodifica una miniatura con muestreo para no cargar la foto entera. */
    fun decodePreview(
        context: Context,
        uri: Uri,
        maxPx: Int,
        orientation: Int,
    ): Bitmap? = runCatching {
        val options = BitmapFactory.Options()
        val bounds = readBounds(context, uri) ?: return null
        options.inSampleSize = ImageTransforms.sampleSize(bounds, maxPx)
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null
        ImageTransforms.rotate(decoded, orientation)
    }.getOrNull()

    /** Comprime un mapa de bits en memoria y devuelve sus bytes. */
    fun compress(
        bitmap: Bitmap,
        format: Bitmap.CompressFormat,
        quality: Int,
    ): ByteArray? = runCatching {
        ByteArrayOutputStream().use { output ->
            if (!bitmap.compress(format, quality, output)) return null
            output.toByteArray()
        }
    }.getOrNull()
}
