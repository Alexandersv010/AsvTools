package com.alexandersv010.asvtools.feature.filehash

/** Algoritmos que se calculan a la vez sobre cada archivo. */
enum class HashAlgorithm(val label: String, val jcaName: String) {
    MD5("MD5", "MD5"),
    SHA1("SHA-1", "SHA-1"),
    SHA256("SHA-256", "SHA-256"),
    ;

    companion object {
        val all: List<HashAlgorithm> = entries
    }
}

/** Datos de un archivo elegido, sin abrirlo todavía. */
data class FileFingerprintInfo(
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val mimeType: String?,
)

/** Estado de cada hueco del comparador. */
sealed interface HashSlotStatus {
    data object Empty : HashSlotStatus

    /** Calculando; [progress] va de 0 a 1. */
    data class Working(val progress: Float) : HashSlotStatus

    data class Done(val digests: Map<HashAlgorithm, String>) : HashSlotStatus

    data object Failed : HashSlotStatus
}

/** Un hueco con su archivo y su estado. */
data class HashSlotUi(
    val info: FileFingerprintInfo? = null,
    val status: HashSlotStatus = HashSlotStatus.Empty,
)

/** Resultado de comparar los dos archivos. */
enum class HashComparison {
    /** Los tres hashes coinciden. */
    IDENTICAL,

    /** Al menos un hash (o el tamaño) no coincide. */
    DIFFERENT,

    /** Los tamaños ya difieren: no hace falta hashear. */
    SIZE_DIFFERENT,
}

/** Avisos de la pantalla. */
enum class HashNotice {
    FILE_FAILED,
    HASH_FAILED,
}

/**
 * ¿Coinciden los tres hashes?
 *
 * Se comparan todos, no solo SHA-256: si alguno falta o difiere, los archivos
 * no son la misma copia.
 */
fun digestsMatch(
    first: Map<HashAlgorithm, String>,
    second: Map<HashAlgorithm, String>,
): Boolean = HashAlgorithm.all.all { algorithm ->
    val left = first[algorithm]
    left != null && left == second[algorithm]
}
