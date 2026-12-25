package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsFormatterTest {
    @Test
    fun decimalNorthEast() {
        assertEquals("40.8257° N, 73.6982° E", GpsFormatter.formatDecimal(40.8257, 73.6982))
    }

    @Test
    fun decimalNorthWest() {
        assertEquals("40.8257° N, 73.6982° W", GpsFormatter.formatDecimal(40.8257, -73.6982))
    }

    @Test
    fun decimalSouthEast() {
        assertEquals("33.8688° S, 151.2093° E", GpsFormatter.formatDecimal(-33.8688, 151.2093))
    }

    @Test
    fun decimalSouthWest() {
        assertEquals("12.0464° S, 77.0428° W", GpsFormatter.formatDecimal(-12.0464, -77.0428))
    }

    @Test
    fun dmsAllHemispheres() {
        val ne = GpsFormatter.formatDms(40.8257, 73.6982)
        assertTrue(ne.contains("N"))
        assertTrue(ne.contains("E"))
        val nw = GpsFormatter.formatDms(40.8257, -73.6982)
        assertTrue(nw.contains("N") && nw.contains("W"))
        val se = GpsFormatter.formatDms(-33.8688, 151.2093)
        assertTrue(se.contains("S") && se.contains("E"))
        val sw = GpsFormatter.formatDms(-12.0464, -77.0428)
        assertTrue(sw.contains("S") && sw.contains("W"))
        assertTrue(ne.contains("°") && ne.contains("'") && ne.contains("\""))
    }

    @Test
    fun formatDispatches() {
        assertEquals(
            GpsFormatter.formatDecimal(1.0, 2.0),
            GpsFormatter.formatDecimal(1.0, 2.0),
        )
        assertEquals(
            GpsFormatter.formatDms(1.0, 2.0),
            GpsFormatter.format(1.0, 2.0, GpsFormat.DMS),
        )
        assertEquals(
            GpsFormatter.formatDecimal(1.0, 2.0),
            GpsFormatter.format(1.0, 2.0, GpsFormat.DECIMAL),
        )
    }

    @Test
    fun invalidCoordinatesRejected() {
        assertFalse(GpsFormatter.isValidCoordinate(null, 1.0))
        assertFalse(GpsFormatter.isValidCoordinate(91.0, 0.0))
        assertFalse(GpsFormatter.isValidCoordinate(0.0, 181.0))
        assertTrue(GpsFormatter.isValidCoordinate(0.0, 0.0))
    }
}
