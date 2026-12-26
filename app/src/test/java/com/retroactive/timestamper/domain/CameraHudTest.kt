package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.time.LocalDateTime

class CameraHudTest {
    private val now = LocalDateTime.of(2026, 12, 25, 12, 28)

    @Test
    fun hudShowsLiveDatePlaceCoordinatesAndCompass() {
        val lines = CameraHud.lines(
            now = now,
            dateFormat = DateFormatPreset.FULL_ORDINAL,
            latitude = 40.8257,
            longitude = -73.6982,
            compassDegrees = 42.0,
            geocoder = geocoder,
        )
        assertEquals("December 25th, 2026 12:28 PM", lines.dateTime)
        assertEquals("Port Washington, NY, USA", lines.place)
        assertEquals("40.8257° N, 73.6982° W", lines.coordinates)
        assertTrue(lines.compass.contains("NE"))
        assertEquals(4, lines.asList().size)
    }

    @Test
    fun hudUsesActiveDateFormatAndWaitsForSensors() {
        val iso = CameraHud.lines(
            now = now,
            dateFormat = DateFormatPreset.ISO,
            latitude = null,
            longitude = null,
            compassDegrees = null,
            geocoder = geocoder,
        )
        assertEquals("2026-12-25 12:28", iso.dateTime)
        assertEquals("Waiting for GPS…", iso.place)
        assertEquals("Waiting for GPS…", iso.coordinates)
        assertEquals("Waiting for compass…", iso.compass)
    }

    companion object {
        private lateinit var geocoder: OfflineCityGeocoder

        @JvmStatic
        @BeforeClass
        fun loadDataset() {
            geocoder = OfflineCityGeocoderTest.datasetFile().inputStream().use { OfflineCityGeocoder.load(it) }
            OfflineCityGeocoder.install(geocoder)
        }
    }
}
