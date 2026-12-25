package com.retroactive.timestamper.domain

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExifMetadataParserTest {
    private val parser = ExifMetadataParser()

    @Test
    fun fullExifWithOffset() {
        val metadata = parser.parse(copyFixture("full_exif.jpg"))
        assertNotNull(metadata.dateTimeOriginal)
        assertEquals(2026, metadata.dateTimeOriginal!!.year)
        assertEquals(12, metadata.dateTimeOriginal!!.monthValue)
        assertEquals(25, metadata.dateTimeOriginal!!.dayOfMonth)
        assertEquals(14, metadata.dateTimeOriginal!!.hour)
        assertNotNull(metadata.offset)
        assertEquals("-05:00", metadata.offset!!.id)
        assertNotNull(metadata.latitude)
        assertNotNull(metadata.longitude)
        assertTrue(metadata.latitude!! > 40.8 && metadata.latitude!! < 40.85)
        assertTrue(metadata.longitude!! < -73.6 && metadata.longitude!! > -73.72)
        assertEquals(42.0, metadata.compassDegrees!!, 0.2)
        assertTrue(metadata.hasDate && metadata.hasGps && metadata.hasCompass)
    }

    @Test
    fun partialDateOnly() {
        val metadata = parser.parse(copyFixture("date_only.jpg"))
        assertTrue(metadata.hasDate)
        assertFalse(metadata.hasGps)
        assertFalse(metadata.hasCompass)
    }

    @Test
    fun partialGpsOnlySouthEast() {
        val metadata = parser.parse(copyFixture("gps_only.jpg"))
        assertFalse(metadata.hasDate)
        assertTrue(metadata.hasGps)
        assertTrue(metadata.latitude!! < 0)
        assertTrue(metadata.longitude!! > 0)
        assertFalse(metadata.hasCompass)
    }

    @Test
    fun partialCompassOnly() {
        val metadata = parser.parse(copyFixture("compass_only.jpg"))
        assertFalse(metadata.hasDate)
        assertFalse(metadata.hasGps)
        assertTrue(metadata.hasCompass)
        assertEquals(270.0, metadata.compassDegrees!!, 0.2)
    }

    @Test
    fun strippedExif() {
        val metadata = parser.parse(copyFixture("stripped.jpg"))
        assertNull(metadata.dateTimeOriginal)
        assertNull(metadata.latitude)
        assertNull(metadata.longitude)
        assertNull(metadata.compassDegrees)
    }

    @Test
    fun southWestGps() {
        val metadata = parser.parse(copyFixture("gps_sw.jpg"))
        assertTrue(metadata.latitude!! < 0)
        assertTrue(metadata.longitude!! < 0)
    }

    @Test
    fun readsRotate90Orientation() {
        val metadata = parser.parse(copyFixture("rotate90.jpg"))
        assertEquals(6, metadata.orientation)
    }

    private fun copyFixture(name: String): File {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dest = File(context.cacheDir, name)
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name").use { input ->
            requireNotNull(input) { "Missing fixture $name" }
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        return dest
    }
}
