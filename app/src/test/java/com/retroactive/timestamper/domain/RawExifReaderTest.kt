package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class RawExifReaderTest {
    @Test
    fun readsGpsAndCompassFromFullFixture() {
        val file = File("src/test/resources/fixtures/full_exif.jpg")
        val raw = RawExifReader.read(if (file.exists()) file else File("app/src/test/resources/fixtures/full_exif.jpg"))
        assertNotNull(raw.latitude)
        assertNotNull(raw.longitude)
        assertTrue(raw.latitude!! > 40.8)
        assertTrue(raw.longitude!! < -73.6)
        assertEquals(42.0, raw.compassDegrees!!, 0.2)
        assertEquals("2026:12:25 14:55:00", raw.dateTimeOriginal)
        assertEquals("-05:00", raw.offsetTimeOriginal)
    }
}
