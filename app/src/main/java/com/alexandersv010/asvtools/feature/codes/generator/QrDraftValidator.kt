package com.alexandersv010.asvtools.feature.codes.generator

import com.alexandersv010.asvtools.core.content.ContentFormats

/** Validaciones de cada tipo de QR, sin lanzar excepciones ni tocar la UI. */
object QrDraftValidator {

    fun validate(draft: QrDraft): QrValidation? = when (draft.type) {
        QrDraftType.TEXT -> if (draft.text.isBlank()) QrValidation.TEXT_EMPTY else null

        QrDraftType.URL -> {
            val url = ContentFormats.normalizeUrl(draft.url)
            when {
                url.isEmpty() -> QrValidation.URL_EMPTY
                !ContentFormats.isValidUrl(url) -> QrValidation.URL_INVALID
                else -> null
            }
        }

        QrDraftType.WIFI -> {
            val password = draft.wifiPassword
            when {
                draft.wifiSsid.isBlank() -> QrValidation.WIFI_SSID_EMPTY
                draft.wifiSecurity == QrWifiSecurity.OPEN -> null
                password.isEmpty() -> QrValidation.WIFI_PASSWORD_EMPTY
                draft.wifiSecurity == QrWifiSecurity.WPA &&
                    password.length < ContentFormats.WPA_MIN_PASSWORD ->
                    QrValidation.WIFI_PASSWORD_SHORT

                draft.wifiSecurity == QrWifiSecurity.WEP &&
                    password.length < ContentFormats.WEP_MIN_PASSWORD ->
                    QrValidation.WIFI_PASSWORD_SHORT

                else -> null
            }
        }

        QrDraftType.VCARD -> {
            val email = draft.contactEmail.trim()
            val phone = draft.contactPhone.trim()
            when {
                draft.contactName.isBlank() -> QrValidation.VCARD_NAME_EMPTY
                email.isNotEmpty() && !ContentFormats.isValidEmail(email) ->
                    QrValidation.VCARD_EMAIL_INVALID

                phone.isNotEmpty() && !ContentFormats.isValidPhone(phone) ->
                    QrValidation.VCARD_PHONE_INVALID

                else -> null
            }
        }

        QrDraftType.EMAIL -> {
            val email = draft.emailTo.trim()
            when {
                email.isEmpty() -> QrValidation.EMAIL_EMPTY
                !ContentFormats.isValidEmail(email) -> QrValidation.EMAIL_INVALID
                else -> null
            }
        }

        QrDraftType.SMS -> {
            val number = draft.smsNumber.trim()
            when {
                number.isEmpty() -> QrValidation.SMS_NUMBER_EMPTY
                !ContentFormats.isValidPhone(number) -> QrValidation.SMS_NUMBER_INVALID
                else -> null
            }
        }

        QrDraftType.PHONE -> {
            val number = draft.phone.trim()
            when {
                number.isEmpty() -> QrValidation.PHONE_EMPTY
                !ContentFormats.isValidPhone(number) -> QrValidation.PHONE_INVALID
                else -> null
            }
        }

        QrDraftType.LOCATION -> validateLocation(draft)
    }

    private fun validateLocation(draft: QrDraft): QrValidation? {
        val latitude = draft.latitude.trim()
        val longitude = draft.longitude.trim()

        val latitudeValue = latitude.toDoubleOrNull()
        if (latitude.isEmpty()) return QrValidation.LOCATION_LAT_EMPTY
        if (latitudeValue == null || latitudeValue !in -90.0..90.0) {
            return QrValidation.LOCATION_LAT_INVALID
        }

        val longitudeValue = longitude.toDoubleOrNull()
        if (longitude.isEmpty()) return QrValidation.LOCATION_LNG_EMPTY
        if (longitudeValue == null || longitudeValue !in -180.0..180.0) {
            return QrValidation.LOCATION_LNG_INVALID
        }

        return null
    }
}
