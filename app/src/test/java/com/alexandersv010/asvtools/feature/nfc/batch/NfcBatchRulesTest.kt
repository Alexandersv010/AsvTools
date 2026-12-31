package com.alexandersv010.asvtools.feature.nfc.batch

import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas del lote NFC: cantidad, estados por etiqueta, UID y recuento. */
class NfcBatchRulesTest {

    @Test
    fun `valida el numero de etiquetas del lote`() {
        assertEquals(1, NfcBatchRules.parseTotal("1"))
        assertEquals(6, NfcBatchRules.parseTotal(" 6 "))
        assertEquals(100, NfcBatchRules.parseTotal("100"))
        assertNull(NfcBatchRules.parseTotal("0"))
        assertNull(NfcBatchRules.parseTotal("101"))
        assertNull(NfcBatchRules.parseTotal("-3"))
        assertNull(NfcBatchRules.parseTotal("seis"))
        assertEquals(NfcBatchTotalError.EMPTY, NfcBatchRules.totalError("   "))
        assertEquals(NfcBatchTotalError.RANGE, NfcBatchRules.totalError("0"))
        assertNull(NfcBatchRules.totalError("6"))
    }

    @Test
    fun `traduce cada resultado del escritor al estado del lote`() {
        assertEquals(
            NfcBatchStatus.WRITTEN,
            NfcBatchRules.statusFor(
                NfcWriteOutcome.Success("AA:BB", 12, 48, listOf("Ndef")),
            ),
        )
        assertEquals(NfcBatchStatus.READ_ONLY, NfcBatchRules.statusFor(NfcWriteOutcome.ReadOnly))
        assertEquals(NfcBatchStatus.FAILED, NfcBatchRules.statusFor(NfcWriteOutcome.Failed))
        assertEquals(NfcBatchStatus.FAILED, NfcBatchRules.statusFor(NfcWriteOutcome.TimedOut))
        assertEquals(NfcBatchStatus.FAILED, NfcBatchRules.statusFor(NfcWriteOutcome.TagLost))
        assertEquals(NfcBatchStatus.FAILED, NfcBatchRules.statusFor(NfcWriteOutcome.NotSupported))
        assertEquals(NfcBatchStatus.FAILED, NfcBatchRules.statusFor(NfcWriteOutcome.FormatFailed))
        assertEquals(
            NfcBatchStatus.FAILED,
            NfcBatchRules.statusFor(NfcWriteOutcome.TooLarge(64, 48)),
        )
    }

    @Test
    fun `formatea el uid de la etiqueta`() {
        assertEquals(
            "04:A2:FF",
            NfcBatchRules.formatUid(byteArrayOf(0x04, 0xA2.toByte(), 0xFF.toByte())),
        )
        assertEquals("", NfcBatchRules.formatUid(null))
        assertEquals("", NfcBatchRules.formatUid(byteArrayOf()))
    }

    @Test
    fun `el lote termina al alcanzar el total`() {
        assertFalse(NfcBatchRules.isComplete(0, 6))
        assertFalse(NfcBatchRules.isComplete(5, 6))
        assertTrue(NfcBatchRules.isComplete(6, 6))
        assertTrue(NfcBatchRules.isComplete(7, 6))
        assertFalse(NfcBatchRules.isComplete(0, 0))
    }

    @Test
    fun `resume escritas protegidas y fallidas`() {
        val items = listOf(
            NfcBatchItem(
                index = 1,
                uid = "AA",
                status = NfcBatchStatus.WRITTEN,
                outcome = NfcWriteOutcome.Success("AA", 4, 48, emptyList()),
            ),
            NfcBatchItem(
                index = 2,
                uid = "BB",
                status = NfcBatchStatus.READ_ONLY,
                outcome = NfcWriteOutcome.ReadOnly,
            ),
            NfcBatchItem(
                index = 3,
                uid = "CC",
                status = NfcBatchStatus.FAILED,
                outcome = NfcWriteOutcome.Failed,
            ),
            NfcBatchItem(
                index = 4,
                uid = "DD",
                status = NfcBatchStatus.WRITTEN,
                outcome = NfcWriteOutcome.Success("DD", 4, 48, emptyList()),
            ),
        )
        val summary = NfcBatchRules.summarize(items)
        assertEquals(2, summary.written)
        assertEquals(1, summary.readOnly)
        assertEquals(1, summary.failed)
        assertEquals(NfcBatchSummary(0, 0, 0), NfcBatchRules.summarize(emptyList()))
    }
}
