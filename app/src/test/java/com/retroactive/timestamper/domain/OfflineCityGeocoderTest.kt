package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

class OfflineCityGeocoderTest {
    @Test
    fun lookupFindsPortWashingtonNy() {
        val place = geocoder.lookup(40.8257, -73.6982)
        assertNotNull(place)
        assertEquals("Port Washington", place!!.city)
        assertEquals("NY", place.state)
        assertEquals("USA", place.country)
        assertTrue(place.distanceKm < 5.0)
    }

    @Test
    fun lookupFindsMajorWorldCities() {
        assertPlace(37.7749, -122.4194, "San Francisco", "CA", "USA")
        assertPlace(40.7128, -74.0060, "New York City", "NY", "USA")
        assertPlace(43.6532, -79.3832, "Toronto", "ON", "Canada")
        assertPlace(51.5074, -0.1278, "London", "England", "UK")
        assertPlace(35.6895, 139.6917, "Tokyo", "Tokyo", "Japan")
        assertPlace(-33.8688, 151.2093, "Sydney", "New South Wales", "Australia")
    }

    @Test
    fun oceanCoordinatesHaveNoNearbyCity() {
        assertNull(geocoder.lookup(0.0, -160.0))
        assertNull(geocoder.lookup(-40.0, -140.0))
    }

    @Test
    fun lookupsStayFastAfterWarmup() {
        geocoder.lookup(40.8257, -73.6982)
        val start = System.nanoTime()
        repeat(200) { geocoder.lookup(40.8257, -73.6982) }
        val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
        assertTrue("200 lookups took ${elapsedMs}ms", elapsedMs < 200.0)
    }

    private fun assertPlace(
        lat: Double,
        lon: Double,
        city: String,
        state: String,
        country: String,
    ) {
        val place = geocoder.lookup(lat, lon)
        assertNotNull("$city should resolve", place)
        assertEquals(city, place!!.city)
        assertEquals(state, place.state)
        assertEquals(country, place.country)
    }

    companion object {
        private lateinit var geocoder: OfflineCityGeocoder

        @JvmStatic
        @BeforeClass
        fun loadDataset() {
            val file = datasetFile()
            geocoder = file.inputStream().use { OfflineCityGeocoder.load(it) }
            OfflineCityGeocoder.install(geocoder)
        }

        fun datasetFile(): File {
            val candidates = listOf(
                File("src/main/assets/${OfflineCityGeocoder.ASSET_NAME}"),
                File("app/src/main/assets/${OfflineCityGeocoder.ASSET_NAME}"),
                File("../app/src/main/assets/${OfflineCityGeocoder.ASSET_NAME}"),
            )
            return candidates.first { it.exists() }
        }
    }
}
