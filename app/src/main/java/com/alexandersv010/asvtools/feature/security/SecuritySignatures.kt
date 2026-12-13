package com.alexandersv010.asvtools.feature.security

/**
 * Firmas repetidas y nombres parecidos.
 *
 * Dos comprobaciones cortas y explicables:
 * - apps distintas con el mismo certificado: vienen del mismo desarrollador;
 * - nombres muy parecidos con firma distinta: solo se marcan para revisar.
 * Nunca se afirma que haya fraude.
 */

/** Parecido mínimo (en porcentaje) para marcar dos nombres. */
const val SIMILAR_NAME_THRESHOLD = 85

/** Nombre sin acentos, sin espacios y en minúsculas, para comparar. */
fun normalizeAppName(text: String): String =
    securityNormalize(text).filter { character -> character.isLetterOrDigit() }

/** Distancia de edición entre dos textos (Levenshtein). */
fun editDistance(first: String, second: String): Int {
    if (first == second) return 0
    if (first.isEmpty()) return second.length
    if (second.isEmpty()) return first.length

    var previous = IntArray(second.length + 1) { index -> index }
    var current = IntArray(second.length + 1)

    first.forEachIndexed { rowIndex, firstChar ->
        current[0] = rowIndex + 1
        second.forEachIndexed { columnIndex, secondChar ->
            val cost = if (firstChar == secondChar) 0 else 1
            current[columnIndex + 1] = minOf(
                current[columnIndex] + 1,
                previous[columnIndex + 1] + 1,
                previous[columnIndex] + cost,
            )
        }
        val swap = previous
        previous = current
        current = swap
    }
    return previous[second.length]
}

/** Parecido de 0 a 100 entre dos nombres visibles. */
fun nameSimilarity(first: String, second: String): Int {
    val left = normalizeAppName(first)
    val right = normalizeAppName(second)
    if (left.isEmpty() || right.isEmpty()) return 0
    if (left == right) return 100
    val longest = maxOf(left.length, right.length)
    val distance = editDistance(left, right)
    return (((longest - distance) * 100.0) / longest).toInt().coerceIn(0, 100)
}

/** Grupos de dos o más apps con el mismo certificado, de más apps a menos. */
fun repeatedSignatures(apps: List<InstalledAppInfo>): List<SignatureGroup> =
    apps
        .filter { app -> app.signature != null }
        .groupBy { app -> app.signature?.sha256.orEmpty() }
        .mapNotNull { (sha, group) ->
            if (group.size < 2) {
                null
            } else {
                SignatureGroup(
                    sha256 = sha,
                    subject = group.firstNotNullOfOrNull { app -> app.signature?.subject }.orEmpty(),
                    apps = group.sortedBy { app -> app.label.lowercase() },
                )
            }
        }
        .sortedWith(
            compareByDescending<SignatureGroup> { group -> group.apps.size }
                .thenBy { group -> group.subject.lowercase() },
        )

/**
 * Pares con nombre muy parecido y firma distinta.
 *
 * Se compara cada app con las siguientes, sin repetir pares. Si alguna no
 * tiene certificado, el par se descarta: sin firma no se puede comparar.
 */
fun similarNamePairs(
    apps: List<InstalledAppInfo>,
    threshold: Int = SIMILAR_NAME_THRESHOLD,
): List<SimilarPair> {
    val pairs = mutableListOf<SimilarPair>()
    apps.forEachIndexed { index, first ->
        for (next in index + 1 until apps.size) {
            val second = apps[next]
            if (first.packageName == second.packageName) continue
            val firstSha = first.signature?.sha256
            val secondSha = second.signature?.sha256
            if (firstSha == null || secondSha == null) continue
            if (firstSha == secondSha) continue
            val similarity = nameSimilarity(first.label, second.label)
            if (similarity >= threshold) {
                pairs += SimilarPair(first = first, second = second, similarity = similarity)
            }
        }
    }
    return pairs.sortedWith(
        compareByDescending<SimilarPair> { pair -> pair.similarity }
            .thenBy { pair -> pair.first.label.lowercase() },
    )
}
