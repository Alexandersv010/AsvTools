package com.alexandersv010.asvtools.feature.clients

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de las fechas y el texto de las visitas, sin emulador. */
class ClientVisitMathTest {

    private val madrid = ZoneId.of("Europe/Madrid")
    private val day = LocalDate.of(2026, 12, 14)

    @Test
    fun `el dia del selector pasa al dia real`() {
        val pickerMillis = ClientVisitMath.pickerMillisForDay(day)

        assertEquals(day, ClientVisitMath.pickerToDay(pickerMillis))
    }

    @Test
    fun `la fecha se guarda a mediodia local`() {
        val millis = ClientVisitMath.dayToMillis(day, madrid)

        assertEquals(LocalDate.of(2026, 12, 14), ClientVisitMath.pickerToDay(
            ClientVisitMath.dayToPicker(millis, madrid),
        ))
    }

    @Test
    fun `la etiqueta sale en espanol y en corto`() {
        val millis = ClientVisitMath.dayToMillis(day, madrid)

        assertEquals("14 dic 2026", ClientVisitMath.dayLabel(millis, madrid))
    }

    @Test
    fun `el detalle une trabajo y aparato sin separadores de sobra`() {
        assertEquals("Cambiar el sitio · Chromecast", ClientVisitMath.visitDetail(
            work = "Cambiar el sitio",
            device = "Chromecast",
        ))
        assertEquals("Solo trabajo", ClientVisitMath.visitDetail("Solo trabajo", "  "))
        assertEquals("Solo aparato", ClientVisitMath.visitDetail("", " Solo aparato "))
        assertEquals("", ClientVisitMath.visitDetail("", ""))
    }

    @Test
    fun `una visita sin trabajo no vale`() {
        assertFalse(ClientVisitMath.isValidWork("   "))
        assertTrue(ClientVisitMath.isValidWork("Cambiar el Chromecast"))
    }

    @Test
    fun `el trabajo de una entrega cuenta los pasos`() {
        assertEquals(
            "Entrega de Chromecast (3 de 4 pasos)",
            ClientVisitMath.deliveryWork(completedSteps = 3, totalSteps = 4),
        )
    }
}
