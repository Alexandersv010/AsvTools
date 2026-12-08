package com.alexandersv010.asvtools.feature.images

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Guarda y comparte las copias de imagen.
 *
 * Android 10+ usa MediaStore con `Pictures/AsvTools` y no necesita permisos.
 * Hasta Android 9 se escribe el archivo y se registra en MediaStore, lo que
 * exige WRITE_EXTERNAL_STORAGE (declarado con `maxSdkVersion=28`), igual que
 * en el generador de QR. El original nunca se sobrescribe: cada copia lleva un
 * nombre nuevo. Para compartir se usa la caché `exports/` que ya expone el
 * FileProvider.
 */
@Singleton
class ImageFileStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** True si hace falta pedir WRITE_EXTERNAL_STORAGE para guardar. */
    val needsLegacyStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P

    /** Escribe los bytes en Pictures/AsvTools. */
    suspend fun saveToPictures(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveWithScopedStorage(bytes, fileName, mimeType)
            } else {
                saveWithLegacyStorage(bytes, fileName, mimeType)
            }
        }.getOrDefault(false)
    }

    /** Copia los bytes a la caché que comparte el FileProvider. */
    suspend fun cacheForShare(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val directory = File(context.cacheDir, SHARE_DIRECTORY).apply { mkdirs() }
            if (!directory.isDirectory) return@runCatching null

            val file = File(directory, fileName)
            file.writeBytes(bytes)
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        }.getOrNull()
    }

    private fun saveWithScopedStorage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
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
        val written = runCatching {
            resolver.openOutputStream(uri)?.use { output -> output.write(bytes) }
        }.getOrNull() != null

        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }

        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    private fun saveWithLegacyStorage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): Boolean {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            ALBUM,
        ).apply { mkdirs() }
        if (!directory.isDirectory) return false

        val file = File(directory, fileName)
        file.writeBytes(bytes)

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.DATA, file.absolutePath)
        }
        context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        return true
    }

    private companion object {
        const val ALBUM = "AsvTools"
        const val SHARE_DIRECTORY = "exports"
    }
}
