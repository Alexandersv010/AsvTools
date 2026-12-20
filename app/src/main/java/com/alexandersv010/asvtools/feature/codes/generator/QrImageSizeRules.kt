package com.alexandersv010.asvtools.feature.codes.generator

import com.alexandersv010.asvtools.core.ui.components.FreeValueRules

/** Tamaño libre en píxeles para las imágenes de códigos. */
object QrImageSizeRules {
    const val MIN_PX = 128
    const val MAX_PX = 4096

    fun parse(raw: String): Int? =
        FreeValueRules.parseInteger(raw, MIN_PX, MAX_PX)

    /** Píxeles efectivos: el valor libre válido o, si no lo hay, el atajo. */
    fun resolve(preset: QrImageSize, customText: String): Int =
        parse(customText) ?: preset.pixels
}
