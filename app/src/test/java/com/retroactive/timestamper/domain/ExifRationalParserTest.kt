package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExifRationalParserTest {
    @Test
    fun parsesGpsRationalsAndHemispheres() {
        val lat = ExifMetadataParser.parseCoord("40/1,49/1,3252/100", "N", latitude = true)
        val lon = ExifMetadataParser.parseCoord("73/1,41/1,5352/100", "W", latitude = false)
        assertEquals(40.8257, lat!!, 0.001)
        assertEquals(-73.6982, lon!!, 0.001)
    }

    @Test
    fun compassRationalAndInvalid() {
        assertEquals(42.0, ExifMetadataParser.parseCompass("42/1")!!, 0.001)
        assertEquals(0.0, ExifMetadataParser.parseCompass("360/1")!!, 0.001)
        assertNull(ExifMetadataParser.parseCompass("not-a-number"))
        assertNull(ExifMetadataParser.parseRational("1/0"))
    }
}
