package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class PhotoLocationDisplayTest {
    @Test
    fun issuesFoundLabelAlwaysIncludesCount() {
        assertEquals("Issues Found (0)", ReviewCopy.issuesFound(0))
        assertEquals("Issues Found (3)", ReviewCopy.issuesFound(3))
        assertFalse(ReviewCopy.issuesFound(0).contains("Missing Info"))
    }

    @Test
    fun locationAboveLatLngUsesCityStateCountry() {
        val label = PhotoLocationDisplay.cityStateCountry(40.8257, -73.6982, geocoder = geocoder)
        assertEquals("Port Washington, NY, USA", label)
    }

    @Test
    fun missingCoordinatesLeaveLocationEmpty() {
        assertEquals("", PhotoLocationDisplay.cityStateCountry(null, null, geocoder = geocoder))
        assertEquals("", PhotoLocationDisplay.cityStateCountry(40.8257, null, geocoder = geocoder))
    }

    @Test
    fun editingCoordinatesUpdatesCityStateCountryLive() {
        val first = PhotoLocationDisplay.cityStateCountry(40.8257, -73.6982, geocoder = geocoder)
        val second = PhotoLocationDisplay.cityStateCountry(37.7749, -122.4194, geocoder = geocoder)
        assertEquals("Port Washington, NY, USA", first)
        assertEquals("San Francisco, CA, USA", second)
    }

    @Test
    fun customLocationOverrideIsShownAsTyped() {
        val label = PhotoLocationDisplay.cityStateCountry(
            latitude = 40.8257,
            longitude = -73.6982,
            customLabel = "Front Porch, Unit 4B",
            geocoder = geocoder,
        )
        assertEquals("Front Porch, Unit 4B", label)
        val settings = StampSettings(showDateTime = false, showCompass = false)
        val resolved = StampContent.resolve(
            PhotoMetadata(latitude = 40.8257, longitude = -73.6982),
            MetadataOverride(locationLabel = "Front Porch, Unit 4B"),
        )
        val lines = StampContent.lines(settings, resolved, omitMissing = true)
        assertEquals(listOf("Front Porch, Unit 4B"), lines)
        assertTrue(StampContent.missingFields(settings, resolved).isEmpty())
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
