package com.alexandersv010.asvtools.feature.networkscan

/**
 * Tipo de dispositivo estimado.
 *
 * Se guarda en Room como texto ([storageValue]) para que el esquema no dependa
 * del enum; si mañana se añade un tipo, los datos anteriores siguen siendo
 * válidos.
 */
enum class DeviceType {

    /** Puerta de enlace o router de la red. */
    GATEWAY,

    /** Teléfono o tablet. */
    MOBILE,

    /** Ordenador de sobremesa o portátil. */
    COMPUTER,

    /** Televisor o dispositivo de TV (Roku, Chromecast...). */
    TV,

    /** Impresora. */
    PRINTER,

    /** Dispositivo domótico o IoT. */
    IOT,

    /** No se pudo estimar. */
    UNKNOWN;

    /** Texto que se guarda en la base de datos. */
    val storageValue: String get() = name

    companion object {

        /** Convierte el texto guardado en un tipo, con [UNKNOWN] de respaldo. */
        fun fromStorageValue(value: String?): DeviceType =
            entries.firstOrNull { type -> type.name == value } ?: UNKNOWN
    }
}
