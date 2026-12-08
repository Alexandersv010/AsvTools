package com.alexandersv010.asvtools.feature.images.exif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Qué etiquetas se borran y cuáles se conservan en cada caso. */
class ExifTagPlanTest {

    @Test
    fun `quitar la ubicación no toca la fecha ni la cámara`() {
        val removed = ExifTagPlan.removedTags(setOf(ExifField.LOCATION), removeAll = false)

        assertTrue("GPSLatitude" in removed)
        assertTrue("GPSLongitude" in removed)
        assertTrue("GPSAltitude" in removed)
        assertFalse("DateTimeOriginal" in removed)
        assertFalse("Make" in removed)
        assertFalse("Software" in removed)
    }

    @Test
    fun `sin grupos marcados no se borra nada`() {
        assertTrue(ExifTagPlan.removedTags(emptySet(), removeAll = false).isEmpty())
    }

    @Test
    fun `quitar todo incluye también los datos técnicos`() {
        val removed = ExifTagPlan.removedTags(setOf(ExifField.LOCATION), removeAll = true)

        assertTrue("GPSLatitude" in removed)
        assertTrue("DateTimeOriginal" in removed)
        assertTrue("Model" in removed)
        assertTrue("Software" in removed)
        assertTrue("ExposureTime" in removed)
        assertTrue("FocalLength" in removed)
    }

    @Test
    fun `la copia conserva los grupos no marcados y los datos técnicos`() {
        val copied = ExifTagPlan.copiedTags(setOf(ExifField.LOCATION), removeAll = false)

        assertTrue("DateTimeOriginal" in copied)
        assertTrue("Make" in copied)
        assertTrue("Model" in copied)
        assertTrue("Software" in copied)
        assertTrue("ExposureTime" in copied)
        assertTrue("FocalLength" in copied)
        assertFalse("GPSLatitude" in copied)
        assertFalse("GPSLongitudeRef" in copied)
    }

    @Test
    fun `sin grupos marcados se copian también las coordenadas`() {
        val copied = ExifTagPlan.copiedTags(emptySet(), removeAll = false)

        assertTrue("GPSLatitude" in copied)
        assertTrue("GPSLongitude" in copied)
    }

    @Test
    fun `quitar todo no copia ninguna etiqueta`() {
        assertTrue(ExifTagPlan.copiedTags(setOf(ExifField.LOCATION), removeAll = true).isEmpty())
    }

    @Test
    fun `la orientación no se copia nunca`() {
        assertFalse("Orientation" in ExifTagPlan.preservableTags)
        assertFalse("Orientation" in ExifTagPlan.copiedTags(emptySet(), removeAll = false))
    }

    @Test
    fun `cada grupo tiene sus etiquetas propias`() {
        assertEquals(
            4,
            listOf(
                ExifField.LOCATION,
                ExifField.DATE_TIME,
                ExifField.DEVICE,
                ExifField.SOFTWARE,
            ).count { field -> ExifTagPlan.tagsFor(field).isNotEmpty() },
        )
        assertTrue("DateTimeOriginal" in ExifTagPlan.tagsFor(ExifField.DATE_TIME))
        assertTrue("Model" in ExifTagPlan.tagsFor(ExifField.DEVICE))
        assertTrue("Software" in ExifTagPlan.tagsFor(ExifField.SOFTWARE))
    }
}
