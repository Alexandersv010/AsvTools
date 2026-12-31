package com.alexandersv010.asvtools.feature.images

import android.content.Context
import android.net.Uri
import com.alexandersv010.asvtools.feature.images.exif.ExifSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Carga una imagen elegida con el selector del sistema o compartida.
 *
 * Devuelve los metadatos que se enseñan antes de limpiar y una miniatura. No
 * modifica el archivo original.
 */
@Singleton
class ImageLoader @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun load(uri: Uri, previewMaxPx: Int = 1080): LoadedImage? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = ImageIo.readBounds(context, uri) ?: return@runCatching null
                val orientation = ImageIo.readOrientation(context, uri)
                val exif = ImageIo.openExif(context, uri)
                val latLong = runCatching { exif?.latLong }.getOrNull()

                val snapshot = ExifSnapshot(
                    width = bounds.width,
                    height = bounds.height,
                    fileSizeBytes = ImageIo.querySize(context, uri)
                        ?: ImageIo.countBytes(context, uri),
                    mimeType = context.contentResolver.getType(uri),
                    displayName = ImageIo.queryName(context, uri),
                    dateTimeOriginal = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL),
                    make = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_MAKE),
                    model = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_MODEL),
                    software = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_SOFTWARE),
                    orientation = orientation,
                    iso = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                        ?: exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_ISO_SPEED_RATINGS),
                    exposureTime = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_EXPOSURE_TIME),
                    focalLength = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_FOCAL_LENGTH),
                    aperture = exif?.getAttribute(androidx.exifinterface.media.ExifInterface.TAG_F_NUMBER),
                    latitude = latLong?.getOrNull(0)?.toDouble(),
                    longitude = latLong?.getOrNull(1)?.toDouble(),
                )

                LoadedImage(
                    snapshot = snapshot,
                    preview = ImageIo.decodePreview(
                        context = context,
                        uri = uri,
                        maxPx = previewMaxPx,
                        orientation = orientation,
                    ),
                )
            }.getOrNull()
        }
}
