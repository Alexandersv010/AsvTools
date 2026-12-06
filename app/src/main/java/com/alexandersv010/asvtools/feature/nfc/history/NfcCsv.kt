package com.alexandersv010.asvtools.feature.nfc.history

import com.alexandersv010.asvtools.core.export.csvDate
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.feature.nfc.reader.NfcTagFormatter
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagKindOf

/** CSV del historial NFC: una fila por etiqueta guardada. */
internal object NfcCsv {

    val header = listOf(
        "etiqueta_id",
        "fecha",
        "origen",
        "tipo",
        "resumen",
        "uid",
        "tecnologias",
        "capacidad_bytes",
        "escribible",
        "contenido",
    )

    fun rows(tags: List<NfcTagEntity>): List<List<String>> = tags.map { tag ->
        listOf(
            tag.id.toString(),
            csvDate(tag.timestamp),
            if (tag.origin == NfcTagEntity.ORIGIN_WRITE) "escrita" else "leida",
            NfcTagFormatter.kindName(nfcTagKindOf(tag.type)),
            tag.summary,
            tag.uid,
            tag.technologies,
            tag.capacityBytes.toString(),
            when (tag.isWritable) {
                true -> "si"
                false -> "no"
                null -> ""
            },
            tag.content,
        )
    }
}
