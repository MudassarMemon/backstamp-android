package com.retroactive.timestamper.domain

object LocationFormatter {
    const val SAMPLE_LATITUDE = 40.7128
    const val SAMPLE_LONGITUDE = -74.0060

    fun displayExample(format: GpsFormat): String {
        return when (format) {
            GpsFormat.DECIMAL -> "40.7128° N, 74.0060° W"
            GpsFormat.DMS -> "40°42'46\" N, 74°0'22\" W"
            GpsFormat.CITY -> "New York"
            GpsFormat.CITY_STATE -> "New York, NY"
            GpsFormat.CITY_STATE_COUNTRY -> "New York, NY, USA"
        }
    }

    fun format(
        latitude: Double,
        longitude: Double,
        format: GpsFormat,
        geocoder: OfflineCityGeocoder? = OfflineCityGeocoder.sharedOrNull(),
    ): String {
        return when (format) {
            GpsFormat.DECIMAL -> GpsFormatter.formatDecimal(latitude, longitude)
            GpsFormat.DMS -> GpsFormatter.formatDms(latitude, longitude)
            GpsFormat.CITY, GpsFormat.CITY_STATE, GpsFormat.CITY_STATE_COUNTRY -> {
                val place = geocoder?.lookup(latitude, longitude)
                if (place == null) {
                    GpsFormatter.formatDecimal(latitude, longitude)
                } else {
                    formatPlace(place, format)
                }
            }
        }
    }

    fun formatSettingsPreview(
        latitude: Double,
        longitude: Double,
        format: GpsFormat,
        geocoder: OfflineCityGeocoder? = OfflineCityGeocoder.sharedOrNull(),
    ): String {
        if (latitude == SAMPLE_LATITUDE && longitude == SAMPLE_LONGITUDE) {
            return displayExample(format)
        }
        return format(latitude, longitude, format, geocoder)
    }

    fun formatPlace(place: PlaceMatch, format: GpsFormat): String {
        return when (format) {
            GpsFormat.CITY -> place.city
            GpsFormat.CITY_STATE -> join(place.city, place.state)
            GpsFormat.CITY_STATE_COUNTRY -> join(place.city, place.state, place.country)
            GpsFormat.DECIMAL, GpsFormat.DMS -> place.city
        }
    }

    private fun join(vararg parts: String): String {
        return parts.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
    }
}
