package com.alexandersv010.asvtools.feature.codes.scanner

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Lee códigos de una imagen de la galería.
 *
 * Crea un cliente temporal de ML Kit y lo cierra al terminar, así no queda un
 * motor abierto cuando la pantalla solo se usa para decodificar una foto. El
 * selector del sistema devuelve la URI: no hace falta permiso de almacenamiento.
 */
internal object BarcodeImageReader {

    suspend fun read(context: Context, uri: Uri): List<Barcode> {
        val scanner = BarcodeScanning.getClient(BarcodeFormats.options())
        return try {
            val image = InputImage.fromFilePath(context, uri)
            suspendCancellableCoroutine { continuation ->
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        if (continuation.isActive) continuation.resume(barcodes)
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }
            }
        } finally {
            scanner.close()
        }
    }
}
