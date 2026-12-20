package com.alexandersv010.asvtools.feature.security.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RootRulesTest {

    @Test
    fun `reconoce el gestor por la salida de su -v`() {
        assertEquals(RootManagerKind.MAGISK, RootRules.classifySuVersion("27.0:MAGISKSU (topjohnwu)"))
        assertEquals(RootManagerKind.KERNELSU, RootRules.classifySuVersion("KernelSU 1.0.6"))
        assertEquals(RootManagerKind.APATCH, RootRules.classifySuVersion("APatch 0.10.0"))
        assertEquals(RootManagerKind.SUPERSU, RootRules.classifySuVersion("2.82-SUPERSU"))
        assertEquals(RootManagerKind.OTHER, RootRules.classifySuVersion("su 1.0"))
        assertNull(RootRules.classifySuVersion(""))
        assertNull(RootRules.classifySuVersion(null))
    }

    @Test
    fun `detecta test-keys en las etiquetas del sistema`() {
        assertTrue(RootRules.isTestKeys("test-keys"))
        assertTrue(RootRules.isTestKeys("dev-keys,test-keys"))
        assertFalse(RootRules.isTestKeys("release-keys"))
        assertFalse(RootRules.isTestKeys(null))
    }

    @Test
    fun `un paquete de Magisk da root probable con Magisk`() {
        val assessment = RootRules.assess(
            RootSignals(foundPackages = listOf("com.topjohnwu.magisk")),
        )
        assertEquals(RootVerdict.LIKELY_ROOTED, assessment.verdict)
        assertEquals(RootManagerKind.MAGISK, assessment.manager)
        assertEquals("Magisk", assessment.managerLabel)
    }

    @Test
    fun `una ruta de KernelSU da root probable con KernelSU`() {
        val assessment = RootRules.assess(
            RootSignals(foundPaths = listOf("/data/adb/ksu")),
        )
        assertEquals(RootVerdict.LIKELY_ROOTED, assessment.verdict)
        assertEquals(RootManagerKind.KERNELSU, assessment.manager)
    }

    @Test
    fun `un binario su suelto da root probable con gestor desconocido`() {
        val assessment = RootRules.assess(
            RootSignals(foundPaths = listOf("/system/xbin/su"), suBinaryFound = true),
        )
        assertEquals(RootVerdict.LIKELY_ROOTED, assessment.verdict)
        assertEquals(RootManagerKind.OTHER, assessment.manager)
    }

    @Test
    fun `la salida de su -v manda sobre otras pistas`() {
        val assessment = RootRules.assess(
            RootSignals(
                foundPackages = listOf("eu.chainfire.supersu"),
                suVersionOutput = "28.1:MAGISKSU",
            ),
        )
        assertEquals(RootVerdict.LIKELY_ROOTED, assessment.verdict)
        assertEquals(RootManagerKind.MAGISK, assessment.manager)
    }

    @Test
    fun `solo test-keys es posible pero no seguro`() {
        val assessment = RootRules.assess(RootSignals(systemTestKeys = true))
        assertEquals(RootVerdict.POSSIBLE, assessment.verdict)
        assertNull(assessment.manager)
    }

    @Test
    fun `sin señales el veredicto es sin señales`() {
        val assessment = RootRules.assess(RootSignals())
        assertEquals(RootVerdict.NO_SIGNS, assessment.verdict)
        assertNull(assessment.manager)
    }

    @Test
    fun `las listas de comprobacion no se repiten e incluyen los gestores habituales`() {
        assertTrue(RootRules.suPaths.contains("/system/xbin/su"))
        assertTrue(RootRules.suPaths.contains("/system/bin/su"))
        assertTrue(RootRules.managerPackages.contains("com.topjohnwu.magisk"))
        assertTrue(RootRules.managerPackages.contains("me.weishu.kernelsu"))
        assertTrue(RootRules.managerPackages.contains("me.bmax.apatch"))
        assertTrue(RootRules.managerPackages.contains("eu.chainfire.supersu"))
        assertEquals(RootRules.allPackages.size, RootRules.allPackages.distinct().size)
        assertEquals(RootRules.allPaths.size, RootRules.allPaths.distinct().size)
    }
}
