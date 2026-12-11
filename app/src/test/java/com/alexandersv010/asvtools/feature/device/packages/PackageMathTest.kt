package com.alexandersv010.asvtools.feature.device.packages

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Filtro de apps y nombre del APK exportado. */
class PackageMathTest {

    private val apps = listOf(
        InstalledApp(
            packageName = "com.whatsapp",
            label = "WhatsApp",
            versionName = "2.24.1",
            apkBytes = 80_000_000,
            isSystem = false,
            permissions = listOf("android.permission.CAMERA"),
        ),
        InstalledApp(
            packageName = "com.android.camera",
            label = "Cámara",
            versionName = "14.0",
            apkBytes = 30_000_000,
            isSystem = true,
            permissions = emptyList(),
        ),
    )

    @Test
    fun `la busqueda encuentra por nombre o por paquete`() {
        assertEquals(1, filterInstalledApps(apps, "whatsapp").size)
        assertEquals(1, filterInstalledApps(apps, "com.android.camera").size)
        assertEquals(2, filterInstalledApps(apps, "").size)
    }

    @Test
    fun `la busqueda de apps ignora acentos`() {
        assertEquals("Cámara", filterInstalledApps(apps, "camara").first().label)
    }

    @Test
    fun `el nombre del APK limpia espacios y signos`() {
        assertEquals(
            "com.example.app-1.0-beta.apk",
            apkExportFileName("com.example.app", "1.0 beta"),
        )
        assertEquals(
            "com.example.app-sin-version.apk",
            apkExportFileName("com.example.app", ""),
        )
    }

    @Test
    fun `el resumen de permisos indica cuantos quedan`() {
        val summary = permissionSummary(
            listOf(
                "android.permission.CAMERA",
                "android.permission.RECORD_AUDIO",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.READ_CONTACTS",
            ),
        )

        assertTrue(summary.contains("Cámara"))
        assertTrue(summary.contains("y 1 más"))
    }

    @Test
    fun `sin permisos se dice claramente`() {
        assertEquals("Sin permisos peligrosos", permissionSummary(emptyList()))
    }

    @Test
    fun `el origen distingue sistema de instalada`() {
        assertEquals("Sistema", appOriginLabel(true))
        assertEquals("Instalada", appOriginLabel(false))
    }
}
