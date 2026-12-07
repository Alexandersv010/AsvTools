package com.alexandersv010.asvtools.feature.bluetooth.beacon

import kotlinx.serialization.Serializable

/** Formatos de beacon que puede anunciar el móvil. */
@Serializable
enum class BeaconType {
    IBEACON,
    EDDYSTONE_UID,
    EDDYSTONE_URL,
}

/**
 * Valores editables del emulador.
 *
 * Los números se guardan como texto para que el formulario pueda conservar
 * valores incompletos mientras se escriben. La validación y la conversión a
 * bytes viven en [BeaconCodec].
 */
@Serializable
data class BeaconDraft(
    val type: BeaconType = BeaconType.IBEACON,
    val uuid: String = "E2C56DB5-DFFB-48D2-B060-D0F5A71096E0",
    val major: String = "1",
    val minor: String = "1",
    val ibeaconTxPower: String = "-59",
    val namespace: String = "E2C56DB5DFFB48D2B060",
    val instance: String = "D0F5A71096E0",
    val eddystoneTxPower: String = "-59",
    val url: String = "https://example.com/",
    val urlTxPower: String = "-59",
)

/** Campo que ha fallado en la validación del formulario. */
enum class BeaconField {
    UUID,
    MAJOR,
    MINOR,
    IBEACON_TX_POWER,
    NAMESPACE,
    INSTANCE,
    EDDYSTONE_TX_POWER,
    URL,
    URL_TX_POWER,
}

/** Motivo legible de un campo inválido. */
enum class BeaconFieldError {
    REQUIRED,
    INVALID_UUID,
    INVALID_NUMBER,
    OUT_OF_RANGE,
    INVALID_HEX,
    INVALID_LENGTH,
    INVALID_URL,
    URL_TOO_LONG,
    URL_NOT_ASCII,
}

data class BeaconValidation(
    val field: BeaconField,
    val error: BeaconFieldError,
)

/** Errores del anunciante o del entorno Bluetooth. */
enum class BeaconError {
    NO_BLUETOOTH,
    BLUETOOTH_OFF,
    NOT_SUPPORTED,
    PERMISSION,
    DATA_TOO_LARGE,
    TOO_MANY_ADVERTISERS,
    ALREADY_STARTED,
    INTERNAL_ERROR,
    FEATURE_UNSUPPORTED,
    START_FAILED,
    UNKNOWN,
}

/** Datos del anuncio que se está emitiendo. */
data class BeaconActive(
    val type: BeaconType,
    val values: String,
    val copyText: String,
    val bytes: Int,
)

data class BeaconUiState(
    val draft: BeaconDraft = BeaconDraft(),
    val validation: BeaconValidation? = null,
    val isStarting: Boolean = false,
    val isAdvertising: Boolean = false,
    val active: BeaconActive? = null,
    val elapsedSeconds: Long = 0L,
    val error: BeaconError? = null,
    val hasBluetooth: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val advertisingSupported: Boolean = true,
)
