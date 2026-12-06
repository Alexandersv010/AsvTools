package com.alexandersv010.asvtools.feature.codes.scanner

import com.google.zxing.BarcodeFormat

/**
 * Formatos que lee el escáner y sus nombres estables.
 *
 * El nombre estable (QR_CODE, EAN_13…) es el que se guarda en Room y se exporta
 * al CSV, así que no cambia con el idioma. La etiqueta visible es solo para la
 * interfaz. Los nombres coinciden con los que ya había en el historial.
 */
object BarcodeFormats {

    /** Todos los formatos: 2D, 1D de comercio y de uso general. */
    val all: List<BarcodeFormat> = listOf(
        BarcodeFormat.QR_CODE,
        BarcodeFormat.DATA_MATRIX,
        BarcodeFormat.AZTEC,
        BarcodeFormat.PDF_417,
        BarcodeFormat.CODE_39,
        BarcodeFormat.CODE_93,
        BarcodeFormat.CODE_128,
        BarcodeFormat.CODABAR,
        BarcodeFormat.ITF,
        BarcodeFormat.EAN_13,
        BarcodeFormat.EAN_8,
        BarcodeFormat.UPC_A,
        BarcodeFormat.UPC_E,
    )

    /** Modo rápido: solo QR. */
    val qrOnly: List<BarcodeFormat> = listOf(BarcodeFormat.QR_CODE)

    /** Nombre estable del formato, para historial y CSV. */
    fun nameOf(format: BarcodeFormat): String = when (format) {
        BarcodeFormat.QR_CODE -> "QR_CODE"
        BarcodeFormat.DATA_MATRIX -> "DATA_MATRIX"
        BarcodeFormat.AZTEC -> "AZTEC"
        BarcodeFormat.PDF_417 -> "PDF417"
        BarcodeFormat.CODE_39 -> "CODE_39"
        BarcodeFormat.CODE_93 -> "CODE_93"
        BarcodeFormat.CODE_128 -> "CODE_128"
        BarcodeFormat.CODABAR -> "CODABAR"
        BarcodeFormat.ITF -> "ITF"
        BarcodeFormat.EAN_13 -> "EAN_13"
        BarcodeFormat.EAN_8 -> "EAN_8"
        BarcodeFormat.UPC_A -> "UPC_A"
        BarcodeFormat.UPC_E -> "UPC_E"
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
