package com.alexandersv010.asvtools.feature.filehash

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee nombre, tamaño y fecha de un archivo elegido con el selector de
 * documentos o compartido por otra app.
 *
 * Todo va por `ContentResolver`: no hace falta ningún permiso de
 * almacenamiento, porque la URI ya trae el permiso temporal.
 */
@Singleton
class FileFingerprintReader @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Datos básicos del archivo, o null si el proveedor no lo entrega. */
    suspend fun info(uri: Uri): FileFingerprintInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val projection = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                LAST_MODIFIED,
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null

                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                val modifiedIndex = cursor.getColumnIndex(LAST_MODIFIED)

                val name = if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    cursor.getString(nameIndex)
                } else {
                    uri.lastPathSegment ?: "Archivo"
                }
                val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    cursor.getLong(sizeIndex)
                } else {
                    0L
                }
                val modified = if (modifiedIndex >= 0 && !cursor.isNull(modifiedIndex)) {
                    cursor.getLong(modifiedIndex)
                } else {
                    0L
                }

                FileFingerprintInfo(
                    name = name,
                    sizeBytes = size,
                    lastModifiedMillis = modified,
                    mimeType = context.contentResolver.getType(uri),
                )
            }
        }.getOrNull()
    }

    /** Abre el archivo para leerlo por bloques. */
    fun openStream(uri: Uri): InputStream? = runCatching {
        context.contentResolver.openInputStream(uri)
    }.getOrNull()

    private companion object {
        /** Columna estándar de documentos; no está en OpenableColumns. */
        const val LAST_MODIFIED = "last_modified"
    }
}
