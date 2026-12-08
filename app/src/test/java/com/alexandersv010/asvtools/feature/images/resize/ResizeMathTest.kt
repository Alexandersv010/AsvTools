package com.alexandersv010.asvtools.feature.images.resize

import org.junit.Assert.assertEquals
import org.junit.Test

/** Dimensiones finales: porcentajes, ancho máximo y alto/ancho libres. */
class ResizeMathTest {

    private val landscape = ImageDimensions(width = 4000, height = 3000)
    private val portrait = ImageDimensions(width = 3000, height = 4000)

    @Test
    fun `el porcentaje mantiene la proporción`() {
        assertEquals(ImageDimensions(2000, 1500), ResizeMath.scalePercent(landscape, 50))
        assertEquals(ImageDimensions(3000, 2250), ResizeMath.scalePercent(landscape, 75))
    }

    @Test
    fun `el porcentaje redondea y nunca baja de un píxel`() {
        assertEquals(
            ImageDimensions(250, 188),
            ResizeMath.scalePercent(ImageDimensions(1000, 750), 25),
        )
        assertEquals(
            ImageDimensions(1, 1),
            ResizeMath.scalePercent(ImageDimensions(10, 10), 0),
        )
    }

    @Test
    fun `el ancho máximo no amplía fotos pequeñas`() {
        assertEquals(
            ImageDimensions(800, 600),
            ResizeMath.fitMaxWidth(ImageDimensions(800, 600), 1080),
        )
    }

    @Test
    fun `el ancho máximo conserva la proporción`() {
        assertEquals(ImageDimensions(1080, 810), ResizeMath.fitMaxWidth(landscape, 1080))
        assertEquals(ImageDimensions(1080, 1440), ResizeMath.fitMaxWidth(portrait, 1080))
    }

    @Test
    fun `el tamaño libre con proporción bloqueada calcula el alto`() {
        assertEquals(
            ImageDimensions(1000, 750),
            ResizeMath.freeSize(landscape, targetWidth = 1000, targetHeight = 999, keepAspect = true),
        )
        assertEquals(
            ImageDimensions(500, 667),
            ResizeMath.freeSize(portrait, targetWidth = 500, targetHeight = 1, keepAspect = true),
        )
    }

    @Test
    fun `el tamaño libre sin bloqueo respeta los dos valores`() {
        assertEquals(
            ImageDimensions(1000, 999),
            ResizeMath.freeSize(landscape, targetWidth = 1000, targetHeight = 999, keepAspect = false),
        )
        assertEquals(
            ImageDimensions(1, 1),
            ResizeMath.freeSize(landscape, targetWidth = 0, targetHeight = 0, keepAspect = false),
        )
    }

    @Test
    fun `el alto derivado del ancho sigue la proporción`() {
        assertEquals(810, ResizeMath.heightForWidth(landscape, 1080))
        assertEquals(1440, ResizeMath.heightForWidth(portrait, 1080))
    }

    @Test
    fun `las orientaciones de 90 grados intercambian ancho y alto`() {
        assertEquals(
            ImageDimensions(3000, 4000),
            ResizeMath.applyOrientation(landscape, orientation = 6),
        )
        assertEquals(
            ImageDimensions(4000, 3000),
            ResizeMath.applyOrientation(landscape, orientation = 1),
        )
        assertEquals(
            ImageDimensions(3000, 4000),
            ResizeMath.applyOrientation(landscape, orientation = 8),
        )
    }

    @Test
    fun `los formatos sin pérdida solo existen desde Android 11`() {
        assertEquals(
            listOf(OutputFormat.JPEG, OutputFormat.WEBP_LOSSY),
            OutputFormat.availableOn(29),
        )
        assertEquals(
            listOf(OutputFormat.JPEG, OutputFormat.WEBP_LOSSY, OutputFormat.WEBP_LOSSLESS),
            OutputFormat.availableOn(30),
        )
    }
}
