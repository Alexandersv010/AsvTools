package com.alexandersv010.asvtools.feature.audio.morse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tabla internacional, conversión de texto y tiempos del morse. */
class MorseMathTest {

    @Test
    fun `la tabla tiene las 26 letras`() {
        ('A'..'Z').forEach { letter ->
            assertTrue("Falta la letra $letter", MORSE_TABLE.containsKey(letter))
        }
        assertEquals(".-", morseFor('A'))
        assertEquals("-...", morseFor('B'))
        assertEquals("...", morseFor('S'))
        assertEquals("---", morseFor('O'))
    }

    @Test
    fun `la tabla tiene los diez números`() {
        ('0'..'9').forEach { digit ->
            assertTrue("Falta el número $digit", MORSE_TABLE.containsKey(digit))
        }
        assertEquals("-----", morseFor('0'))
        assertEquals(".....", morseFor('5'))
    }

    @Test
    fun `la tabla tiene los signos habituales`() {
        listOf('.', ',', '?', '/', '@', '+', '=').forEach { sign ->
            assertTrue("Falta el signo $sign", MORSE_TABLE.containsKey(sign))
        }
        assertEquals(".-.-.-", morseFor('.'))
        assertEquals("..--..", morseFor('?'))
        assertEquals(".--.-.", morseFor('@'))
    }

    @Test
    fun `las minúsculas usan la misma tabla`() {
        assertEquals(".-", morseFor('a'))
        assertEquals("--..", morseFor('z'))
        assertEquals("-...-", morseFor('='))
    }

    @Test
    fun `un carácter sin código devuelve null`() {
        assertNull(morseFor('ñ'))
        assertNull(morseFor('#'))
    }

    @Test
    fun `el texto se separa por letras y palabras`() {
        assertEquals("... --- ...", textToMorse("SOS"))
        assertEquals("... --- ... / ... --- ...", textToMorse("SOS SOS"))
        assertEquals(".- / -...", textToMorse("A B"))
    }

    @Test
    fun `los caracteres sin código se ignoran`() {
        assertEquals(2, morseSymbols("A#B").size)
        assertEquals(".- -...", textToMorse("A#B"))
    }

    @Test
    fun `el punto dura 1200 dividido por la velocidad`() {
        assertEquals(240, dotMillis(5))
        assertEquals(100, dotMillis(12))
        assertEquals(48, dotMillis(25))
    }

    @Test
    fun `la velocidad y el tono se limitan a su rango`() {
        assertEquals(5, clampMorseWpm(0))
        assertEquals(25, clampMorseWpm(99))
        assertEquals(12, clampMorseWpm(12))
        assertEquals(600.0, clampMorseTone(100.0), 0.0)
        assertEquals(800.0, clampMorseTone(2_000.0), 0.0)
        assertEquals(700.0, clampMorseTone(Double.NaN), 0.0)
    }

    @Test
    fun `el SOS tiene nueve señales encendidas`() {
        val steps = sosSteps(12)
        assertEquals(9, steps.count { step -> step.on })
    }

    @Test
    fun `las pausas son de uno, tres y siete puntos`() {
        val steps = morseSteps("SO T", 12)
        val gaps = steps.filter { step -> !step.on }.map { step -> step.millis }

        assertTrue(gaps.contains(100))
        assertTrue(gaps.contains(300))
        assertTrue(gaps.contains(700))
    }

    @Test
    fun `la duración del SOS sale de sus puntos y rayas`() {
        assertEquals(2_700, morseDurationMillis(sosSteps(12)))
    }

    @Test
    fun `un texto vacío no genera pasos`() {
        assertEquals(0, morseSteps("", 12).size)
        assertEquals(0, morseSteps("   ", 12).size)
        assertEquals(0, textToMorse("").length)
    }

    @Test
    fun `el texto morse muestra el código en mayúsculas`() {
        assertEquals(".- -...", textToMorse("ab"))
        assertEquals(2, morseSymbols("ab").size)
    }

    @Test
    fun `las palabras empiezan con su propia marca`() {
        val symbols = morseSymbols("A B C")

        assertEquals(3, symbols.size)
        assertEquals(false, symbols[0].startsWord)
        assertEquals(true, symbols[1].startsWord)
        assertEquals(true, symbols[2].startsWord)
    }
}
