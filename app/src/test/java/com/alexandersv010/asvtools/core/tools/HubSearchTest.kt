package com.alexandersv010.asvtools.core.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Búsqueda del hub: mayúsculas, tildes, sección, palabras clave y vacío. */
class HubSearchTest {

    @Test
    fun `normalizar quita tildes y mayusculas`() {
        assertEquals("camara", HubSearch.normalize("  CÁMARA "))
        assertEquals("configuracion", HubSearch.normalize("Configuración"))
        assertEquals("espanol", HubSearch.normalize("Español"))
    }

    @Test
    fun `ignora mayusculas y tildes al buscar por nombre`() {
        val fields = listOf("Cámara", "Imágenes y privacidad", "Escanea códigos QR")
        assertTrue(HubSearch.matches("CAMARA", fields))
        assertTrue(HubSearch.matches("camara", fields))
        assertTrue(HubSearch.matches("imagenes", fields))
    }

    @Test
    fun `encuentra por nombre de seccion aunque no este en el titulo`() {
        val fields = listOf("Escáner de puertos", "Herramientas de Red", "Comprueba puertos")
        assertTrue(HubSearch.matches("red", fields))
        assertTrue(HubSearch.matches("herramientas de red", fields))
    }

    @Test
    fun `encuentra por palabras clave de la descripcion`() {
        val fields = listOf("Test de velocidad", "Red", "Mide la descarga, la subida y el ping")
        assertTrue(HubSearch.matches("descarga", fields))
        assertTrue(HubSearch.matches("ping", fields))
    }

    @Test
    fun `varias palabras deben aparecer todas`() {
        val fields = listOf("Analizador de G-code", "Impresoras 3D", "Tiempo y filamento")
        assertTrue(HubSearch.matches("gcode impresoras", fields))
        assertFalse(HubSearch.matches("gcode camara", fields))
    }

    @Test
    fun `sin coincidencias no devuelve resultado`() {
        val fields = listOf("Brújula", "Brújula y ruta", "Rumbo y precisión")
        assertFalse(HubSearch.matches("zzz", fields))
        assertFalse(HubSearch.matches("", fields))
        assertFalse(HubSearch.matches("   ", fields))
    }

    @Test
    fun `el orden de busqueda pone primero el titulo que empieza por la consulta`() {
        val candidates = listOf(
            SearchCandidate("a", "Calculadora de subred", "Red", "CIDR, máscara, hosts"),
            SearchCandidate("b", "Mi IP", "Red", "IP pública y local"),
            SearchCandidate("c", "Ping", "Red", "Latencia a un host"),
            SearchCandidate("d", "IP de puerta de enlace", "Red", "IP del router"),
        )
        val ranked = HubSearch.rank("ip", candidates)
        assertEquals(listOf("d", "b"), ranked.map { hit -> hit.key })
    }

    @Test
    fun `el orden de busqueda desempata por seccion y descripcion`() {
        val candidates = listOf(
            SearchCandidate("a", "Escáner de puertos", "Red", "Comprueba puertos abiertos"),
            SearchCandidate("b", "Test de velocidad", "Red", "Mide descarga y ping"),
            SearchCandidate("c", "Puertos", "Sistema", "Lista puertos locales"),
        )
        val ranked = HubSearch.rank("puertos", candidates)
        assertEquals(listOf("c", "a"), ranked.map { hit -> hit.key })
    }

    @Test
    fun `el orden de busqueda vacio no devuelve nada y filtra palabras`() {
        val candidates = listOf(
            SearchCandidate("a", "Calculadora de subred", "Red", "CIDR, máscara, hosts"),
            SearchCandidate("b", "Test de velocidad", "Red", "Mide descarga y ping"),
        )
        assertTrue(HubSearch.rank("   ", candidates).isEmpty())
        assertTrue(HubSearch.rank("zzz", candidates).isEmpty())
        assertEquals(listOf("b"), HubSearch.rank("descarga", candidates).map { hit -> hit.key })
    }
}
