package com.alexandersv010.asvtools.feature.device.packages

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nombres, agrupación y búsqueda de permisos peligrosos. */
class PermissionMathTest {

    @Test
    fun `los permisos conocidos tienen nombre en espanol`() {
        assertEquals("Cámara", permissionLabel("android.permission.CAMERA"))
        assertEquals("Ubicación precisa", permissionLabel("android.permission.ACCESS_FINE_LOCATION"))
        assertEquals("Micrófono", permissionLabel("android.permission.RECORD_AUDIO"))
    }

    @Test
    fun `un permiso desconocido se hace legible`() {
        assertEquals("Foo Bar", permissionLabel("android.permission.FOO_BAR"))
        assertEquals("Read Sms", humanizePermission("android.permission.READ_SMS"))
    }

    @Test
    fun `se agrupa por permiso y se quitan duplicados`() {
        val groups = groupPermissions(
            listOf(
                PermissionUsage("android.permission.CAMERA", listOf("WhatsApp", "Cámara", "WhatsApp")),
                PermissionUsage("android.permission.RECORD_AUDIO", listOf("Grabadora")),
                PermissionUsage("android.permission.READ_SMS", emptyList()),
            ),
        )

        assertEquals(2, groups.size)
        assertEquals("Cámara", groups.first().label)
        assertEquals(listOf("Cámara", "WhatsApp"), groups.first().apps)
    }

    @Test
    fun `el permiso con mas apps va primero`() {
        val groups = groupPermissions(
            listOf(
                PermissionUsage("android.permission.RECORD_AUDIO", listOf("Grabadora")),
                PermissionUsage("android.permission.CAMERA", listOf("WhatsApp", "Cámara")),
            ),
        )

        assertEquals("android.permission.CAMERA", groups.first().permission)
    }

    @Test
    fun `la busqueda ignora acentos en permisos`() {
        val groups = groupPermissions(
            listOf(PermissionUsage("android.permission.CAMERA", listOf("WhatsApp"))),
        )

        assertTrue(filterPermissionGroups(groups, "camara").isNotEmpty())
        assertTrue(filterPermissionGroups(groups, "whatsapp").isNotEmpty())
        assertTrue(filterPermissionGroups(groups, "microfono").isEmpty())
    }

    @Test
    fun `un grupo sin apps no se muestra`() {
        val groups = groupPermissions(
            listOf(PermissionUsage("android.permission.CAMERA", emptyList())),
        )

        assertTrue(groups.isEmpty())
    }
}
