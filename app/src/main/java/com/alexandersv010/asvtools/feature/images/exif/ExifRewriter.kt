package com.alexandersv010.asvtools.feature.images.exif

import android.content.Context
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reescribe el bloque EXIF de una copia ya codificada.
 *
 * Se escribe en un archivo temporal porque `ExifInterface` necesita un archivo
 * editable; después se devuelven los bytes definitivos. Si la reescritura
 * falla, se devuelven los bytes tal cual: la copia sigue siendo válida, aunque
 * conserve o pierda metadatos según el caso.
 */
@Singleton
class ExifRewriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /**
     * @param bytes copia codificada (JPEG o WebP).
     * @param extension extensión del archivo temporal.
     * @param kept etiquetas que se conservan con su valor.
     * @param removed etiquetas que se borran (si el archivo las trae).
     */
    fun rewrite(
        bytes: ByteArray,
        extension: String,
        kept: Map<String, String>,
        removed: Set<String>,
    ): ByteArray {
        val directory = File(context.cacheDir, TEMP_DIRECTORY).apply { mkdirs() }
        if (!directory.isDirectory) return bytes

        val file = File(directory, "exif-${System.nanoTime()}.$extension")
        return try {
            file.writeBytes(bytes)
            val exif = ExifInterface(file.absolutePath)
            removed.forEach { tag -> exif.setAttribute(tag, null) }
            kept.forEach { (tag, value) -> exif.setAttribute(tag, value) }
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString(),
            )
            exif.saveAttributes()
            file.readBytes()
        } catch (_: Exception) {
            bytes
        } finally {
            file.delete()
        }
    }

    /** Todas las etiquetas que tienen valor en el original, salvo orientación. */
    fun readPreservableTags(exif: ExifInterface): Map<String, String> =
        ExifTagPlan.preservableTags.mapNotNull { tag ->
            exif.getAttribute(tag)?.let { value -> tag to value }
        }.toMap()

    private companion object {
        const val TEMP_DIRECTORY = "image-tmp"
    }
}
