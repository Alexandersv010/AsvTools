package com.alexandersv010.asvtools.feature.maps.mbtiles

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Un archivo MBTiles importado en el almacenamiento privado de la app. */
data class MbTilesFile(
    val name: String,
    val sizeBytes: Long,
)

/** Motivo por el que un archivo no se pudo añadir. */
enum class MbTilesImportError {
    NONE,
    EMPTY_FILE,
    NOT_SQLITE,
    NO_TILES,
    IO,
}

sealed class MbTilesImportResult {
    data class Success(val file: MbTilesFile) : MbTilesImportResult()
    data class Failure(val error: MbTilesImportError) : MbTilesImportResult()
}

/**
 * Almacenamiento local de mapas MBTiles.
 *
 * Copia el archivo elegido con el selector de Android a `files/mbtiles`, lo
 * valida con el SQLite del sistema (sin librerías nuevas), lee sus metadatos y
 * sus teselas ráster y recuerda cuál está activo. Todo es local: no se descarga
 * nada ni se envía nada.
 */
@Singleton
class MbTilesStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val directory: File
        get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val lock = Any()
    private val openDatabases = mutableMapOf<String, SQLiteDatabase>()

    fun listFiles(): List<MbTilesFile> =
        directory.listFiles()
            .orEmpty()
            .filter { file -> file.isFile && MbTilesMath.isMbTilesName(file.name) }
            .sortedBy { file -> file.name.lowercase() }
            .map { file -> MbTilesFile(name = file.name, sizeBytes = file.length()) }

    fun activeFileName(): String? {
        val name = prefs.getString(KEY_ACTIVE, null) ?: return null
        return name.takeIf { file -> File(directory, file).isFile }
    }

    fun setActive(name: String?) {
        prefs.edit().apply {
            if (name == null) remove(KEY_ACTIVE) else putString(KEY_ACTIVE, name)
        }.apply()
    }

    /** Copia y valida un `.mbtiles` elegido por el usuario. */
    suspend fun import(uri: Uri, displayName: String?): MbTilesImportResult =
        withContext(Dispatchers.IO) {
            val tempFile = File(directory, ".import_${System.currentTimeMillis()}.tmp")
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext MbTilesImportResult.Failure(MbTilesImportError.IO)
                input.use { stream ->
                    tempFile.outputStream().use { output -> stream.copyTo(output) }
                }
                if (tempFile.length() <= 0L) {
                    tempFile.delete()
                    return@withContext MbTilesImportResult.Failure(MbTilesImportError.IO)
                }
                val validation = validateDatabase(tempFile)
                if (validation != MbTilesImportError.NONE) {
                    tempFile.delete()
                    return@withContext MbTilesImportResult.Failure(validation)
                }
                val preferred = displayName ?: queryDisplayName(uri) ?: uri.lastPathSegment
                val baseName = MbTilesMath.sanitizeFileName(preferred)
                val finalName = uniqueName(baseName)
                val target = File(directory, finalName)
                if (!tempFile.renameTo(target)) {
                    tempFile.copyTo(target, overwrite = true)
                    tempFile.delete()
                }
                setActive(finalName)
                MbTilesImportResult.Success(
                    MbTilesFile(name = finalName, sizeBytes = target.length()),
                )
            } catch (error: Exception) {
                tempFile.delete()
                MbTilesImportResult.Failure(MbTilesImportError.IO)
            }
        }

    /** Borra un archivo importado y cierra su base de datos. */
    fun delete(name: String) {
        synchronized(lock) {
            openDatabases.remove(name)?.let { database -> runCatching { database.close() } }
        }
        File(directory, name).delete()
        if (prefs.getString(KEY_ACTIVE, null) == name) {
            setActive(listFiles().firstOrNull()?.name)
        }
    }

    /** Lee los metadatos del archivo; si faltan, devuelve valores razonables. */
    fun readInfo(name: String): MbTilesInfo {
        val database = openDatabase(name) ?: return MbTilesInfo()
        val values = mutableMapOf<String, String>()
        runCatching {
            database.rawQuery("SELECT name, value FROM metadata", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val key = cursor.getString(0) ?: continue
                    val value = cursor.getString(1) ?: continue
                    values[key.lowercase()] = value
                }
            }
        }
        val minZoom = values["minzoom"]?.toIntOrNull()?.coerceIn(0, 22)
        val maxZoom = values["maxzoom"]?.toIntOrNull()?.coerceIn(0, 22)
        val safeMin = minZoom ?: MbTilesMath.MIN_ZOOM
        val safeMax = (maxZoom ?: MbTilesMath.MAX_ZOOM).coerceAtLeast(safeMin)
        val center = MbTilesMath.parseCenter(values["center"])
        return MbTilesInfo(
            format = values["format"]?.lowercase()?.takeIf { it.isNotBlank() } ?: "png",
            minZoom = safeMin,
            maxZoom = safeMax,
            bounds = MbTilesMath.parseBounds(values["bounds"]),
            center = center?.first,
            centerZoom = center?.second,
            title = values["name"].orEmpty(),
            description = values["description"].orEmpty(),
            attribution = values["attribution"].orEmpty(),
        )
    }

    /** Lee y decodifica una tesela; null si no existe o no se puede leer. */
    fun readTile(name: String, key: MbTileKey): ImageBitmap? = synchronized(lock) {
        val database = openDatabases[name] ?: openDatabaseLocked(name) ?: return null
        val row = MbTilesMath.tmsRow(key.y, key.zoom)
        val bytes = runCatching {
            database.rawQuery(
                "SELECT tile_data FROM tiles WHERE zoom_level = ? " +
                    "AND tile_column = ? AND tile_row = ? LIMIT 1",
                arrayOf(key.zoom.toString(), key.x.toString(), row.toString()),
            ).use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                cursor.getBlob(0)
            }
        }.getOrNull() ?: return null
        if (bytes.isEmpty()) return null
        val bitmap = runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull() ?: return null
        return bitmap.asImageBitmap()
    }

    private fun openDatabase(name: String): SQLiteDatabase? = synchronized(lock) {
        openDatabases[name] ?: openDatabaseLocked(name)
    }

    private fun openDatabaseLocked(name: String): SQLiteDatabase? {
        val file = File(directory, name)
        if (!file.isFile) return null
        val database = runCatching {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
        }.getOrNull() ?: return null
        openDatabases[name] = database
        return database
    }

    private fun validateDatabase(file: File): MbTilesImportError {
        val database = runCatching {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
        }.getOrNull() ?: return MbTilesImportError.NOT_SQLITE
        return try {
            val columns = mutableSetOf<String>()
            var hasTiles = false
            database.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val table = cursor.getString(0)?.lowercase()
                    if (table == "tiles") hasTiles = true
                    if (table?.startsWith("sqlite_") == true) continue
                }
            }
            if (!hasTiles) return MbTilesImportError.NO_TILES
            database.rawQuery("PRAGMA table_info('tiles')", null).use { cursor ->
                while (cursor.moveToNext()) {
                    cursor.getString(1)?.let { column -> columns += column.lowercase() }
                }
            }
            val required = listOf("zoom_level", "tile_column", "tile_row", "tile_data")
            if (!columns.containsAll(required)) return MbTilesImportError.NOT_SQLITE
            MbTilesImportError.NONE
        } catch (error: Exception) {
            MbTilesImportError.NOT_SQLITE
        } finally {
            runCatching { database.close() }
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun uniqueName(baseName: String): String {
        val existing = directory.listFiles().orEmpty().map { file -> file.name }.toSet()
        if (baseName !in existing) return baseName
        val stem = baseName.dropLast(EXTENSION.length)
        var index = 2
        while (true) {
            val candidate = "$stem ($index)$EXTENSION"
            if (candidate !in existing) return candidate
            index += 1
        }
    }

    private companion object {
        const val DIRECTORY = "mbtiles"
        const val PREFS = "mbtiles"
        const val KEY_ACTIVE = "active_file"
        const val EXTENSION = ".mbtiles"
    }
}
