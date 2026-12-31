package com.alexandersv010.asvtools.feature.codes.scanner

/** Un código detectado en el escaneo múltiple, con su IMEI si lo parece. */
data class MultiScanEntry(
    val id: Long,
    val format: String,
    val value: String,
    val content: QrContent,
    val imei: ImeiStatus?,
)

/** Resultado de añadir lecturas a la cola. */
data class MultiScanAddResult(
    val entries: List<MultiScanEntry>,
    val nextId: Long,
    val added: Int,
)

/**
 * Reglas puras de la cola del escaneo múltiple.
 *
 * Deduplica por valor (la cámara repite el mismo código en muchos fotogramas)
 * y limita el tamaño para no crecer sin fin. El texto de «Copiar todo» o
 * «Compartir todo» es un valor por línea.
 */
internal object MultiScanQueue {

    const val MAX_ENTRIES = 200

    internal fun add(
        existing: List<MultiScanEntry>,
        incoming: List<ZxingScan>,
        nextId: Long,
        maxEntries: Int = MAX_ENTRIES,
    ): MultiScanAddResult {
        val entries = existing.toMutableList()
        val known = entries.map { entry -> entry.value }.toMutableSet()
        var id = nextId
        var added = 0

        incoming.forEach { scan ->
            if (scan.text.isBlank()) return@forEach
            if (!known.add(scan.text)) return@forEach
            if (entries.size >= maxEntries) return@forEach
            val content = QrContentDetector.detect(scan.text)
            entries += MultiScanEntry(
                id = id++,
                format = scan.format,
                value = scan.text,
                content = content,
                imei = ImeiLuhn.status(scan.text),
            )
            added++
        }

        return MultiScanAddResult(entries = entries, nextId = id, added = added)
    }

    /** Un valor por línea, listo para copiar o compartir. */
    internal fun joinedValues(entries: List<MultiScanEntry>): String =
        entries.joinToString(separator = "\n") { entry -> entry.value }
}
