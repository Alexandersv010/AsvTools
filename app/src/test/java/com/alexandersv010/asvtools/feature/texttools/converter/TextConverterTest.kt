package com.alexandersv010.asvtools.feature.texttools.converter

import org.junit.Assert.assertEquals
import org.junit.Test

class TextConverterTest {

    @Test
    fun `mayusculas y minusculas respetan la enie y la dieresis`() {
        assertEquals("HOLA, MUNDO ÑANDÚ ÜBER", TextConverter.uppercase("hola, mundo ñandú über"))
        assertEquals("hola, mundo ñandú über", TextConverter.lowercase("HOLA, MUNDO ÑANDÚ ÜBER"))
        assertEquals("CANCIÓN ÇEDILLA", TextConverter.uppercase("canción çedilla"))
        assertEquals("canción çedilla", TextConverter.lowercase("CANCIÓN ÇEDILLA"))
    }

    @Test
    fun `mayusculas y minusculas no dependen del idioma`() {
        assertEquals("I", TextConverter.uppercase("i"))
        assertEquals("i", TextConverter.lowercase("I"))
    }

    @Test
    fun `tipo titulo pone cada palabra en mayuscula y el resto en minuscula`() {
        assertEquals("Hola Mundo", TextConverter.titleCase("hola MUNDO"))
        assertEquals("Canción De Cuna", TextConverter.titleCase("canción DE cuna"))
        assertEquals("Ñandú Über", TextConverter.titleCase("ÑANDÚ ÜBER"))
        assertEquals("¿Qué Tal?", TextConverter.titleCase("¿QUÉ tal?"))
        assertEquals("  Varios   Espacios  ", TextConverter.titleCase("  varios   ESPACIOS  "))
    }

    @Test
    fun `tipo oracion respeta signos y saltos de linea`() {
        assertEquals(
            "Hola. Mundo! ¿Qué tal? Sí… Fin",
            TextConverter.sentenceCase("HOLA. mundo! ¿QUÉ TAL? SÍ… fin"),
        )
        assertEquals(
            "Primera línea\nSegunda línea",
            TextConverter.sentenceCase("primera LÍNEA\nsegunda LÍNEA"),
        )
        assertEquals(
            "¿Qué pasa? ¡Bien!",
            TextConverter.sentenceCase("¿QUÉ PASA? ¡BIEN!"),
        )
    }

    @Test
    fun `alternar convierte cualquier combinacion previa`() {
        assertEquals("hOlA mUnDo", TextConverter.alternatingCase("hola mundo"))
        assertEquals("hOlA mUnDo", TextConverter.alternatingCase("HOLA MUNDO"))
        assertEquals("vIcEvErSa", TextConverter.alternatingCase("vIcEvErSa"))
        assertEquals("hOlA, mUnDo!", TextConverter.alternatingCase("Hola, mundo!"))
        assertEquals("ñAnDú", TextConverter.alternatingCase("ÑANDÚ"))
    }

    @Test
    fun `invertir respeta emoji y caracteres compuestos`() {
        assertEquals("aloh", TextConverter.reverse("hola"))
        assertEquals("b😀a", TextConverter.reverse("a😀b"))
        assertEquals("!👍🏽😀", TextConverter.reverse("😀👍🏽!"))
        assertEquals("🇫🇷🇪🇸", TextConverter.reverse("🇪🇸🇫🇷"))
        assertEquals("!👨‍👩‍👧‍👦", TextConverter.reverse("👨‍👩‍👧‍👦!"))
        assertEquals("xe\u0301", TextConverter.reverse("e\u0301x"))
    }

    @Test
    fun `espacios extra quita duplicados y recorta extremos`() {
        assertEquals("hola mundo", TextConverter.collapseSpaces("  hola   mundo  "))
        assertEquals("hola\n\nmundo", TextConverter.collapseSpaces("  hola  \n\n  mundo  "))
        assertEquals("a b", TextConverter.collapseSpaces("a\t\tb"))
        assertEquals("", TextConverter.collapseSpaces("   "))
    }

    @Test
    fun `quitar tildes limpia acentos y conserva signos y emoji`() {
        assertEquals("cancion nandu Uber Espana", TextConverter.removeAccents("canción ñandú Über España"))
        assertEquals("¡Hola! ¿Que tal? 😀", TextConverter.removeAccents("¡Hola! ¿Qué tal? 😀"))
        assertEquals("ca", TextConverter.removeAccents("çá"))
    }

    @Test
    fun `texto vacio o solo espacios no falla`() {
        TextConversion.entries.forEach { conversion ->
            assertEquals("", TextConverter.convert("", conversion))
        }
        assertEquals("   ", TextConverter.uppercase("   "))
        assertEquals("   ", TextConverter.lowercase("   "))
        assertEquals("   ", TextConverter.titleCase("   "))
        assertEquals("   ", TextConverter.sentenceCase("   "))
        assertEquals("   ", TextConverter.alternatingCase("   "))
        assertEquals("   ", TextConverter.reverse("   "))
        assertEquals("", TextConverter.collapseSpaces("   "))
        assertEquals("   ", TextConverter.removeAccents("   "))
    }

    @Test
    fun `se pueden encadenar varias conversiones`() {
        val title = TextConverter.convert("canción ÑANDÚ", TextConversion.TITLE_CASE)
        val alternated = TextConverter.convert(title, TextConversion.ALTERNATING_CASE)
        val plain = TextConverter.convert(alternated, TextConversion.REMOVE_ACCENTS)
        assertEquals("Canción Ñandú", title)
        assertEquals("cAnCiÓn ÑaNdÚ", alternated)
        assertEquals("cAnCiOn NaNdU", plain)
    }

    @Test
    fun `las opciones del panel quitan tildes y espacios extra tras convertir`() {
        val upper = TextConverter.convert("  canción   ñandú  ", TextConversion.UPPERCASE)
        assertEquals(
            "CANCION NANDU",
            TextConverter.applyOptions(upper, stripAccents = true, collapseSpaces = true),
        )
        assertEquals(
            "  CANCIÓN   ÑANDÚ  ",
            TextConverter.applyOptions(upper, stripAccents = false, collapseSpaces = false),
        )
        assertEquals(
            "Canción ñandú",
            TextConverter.applyOptions("  Canción   ñandú  ", false, true),
        )
    }

    @Test
    fun `las opciones no rompen texto vacio ni emoji`() {
        assertEquals("", TextConverter.applyOptions("", stripAccents = true, collapseSpaces = true))
        assertEquals(
            "😀 ¡Hola!",
            TextConverter.applyOptions("  😀   ¡Hola!  ", stripAccents = true, collapseSpaces = true),
        )
    }
}
