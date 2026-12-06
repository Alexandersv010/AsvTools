package com.alexandersv010.asvtools.feature.codes.scanner

import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.barcode.BarcodeScannerOptions

/**
 * Formatos que lee el escáner y sus nombres estables.
 *
 * El nombre estable (QR_CODE, EAN_13…) es el que se guarda en Room y se exporta
 * al CSV, así que no cambia con el idioma. La etiqueta visible es solo para la
 * interfaz.
 */
object BarcodeFormats {

    /** Todos los formatos pedidos: 2D, 1D de comercio y de uso general. */
    val supported: List<Int> = listOf(
        Barcode.FORMAT_QR_CODE,
        Barcode.FORMAT_DATA_MATRIX,
        Barcode.FORMAT_AZTEC,
        Barcode.FORMAT_PDF417,
        Barcode.FORMAT_CODE_39,
        Barcode.FORMAT_CODE_93,
        Barcode.FORMAT_CODE_128,
        Barcode.FORMAT_CODABAR,
        Barcode.FORMAT_ITF,
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E,
    )

    /** Opciones de ML Kit restringidas a [supported]. */
    fun options(): BarcodeScannerOptions =
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                supported[0],
                *supported.drop(1).toIntArray(),
            )
            .build()

    /** Nombre estable del formato, para historial y CSV. */
    fun nameOf(format: Int): String = when (format) {
        Barcode.FORMAT_QR_CODE -> "QR_CODE"
        Barcode.FORMAT_DATA_MATRIX -> "DATA_MATRIX"
        Barcode.FORMAT_AZTEC -> "AZTEC"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_CODE_39 -> "CODE_39"
        Barcode.FORMAT_CODE_93 -> "CODE_93"
        Barcode.FORMAT_CODE_128 -> "CODE_128"
        Barcode.FORMAT_CODABAR -> "CODABAR"
        Barcode.FORMAT_ITF -> "ITF"
        Barcode.FORMAT_EAN_13 -> "EAN_13"
        Barcode.FORMAT_EAN_8 -> "EAN_8"
        Barcode.FORMAT_UPC_A -> "UPC_A"
        Barcode.FORMAT_UPC_E -> "UPC_E"
        else -> "OTHER"
    }

    /** Etiqueta corta del formato para mostrar en pantalla. */
    fun labelOf(name: String): String = when (name) {
        "QR_CODE" -> "QR"
        "DATA_MATRIX" -> "Data Matrix"
        "AZTEC" -> "Aztec"
        "PDF417" -> "PDF417"
        "CODE_39" -> "Code 39"
        "CODE_93" -> "Code 93"
        "CODE_128" -> "Code 128"
        "CODABAR" -> "Codabar"
        "ITF" -> "ITF"
        "EAN_13" -> "EAN-13"
        "EAN_8" -> "EAN-8"
        "UPC_A" -> "UPC-A"
        "UPC_E" -> "UPC-E"
        else -> name
    }
}
