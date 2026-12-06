package com.alexandersv010.asvtools.feature.codes.generator

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Guarda y comparte los PNG de los QR.
 *
 * Android 10+ usa MediaStore con `Pictures/AsvTools`, sin permisos. Hasta
 * Android 9 se escribe el archivo y se registra en MediaStore, lo que exige
 * WRITE_EXTERNAL_STORAGE (declarado con `maxSdkVersion=28`). Para compartir se
 * usa la caché `exports/` que ya expone el FileProvider.
 */
@Singleton
class QrImageStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** True si hace falta pedir WRITE_EXTERNAL_STORAGE para guardar. */
    val needsLegacyStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P

    suspend fun saveToPictures(bitmap: Bitmap, fileName: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    saveWithScopedStorage(bitmap, fileName)
                } else {
                    saveWithLegacyStorage(bitmap, fileName)
                }
            } catch (_: Exception) {
                false
            }
        }

    suspend fun cacheForShare(bitmap: Bitmap, fileName: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val directory = File(context.cacheDir, SHARE_DIRECTORY).apply { mkdirs() }
                if (!directory.isDirectory) return@withContext null

                val file = File(directory, fileName)
                FileOutputStream(file).use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        return@withContext null
                    }
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            } catch (_: Exception) {
                null
            }
        }

    private fun saveWithScopedStorage(bitmap: Bitmap, fileName: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$ALBUM",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val collection = MediaStore.Images.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY,
        )
        val uri = resolver.insert(collection, values) ?: return false

        val written = resolver.openOutputStream(uri)?.use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        } ?: false

        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }

        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    private fun saveWithLegacyStorage(bitmap: Bitmap, fileName: String): Boolean {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            ALBUM,
        ).apply { mkdirs() }
        if (!directory.isDirectory) return false

        val file = File(directory, fileName)
        FileOutputStream(file).use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) return false
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE)
            put(MediaStore.Images.Media.DATA, file.absolutePath)
        }
        context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        return true
    }

    private companion object {
        const val ALBUM = "AsvTools"
        const val SHARE_DIRECTORY = "exports"
        const val MIME_TYPE = "image/png"
    }
}
