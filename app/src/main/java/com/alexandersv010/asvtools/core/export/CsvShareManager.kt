package com.alexandersv010.asvtools.core.export

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Estado de exportación de un historial. */
data class CsvExportUiState(
    val isExporting: Boolean = false,
    /** URI del CSV listo para compartir; la UI lo lanza y avisa de que lo usó. */
    val exportUri: Uri? = null,
    val hasError: Boolean = false,
)

/**
 * Escribe un CSV en la caché de la app y devuelve su URI de FileProvider.
 *
 * Usa el directorio de caché (no el almacenamiento del usuario) y comparte con
 * permiso de lectura temporal. Cualquier fallo de escritura se convierte en
 * null, así la UI muestra un mensaje y nunca hay un crash.
 */
@Singleton
class CsvShareManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun writeCsv(
        prefix: String,
        header: List<String>,
        rows: List<List<String>>,
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val directory = File(context.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
            if (!directory.isDirectory) return@withContext null

            val file = File(directory, "${prefix}_${fileTimestamp()}.csv")
            file.bufferedWriter().use { writer ->
                writer.appendLine(header.joinToString(separator = ",") { escape(it) })
                rows.forEach { row ->
                    writer.appendLine(row.joinToString(separator = ",") { escape(it) })
                }
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
        } catch (error: Exception) {
            null
        }
    }

    /** Entrecomilla un campo si contiene coma, comillas o saltos de línea. */
    private fun escape(value: String): String {
        val needsQuotes = value.any { character ->
            character == ',' || character == '"' || character == '\n' || character == '\r'
        }
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun fileTimestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    private companion object {
        const val EXPORT_DIRECTORY = "exports"
    }
}
