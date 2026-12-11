package com.alexandersv010.asvtools.feature.device.packages

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copia APKs para compartir y escribe el archivo elegido por el usuario.
 *
 * La copia de trabajo vive en `cache/exports/apk`, que ya expone el
 * FileProvider. La exportación final usa el selector del sistema
 * (`ACTION_CREATE_DOCUMENT`), así no hace falta permiso de almacenamiento.
 */
@Singleton
class ApkExportStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val directory: File
        get() = File(context.cacheDir, "exports/apk").apply { mkdirs() }

    /** Copia el APK base a la caché y devuelve el archivo. */
    suspend fun cacheApk(sourceDir: String, fileName: String): File? =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = File(sourceDir)
                if (!source.isFile || source.length() <= 0L) return@runCatching null
                val target = File(directory, fileName)
                source.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.takeIf { file -> file.isFile && file.length() > 0L }
            }.getOrNull()
        }

    /** URI de FileProvider para compartir la copia. */
    fun shareUri(file: File): Uri? = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    /** Copia la copia de trabajo al destino elegido con el selector. */
    suspend fun copyToUri(file: File, destination: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destination)?.use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                } != null
            }.getOrDefault(false)
        }

    /** Borra la copia temporal. */
    suspend fun cleanup(file: File) = withContext(Dispatchers.IO) {
        runCatching { file.delete() }
        Unit
    }
}
