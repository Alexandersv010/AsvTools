package com.alexandersv010.asvtools.feature.images

import android.graphics.Bitmap
import com.alexandersv010.asvtools.feature.images.exif.ExifSnapshot

/** Imagen cargada para la pantalla: metadatos y miniatura. */
data class LoadedImage(
    val snapshot: ExifSnapshot,
    val preview: Bitmap?,
)

/** Resultado de comprimir en memoria. */
data class RenderedImage(
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val thumbnail: Bitmap?,
) {
    val sizeBytes: Long get() = bytes.size.toLong()
}
