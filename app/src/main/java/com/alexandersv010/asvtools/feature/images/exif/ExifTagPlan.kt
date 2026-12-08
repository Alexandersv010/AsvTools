package com.alexandersv010.asvtools.feature.images.exif

/** Grupos de metadatos que la pantalla puede quitar. */
enum class ExifField {
    /** Coordenadas, altitud, rumbo y hora GPS. */
    LOCATION,

    /** Fecha y hora de captura y de digitalización. */
    DATE_TIME,

    /** Fabricante, modelo, lente y número de serie. */
    DEVICE,

    /** Software, autor, copyright y descripciones. */
    SOFTWARE,
}

/**
 * Qué etiquetas EXIF se borran y cuáles se conservan.
 *
 * Los nombres son los literales que entiende `androidx.exifinterface`; se
 * escriben aquí (y no como constantes de la librería) para que este plan sea
 * Kotlin puro y se pueda probar en la JVM.
 */
object ExifTagPlan {

    /** Etiquetas de ubicación. */
    val location: List<String> = listOf(
        "GPSLatitude",
        "GPSLatitudeRef",
        "GPSLongitude",
        "GPSLongitudeRef",
        "GPSAltitude",
        "GPSAltitudeRef",
        "GPSTimeStamp",
        "GPSDateStamp",
        "GPSProcessingMethod",
        "GPSVersionID",
        "GPSMapDatum",
        "GPSSpeed",
        "GPSSpeedRef",
        "GPSTrack",
        "GPSTrackRef",
        "GPSImgDirection",
        "GPSImgDirectionRef",
        "GPSDOP",
        "GPSStatus",
        "GPSMeasureMode",
        "GPSAreaInformation",
        "GPSDestBearing",
        "GPSDestBearingRef",
    )

    /** Etiquetas de fecha y hora. */
    val dateTime: List<String> = listOf(
        "DateTime",
        "DateTimeOriginal",
        "DateTimeDigitized",
        "OffsetTime",
        "OffsetTimeOriginal",
        "OffsetTimeDigitized",
        "SubSecTime",
        "SubSecTimeOriginal",
        "SubSecTimeDigitized",
    )

    /** Etiquetas de cámara y dispositivo. */
    val device: List<String> = listOf(
        "Make",
        "Model",
        "DeviceSettingDescription",
        "CameraOwnerName",
        "BodySerialNumber",
        "LensMake",
        "LensModel",
        "LensSerialNumber",
        "LensSpecification",
    )

    /** Etiquetas de software y autoría. */
    val software: List<String> = listOf(
        "Software",
        "Artist",
        "Copyright",
        "ImageDescription",
        "UserComment",
        "XPTitle",
        "XPComment",
        "XPAuthor",
        "XPKeywords",
        "XPSubject",
    )

    /**
     * Etiquetas técnicas que se conservan siempre: exposición, apertura, color
     * y resolución no dicen nada de la persona ni del lugar.
     */
    val technical: List<String> = listOf(
        "ExposureTime",
        "FNumber",
        "ExposureProgram",
        "SpectralSensitivity",
        "ISOSpeedRatings",
        "PhotographicSensitivity",
        "SensitivityType",
        "RecommendedExposureIndex",
        "ExifVersion",
        "ShutterSpeedValue",
        "ApertureValue",
        "BrightnessValue",
        "ExposureBiasValue",
        "MaxApertureValue",
        "SubjectDistance",
        "MeteringMode",
        "LightSource",
        "Flash",
        "FocalLength",
        "FocalLengthIn35mmFilm",
        "WhiteBalance",
        "DigitalZoomRatio",
        "SceneCaptureType",
        "SceneType",
        "Contrast",
        "Saturation",
        "Sharpness",
        "SubjectDistanceRange",
        "ImageUniqueID",
        "ColorSpace",
        "PixelXDimension",
        "PixelYDimension",
        "XResolution",
        "YResolution",
        "ResolutionUnit",
        "FlashpixVersion",
        "ExposureMode",
        "GainControl",
        "SubjectArea",
        "FocalPlaneXResolution",
        "FocalPlaneYResolution",
        "FocalPlaneResolutionUnit",
        "SensingMethod",
        "FileSource",
        "CustomRendered",
        "ReferenceBlackWhite",
        "YCbCrPositioning",
    )

    /**
     * Todas las etiquetas que se pueden copiar a una copia.
     *
     * La orientación queda fuera a propósito: los píxeles se guardan ya
     * girados y la copia siempre declara orientación normal.
     */
    val preservableTags: List<String> =
        (location + dateTime + device + software + technical).distinct()

    /** Etiquetas del grupo indicado. */
    fun tagsFor(field: ExifField): List<String> = when (field) {
        ExifField.LOCATION -> location
        ExifField.DATE_TIME -> dateTime
        ExifField.DEVICE -> device
        ExifField.SOFTWARE -> software
    }

    /**
     * Etiquetas que hay que borrar.
     *
     * Con «quitar todo el EXIF» se borran todos los grupos, incluidos los
     * técnicos; en ese caso la copia se vuelve a codificar sin bloque EXIF.
     */
    fun removedTags(fields: Set<ExifField>, removeAll: Boolean): Set<String> {
        if (removeAll) {
            return (location + dateTime + device + software + technical).toSet()
        }
        return fields.flatMap { field -> tagsFor(field) }.toSet()
    }

    /**
     * Etiquetas que se copian a la copia limpia.
     *
     * La orientación nunca se copia: los píxeles se escriben ya girados y la
     * copia queda con orientación normal.
     */
    fun copiedTags(fields: Set<ExifField>, removeAll: Boolean): List<String> {
        if (removeAll) return emptyList()
        val removed = removedTags(fields, removeAll = false)
        val keptGroups = ExifField.entries.flatMap { field ->
            if (field in fields) emptyList() else tagsFor(field)
        }
        return (keptGroups + technical).filter { tag -> tag !in removed }.distinct()
    }
}
