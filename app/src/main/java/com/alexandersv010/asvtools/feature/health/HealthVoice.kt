package com.alexandersv010.asvtools.feature.health

import android.content.Context
import android.speech.tts.TextToSpeech
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Voz del sistema con [TextToSpeech].
 *
 * Habla en español si el móvil lo tiene; si no, usa el idioma por defecto. Si
 * el motor no está listo o falla, el texto se ignora y el pitido sigue.
 */
@Singleton
class HealthVoice @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private var engine: TextToSpeech? = null
    private var ready = false

    init {
        engine = TextToSpeech(context) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                val spanish = Locale("es", "ES")
                val result = engine?.setLanguage(spanish)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine?.setLanguage(Locale.getDefault())
                }
            }
        }
    }

    /** Dice [text] ahora; corta lo que estuviera diciendo. */
    fun speak(text: String) {
        if (!ready || text.isBlank()) return
        runCatching {
            engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        }
    }

    fun stop() {
        runCatching { engine?.stop() }
    }

    fun release() {
        runCatching {
            engine?.stop()
            engine?.shutdown()
        }
        engine = null
        ready = false
    }

    private companion object {
        const val UTTERANCE_ID = "asvtools_health"
    }
}
