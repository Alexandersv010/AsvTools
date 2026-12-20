package com.alexandersv010.asvtools.feature.nfc.reader

/**
 * Tipo dominante de una etiqueta NFC.
 *
 * El nombre del enum se guarda en Room (`nfc_tags.type`), así que es estable y
 * no depende del idioma; la UI lo traduce con `strings.xml`.
 */
enum class NfcTagKind {
    URI,
    TEXT,
    SMART_POSTER,
    WIFI,
    VCARD,
    MIME,
    EMPTY,
    UNKNOWN,
    NOT_NDEF,
}

/**
 * Un registro NDEF ya interpretado.
 *
 * Cada variante guarda solo los datos que su formato aporta; los campos
 * ausentes son null o listas vacías y la UI los pinta como «—».
 */
sealed interface NfcRecord {

    /** Registro URI (RTD URI), con el prefijo abreviado ya resuelto. */
    data class Uri(
        val uri: String,
        /** Prefijo abreviado del registro (0x01–0x23), o null si no lo usa. */
        val prefix: String?,
    ) : NfcRecord

    /** Registro de texto (RTD Text) con su idioma y codificación. */
    data class Text(
        val text: String,
        val language: String?,
        val isUtf16: Boolean,
    ) : NfcRecord

    /** Smart Poster: un NDEF anidado con título, URL e iconos. */
    data class SmartPoster(
        val title: String?,
        val uri: String?,
        val iconCount: Int,
    ) : NfcRecord

    /** Credenciales WiFi, en formato WSC o en el formato propio de AsvTools. */
    data class Wifi(
        val ssid: String?,
        val networkKey: String?,
        val authentication: String?,
        val encryption: String?,
        /** True si la etiqueta usa el MIME propio de AsvTools. */
        val asvToolsFormat: Boolean,
        /** Solo el formato de AsvTools puede indicar que la red es oculta. */
        val hidden: Boolean = false,
    ) : NfcRecord

    /** Tarjeta de contacto vCard. */
    data class VCard(
        val formattedName: String?,
        val phones: List<String>,
        val emails: List<String>,
        val organization: String?,
        val title: String? = null,
        val website: String? = null,
    ) : NfcRecord

    /** Registro MIME genérico; [text] es null si el contenido es binario. */
    data class Mime(
        val mimeType: String,
        val text: String?,
        val sizeBytes: Int,
    ) : NfcRecord

    /** Registro TNF_EMPTY: ocupa sitio pero no tiene contenido. */
    data object Empty : NfcRecord

    /** Registro que la app no interpreta; se muestra su TNF, tipo y tamaño. */
    data class Unknown(
        val tnf: String,
        val typeName: String,
        val sizeBytes: Int,
        val payloadPreview: String,
    ) : NfcRecord
}

/** Datos de bajo nivel que Android expone sin conectar con la etiqueta. */
data class NfcHardwareInfo(
    /** ATQA en bytes separados por espacios, tal como lo devuelve NfcA. */
    val atqa: String? = null,
    /** SAK en hexadecimal, por ejemplo 0x08. */
    val sak: String? = null,
    /** System Code de NfcF, en bytes separados por espacios. */
    val systemCode: String? = null,
    val familyId: String? = null,
    val familyName: String? = null,
)

/**
 * Resultado completo de leer una etiqueta.
 *
 * [isWritable] es null cuando la etiqueta no tiene NDEF y no se puede saber;
 * [capacityBytes] es 0 en ese mismo caso.
 */
data class NfcTagScan(
    val uid: String,
    val technologies: List<String>,
    val capacityBytes: Int,
    val isWritable: Boolean?,
    val hasNdef: Boolean,
    val records: List<NfcRecord>,
    val kind: NfcTagKind,
    val summary: String,
    val hardware: NfcHardwareInfo = NfcHardwareInfo(),
)

/** Contenido interpretado de un NdefMessage, sin datos de la etiqueta física. */
data class NfcMessageContent(
    val records: List<NfcRecord>,
    val kind: NfcTagKind,
    val summary: String,
)

/** La etiqueta se movió o el NDEF no se pudo leer; la UI pide acercarla otra vez. */
class NfcReadException(message: String, cause: Throwable? = null) : Exception(message, cause)
