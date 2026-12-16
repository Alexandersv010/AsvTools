package com.alexandersv010.asvtools.feature.wifi

import androidx.datastore.preferences.core.emptyPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Preferencia de plegado de la red conectada: leer y escribir. */
class WifiPreferencesTest {

    @Test
    fun `sin valor guardado la tarjeta esta desplegada`() {
        val preferences = emptyPreferences()
        assertFalse(WifiPreferences.readConnectedCollapsed(preferences))
    }

    @Test
    fun `la clave tiene el estilo de las existentes`() {
        assertTrue(WifiPreferences.CONNECTED_COLLAPSED.name.startsWith("wifi_"))
        assertTrue(WifiPreferences.CONNECTED_COLLAPSED.name.contains("collapsed"))
    }

    @Test
    fun `escribir plegada y leerla devuelve true`() {
        val preferences = emptyPreferences().toMutablePreferences()
        WifiPreferences.writeConnectedCollapsed(preferences, collapsed = true)
        assertTrue(WifiPreferences.readConnectedCollapsed(preferences))
    }

    @Test
    fun `escribir desplegada y leerla devuelve false`() {
        val preferences = emptyPreferences().toMutablePreferences()
        WifiPreferences.writeConnectedCollapsed(preferences, collapsed = true)
        WifiPreferences.writeConnectedCollapsed(preferences, collapsed = false)
        assertFalse(WifiPreferences.readConnectedCollapsed(preferences))
    }
}
