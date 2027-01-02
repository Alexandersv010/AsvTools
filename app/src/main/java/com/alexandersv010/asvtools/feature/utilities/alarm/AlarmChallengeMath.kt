package com.alexandersv010.asvtools.feature.utilities.alarm

import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.Random

/**
 * Lógica pura de la alarma con reto: validación, generación de códigos,
 * comparación de frase y cálculo de la próxima hora. Sin Android.
 */
object AlarmChallengeMath {

    const val MIN_PHRASE_LENGTH = 20
    const val MAX_LABEL_LENGTH = 60
    const val MAX_CODE_LENGTH = 200
    const val MIN_TIMER_MINUTES = 1
    const val MAX_TIMER_MINUTES = 1_440

    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val CODE_PREFIX = "ASV-ALARMA"
    private val spaces = Regex("\\s+")
    private val clockFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm", Locale.getDefault())

    /** Código aleatorio legible para el QR o el código de barras. */
    fun generateCode(random: Random = SecureRandom()): String {
        val part = buildString(8) {
            repeat(8) { append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)]) }
        }
        return "$CODE_PREFIX-${part.substring(0, 4)}-${part.substring(4)}"
    }

    /** Etiqueta visible: no vacía y con un tope razonable. */
    fun normalizeLabel(label: String): String =
        label.trim().ifBlank { "Alarma" }.take(MAX_LABEL_LENGTH)

    fun codeValid(code: String): Boolean =
        code.trim().isNotEmpty() && code.trim().length <= MAX_CODE_LENGTH

    /** Normaliza espacios y mayúsculas para comparar la frase. */
    fun normalizePhrase(text: String): String =
        text.trim().replace(spaces, " ").lowercase(Locale.ROOT)

    fun phraseValid(phrase: String): Boolean =
        normalizePhrase(phrase).length >= MIN_PHRASE_LENGTH

    fun matchesPhrase(input: String, phrase: String): Boolean {
        val expected = normalizePhrase(phrase)
        return expected.isNotEmpty() && normalizePhrase(input) == expected
    }

    fun matchesCode(scanned: String, code: String): Boolean =
        code.isNotBlank() && scanned.trim() == code.trim()

    /** Comprueba la condición activa: código escaneado o frase escrita. */
    fun matchesChallenge(
        config: AlarmConfig,
        scannedCode: String? = null,
        phraseInput: String? = null,
    ): Boolean = when (config.challengeType) {
        AlarmChallengeType.CODE -> scannedCode?.let { value -> matchesCode(value, config.codeText) } == true
        AlarmChallengeType.PHRASE -> phraseInput?.let { value -> matchesPhrase(value, config.phrase) } == true
    }

    fun hourValid(hour: Int): Boolean = hour in 0..23

    fun minuteValid(minute: Int): Boolean = minute in 0..59

    fun timerValid(minutes: Int): Boolean =
        minutes in MIN_TIMER_MINUTES..MAX_TIMER_MINUTES

    /** Próxima vez que se cumple la hora indicada, siempre después de [nowMillis]. */
    fun nextAlarmAt(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (!hourValid(hour) || !minuteValid(minute)) return null
        val current = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var target = current.toLocalDate()
            .atTime(hour, minute)
            .atZone(zone)
        if (target.toInstant().toEpochMilli() <= nowMillis) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    /** Hora absoluta de un temporizador, o null si los minutos no valen. */
    fun timerAt(nowMillis: Long, minutes: Int): Long? =
        if (timerValid(minutes)) nowMillis + minutes * 60_000L else null

    /** Hora local de una marca, en formato corto día/mes hora:minuto. */
    fun formatClock(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(millis).atZone(zone).format(clockFormatter)

    /** Cuenta atrás corta: «2 h 05 min», «3 min 10 s» o «45 s». */
    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = ((remainingMillis.coerceAtLeast(0L) + 999L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0L -> String.format(Locale.getDefault(), "%d h %02d min", hours, minutes)
            minutes > 0L -> String.format(Locale.getDefault(), "%d min %02d s", minutes, seconds)
            else -> String.format(Locale.getDefault(), "%d s", seconds)
        }
    }

    /** Valida el formulario y devuelve el primer error encontrado. */
    fun validate(config: AlarmConfig): AlarmFormError? = when {
        config.label.isBlank() -> AlarmFormError.INVALID_LABEL
        config.challengeType == AlarmChallengeType.CODE && !codeValid(config.codeText) ->
            AlarmFormError.INVALID_CODE

        config.challengeType == AlarmChallengeType.PHRASE && !phraseValid(config.phrase) ->
            AlarmFormError.INVALID_PHRASE

        config.mode == AlarmMode.ALARM &&
            (!hourValid(config.hour) || !minuteValid(config.minute)) -> AlarmFormError.INVALID_TIME

        config.mode == AlarmMode.TIMER && !timerValid(config.timerMinutes) ->
            AlarmFormError.INVALID_TIMER

        else -> null
    }

    /** Calcula la próxima hora de disparo según el modo elegido. */
    fun nextTriggerAt(
        config: AlarmConfig,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? = when (config.mode) {
        AlarmMode.ALARM -> nextAlarmAt(nowMillis, config.hour, config.minute, zone)
        AlarmMode.TIMER -> timerAt(nowMillis, config.timerMinutes)
    }
}
