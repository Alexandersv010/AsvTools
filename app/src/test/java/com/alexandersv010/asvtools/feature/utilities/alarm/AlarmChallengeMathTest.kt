package com.alexandersv010.asvtools.feature.utilities.alarm

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Condiciones, validación y cuentas atrás de la alarma con QR o frase. */
class AlarmChallengeMathTest {

    private val zone = ZoneId.of("Europe/Madrid")

    @Test
    fun `el codigo generado tiene formato legible y no usa letras ambiguas`() {
        val code = AlarmChallengeMath.generateCode(Random(7))
        assertTrue(Regex("^ASV-ALARMA-[A-HJ-NP-Z2-9]{4}-[A-HJ-NP-Z2-9]{4}$").matches(code))
        assertFalse(code.contains("O"))
        assertFalse(code.contains("0"))
        assertFalse(code.contains("I"))
        assertEquals(code, AlarmChallengeMath.generateCode(Random(7)))
        assertFalse(code == AlarmChallengeMath.generateCode(Random(8)))
    }

    @Test
    fun `la etiqueta se normaliza y se limita a sesenta caracteres`() {
        assertEquals("Alarma", AlarmChallengeMath.normalizeLabel("   "))
        assertEquals("Despertar", AlarmChallengeMath.normalizeLabel("  Despertar  "))
        val long = "a".repeat(100)
        assertEquals(60, AlarmChallengeMath.normalizeLabel(long).length)
    }

    @Test
    fun `el codigo debe tener contenido y un tope de longitud`() {
        assertFalse(AlarmChallengeMath.codeValid("   "))
        assertTrue(AlarmChallengeMath.codeValid("ASV-ALARMA-ABCD-EFGH"))
        assertFalse(AlarmChallengeMath.codeValid("x".repeat(201)))
    }

    @Test
    fun `la frase larga exige veinte caracteres normalizados`() {
        assertFalse(AlarmChallengeMath.phraseValid("   "))
        assertFalse(AlarmChallengeMath.phraseValid("1234567890123456789"))
        assertTrue(AlarmChallengeMath.phraseValid("12345678901234567890"))

        assertFalse(AlarmChallengeMath.matchesPhrase("otra frase", "Hola mundo"))
        assertFalse(AlarmChallengeMath.matchesPhrase("", "Hola mundo"))
        assertTrue(AlarmChallengeMath.matchesPhrase("  HOLA   mundo ", "hola mundo"))
    }

    @Test
    fun `el codigo escaneado se compara sin espacios exteriores`() {
        assertTrue(AlarmChallengeMath.matchesCode(" ASV-ALARMA-ABCD-EFGH ", "ASV-ALARMA-ABCD-EFGH"))
        assertFalse(AlarmChallengeMath.matchesCode("ASV-ALARMA-ABCD-EFGI", "ASV-ALARMA-ABCD-EFGH"))
        assertFalse(AlarmChallengeMath.matchesCode("", "ASV-ALARMA-ABCD-EFGH"))
        assertFalse(AlarmChallengeMath.matchesCode("ASV", "   "))
    }

    @Test
    fun `la condicion usa el reto marcado y no el otro`() {
        val codeConfig = AlarmConfig(
            challengeType = AlarmChallengeType.CODE,
            codeText = "ASV-ALARMA-ABCD-EFGH",
            phrase = "frase larga de prueba",
        )
        assertTrue(
            AlarmChallengeMath.matchesChallenge(
                codeConfig,
                scannedCode = "ASV-ALARMA-ABCD-EFGH",
            ),
        )
        assertFalse(
            AlarmChallengeMath.matchesChallenge(
                codeConfig,
                phraseInput = "frase larga de prueba",
            ),
        )

        val phraseConfig = codeConfig.copy(challengeType = AlarmChallengeType.PHRASE)
        assertTrue(
            AlarmChallengeMath.matchesChallenge(
                phraseConfig,
                phraseInput = "  FRASE larga   de prueba ",
            ),
        )
        assertFalse(
            AlarmChallengeMath.matchesChallenge(
                phraseConfig,
                scannedCode = "ASV-ALARMA-ABCD-EFGH",
            ),
        )
    }

