package com.alexandersv010.asvtools.feature.utilities.alarm

/** Tipo de cuenta atrás de la alarma: hora del día o temporizador. */
enum class AlarmMode { ALARM, TIMER }

/** Condición que hay que cumplir para quitar la alarma. */
enum class AlarmChallengeType { CODE, PHRASE }

/** Formato del código que se enseña para imprimir o guardar. */
enum class AlarmCodeFormat { QR, CODE_128 }

/** Errores de validación del formulario de la alarma. */
enum class AlarmFormError {
    INVALID_LABEL,
    INVALID_CODE,
    INVALID_PHRASE,
    INVALID_TIME,
    INVALID_TIMER,
}

/** Aviso breve tras programar, cancelar o parar la alarma. */
enum class AlarmNotice { SCHEDULED, CANCELLED, STOPPED, CODE_SAVED, CODE_SAVE_ERROR }

/**
 * Configuración completa de la alarma o temporizador.
 *
 * [triggerAtMillis] es la hora absoluta de la próxima alarma cuando
 * [scheduled] está activo. Mientras suena, [ringing] es true y el servicio
 * en primer plano mantiene el sonido y la notificación.
 */
data class AlarmConfig(
    val label: String = "Alarma",
    val mode: AlarmMode = AlarmMode.ALARM,
    val challengeType: AlarmChallengeType = AlarmChallengeType.CODE,
    val codeFormat: AlarmCodeFormat = AlarmCodeFormat.QR,
    val codeText: String = "",
    val phrase: String = "",
    val hour: Int = 7,
    val minute: Int = 0,
    val timerMinutes: Int = 10,
    val triggerAtMillis: Long? = null,
    val scheduled: Boolean = false,
    val ringing: Boolean = false,
) {
    val isActive: Boolean get() = scheduled || ringing
}
