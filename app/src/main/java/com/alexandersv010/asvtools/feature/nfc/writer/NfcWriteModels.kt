package com.alexandersv010.asvtools.feature.nfc.writer

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.nfc.reader.NfcRecord
import com.alexandersv010.asvtools.feature.nfc.reader.NfcTagKind
import kotlinx.serialization.Serializable

/** Contenido que el escritor sabe grabar. */
enum class NfcWriteType {
    URL,
    WIFI,
    VCARD,
    TEXT,
    APP,
}

@StringRes
internal fun NfcWriteType.labelRes(): Int = when (this) {
    NfcWriteType.URL -> R.string.nfc_write_type_url
    NfcWriteType.WIFI -> R.string.nfc_write_type_wifi
    NfcWriteType.VCARD -> R.string.nfc_write_type_vcard
    NfcWriteType.TEXT -> R.string.nfc_write_type_text
    NfcWriteType.APP -> R.string.nfc_write_type_app
}

@StringRes
internal fun NfcWriteType.descriptionRes(): Int = when (this) {
    NfcWriteType.URL -> R.string.nfc_write_type_url_description
    NfcWriteType.WIFI -> R.string.nfc_write_type_wifi_description
    NfcWriteType.VCARD -> R.string.nfc_write_type_vcard_description
    NfcWriteType.TEXT -> R.string.nfc_write_type_text_description
    NfcWriteType.APP -> R.string.nfc_write_type_app_description
}

/** Seguridad de la red WiFi que se graba en la credencial WSC. */
enum class WifiSecurity {
    WPA,
    WPA2,
    WPA3,
    OPEN,
}

@StringRes
internal fun WifiSecurity.labelRes(): Int = when (this) {
    WifiSecurity.WPA -> R.string.nfc_write_security_wpa
    WifiSecurity.WPA2 -> R.string.nfc_write_security_wpa2
    WifiSecurity.WPA3 -> R.string.nfc_write_security_wpa3
    WifiSecurity.OPEN -> R.string.nfc_write_security_open
}

/**
 * Todos los campos del formulario en un solo objeto.
 *
 * Cada tipo usa su subconjunto; mantener los campos juntos evita perder lo
 * escrito al cambiar de tipo y deja el formulario como una copia inmutable.
 */
@Serializable
data class NfcWriteDraft(
    val type: NfcWriteType = NfcWriteType.URL,
    val url: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: WifiSecurity = WifiSecurity.WPA2,
    val wifiHidden: Boolean = false,
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactCompany: String = "",
    val contactWebsite: String = "",
    val text: String = "",
)

/** Error de validación antes de escribir; el campo afectado se marca en la UI. */
enum class NfcWriteValidation {
    URL_EMPTY,
    URL_INVALID,
    WIFI_SSID_EMPTY,
    WIFI_PASSWORD_EMPTY,
    WIFI_PASSWORD_SHORT,
    VCARD_NAME_EMPTY,
    VCARD_EMAIL_INVALID,
    TEXT_EMPTY,
    INVALID_CONTENT,
}

@StringRes
internal fun NfcWriteValidation.messageRes(): Int = when (this) {
    NfcWriteValidation.URL_EMPTY -> R.string.nfc_write_url_required
    NfcWriteValidation.URL_INVALID -> R.string.nfc_write_url_invalid
    NfcWriteValidation.WIFI_SSID_EMPTY -> R.string.nfc_write_wifi_ssid_required
    NfcWriteValidation.WIFI_PASSWORD_EMPTY -> R.string.nfc_write_wifi_password_required
    NfcWriteValidation.WIFI_PASSWORD_SHORT -> R.string.nfc_write_wifi_password_short
    NfcWriteValidation.VCARD_NAME_EMPTY -> R.string.nfc_write_vcard_name_required
    NfcWriteValidation.VCARD_EMAIL_INVALID -> R.string.nfc_write_vcard_email_invalid
    NfcWriteValidation.TEXT_EMPTY -> R.string.nfc_write_text_required
    NfcWriteValidation.INVALID_CONTENT -> R.string.nfc_write_invalid_content
}

/**
 * Previsualización del NDEF ya construido.
 *
 * Sale del parser del lector: [kind], [summary] y [records] son exactamente lo
 * que verá otra app al leer la etiqueta, así que no hay dos interpretaciones.
 */
data class NfcWritePreview(
    val kind: NfcTagKind,
    val summary: String,
    val sizeBytes: Int,
    val records: List<NfcRecord>,
)

/** Resultado de una escritura correcta. */
data class NfcWriteSuccess(
    val uid: String,
    val bytesWritten: Int,
    val capacityBytes: Int,
    val technologies: List<String>,
    val locked: Boolean,
    val historySaved: Boolean,
)

/** Fase de la pantalla del escritor. */
enum class NfcWritePhase {
    FORM,
    WAITING,
    WRITING,
    SUCCESS,
    ERROR,
}

/** Estado completo del escritor. */
data class NfcWriterUiState(
    val draft: NfcWriteDraft = NfcWriteDraft(),
    /** Bloqueo como solo lectura; apagado por defecto. */
    val lockAfterWrite: Boolean = false,
    val preview: NfcWritePreview? = null,
    val validation: NfcWriteValidation? = null,
    val phase: NfcWritePhase = NfcWritePhase.FORM,
    val failure: NfcWriteOutcome? = null,
    val result: NfcWriteSuccess? = null,
    /** Segunda confirmación pendiente para bloquear la etiqueta. */
    val showLockConfirmation: Boolean = false,
    val lockError: Boolean = false,
)
