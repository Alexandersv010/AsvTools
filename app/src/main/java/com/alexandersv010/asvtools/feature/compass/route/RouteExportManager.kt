package com.alexandersv010.asvtools.feature.compass.route

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado de guardar un export en Descargas. */
enum class RouteDownloadResult {
    SAVED,
    PERMISSION_DENIED,
    FAILED,
}

/**
 * Escribe los GPX/CSV de una ruta en la caché del FileProvider o en Descargas.
 *
 * - Compartir: `cacheDir/exports/`, que es la única carpeta expuesta por el
 *   FileProvider de la app.
 * - Descargas: MediaStore en Android 10+ (`Download/AsvTools`, sin permisos).
 *   Hasta Android 9 se escribe el archivo y se indexa con MediaScanner, lo que
 *   exige WRITE_EXTERNAL_STORAGE (declarado con `maxSdkVersion=28`).
 */
@Singleton
class RouteExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** True si hay que pedir WRITE_EXTERNAL_STORAGE para guardar en Descargas. */
    val needsLegacyStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED

    /** Deja el archivo en la caché y devuelve la URI temporal de compartir. */
    suspend fun writeToCache(fileName: String, content: String): Uri? =
        withContext(Dispatchers.IO) {
            try {
                val directory = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
                if (!directory.isDirectory) return@withContext null
                val file = File(directory, fileName)
                file.writeText(content, Charsets.UTF_8)
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
            } catch (_: Exception) {
                null
            }
        }

    /** Guarda el archivo en Descargas/AsvTools. */
    suspend fun saveToDownloads(
        fileName: String,
        content: String,
        mimeType: String,
    ): RouteDownloadResult = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveWithMediaStore(fileName, content, mimeType)
            } else {
                saveWithLegacyStorage(fileName, content, mimeType)
            }
        } catch (_: Exception) {
            RouteDownloadResult.FAILED
        }
    }

    private fun saveWithMediaStore(
        fileName: String,
        content: String,
        mimeType: String,
    ): RouteDownloadResult {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$ALBUM")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: return RouteDownloadResult.FAILED

        val written = resolver.openOutputStream(uri)?.use { output ->
            output.write(content.toByteArray(Charsets.UTF_8))
            true
        } ?: false
        if (!written) {
            resolver.delete(uri, null, null)
            return RouteDownloadResult.FAILED
        }

        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return RouteDownloadResult.SAVED
    }

    @Suppress("DEPRECATION")
    private fun saveWithLegacyStorage(
        fileName: String,
        content: String,
        mimeType: String,
    ): RouteDownloadResult {
        if (needsLegacyStoragePermission) return RouteDownloadResult.PERMISSION_DENIED
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            ALBUM,
        ).apply { mkdirs() }
        if (!directory.isDirectory) return RouteDownloadResult.FAILED

        val file = File(directory, fileName)
        file.writeText(content, Charsets.UTF_8)
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
        return RouteDownloadResult.SAVED
    }

    private companion object {
        const val EXPORT_DIRECTORY = "exports"
        const val ALBUM = "AsvTools"
    }
}
