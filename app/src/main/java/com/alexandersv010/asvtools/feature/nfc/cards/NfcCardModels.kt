package com.alexandersv010.asvtools.feature.nfc.cards

/** Si el NFC del móvil puede leer o usar la familia de tarjetas. */
enum class NfcPhoneSupport {
    YES,
    PARTIAL,
    NO,
}

/**
 * Ficha de una familia de tarjetas NFC/RFID.
 *
 * El contenido está redactado en la app a partir de información pública de los
 * estándares; no se copia de ninguna base de datos externa.
 */
data class NfcCardFamily(
    val id: String,
    val name: String,
    val aliases: List<String>,
    val standard: String,
    val frequency: String,
    val atqa: String,
    val sak: String,
    val phoneSupport: NfcPhoneSupport,
    val phoneReadDetail: String,
    val whatIs: String,
    val risks: String,
    val notes: String,
)
