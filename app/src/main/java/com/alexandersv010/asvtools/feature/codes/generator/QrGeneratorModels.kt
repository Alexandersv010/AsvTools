package com.alexandersv010.asvtools.feature.codes.generator

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R

/** Contenido que sabe generar el generador de QR. */
enum class QrDraftType {
    TEXT,
    URL,
    WIFI,
    VCARD,
    EMAIL,
    SMS,
    PHONE,
    LOCATION,
}

@StringRes
internal fun QrDraftType.labelRes(): Int = when (this) {
    QrDraftType.TEXT -> R.string.codes_generator_type_text
    QrDraftType.URL -> R.string.codes_generator_type_url
    QrDraftType.WIFI -> R.string.codes_generator_type_wifi
    QrDraftType.VCARD -> R.string.codes_generator_type_vcard
    QrDraftType.EMAIL -> R.string.codes_generator_type_email
    QrDraftType.SMS -> R.string.codes_generator_type_sms
    QrDraftType.PHONE -> R.string.codes_generator_type_phone
    QrDraftType.LOCATION -> R.string.codes_generator_type_location
}

/** Seguridad de la red en un QR WiFi (`WIFI:`). */
enum class QrWifiSecurity {
    WPA,
    WEP,
    OPEN,
}

@StringRes
internal fun QrWifiSecurity.labelRes(): Int = when (this) {
    QrWifiSecurity.WPA -> R.string.codes_generator_wifi_wpa
    QrWifiSecurity.WEP -> R.string.codes_generator_wifi_wep
    QrWifiSecurity.OPEN -> R.string.codes_generator_wifi_open
}

/** Corrección de errores de ZXing; M por defecto. */
enum class QrErrorCorrection {
    L,
    M,
    Q,
    H,
}

/** Tamaño del PNG exportado. */
enum class QrImageSize(val pixels: Int) {
    SMALL(512),
    MEDIUM(1024),
    LARGE(2048),
}

/**
 * Todos los campos del formulario en un solo objeto.
 *
 * Igual que en el escritor NFC, cada tipo usa su subconjunto pero se conservan
 * todos para no perder lo escrito al cambiar de tipo.
 */
data class QrDraft(
    val type: QrDraftType = QrDraftType.URL,
    val text: String = "",
    val url: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: QrWifiSecurity = QrWifiSecurity.WPA,
    val wifiHidden: Boolean = false,
    val contactName: String = "",
    val contactTitle: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactCompany: String = "",
    val contactWebsite: String = "",
    val emailTo: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val smsNumber: String = "",
    val smsMessage: String = "",
    val phone: String = "",
    val latitude: String = "",
    val longitude: String = "",
)

/** Error de validación; el campo afectado se marca en la UI. */
enum class QrValidation {
    TEXT_EMPTY,
    URL_EMPTY,
    URL_INVALID,
    WIFI_SSID_EMPTY,
    WIFI_PASSWORD_EMPTY,
    WIFI_PASSWORD_SHORT,
    VCARD_NAME_EMPTY,
    VCARD_EMAIL_INVALID,
    VCARD_PHONE_INVALID,
    EMAIL_EMPTY,
    EMAIL_INVALID,
    SMS_NUMBER_EMPTY,
    SMS_NUMBER_INVALID,
    PHONE_EMPTY,
    PHONE_INVALID,
    LOCATION_LAT_EMPTY,
    LOCATION_LAT_INVALID,
    LOCATION_LNG_EMPTY,
    LOCATION_LNG_INVALID,
}

@StringRes
internal fun QrValidation.messageRes(): Int = when (this) {
    QrValidation.TEXT_EMPTY -> R.string.codes_generator_error_text_empty
    QrValidation.URL_EMPTY -> R.string.codes_generator_error_url_empty
    QrValidation.URL_INVALID -> R.string.codes_generator_error_url_invalid
    QrValidation.WIFI_SSID_EMPTY -> R.string.codes_generator_error_wifi_ssid
    QrValidation.WIFI_PASSWORD_EMPTY -> R.string.codes_generator_error_wifi_password
    QrValidation.WIFI_PASSWORD_SHORT -> R.string.codes_generator_error_wifi_password_short
    QrValidation.VCARD_NAME_EMPTY -> R.string.codes_generator_error_contact_name
    QrValidation.VCARD_EMAIL_INVALID -> R.string.codes_generator_error_contact_email
    QrValidation.VCARD_PHONE_INVALID -> R.string.codes_generator_error_contact_phone
    QrValidation.EMAIL_EMPTY -> R.string.codes_generator_error_email_empty
    QrValidation.EMAIL_INVALID -> R.string.codes_generator_error_email_invalid
    QrValidation.SMS_NUMBER_EMPTY -> R.string.codes_generator_error_sms_number
    QrValidation.SMS_NUMBER_INVALID -> R.string.codes_generator_error_sms_invalid
    QrValidation.PHONE_EMPTY -> R.string.codes_generator_error_phone_empty
    QrValidation.PHONE_INVALID -> R.string.codes_generator_error_phone_invalid
    QrValidation.LOCATION_LAT_EMPTY -> R.string.codes_generator_error_lat_empty
    QrValidation.LOCATION_LAT_INVALID -> R.string.codes_generator_error_lat_invalid
    QrValidation.LOCATION_LNG_EMPTY -> R.string.codes_generator_error_lng_empty
    QrValidation.LOCATION_LNG_INVALID -> R.string.codes_generator_error_lng_invalid
}

/** Aviso efímero tras guardar o compartir. */
enum class QrGeneratorNotice {
    SAVED,
    SAVE_FAILED,
    TOO_LARGE,
    SHARED,
    SHARE_FAILED,
    PERMISSION_DENIED,
}

/** Estado de la pantalla del generador. */
data class QrGeneratorUiState(
    val draft: QrDraft = QrDraft(),
    val errorCorrection: QrErrorCorrection = QrErrorCorrection.M,
    val imageSize: QrImageSize = QrImageSize.MEDIUM,
    val customImageSizeText: String = "",
    val customImageSizePx: Int? = null,
    /** Contenido exacto que se codifica; null mientras no sea válido. */
    val payload: String? = null,
    val label: String = "",
    val validation: QrValidation? = null,
    val notice: QrGeneratorNotice? = null,
    val isSaving: Boolean = false,
    val isSharing: Boolean = false,
    /** URI de la caché lista para compartir; la UI la lanza y la marca usada. */
    val shareUri: android.net.Uri? = null,
    /** true si se abrió desde el historial. */
    val fromHistory: Boolean = false,
) {
    /** Píxeles efectivos: el tamaño libre válido o el atajo elegido. */
    val imageSizePx: Int get() = customImageSizePx ?: imageSize.pixels

    val customImageSizeInvalid: Boolean
        get() = customImageSizeText.isNotBlank() && customImageSizePx == null
}
