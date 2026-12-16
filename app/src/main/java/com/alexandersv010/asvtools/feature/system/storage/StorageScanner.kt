package com.alexandersv010.asvtools.feature.system.storage

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado de un escaneo de almacenamiento. */
data class StorageScanResult(
    val files: List<StorageFileInfo>,
    val totalBytes: Long,
    val freeBytes: Long,
    val appsBytes: Long?,
    val appsCount: Int?,
)

/**
 * Lee el almacenamiento con lo que Android deja sin acceso total.
 *
 * - Archivos: MediaStore (necesita permiso de lectura de medios; sin él la
 *   pantalla lo explica y no se falla).
 * - Apps: StorageStatsManager con el mismo permiso de uso que ya usa el
 *   consumo de datos. Sin él se devuelve null para decirlo en pantalla.
 * - Espacio total y libre: StatFs, sin permisos.
 * - Duplicados: SHA-256 de los primeros 64 KiB y, si coinciden, del archivo
 *   completo. Nunca se lee un archivo entero sin necesidad.
 */
@Singleton
class StorageScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun requiredMediaPermissions(): List<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
            )
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun missingMediaPermissions(): List<String> =
        requiredMediaPermissions().filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }

    fun hasMediaAccess(): Boolean = missingMediaPermissions().isEmpty()

    /** Acceso de uso: el mismo que ya se pide para el consumo de datos. */
    fun hasUsageAccess(): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    suspend fun scan(): StorageScanResult = withContext(Dispatchers.IO) {
        val files = if (hasMediaAccess()) queryMedia() else emptyList()
        val totals = readStorageTotals()
        val apps = if (hasUsageAccess()) queryApps() else null
        StorageScanResult(
            files = files,
            totalBytes = totals.first,
            freeBytes = totals.second,
            appsBytes = apps?.first,
            appsCount = apps?.second,
        )
    }

    /** Solo espacio total y libre, sin permisos. */
    suspend fun totalsOnly(): Pair<Long, Long> = withContext(Dispatchers.IO) {
        readStorageTotals()
    }

    /** SHA-256 de los primeros 64 KiB. */
    suspend fun quickHash(uriString: String): String? = withContext(Dispatchers.IO) {
        hash(uriString, QUICK_HASH_BYTES)
    }

    /** SHA-256 del archivo completo en streaming. */
    suspend fun fullHash(uriString: String): String? = withContext(Dispatchers.IO) {
        hash(uriString, null)
    }

    /** Borra una URI directamente; devuelve true si se borró. */
    suspend fun delete(uriString: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    private fun readStorageTotals(): Pair<Long, Long> {
        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val total = stat?.let { value -> value.blockCountLong * value.blockSizeLong } ?: 0L
        val free = stat?.let { value -> value.availableBlocksLong * value.blockSizeLong } ?: 0L
        return total to free
    }

    private fun queryMedia(): List<StorageFileInfo> {
        val result = mutableListOf<StorageFileInfo>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val columns = buildList {
            add(MediaStore.Files.FileColumns._ID)
            add(MediaStore.Files.FileColumns.DISPLAY_NAME)
            add(MediaStore.Files.FileColumns.SIZE)
            add(MediaStore.Files.FileColumns.MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Files.FileColumns.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Files.FileColumns.DATA)
            }
        }.toTypedArray()

        runCatching {
            context.contentResolver.query(
                collection,
                columns,
                "${MediaStore.Files.FileColumns.SIZE} > 0",
                null,
                null,
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val nameIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val mimeIndex = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                val pathIndex = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                }

                while (cursor.moveToNext() && result.size < MAX_FILES) {
                    val id = if (idIndex >= 0) cursor.getLong(idIndex) else continue
                    val name = if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                        cursor.getString(nameIndex)
                    } else {
                        "Archivo $id"
                    }
                    val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        cursor.getLong(sizeIndex)
                    } else {
                        0L
                    }
                    if (size <= 0L) continue
                    val mime = if (mimeIndex >= 0 && !cursor.isNull(mimeIndex)) {
                        cursor.getString(mimeIndex)
                    } else {
                        ""
                    }
                    val rawPath = if (pathIndex >= 0 && !cursor.isNull(pathIndex)) {
                        cursor.getString(pathIndex).orEmpty()
                    } else {
                        ""
                    }
                    val path = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        if (rawPath.endsWith("/")) "$rawPath$name" else "$rawPath/$name"
                    } else {
                        rawPath
                    }
                    result += StorageFileInfo(
                        id = id,
                        name = name,
                        path = path,
                        sizeBytes = size,
                        mimeType = mime,
                        uri = Uri.withAppendedPath(
                            collection,
                            id.toString(),
                        ).toString(),
                    )
                }
            }
        }
        return result
    }

    private fun queryApps(): Pair<Long, Int>? = runCatching {
        val statsManager = context.getSystemService(StorageStatsManager::class.java)
            ?: return null
        val packageManager = context.packageManager
        val apps = packageManager.getInstalledApplications(0)
        var total = 0L
        var counted = 0
        apps.forEach { app ->
            val stats = runCatching {
                statsManager.queryStatsForUid(StorageManager.UUID_DEFAULT, app.uid)
            }.getOrNull() ?: return@forEach
            total += stats.appBytes + stats.dataBytes
            counted += 1
        }
        if (counted == 0) null else total to counted
    }.getOrNull()

    private fun hash(uriString: String, maxBytes: Long?): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        val uri = Uri.parse(uriString)
        val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
        stream.use { input ->
            val buffer = ByteArray(HASH_BUFFER)
            var remaining = maxBytes ?: Long.MAX_VALUE
            while (remaining > 0L) {
                val wanted = minOf(buffer.size.toLong(), remaining).toInt()
                val read = input.read(buffer, 0, wanted)
                if (read <= 0) break
                digest.update(buffer, 0, read)
                remaining -= read
            }
        }
        digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }.getOrNull()

    private companion object {
        const val MAX_FILES = 20_000
        const val QUICK_HASH_BYTES = 64L * 1024L
        const val HASH_BUFFER = 64 * 1024
    }
}
