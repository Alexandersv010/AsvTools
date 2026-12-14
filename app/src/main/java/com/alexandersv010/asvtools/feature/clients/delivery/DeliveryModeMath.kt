package com.alexandersv010.asvtools.feature.clients.delivery

import java.text.Normalizer
import java.util.Locale

/** Los cuatro pasos del modo entrega, en el orden en que se hacen. */
enum class DeliveryStep {
    NETWORK,
    ACCOUNT,
    CAST,
    TEACH,
}

/** Datos que se piden en el asistente; todos son texto libre. */
data class DeliveryFields(
    val client: String = "",
    val network: String = "",
    val device: String = "",
    val account: String = "",
    val notes: String = "",
)

/**
 * Lógica pura del modo entrega.
 *
 * Cuenta los pasos marcados, propone el siguiente y escribe el resumen que se
 * comparte o se guarda en la ficha. También decide si el resumen cabe en un QR:
 * por encima de la capacidad de la versión 40 con corrección M hay que usar
 * texto. Sin Android: se prueba en JVM.
 */
object DeliveryModeMath {

    /** Bytes que admite un QR de la versión 40 con corrección de errores M. */
    const val QR_MAX_BYTES = 2331

    /** Marcas del resumen: hecho y pendiente. */
    private const val DONE_MARK = "✓"
    private const val PENDING_MARK = "·"

    /** Sin dato escrito, el resumen lo dice en vez de dejar el hueco. */
    private const val NO_DATA = "sin dato"

    val steps: List<DeliveryStep> = DeliveryStep.entries

    /** Título del paso, el mismo en la lista y en el resumen. */
    fun stepText(step: DeliveryStep): String = when (step) {
        DeliveryStep.NETWORK -> "Conectar el Chromecast a la red WiFi"
        DeliveryStep.ACCOUNT -> "Iniciar sesión con la cuenta de Google del cliente"
        DeliveryStep.CAST -> "Comprobar que emite imagen y sonido"
        DeliveryStep.TEACH -> "Enseñar al cliente a usarlo"
    }

    /** Texto del progreso: «2 de 4». */
    fun progressText(done: Set<DeliveryStep>): String = "${done.count()} de ${steps.size}"

    fun isComplete(done: Set<DeliveryStep>): Boolean = steps.all { step -> step in done }

    /** Primer paso sin marcar; null cuando ya están todos. */
    fun nextStep(done: Set<DeliveryStep>): DeliveryStep? =
        steps.firstOrNull { step -> step !in done }

    /** Resumen en texto plano, listo para compartir o guardar. */
    fun summary(
        fields: DeliveryFields,
        done: Set<DeliveryStep>,
        dateLabel: String,
    ): String = buildString {
        appendLine("Entrega de Chromecast")
        appendLine("Cliente: ${valueOrNoData(fields.client)}")
        appendLine("Fecha: $dateLabel")
        appendLine("Red WiFi: ${valueOrNoData(fields.network)}")
        appendLine("Dispositivo: ${valueOrNoData(fields.device)}")
        appendLine("Cuenta de Google: ${valueOrNoData(fields.account)}")
        appendLine("Pasos: ${progressText(done)}")
        steps.forEach { step ->
            val mark = if (step in done) DONE_MARK else PENDING_MARK
            appendLine("$mark ${stepText(step)}")
        }
        append("Notas: ${valueOrNoData(fields.notes)}")
    }

    /** ¿Cabe el texto en un QR de una sola pieza? */
    fun fitsQr(text: String): Boolean = text.toByteArray(Charsets.UTF_8).size <= QR_MAX_BYTES

    /**
     * Nombre comparable para emparejar con una ficha: sin tildes, sin
     * mayúsculas y sin espacios de sobra.
     */
    fun normalizeName(name: String): String = Normalizer
        .normalize(name, Normalizer.Form.NFD)
        .replace(Regex("[\\u0300-\\u036f]"), "")
        .lowercase(Locale.ROOT)
        .trim()

    private fun valueOrNoData(value: String): String =
        value.trim().ifEmpty { NO_DATA }
}
