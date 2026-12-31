package com.alexandersv010.asvtools.feature.utilities.duplicates

/** Un archivo encontrado con el selector de carpetas. */
data class ScannedFile(
    /** URI de documento dentro del árbol elegido; sirve para leer y borrar. */
    val uri: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    /** Ruta relativa con la carpeta elegida al principio. */
    val path: String,
)

/** Copias idénticas de un mismo archivo, ya confirmadas por SHA-256. */
data class DuplicateGroup(
    val hash: String,
    val sizeBytes: Long,
    val files: List<ScannedFile>,
) {
    val key: String get() = "$hash:$sizeBytes"
    val copyCount: Int get() = files.size

    /** Bytes que se recuperan si solo se conserva una copia. */
    val wastedBytes: Long get() = sizeBytes * (files.size - 1).coerceAtLeast(0)
}

/** Fase de la búsqueda para la barra de progreso. */
enum class DuplicateScanPhase {
    ENUMERATING,
    HASHING,
}

/** Avance de la búsqueda: fase y contadores. */
data class DuplicateScanProgress(
    val phase: DuplicateScanPhase,
    val done: Int,
    val total: Int,
)

/** Resultado de una búsqueda completa. */
data class DuplicateScanOutcome(
    val filesScanned: Int,
    val hashedCandidates: Int,
    val groups: List<DuplicateGroup>,
    val truncated: Boolean,
)

/** Archivo que no se pudo borrar; el resto de la lista sigue igual. */
data class DeleteFailure(val file: ScannedFile)

/** Resultado del borrado: los que salieron y los que fallaron. */
data class DeleteOutcome(
    val deleted: List<ScannedFile>,
    val failed: List<DeleteFailure>,
)
