package com.alexandersv010.asvtools.core.content

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Archivo compartido con AsvTools desde otra app. */
data class SharedFile(
    val uri: Uri,
    val mimeType: String?,
)

/**
 * Bandeja del archivo compartido con AsvTools desde otra app.
 *
 * `MainActivity` publica aquí la URI de un `ACTION_SEND` de cualquier tipo; la
 * navegación la recoge una sola vez: las imágenes abren «Limpiar metadatos» y
 * el resto abre «Comparar archivos por hash». La URI se consume al navegar para
 * que volver atrás no reabra la pantalla.
 */
object SharedFileInbox {

    private val mutableFile = MutableStateFlow<SharedFile?>(null)

    /** Archivo pendiente de abrir, o null si no hay ninguno. */
    val file: StateFlow<SharedFile?> = mutableFile.asStateFlow()

    /** Publica el archivo de un intent de compartir; ignora el resto. */
    fun publish(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val shared = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_STREAM,
            Uri::class.java,
        ) ?: return
        mutableFile.value = SharedFile(uri = shared, mimeType = intent.type)
    }

    /** Marca el archivo como ya abierto. */
    fun consume() {
        mutableFile.value = null
    }
}
