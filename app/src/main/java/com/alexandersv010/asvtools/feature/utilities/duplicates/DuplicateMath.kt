package com.alexandersv010.asvtools.feature.utilities.duplicates

import java.util.Locale

/**
 * Lógica pura del buscador de duplicados.
 *
 * Primero agrupa por tamaño: solo los archivos que comparten tamaño con otro
 * pasan a leerse para calcular su SHA-256. Después agrupa por hash y tamaño.
 * La selección nunca puede vaciar un grupo: siempre queda al menos un archivo.
 */
object DuplicateMath {

    /** Archivos del mismo tamaño (al menos dos) que merecen calcular su hash. */
    data class SizeBucket(
        val sizeBytes: Long,
        val files: List<ScannedFile>,
    )

    /** Tamaño mínimo: los archivos vacíos no se consideran duplicados útiles. */
    const val MIN_SIZE_BYTES = 1L

    fun sizeCandidates(files: List<ScannedFile>): List<SizeBucket> =
        files.filter { file -> file.sizeBytes >= MIN_SIZE_BYTES }
            .groupBy { file -> file.sizeBytes }
            .filterValues { group -> group.size >= 2 }
            .map { (size, group) ->
                SizeBucket(
                    sizeBytes = size,
                    files = group.sortedBy { file -> file.name.lowercase(Locale.ROOT) },
                )
            }
            .sortedWith(
                compareByDescending<SizeBucket> { bucket -> bucket.sizeBytes }
                    .thenBy { bucket -> bucket.files.first().name.lowercase(Locale.ROOT) },
            )

    /** Agrupa por hash y tamaño los archivos cuyos hashes ya se calcularon. */
    fun groups(
        files: List<ScannedFile>,
        hashes: Map<String, String>,
    ): List<DuplicateGroup> =
        files.mapNotNull { file ->
            hashes[file.uri]?.let { hash -> file to hash }
        }
            .filter { (file, _) -> file.sizeBytes >= MIN_SIZE_BYTES }
            .groupBy { (file, hash) -> hash to file.sizeBytes }
            .mapNotNull { (key, entries) ->
                val unique = entries.distinctBy { entry -> entry.first.uri }
                    .map { entry -> entry.first }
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
                    .thenByDescending { group -> group.sizeBytes }
                    .thenBy { group -> group.hash },
            )

    /** Cuántos archivos del grupo están marcados para borrar. */
    fun selectedInGroup(group: DuplicateGroup, selected: Set<String>): Int =
        group.files.count { file -> file.uri in selected }

    /**
     * Se puede marcar o desmarcar [uri] si al hacerlo no se borran todas las
     * copias del grupo. Desmarcar siempre se puede; marcar no si es el último
     * archivo que queda sin marcar.
     */
    fun canSelect(group: DuplicateGroup, selected: Set<String>, uri: String): Boolean {
        if (group.files.none { file -> file.uri == uri }) return false
        if (uri in selected) return true
        return selectedInGroup(group, selected) < group.files.size - 1
    }

    /** Marca o desmarca un archivo respetando la regla de conservar uno. */
    fun toggle(group: DuplicateGroup, selected: Set<String>, uri: String): Set<String> {
        if (uri in selected) return selected - uri
        if (!canSelect(group, selected, uri)) return selected
        return selected + uri
    }

    /** Deja marcadas todas las copias del grupo menos la primera. */
    fun keepFirst(group: DuplicateGroup, selected: Set<String>): Set<String> {
        val keep = group.files.first().uri
        val extras = group.files.drop(1).map { file -> file.uri }.toSet()
        val outside = selected.filter { uri -> group.files.none { file -> file.uri == uri } }.toSet()
        return outside + extras - keep
    }

    fun selectedFiles(groups: List<DuplicateGroup>, selected: Set<String>): List<ScannedFile> =
        groups.flatMap { group -> group.files.filter { file -> file.uri in selected } }

    fun selectedCount(groups: List<DuplicateGroup>, selected: Set<String>): Int =
        groups.sumOf { group -> selectedInGroup(group, selected) }

    fun selectedBytes(groups: List<DuplicateGroup>, selected: Set<String>): Long =
        selectedFiles(groups, selected).sumOf { file -> file.sizeBytes }

    /**
     * Archivos que se van a borrar de verdad. Aunque la selección se haya
     * manipulado, de cada grupo se conserva al menos uno.
     */
    fun deleteCandidates(
        groups: List<DuplicateGroup>,
        selected: Set<String>,
    ): List<ScannedFile> = groups.flatMap { group ->
        val chosen = group.files.filter { file -> file.uri in selected }
        if (chosen.size >= group.files.size) chosen.dropLast(1) else chosen
    }

    /** Quita los borrados; los grupos con menos de dos copias desaparecen. */
    fun afterDelete(
        groups: List<DuplicateGroup>,
        deletedUris: Set<String>,
    ): List<DuplicateGroup> = groups.mapNotNull { group ->
        val remaining = group.files.filterNot { file -> file.uri in deletedUris }
        if (remaining.size >= 2) group.copy(files = remaining) else null
    }
}
