package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class LocationFormatterTest {
    @Test
    fun displayExamplesAreHumanReadable() {
        assertEquals("Coordinates (Decimal)", GpsFormat.DECIMAL.title)
        assertEquals("Coordinates (DMS)", GpsFormat.DMS.title)
        assertEquals("City", GpsFormat.CITY.title)
        assertEquals("City, State", GpsFormat.CITY_STATE.title)
        assertEquals("City, State, Country", GpsFormat.CITY_STATE_COUNTRY.title)

        assertEquals("40.8257° N, 73.6982° W", GpsFormat.DECIMAL.displayExample())
        assertEquals("40°49'33\" N, 73°41'54\" W", GpsFormat.DMS.displayExample())
        assertEquals("Port Washington", GpsFormat.CITY.displayExample())
        assertEquals("Port Washington, NY", GpsFormat.CITY_STATE.displayExample())
        assertEquals("Port Washington, NY, USA", GpsFormat.CITY_STATE_COUNTRY.displayExample())

        GpsFormat.entries.forEach { format ->
            val example = format.displayExample()
            assertFalse(example.contains("DECIMAL"))
            assertFalse(example.contains("CITY_STATE"))
            assertTrue(example.isNotBlank())
        }
    }

    @Test
    fun allFiveFormatsRenderPortWashington() {
        val lat = LocationFormatter.SAMPLE_LATITUDE
        val lon = LocationFormatter.SAMPLE_LONGITUDE
        assertEquals("40.8257° N, 73.6982° W", LocationFormatter.format(lat, lon, GpsFormat.DECIMAL, geocoder))
        assertEquals("40°49'33\" N, 73°41'54\" W", LocationFormatter.format(lat, lon, GpsFormat.DMS, geocoder))
        assertEquals("Port Washington", LocationFormatter.format(lat, lon, GpsFormat.CITY, geocoder))
        assertEquals("Port Washington, NY", LocationFormatter.format(lat, lon, GpsFormat.CITY_STATE, geocoder))
        assertEquals("Port Washington, NY, USA", LocationFormatter.format(lat, lon, GpsFormat.CITY_STATE_COUNTRY, geocoder))
    }

    @Test
    fun oceanFallsBackToDecimalCoordinates() {
        val lat = 0.0
        val lon = -160.0
        val decimal = GpsFormatter.formatDecimal(lat, lon)
        assertEquals(decimal, LocationFormatter.format(lat, lon, GpsFormat.CITY, geocoder))
        assertEquals(decimal, LocationFormatter.format(lat, lon, GpsFormat.CITY_STATE, geocoder))
        assertEquals(decimal, LocationFormatter.format(lat, lon, GpsFormat.CITY_STATE_COUNTRY, geocoder))
        assertTrue(decimal.contains("°"))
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
