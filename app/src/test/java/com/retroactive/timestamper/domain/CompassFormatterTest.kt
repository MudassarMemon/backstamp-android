package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompassFormatterTest {
    @Test
    fun cardinalsAtPrimaryBearings() {
        assertEquals("N", CompassFormatter.cardinal(0.0))
        assertEquals("NE", CompassFormatter.cardinal(45.0))
        assertEquals("E", CompassFormatter.cardinal(90.0))
        assertEquals("S", CompassFormatter.cardinal(180.0))
        assertEquals("W", CompassFormatter.cardinal(270.0))
    }

    @Test
    fun wraparoundNearNorth() {
        assertEquals("N", CompassFormatter.cardinal(359.9))
        assertEquals("N 0°", CompassFormatter.format(359.9))
        assertEquals("N", CompassFormatter.cardinal(360.0))
        assertEquals(0.0, CompassFormatter.normalize(360.0)!!, 0.0001)
        assertEquals("N 0°", CompassFormatter.format(360.0))
    }

    @Test
    fun formatIncludesCardinalAndDegrees() {
        assertEquals("NE 42°", CompassFormatter.format(42.0))
        assertEquals("W 270°", CompassFormatter.format(270.0))
    }

    @Test
    fun invalidAndNegativeGuards() {
        assertNull(CompassFormatter.normalize(null))
        assertNull(CompassFormatter.normalize(Double.NaN))
        assertNull(CompassFormatter.normalize(Double.POSITIVE_INFINITY))
        assertFalse(CompassFormatter.isValid(Double.NaN))
        assertEquals(270.0, CompassFormatter.normalize(-90.0)!!, 0.0001)
        assertEquals("W 270°", CompassFormatter.format(-90.0))
        assertTrue(CompassFormatter.isValid(-90.0))
    }
}
