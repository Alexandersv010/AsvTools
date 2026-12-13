package com.alexandersv010.asvtools.feature.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de riesgo de la auditoría, sin Android. */
class SecurityRiskTest {

    private fun app(
        packageName: String = "com.test.app",
        label: String = "App",
        signals: AppSignals = AppSignals(targetSdk = 34),
        signature: AppSignature? = null,
        permissions: List<AppPermission> = emptyList(),
    ): InstalledAppInfo = InstalledAppInfo(
        packageName = packageName,
        label = label,
        versionName = "1.0",
        installer = if (signals.sideloaded) null else "com.android.vending",
        sideloaded = signals.sideloaded,
        isSystem = false,
        apkBytes = 1_000L,
        targetSdk = signals.targetSdk,
        minSdk = 26,
        installedAt = 0L,
        updatedAt = 0L,
        signature = signature,
        signals = signals,
        permissions = permissions,
    )

    @Test
    fun `one signal gives its own points`() {
        assertEquals(25, appRisk(AppSignals(accessibility = true)).score)
        assertEquals(25, appRisk(AppSignals(deviceAdmin = true)).score)
        assertEquals(20, appRisk(AppSignals(overlay = true)).score)
        assertEquals(15, appRisk(AppSignals(installPackages = true)).score)
        assertEquals(15, appRisk(AppSignals(smsOrCalls = true)).score)
        assertEquals(15, appRisk(AppSignals(backgroundLocation = true)).score)
        assertEquals(10, appRisk(AppSignals(backgroundCameraMic = true)).score)
        assertEquals(10, appRisk(AppSignals(sideloaded = true)).score)
        assertEquals(5, appRisk(AppSignals(targetSdk = 28)).score)
    }

    @Test
    fun `a clean app has no risk`() {
        val risk = appRisk(AppSignals(targetSdk = 34))
        assertEquals(0, risk.score)
        assertEquals(RiskLevel.LOW, risk.level)
        assertTrue(risk.reasons.isEmpty())
        assertNull(risk.mainReason)
    }

    @Test
    fun `signals add up and stop at one hundred`() {
        val risk = appRisk(
            AppSignals(
                accessibility = true,
                deviceAdmin = true,
                overlay = true,
                installPackages = true,
                smsOrCalls = true,
                backgroundLocation = true,
                backgroundCameraMic = true,
                sideloaded = true,
                targetSdk = 26,
            ),
        )
        assertEquals(100, risk.score)
        assertEquals(RiskLevel.HIGH, risk.level)
        assertEquals(RiskReason.ACCESSIBILITY, risk.mainReason)
        assertEquals(9, risk.reasons.size)
        assertEquals(
            risk.reasons.map { reason -> reason.points }.sortedDescending(),
            risk.reasons.map { reason -> reason.points },
        )
    }

    @Test
    fun `levels split at forty and seventy`() {
        assertEquals(RiskLevel.LOW, riskLevel(39))
        assertEquals(RiskLevel.MEDIUM, riskLevel(40))
        assertEquals(RiskLevel.MEDIUM, riskLevel(69))
        assertEquals(RiskLevel.HIGH, riskLevel(70))
        assertEquals(RiskLevel.HIGH, riskLevel(100))
    }

    @Test
    fun `summary counts total, high risk and outside store`() {
        val apps = listOf(
            app(packageName = "a", signals = AppSignals(accessibility = true, deviceAdmin = true, overlay = true)),
            app(packageName = "b", signals = AppSignals(sideloaded = true)),
            app(packageName = "c"),
        )
        val summary = auditSummary(apps)
        assertEquals(3, summary.total)
        assertEquals(1, summary.highRisk)
        assertEquals(1, summary.sideloaded)
    }

    @Test
    fun `filters keep their group and sort by score`() {
        val low = app(packageName = "low", label = "Zeta")
        val medium = app(
            packageName = "medium",
            label = "Media",
            signals = AppSignals(
                overlay = true,
                installPackages = true,
                backgroundLocation = true,
                targetSdk = 34,
            ),
        )
        val high = app(packageName = "high", label = "Alta", signals = AppSignals(accessibility = true, deviceAdmin = true, overlay = true))
        val outside = app(packageName = "outside", label = "Fuera", signals = AppSignals(sideloaded = true))
        val apps = listOf(low, medium, high, outside)

        assertEquals(
            listOf("Alta", "Media", "Fuera", "Zeta"),
            filterAuditApps(apps, "", RiskFilter.ALL).map { entry -> entry.label },
        )
        assertEquals(
            listOf("Alta"),
            filterAuditApps(apps, "", RiskFilter.HIGH).map { entry -> entry.label },
        )
        assertEquals(
            listOf("Media"),
            filterAuditApps(apps, "", RiskFilter.MEDIUM).map { entry -> entry.label },
        )
        assertEquals(
            listOf("Fuera"),
            filterAuditApps(apps, "", RiskFilter.SIDELOADED).map { entry -> entry.label },
        )
        assertEquals(
            listOf("Alta"),
            filterAuditApps(apps, "", RiskFilter.ACCESSIBILITY).map { entry -> entry.label },
        )
    }

    @Test
    fun `search ignores accents and looks at the package`() {
        val apps = listOf(
            app(packageName = "com.banco.sol", label = "Banco Sol"),
            app(packageName = "com.otra.app", label = "Otra"),
        )
        assertEquals(
            listOf("Banco Sol"),
            filterAuditApps(apps, "banco", RiskFilter.ALL).map { entry -> entry.label },
        )
        assertEquals(
            listOf("Banco Sol"),
            filterAuditApps(apps, "SOL", RiskFilter.ALL).map { entry -> entry.label },
        )
        assertEquals(
            listOf("Otra"),
            filterAuditApps(apps, "com.otra", RiskFilter.ALL).map { entry -> entry.label },
        )
    }

    @Test
    fun `risky permissions are marked`() {
        assertTrue(permissionIsRisky("android.permission.READ_SMS"))
        assertTrue(permissionIsRisky("android.permission.SYSTEM_ALERT_WINDOW"))
        assertTrue(permissionIsRisky("android.permission.BIND_ACCESSIBILITY_SERVICE"))
        assertFalse(permissionIsRisky("android.permission.INTERNET"))
        assertFalse(permissionIsRisky("android.permission.VIBRATE"))
    }

    @Test
    fun `permissions split into risky and normal`() {
        val entry = app(
            permissions = listOf(
                AppPermission("android.permission.READ_SMS", "Leer SMS", "Leer tus mensajes.", true),
                AppPermission("android.permission.INTERNET", "Internet", "Usar la red.", false),
            ),
        )
        assertEquals(1, entry.riskyPermissions.size)
        assertEquals(1, entry.normalPermissions.size)
        assertEquals("Leer SMS", entry.riskyPermissions.first().label)
    }

    @Test
    fun `only known stores are trusted`() {
        assertTrue(isKnownStore("com.android.vending"))
        assertTrue(isKnownStore("org.fdroid.fdroid"))
        assertFalse(isKnownStore("com.ejemplo.desconocido"))
        assertFalse(isKnownStore(null))
    }

    @Test
    fun `sideloaded is a known missing installer`() {
        assertTrue(app(signals = AppSignals(sideloaded = true)).sideloaded)
        assertFalse(app().sideloaded)
    }
}
