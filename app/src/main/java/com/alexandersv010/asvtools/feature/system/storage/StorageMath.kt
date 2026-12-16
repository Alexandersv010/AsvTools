package com.alexandersv010.asvtools.feature.system.storage

import java.util.Locale

/** Tipo de archivo para el resumen de uso. */
enum class StorageCategory {
    IMAGES,
    VIDEOS,
    AUDIO,
    DOCUMENTS,
    APPS,
    OTHER,
}

/** Un archivo leído de MediaStore, sin ninguna dependencia de Android. */
data class StorageFileInfo(
    val id: Long,
    val name: String,
    val path: String,
    val sizeBytes: Long,
    val mimeType: String,
    val uri: String,
)

/** Uso total de una categoría. */
data class CategoryTotal(
    val category: StorageCategory,
    val bytes: Long,
    val fileCount: Int,
)

/** Archivo con su hash completo para agrupar duplicados. */
data class DuplicateEntry(
    val file: StorageFileInfo,
    val fullHash: String,
)

/** Copias idénticas de un mismo archivo. */
data class DuplicateGroup(
    val hash: String,
    val sizeBytes: Long,
    val files: List<StorageFileInfo>,
) {
    /** Bytes que se recuperan si se deja una sola copia. */
    val wastedBytes: Long get() = sizeBytes * (files.size - 1).coerceAtLeast(0)
}

/** Archivos que comparten tamaño, candidatos a duplicados. */
data class SizeGroup(
    val sizeBytes: Long,
    val files: List<StorageFileInfo>,
)

/**
 * Lógica pura del analizador de almacenamiento: categorías, mayores,
 * candidatos por tamaño y agrupación de duplicados por hash.
 */
object StorageMath {

    const val MIN_DUPLICATE_BYTES = 32 * 1024L

    private val documentExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt", "ods", "odp",
        "csv", "md", "epub",
    )
    private val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "3gp", "webm", "m4v")
    private val audioExtensions = setOf("mp3", "wav", "flac", "ogg", "m4a", "aac", "opus", "amr")
    private val appExtensions = setOf("apk", "xapk")

    /** Clasifica un archivo por su MIME y, si falta, por su extensión. */
    fun categoryOf(mimeType: String?, name: String): StorageCategory {
        val mime = mimeType.orEmpty().lowercase(Locale.ROOT).trim()
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)

        if (mime == "application/vnd.android.package-archive" || extension in appExtensions) {
            return StorageCategory.APPS
        }
        return when {
            mime.startsWith("image/") || extension in imageExtensions -> StorageCategory.IMAGES
            mime.startsWith("video/") || extension in videoExtensions -> StorageCategory.VIDEOS
            mime.startsWith("audio/") || extension in audioExtensions -> StorageCategory.AUDIO
            isDocumentMime(mime) || extension in documentExtensions -> StorageCategory.DOCUMENTS
            else -> StorageCategory.OTHER
        }
    }

    /** Suma por categoría, de mayor a menor tamaño. */
    fun groupByCategory(files: List<StorageFileInfo>): List<CategoryTotal> =
        files.groupBy { file -> categoryOf(file.mimeType, file.name) }
            .map { (category, group) ->
                CategoryTotal(
                    category = category,
                    bytes = group.sumOf { file -> file.sizeBytes },
                    fileCount = group.size,
                )
            }
            .sortedWith(
                compareByDescending<CategoryTotal> { total -> total.bytes }
                    .thenBy { total -> total.category.ordinal },
            )

    /** Los [limit] archivos más grandes, de mayor a menor. */
    fun largest(files: List<StorageFileInfo>, limit: Int = 25): List<StorageFileInfo> =
        files.sortedWith(
            compareByDescending<StorageFileInfo> { file -> file.sizeBytes }
                .thenBy { file -> file.name.lowercase(Locale.ROOT) },
        ).take(limit.coerceAtLeast(0))

    /**
     * Grupos de archivos con el mismo tamaño (y al menos dos miembros), que
     * son los únicos que pueden ser duplicados. Se ignoran los muy pequeños.
     */
    fun sizeGroups(
        files: List<StorageFileInfo>,
        minSizeBytes: Long = MIN_DUPLICATE_BYTES,
    ): List<SizeGroup> =
        files.filter { file -> file.sizeBytes >= minSizeBytes }
            .groupBy { file -> file.sizeBytes }
            .filterValues { group -> group.size >= 2 }
            .map { (size, group) -> SizeGroup(size, group) }
            .sortedByDescending { group -> group.sizeBytes }

    /**
     * Agrupa por hash completo los archivos ya Hasheados. Solo cuentan los
     * grupos con dos o más archivos distintos del mismo tamaño.
     */
    fun groupDuplicates(
        entries: List<DuplicateEntry>,
        minSizeBytes: Long = MIN_DUPLICATE_BYTES,
    ): List<DuplicateGroup> =
        entries.filter { entry -> entry.file.sizeBytes >= minSizeBytes }
            .groupBy { entry -> entry.fullHash to entry.file.sizeBytes }
            .mapNotNull { (key, group) ->
                val unique = group.distinctBy { entry -> entry.file.id }.map { entry -> entry.file }
                if (unique.size < 2) {
                    null
                } else {
                    DuplicateGroup(
                        hash = key.first,
                        sizeBytes = key.second,
                        files = unique.sortedBy { file -> file.name.lowercase(Locale.ROOT) },
                    )
                }
            }
            .sortedWith(
                compareByDescending<DuplicateGroup> { group -> group.wastedBytes }
                    .thenByDescending { group -> group.sizeBytes },
            )

    /** Tamaño legible: «820 kB», «12,4 MB» o «1,4 GB». */
    fun formatSize(bytes: Long): String {
        val value = bytes.coerceAtLeast(0L)
        val locale = Locale("es", "ES")
        return when {
            value >= 1_073_741_824L -> String.format(locale, "%.1f GB", value / 1_073_741_824.0)
            value >= 1_048_576L -> String.format(locale, "%.1f MB", value / 1_048_576.0)
            value >= 1_024L -> String.format(locale, "%.0f kB", value / 1_024.0)
            else -> "$value B"
        }
    }

    private fun isDocumentMime(mime: String): Boolean =
        mime.startsWith("text/") ||
            mime == "application/pdf" ||
            mime == "application/rtf" ||
            mime == "application/msword" ||
            mime.startsWith("application/vnd.ms-") ||
            mime.startsWith("application/vnd.openxmlformats-officedocument.") ||
            mime.startsWith("application/vnd.oasis.opendocument.") ||
            mime == "application/epub+zip"
}
