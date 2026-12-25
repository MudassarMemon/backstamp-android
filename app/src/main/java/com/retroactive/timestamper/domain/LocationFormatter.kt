package com.retroactive.timestamper.domain

object LocationFormatter {
    const val SAMPLE_LATITUDE = 40.8257
    const val SAMPLE_LONGITUDE = -73.6982

    fun displayExample(format: GpsFormat): String {
        return when (format) {
            GpsFormat.DECIMAL -> "40.8257° N, 73.6982° W"
            GpsFormat.DMS -> "40°49'33\" N, 73°41'54\" W"
            GpsFormat.CITY -> "Port Washington"
            GpsFormat.CITY_STATE -> "Port Washington, NY"
            GpsFormat.CITY_STATE_COUNTRY -> "Port Washington, NY, USA"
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
