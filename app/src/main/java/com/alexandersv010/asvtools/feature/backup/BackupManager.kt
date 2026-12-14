package com.alexandersv010.asvtools.feature.backup

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.util.Base64
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.sqlite.db.SupportSQLiteDatabase
import com.alexandersv010.asvtools.core.backup.BackupCrypto
import com.alexandersv010.asvtools.core.backup.BackupFormatException
import com.alexandersv010.asvtools.core.backup.BackupPasswordException
import com.alexandersv010.asvtools.data.local.AsvToolsDatabase
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Resumen de una copia hecha o restaurada. */
data class BackupSummary(
    val tables: Int = 0,
    val rows: Int = 0,
)

/** Por qué falló una copia. La pantalla lo convierte en un texto claro. */
enum class BackupError {
    WRONG_PASSWORD,
    INVALID_FILE,
    NEWER_VERSION,
    IO,
}

/** Resultado de exportar o importar. */
sealed interface BackupOutcome {
    data class Success(val summary: BackupSummary) : BackupOutcome

    data class Failure(val error: BackupError) : BackupOutcome
}

/**
 * Copia de seguridad completa, cifrada y sin nube.
 *
 * Exporta todas las tablas de Room (clientes y visitas, salud, historial de
 * velocidad, notas, dispositivos guardados…) y los ajustes de DataStore a un
 * JSON cifrado con AES-GCM. El archivo se escribe y se lee por bloques en
 * segundo plano: la interfaz no se bloquea aunque la copia ocupe mucho.
 *
 * Al importar, primero se descifra a un archivo temporal (así una contraseña
 * incorrecta o un archivo dañado no tocan nada), después se lee y valida la
 * cabecera JSON y solo entonces se reemplazan los datos en una transacción. Si
 * algo falla, Room deshace el cambio entero.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AsvToolsDatabase,
) {

    /** Nombre sugerido del archivo, con la fecha del día. */
    fun suggestedFileName(): String {
        val day = java.time.LocalDate.now()
        return "asvtools-%04d%02d%02d.asvtb".format(day.year, day.monthValue, day.dayOfMonth)
    }

    suspend fun export(
        uri: Uri,
        password: String,
        onProgress: (Float) -> Unit = {},
    ): BackupOutcome = withContext(Dispatchers.IO) {
        var temp: File? = null
        try {
            val preferences = context.settingsDataStore.data.first()
            temp = File.createTempFile("asvtools-export", ".json", context.cacheDir)
            val summary = writeJson(temp, preferences) { fraction ->
                onProgress(fraction * PROGRESS_WRITE)
            }
            val output = context.contentResolver.openOutputStream(uri)
                ?: return@withContext BackupOutcome.Failure(BackupError.IO)
            output.use { target ->
                temp.inputStream().use { plain ->
                    val total = temp.length().coerceAtLeast(1L)
                    BackupCrypto.encrypt(
                        plain = plain,
                        target = CountingOutputStream(target) { copied ->
                            onProgress(
                                PROGRESS_WRITE +
                                    PROGRESS_ENCRYPT * (copied.toFloat() / total).coerceIn(0f, 1f),
                            )
                        },
                        password = password.toCharArray(),
                    )
                }
            }
            onProgress(1f)
            BackupOutcome.Success(summary)
        } catch (_: Exception) {
            BackupOutcome.Failure(BackupError.IO)
        } finally {
            temp?.delete()
        }
    }

    suspend fun import(
        uri: Uri,
        password: String,
        onProgress: (Float) -> Unit = {},
    ): BackupOutcome = withContext(Dispatchers.IO) {
        var temp: File? = null
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupOutcome.Failure(BackupError.IO)
            temp = File.createTempFile("asvtools-import", ".json", context.cacheDir)
            input.use { source ->
                temp.outputStream().use { plain ->
                    try {
                        BackupCrypto.decrypt(source, plain, password.toCharArray())
                    } catch (_: BackupPasswordException) {
                        return@withContext BackupOutcome.Failure(BackupError.WRONG_PASSWORD)
                    } catch (_: BackupFormatException) {
                        return@withContext BackupOutcome.Failure(BackupError.INVALID_FILE)
                    }
                }
            }
            onProgress(PROGRESS_WRITE)
            val header = readHeader(temp)
            if (header.schema > AsvToolsDatabase.VERSION) {
                return@withContext BackupOutcome.Failure(BackupError.NEWER_VERSION)
            }
            val rows = restoreDatabase(temp) { fraction ->
                onProgress(PROGRESS_WRITE + PROGRESS_ENCRYPT * fraction)
            }
            applyPreferences(header.preferences)
            onProgress(1f)
            BackupOutcome.Success(BackupSummary(tables = header.tableCount, rows = rows))
        } catch (_: BackupFormatException) {
            BackupOutcome.Failure(BackupError.INVALID_FILE)
        } catch (_: BackupPasswordException) {
            BackupOutcome.Failure(BackupError.WRONG_PASSWORD)
        } catch (_: IOException) {
            BackupOutcome.Failure(BackupError.INVALID_FILE)
        } catch (_: Exception) {
            BackupOutcome.Failure(BackupError.INVALID_FILE)
        } finally {
            temp?.delete()
        }
    }

    private fun writeJson(
        file: File,
        preferences: androidx.datastore.preferences.core.Preferences,
        onProgress: (Float) -> Unit,
    ): BackupSummary {
        val db = database.openHelper.readableDatabase
        val tables = tableNames(db)
        var rows = 0
        file.outputStream().bufferedWriter(Charsets.UTF_8).use { writer ->
            val json = JsonWriter(writer)
            json.beginObject()
            json.name("format").value(FORMAT)
            json.name("schema").value(AsvToolsDatabase.VERSION)
            json.name("createdAt").value(System.currentTimeMillis())
            json.name("settings").beginArray()
            preferences.asMap().forEach { (key, value) ->
                writePreference(json, key.name, value)
            }
            json.endArray()
            json.name("tables").beginObject()
            tables.forEachIndexed { index, table ->
                json.name(table).beginArray()
                db.query("SELECT * FROM `$table`").use { cursor ->
                    while (cursor.moveToNext()) {
                        json.beginObject()
                        for (column in 0 until cursor.columnCount) {
                            json.name(cursor.getColumnName(column))
                            writeCell(json, cursor, column)
                        }
                        json.endObject()
                        rows += 1
                    }
                }
                json.endArray()
                onProgress((index + 1).toFloat() / tables.size.coerceAtLeast(1))
            }
            json.endObject()
            json.endObject()
            json.flush()
        }
        return BackupSummary(tables = tables.size, rows = rows)
    }

    private fun writeCell(json: JsonWriter, cursor: Cursor, column: Int) {
        when (cursor.getType(column)) {
            Cursor.FIELD_TYPE_NULL -> json.nullValue()
            Cursor.FIELD_TYPE_INTEGER -> json.value(cursor.getLong(column))
            Cursor.FIELD_TYPE_FLOAT -> json.value(cursor.getDouble(column))
            Cursor.FIELD_TYPE_BLOB -> json.value(
                BLOB_PREFIX + Base64.encodeToString(cursor.getBlob(column), Base64.NO_WRAP),
            )
            else -> json.value(cursor.getString(column))
        }
    }

    private fun writePreference(json: JsonWriter, key: String, value: Any) {
        json.beginObject()
        json.name("key").value(key)
        when (value) {
            is String -> {
                json.name("type").value("string")
                json.name("value").value(value)
            }
            is Boolean -> {
                json.name("type").value("boolean")
                json.name("value").value(value)
            }
            is Int -> {
                json.name("type").value("int")
                json.name("value").value(value.toLong())
            }
            is Long -> {
                json.name("type").value("long")
                json.name("value").value(value)
            }
            is Float -> {
                json.name("type").value("float")
                json.name("value").value(value.toDouble())
            }
            is Double -> {
                json.name("type").value("double")
                json.name("value").value(value)
            }
            is Set<*> -> {
                json.name("type").value("string_set")
                json.name("value").beginArray()
                value.forEach { item -> (item as? String)?.let { text -> json.value(text) } }
                json.endArray()
            }
            else -> json.name("value").nullValue()
        }
        json.endObject()
    }

    private data class StoredPreference(
        val key: String,
        val type: String,
        val value: Any?,
    )

    private data class ArchiveHeader(
        val schema: Int,
        val preferences: List<StoredPreference>,
        val tableCount: Int,
    )

    private fun readHeader(file: File): ArchiveHeader {
        var schema = -1
        var format = -1
        var tableCount = 0
        var preferences: List<StoredPreference> = emptyList()
        file.inputStream().reader(Charsets.UTF_8).use { reader ->
            val json = JsonReader(reader).apply { isLenient = false }
            json.beginObject()
            while (json.hasNext()) {
                when (json.nextName()) {
                    "format" -> format = json.nextInt()
                    "schema" -> schema = json.nextInt()
                    "settings" -> preferences = readPreferences(json)
                    "tables" -> {
                        json.beginObject()
                        while (json.hasNext()) {
                            json.nextName()
                            json.skipValue()
                            tableCount += 1
                        }
                        json.endObject()
                    }
                    else -> json.skipValue()
                }
            }
            json.endObject()
        }
        if (format != FORMAT || schema < 1) {
            throw BackupFormatException("La copia no tiene la cabecera esperada.")
        }
        return ArchiveHeader(schema = schema, preferences = preferences, tableCount = tableCount)
    }

    private fun readPreferences(json: JsonReader): List<StoredPreference> {
        val preferences = mutableListOf<StoredPreference>()
        json.beginArray()
        while (json.hasNext()) {
            var key = ""
            var type = ""
            var value: Any? = null
            json.beginObject()
            while (json.hasNext()) {
                when (json.nextName()) {
                    "key" -> key = json.nextString()
                    "type" -> type = json.nextString()
                    "value" -> value = readPreferenceValue(json)
                    else -> json.skipValue()
                }
            }
            json.endObject()
            if (key.isNotEmpty() && type.isNotEmpty()) {
                preferences += StoredPreference(key = key, type = type, value = value)
            }
        }
        json.endArray()
        return preferences
    }

    private fun readPreferenceValue(json: JsonReader): Any? = when (json.peek()) {
        JsonToken.NULL -> {
            json.nextNull()
            null
        }
        JsonToken.BOOLEAN -> json.nextBoolean()
        JsonToken.NUMBER -> {
            val raw = json.nextString()
            raw.toLongOrNull() ?: raw.toDouble()
        }
        JsonToken.STRING -> json.nextString()
        JsonToken.BEGIN_ARRAY -> {
            val items = mutableListOf<String>()
            json.beginArray()
            while (json.hasNext()) items += json.nextString()
            json.endArray()
            items
        }
        else -> {
            json.skipValue()
            null
        }
    }

    private fun restoreDatabase(file: File, onProgress: (Float) -> Unit): Int {
        val db = database.openHelper.writableDatabase
        val tables = tableNames(db)
        val columns = tables.associateWith { table -> tableColumns(db, table) }
        var rows = 0
        // Las claves foráneas se apagan solo durante la sustitución y se
        // vuelven a encender aunque algo falle.
        db.execSQL("PRAGMA foreign_keys = OFF")
        try {
            db.beginTransaction()
            try {
                tables.forEach { table -> db.execSQL("DELETE FROM `$table`") }
                file.inputStream().reader(Charsets.UTF_8).use { reader ->
                    val json = JsonReader(reader).apply { isLenient = false }
                    json.beginObject()
                    while (json.hasNext()) {
                        when (json.nextName()) {
                            "tables" -> {
                                json.beginObject()
                                var index = 0
                                while (json.hasNext()) {
                                    val table = json.nextName()
                                    if (table !in columns) {
                                        json.skipValue()
                                    } else {
                                        rows += readTable(
                                            db = db,
                                            table = table,
                                            columns = columns.getValue(table),
                                            json = json,
                                        )
                                    }
                                    index += 1
                                    onProgress(index.toFloat() / tables.size.coerceAtLeast(1))
                                }
                                json.endObject()
                            }
                            else -> json.skipValue()
                        }
                    }
                    json.endObject()
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            db.execSQL("PRAGMA foreign_keys = ON")
        }
        return rows
    }

    private fun readTable(
        db: SupportSQLiteDatabase,
        table: String,
        columns: Set<String>,
        json: JsonReader,
    ): Int {
        var rows = 0
        json.beginArray()
        while (json.hasNext()) {
            val names = mutableListOf<String>()
            val values = mutableListOf<Any?>()
            json.beginObject()
            while (json.hasNext()) {
                val name = json.nextName()
                val value = readCell(json)
                if (name in columns) {
                    names += name
                    values += value
                }
            }
            json.endObject()
            if (names.isNotEmpty()) {
                val placeholders = names.joinToString(separator = ",") { "?" }
                val columnList = names.joinToString(separator = ",") { "`$it`" }
                val statement = db.compileStatement(
                    "INSERT INTO `$table` ($columnList) VALUES ($placeholders)",
                )
                try {
                    values.forEachIndexed { index, value ->
                        val position = index + 1
                        when (value) {
                            null -> statement.bindNull(position)
                            is Long -> statement.bindLong(position, value)
                            is Double -> statement.bindDouble(position, value)
                            is BlobValue -> statement.bindBlob(position, value.bytes)
                            else -> statement.bindString(position, value.toString())
                        }
                    }
                    statement.executeInsert()
                    rows += 1
                } finally {
                    statement.close()
                }
            }
        }
        json.endArray()
        return rows
    }

    private data class BlobValue(val bytes: ByteArray)

    private fun readCell(json: JsonReader): Any? = when (json.peek()) {
        JsonToken.NULL -> {
            json.nextNull()
            null
        }
        JsonToken.BOOLEAN -> json.nextBoolean()
        JsonToken.NUMBER -> {
            val raw = json.nextString()
            if (raw.contains('.') || raw.contains('e') || raw.contains('E')) {
                raw.toDoubleOrNull() ?: 0.0
            } else {
                raw.toLongOrNull() ?: 0L
            }
        }
        JsonToken.STRING -> {
            val text = json.nextString()
            if (text.startsWith(BLOB_PREFIX)) {
                BlobValue(Base64.decode(text.removePrefix(BLOB_PREFIX), Base64.NO_WRAP))
            } else {
                text
            }
        }
        else -> {
            json.skipValue()
            null
        }
    }

    private suspend fun applyPreferences(stored: List<StoredPreference>) {
        if (stored.isEmpty()) return
        context.settingsDataStore.edit { preferences ->
            preferences.clear()
            stored.forEach { item -> applyPreference(preferences, item) }
        }
    }

    private fun applyPreference(
        preferences: MutablePreferences,
        item: StoredPreference,
    ) {
        when (item.type) {
            "string" -> (item.value as? String)?.let { value ->
                preferences[stringPreferencesKey(item.key)] = value
            }
            "boolean" -> (item.value as? Boolean)?.let { value ->
                preferences[booleanPreferencesKey(item.key)] = value
            }
            "int" -> (item.value as? Long)?.let { value ->
                preferences[intPreferencesKey(item.key)] = value.toInt()
            }
            "long" -> (item.value as? Long)?.let { value ->
                preferences[longPreferencesKey(item.key)] = value
            }
            "float" -> ((item.value as? Double) ?: (item.value as? Long)?.toDouble())?.let { value ->
                preferences[floatPreferencesKey(item.key)] = value.toFloat()
            }
            "double" -> ((item.value as? Double) ?: (item.value as? Long)?.toDouble())?.let { value ->
                preferences[doublePreferencesKey(item.key)] = value
            }
            "string_set" -> (item.value as? List<*>)?.let { values ->
                preferences[stringSetPreferencesKey(item.key)] =
                    values.mapNotNull { value -> value as? String }.toSet()
            }
        }
    }

    private fun tableNames(db: SupportSQLiteDatabase): List<String> = db.query(
        """
        SELECT name FROM sqlite_master
        WHERE type = 'table'
            AND name NOT LIKE 'sqlite_%'
            AND name NOT LIKE 'android_%'
            AND name NOT LIKE 'room_%'
        ORDER BY name
        """.trimIndent(),
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(cursor.getString(0))
        }
    }

    private fun tableColumns(db: SupportSQLiteDatabase, table: String): Set<String> =
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            buildSet {
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) add(cursor.getString(nameIndex))
            }
        }

    /** Cuenta los bytes que se cifran para poder mostrar el progreso. */
    private class CountingOutputStream(
        private val target: java.io.OutputStream,
        private val onBytes: (Long) -> Unit,
    ) : java.io.OutputStream() {

        private var count = 0L

        override fun write(byte: Int) {
            target.write(byte)
            count += 1
            onBytes(count)
        }

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            target.write(bytes, offset, length)
            count += length
            onBytes(count)
        }

        override fun flush() = target.flush()

        override fun close() = target.close()
    }

    private companion object {
        const val FORMAT = 1
        const val BLOB_PREFIX = "b64:"

        /** La escritura del JSON es rápida; el cifrado ocupa la mayor parte. */
        const val PROGRESS_WRITE = 0.35f
        const val PROGRESS_ENCRYPT = 0.65f
    }
}
