package com.alexandersv010.asvtools.feature.health.reaction

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReactionMathTest {

    @Test
    fun `sin intentos no hay media ni mejor marca`() {
        val stats = ReactionMath.stats(emptyList())
        assertEquals(0, stats.attempts)
        assertNull(stats.averageMs)
        assertNull(stats.bestMs)
        assertNull(stats.rating)
    }

    @Test
    fun `calcula media mejor marca y ultimo intento`() {
        val stats = ReactionMath.stats(listOf(240L, 210L, 330L))
        assertEquals(3, stats.attempts)
        assertEquals(260, stats.averageMs)
        assertEquals(210, stats.bestMs)
        assertEquals(330, stats.lastMs)
    }

    @Test
    fun `redondea la media al milisegundo mas cercano`() {
        assertEquals(201, ReactionMath.averageMs(listOf(200L, 200L, 203L)))
    }

    @Test
    fun `valora el tiempo medio`() {
        assertEquals(ReactionRating.EXCELLENT, ReactionMath.rating(180))
        assertEquals(ReactionRating.GOOD, ReactionMath.rating(220))
        assertEquals(ReactionRating.AVERAGE, ReactionMath.rating(300))
        assertEquals(ReactionRating.SLOW, ReactionMath.rating(450))
        assertNull(ReactionMath.rating(null))
    }
}
