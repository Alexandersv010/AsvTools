package com.alexandersv010.asvtools.feature.printers.spools

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import com.alexandersv010.asvtools.data.local.entity.FilamentSpoolEntity
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial

/**
 * Puente entre las bobinas y el NDEF de Android.
 *
 * Escribe un único registro MIME `application/json` con el JSON de OpenSpool y
 * lee el primer registro que contenga un protocolo `openspool` válido. Reutiliza
 * [OpenSpoolCodec] y el escritor NFC que ya usa la app.
 */
object OpenSpoolNfc {

    fun dataFor(spool: FilamentSpoolEntity): OpenSpoolData {
        val material = FilamentMaterial.fromToken(spool.material) ?: FilamentMaterial.PLA
        val temps = SpoolMath.defaultTemps(material)
        return OpenSpoolData(
            material = spool.material.trim().uppercase().ifEmpty { material.name },
            colorHex = spool.colorHex,
            brand = spool.brand,
            weightGrams = spool.initialGrams,
            diameterMm = spool.diameterMm,
            minTempC = spool.minTempC.takeIf { it > 0 } ?: temps.nozzleMinC,
            maxTempC = spool.maxTempC.takeIf { it > 0 } ?: temps.nozzleMaxC,
            bedMinTempC = temps.bedMinC,
            bedMaxTempC = temps.bedMaxC,
        )
    }

    /** Mensaje NDEF listo para [com.alexandersv010.asvtools.feature.nfc.writer.NfcTagWriter]. */
    fun messageFor(spool: FilamentSpoolEntity): NdefMessage {
        val json = OpenSpoolCodec.encode(dataFor(spool))
        val record = NdefRecord(
            NdefRecord.TNF_MIME_MEDIA,
            OpenSpoolCodec.MIME_TYPE.toByteArray(Charsets.US_ASCII),
            null,
            json.toByteArray(Charsets.UTF_8),
        )
        return NdefMessage(arrayOf(record))
    }

    /** Busca un OpenSpool válido en cualquier registro MIME o de texto. */
    fun read(message: NdefMessage): OpenSpoolData? {
        message.records.forEach { record ->
            val payload = record.payload.decodeToString()
            OpenSpoolCodec.parse(payload)?.let { data -> return data }

            val start = payload.indexOf('{')
            val end = payload.lastIndexOf('}')
            if (start >= 0 && end > start) {
                OpenSpoolCodec.parse(payload.substring(start, end + 1))?.let { data -> return data }
            }
        }
        return null
    }
}
