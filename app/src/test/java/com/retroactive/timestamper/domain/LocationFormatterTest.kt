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

        assertEquals("40.7128° N, 74.0060° W", GpsFormat.DECIMAL.displayExample())
        assertEquals("40°42'46\" N, 74°0'22\" W", GpsFormat.DMS.displayExample())
        assertEquals("New York", GpsFormat.CITY.displayExample())
        assertEquals("New York, NY", GpsFormat.CITY_STATE.displayExample())
        assertEquals("New York, NY, USA", GpsFormat.CITY_STATE_COUNTRY.displayExample())
        GpsFormat.entries.forEach { format ->
            assertFalse(format.displayExample().contains("Port Washington"))
        }

        GpsFormat.entries.forEach { format ->
            val example = format.displayExample()
            assertFalse(example.contains("DECIMAL"))
            assertFalse(example.contains("CITY_STATE"))
            assertTrue(example.isNotBlank())
        }
    }

    @Test
    fun allFiveFormatsRenderNewYorkSample() {
        val lat = LocationFormatter.SAMPLE_LATITUDE
        val lon = LocationFormatter.SAMPLE_LONGITUDE
        assertEquals("40.7128° N, 74.0060° W", LocationFormatter.formatSettingsPreview(lat, lon, GpsFormat.DECIMAL, geocoder))
        assertEquals("40°42'46\" N, 74°0'22\" W", LocationFormatter.formatSettingsPreview(lat, lon, GpsFormat.DMS, geocoder))
        assertEquals("New York", LocationFormatter.formatSettingsPreview(lat, lon, GpsFormat.CITY, geocoder))
        assertEquals("New York, NY", LocationFormatter.formatSettingsPreview(lat, lon, GpsFormat.CITY_STATE, geocoder))
        assertEquals("New York, NY, USA", LocationFormatter.formatSettingsPreview(lat, lon, GpsFormat.CITY_STATE_COUNTRY, geocoder))
    }

    @Test
    fun realPhotosAtSampleCoordinatesUseTheOfflineGeocoder() {
        val lat = LocationFormatter.SAMPLE_LATITUDE
        val lon = LocationFormatter.SAMPLE_LONGITUDE
        val city = LocationFormatter.format(lat, lon, GpsFormat.CITY, geocoder)
        assertTrue(city.isNotBlank())
        assertEquals(geocoder.lookup(lat, lon)?.city ?: GpsFormatter.formatDecimal(lat, lon), city)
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
