package com.alexandersv010.asvtools.feature.nfc.reader

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Convierte el tipo guardado en Room a su enum; lo desconocido cae en UNKNOWN. */
internal fun nfcTagKindOf(name: String): NfcTagKind =
    NfcTagKind.entries.firstOrNull { kind -> kind.name == name } ?: NfcTagKind.UNKNOWN

@StringRes
internal fun NfcTagKind.labelRes(): Int = when (this) {
    NfcTagKind.URI -> R.string.nfc_kind_uri
    NfcTagKind.TEXT -> R.string.nfc_kind_text
    NfcTagKind.SMART_POSTER -> R.string.nfc_kind_smart_poster
    NfcTagKind.WIFI -> R.string.nfc_kind_wifi
    NfcTagKind.VCARD -> R.string.nfc_kind_vcard
    NfcTagKind.MIME -> R.string.nfc_kind_mime
    NfcTagKind.EMPTY -> R.string.nfc_kind_empty
    NfcTagKind.UNKNOWN -> R.string.nfc_kind_unknown
    NfcTagKind.NOT_NDEF -> R.string.nfc_kind_not_ndef
}

@StringRes
internal fun NfcRecord.typeLabelRes(): Int = when (this) {
    is NfcRecord.Uri -> R.string.nfc_record_uri
    is NfcRecord.Text -> R.string.nfc_record_text
    is NfcRecord.SmartPoster -> R.string.nfc_record_smart_poster
    is NfcRecord.Wifi -> R.string.nfc_record_wifi
    is NfcRecord.VCard -> R.string.nfc_record_vcard
    is NfcRecord.Mime -> R.string.nfc_record_mime
    NfcRecord.Empty -> R.string.nfc_record_empty
    is NfcRecord.Unknown -> R.string.nfc_record_unknown
}

/**
 * Nombre visible de una etiqueta guardada: su resumen o, si no tiene, el tipo.
 * Lo usan el historial y el hub.
 */
@Composable
internal fun nfcTagLabel(type: String, summary: String): String =
    summary.ifBlank { stringResource(id = nfcTagKindOf(type).labelRes()) }

/** Fecha y hora de una lectura, en el formato corto del historial. */
internal fun formatNfcTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))

/**
 * Serializa una lectura a texto legible.
 *
 * Ese texto es lo que se guarda en `nfc_tags.content`, lo que se comparte y lo
 * que se copia al portapapeles: una sola representación, sin formatos ocultos.
 * Los nombres de formato van en español porque la app es solo en español, igual
 * que las cabeceras de los CSV existentes.
 */
internal object NfcTagFormatter {

    fun describe(scan: NfcTagScan): String = buildString {
        appendLine("UID: ${scan.uid.ifBlank { "—" }}")
        appendLine("Tecnologías: ${scan.technologies.joinToString(", ").ifBlank { "—" }}")
        scan.hardware.atqa?.let { appendLine("ATQA: $it") }
        scan.hardware.sak?.let { appendLine("SAK: $it") }
        scan.hardware.systemCode?.let { appendLine("System Code: $it") }
        scan.hardware.familyName?.let { appendLine("Familia probable: $it") }

        if (scan.hasNdef) {
            appendLine("Capacidad: ${scan.capacityBytes} bytes")
            appendLine(
                "Escritura: " + when (scan.isWritable) {
                    true -> "escribible"
                    false -> "solo lectura"
                    null -> "—"
                },
            )
        } else {
            appendLine("NDEF: la etiqueta no tiene NDEF")
        }

        appendLine("Registros: ${scan.records.size}")

        if (scan.records.isNotEmpty()) {
            appendLine()
            append(describeRecords(scan.records))
        }
    }

    /**
     * Serializa solo los registros.
     *
     * Lo usa el escritor para guardar en el historial lo que acaba de grabar,
     * con el mismo formato que el contenido de una lectura.
     */
    fun describeRecords(records: List<NfcRecord>): String = buildString {
        records.forEachIndexed { index, record ->
            appendLine("${index + 1}) ${recordName(record)}")
            describeRecord(record).lineSequence()
                .filter { line -> line.isNotBlank() }
                .forEach { line -> appendLine("   $line") }
            if (index != records.lastIndex) appendLine()
        }
    }

    fun kindName(kind: NfcTagKind): String = when (kind) {
        NfcTagKind.URI -> "URL"
        NfcTagKind.TEXT -> "Texto"
        NfcTagKind.SMART_POSTER -> "Smart Poster"
        NfcTagKind.WIFI -> "WiFi"
        NfcTagKind.VCARD -> "vCard"
        NfcTagKind.MIME -> "MIME"
        NfcTagKind.EMPTY -> "Etiqueta vacía"
        NfcTagKind.UNKNOWN -> "Desconocida"
        NfcTagKind.NOT_NDEF -> "Sin NDEF"
    }

    private fun recordName(record: NfcRecord): String = when (record) {
        is NfcRecord.Uri -> "URL"
        is NfcRecord.Text -> "Texto"
        is NfcRecord.SmartPoster -> "Smart Poster"
        is NfcRecord.Wifi -> "WiFi"
        is NfcRecord.VCard -> "vCard"
        is NfcRecord.Mime -> "MIME (${record.mimeType})"
        NfcRecord.Empty -> "Registro vacío"
        is NfcRecord.Unknown -> "Registro desconocido"
    }

    private fun describeRecord(record: NfcRecord): String = when (record) {
        is NfcRecord.Uri -> record.uri

        is NfcRecord.Text -> buildString {
            appendLine("Idioma: ${record.language ?: "no indicado"}")
            appendLine("Codificación: ${if (record.isUtf16) "UTF-16" else "UTF-8"}")
            append(record.text)
        }

        is NfcRecord.SmartPoster -> buildString {
            appendLine("Título: ${record.title ?: "—"}")
            appendLine("URL: ${record.uri ?: "—"}")
            append("Iconos: ${record.iconCount}")
        }

        is NfcRecord.Wifi -> buildString {
            appendLine("SSID: ${record.ssid ?: "—"}")
            appendLine("Clave: ${record.networkKey ?: "—"}")
            appendLine("Autenticación: ${record.authentication ?: "—"}")
            appendLine("Cifrado: ${record.encryption ?: "—"}")
            if (record.asvToolsFormat) {
                appendLine("Formato: AsvTools")
                append("Red oculta: ${if (record.hidden) "sí" else "no"}")
            }
        }

        is NfcRecord.VCard -> buildString {
            appendLine("Nombre: ${record.formattedName ?: "—"}")
            record.title?.let { appendLine("Puesto: $it") }
            appendLine("Teléfonos: ${record.phones.joinToString(", ").ifBlank { "—" }}")
            appendLine("Correos: ${record.emails.joinToString(", ").ifBlank { "—" }}")
            appendLine("Organización: ${record.organization ?: "—"}")
            append("Web: ${record.website ?: "—"}")
        }

        is NfcRecord.Mime -> buildString {
            appendLine("Tipo MIME: ${record.mimeType}")
            appendLine("Tamaño: ${record.sizeBytes} bytes")
            append(record.text ?: "Contenido binario")
        }

        NfcRecord.Empty -> "Sin contenido"

        is NfcRecord.Unknown -> buildString {
            appendLine("TNF: ${record.tnf}")
            appendLine("Tipo: ${record.typeName}")
            appendLine("Tamaño: ${record.sizeBytes} bytes")
            append("Contenido (hex): ${record.payloadPreview.ifBlank { "—" }}")
        }
    }
}