    @Test
    fun `la proxima alarma es hoy si aun no paso y manana si ya paso`() {
        val six = ZonedDateTime.of(2027, 1, 2, 6, 0, 0, 0, zone)
            .toInstant().toEpochMilli()
        val eight = ZonedDateTime.of(2027, 1, 2, 8, 0, 0, 0, zone)
            .toInstant().toEpochMilli()
        val expectedToday = ZonedDateTime.of(2027, 1, 2, 7, 30, 0, 0, zone)
            .toInstant().toEpochMilli()
        val expectedTomorrow = ZonedDateTime.of(2027, 1, 3, 7, 30, 0, 0, zone)
            .toInstant().toEpochMilli()

        assertEquals(expectedToday, AlarmChallengeMath.nextAlarmAt(six, 7, 30, zone))
        assertEquals(expectedTomorrow, AlarmChallengeMath.nextAlarmAt(eight, 7, 30, zone))
        assertNull(AlarmChallengeMath.nextAlarmAt(six, 24, 0, zone))
        assertNull(AlarmChallengeMath.nextAlarmAt(six, 7, 60, zone))
    }

    @Test
    fun `el temporizador suma minutos dentro del rango`() {
        val now = 1_000_000L
        assertEquals(now + 10 * 60_000L, AlarmChallengeMath.timerAt(now, 10))
        assertEquals(now + 1_440 * 60_000L, AlarmChallengeMath.timerAt(now, 1_440))
        assertNull(AlarmChallengeMath.timerAt(now, 0))
        assertNull(AlarmChallengeMath.timerAt(now, 1_441))
    }

    @Test
    fun `la cuenta atras usa horas minutos y segundos`() {
        assertEquals("0 s", AlarmChallengeMath.formatCountdown(-5_000L))
        assertEquals("0 s", AlarmChallengeMath.formatCountdown(0L))
        assertEquals("45 s", AlarmChallengeMath.formatCountdown(45_000L))
        assertEquals("1 min 05 s", AlarmChallengeMath.formatCountdown(65_000L))
        assertEquals("1 h 01 min", AlarmChallengeMath.formatCountdown(3_660_000L))
        assertEquals("59 min 59 s", AlarmChallengeMath.formatCountdown(3_599_000L))
    }

    @Test
    fun `la validacion detecta cada campo obligatorio`() {
        val base = AlarmConfig(
            label = "Levantarme",
            mode = AlarmMode.ALARM,
            challengeType = AlarmChallengeType.CODE,
            codeText = "ASV-ALARMA-ABCD-EFGH",
            phrase = "frase larga de sobra",
            hour = 7,
            minute = 0,
            timerMinutes = 10,
        )
        assertNull(AlarmChallengeMath.validate(base))
        assertEquals(AlarmFormError.INVALID_LABEL, AlarmChallengeMath.validate(base.copy(label = " ")))
        assertEquals(AlarmFormError.INVALID_CODE, AlarmChallengeMath.validate(base.copy(codeText = "")))
        assertEquals(
            AlarmFormError.INVALID_PHRASE,
            AlarmChallengeMath.validate(
                base.copy(challengeType = AlarmChallengeType.PHRASE, phrase = "corta"),
            ),
        )
        assertEquals(
            AlarmFormError.INVALID_TIME,
            AlarmChallengeMath.validate(base.copy(hour = 25)),
        )
        assertEquals(
            AlarmFormError.INVALID_TIMER,
            AlarmChallengeMath.validate(base.copy(mode = AlarmMode.TIMER, timerMinutes = 0)),
        )
    }

    @Test
    fun `la hora de disparo depende del modo elegido`() {
        val now = ZonedDateTime.of(2027, 1, 2, 6, 0, 0, 0, zone)
            .toInstant().toEpochMilli()
        val alarm = AlarmConfig(
            mode = AlarmMode.ALARM,
            hour = 7,
            minute = 15,
            codeText = "codigo",
        )
        val timer = alarm.copy(mode = AlarmMode.TIMER, timerMinutes = 25)
        assertEquals(
            ZonedDateTime.of(2027, 1, 2, 7, 15, 0, 0, zone).toInstant().toEpochMilli(),
            AlarmChallengeMath.nextTriggerAt(alarm, now, zone),
        )
        assertEquals(now + 25 * 60_000L, AlarmChallengeMath.nextTriggerAt(timer, now, zone))
        assertNotNull(AlarmChallengeMath.formatClock(now, zone))
    }
}
