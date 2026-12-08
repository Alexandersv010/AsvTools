package com.alexandersv010.asvtools.core.content

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bandeja de la imagen compartida con AsvTools desde otra app.
 *
 * `MainActivity` publica aquí la URI de un `ACTION_SEND` de tipo imagen; la
 * navegación la recoge una sola vez y abre «Limpiar metadatos» con esa foto.
 * La URI se consume al navegar para que volver atrás no reabra la pantalla.
 */
object SharedImageInbox {

    private val mutableUri = MutableStateFlow<Uri?>(null)

    /** URI pendiente de abrir, o null si no hay ninguna. */
    val uri: StateFlow<Uri?> = mutableUri.asStateFlow()

    /** Publica la imagen de un intent de compartir; ignora el resto. */
    fun publish(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val shared = IntentCompat.getParcelableExtra(
            intent,
            Intent.EXTRA_STREAM,
            Uri::class.java,
        ) ?: return
        mutableUri.value = shared
    }

    /** Marca la imagen como ya abierta. */
    fun consume() {
        mutableUri.value = null
    }
}
