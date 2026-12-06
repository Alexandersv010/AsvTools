package com.alexandersv010.asvtools.feature.nfc.writer

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Canal entre el `PendingIntent` de la actividad y el ViewModel del escritor.
 *
 * El foreground dispatch del NFC entrega la etiqueta en `MainActivity`; como la
 * app tiene una sola actividad y la pantalla del escritor es un destino de
 * Compose, este flujo comparte el `Tag` sin tocar la navegación. Sin replay:
 * una etiqueta que llega sin una escritura en curso se descarta.
 */
object NfcWriteDispatcher {

    private val mutableTags = MutableSharedFlow<Tag>(extraBufferCapacity = 1)
    val tags: SharedFlow<Tag> = mutableTags.asSharedFlow()

    fun publish(intent: Intent) {
        val tag = IntentCompat.getParcelableExtra(intent, NfcAdapter.EXTRA_TAG, Tag::class.java)
            ?: return
        mutableTags.tryEmit(tag)
    }
}
