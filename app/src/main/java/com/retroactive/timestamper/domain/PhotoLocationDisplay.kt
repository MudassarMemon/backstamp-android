package com.retroactive.timestamper.domain

object PhotoLocationDisplay {
    fun cityStateCountry(
        latitude: Double?,
        longitude: Double?,
        customLabel: String? = null,
        geocoder: OfflineCityGeocoder? = OfflineCityGeocoder.sharedOrNull(),
    ): String {
        val custom = customLabel?.trim().orEmpty()
        if (custom.isNotEmpty()) return custom
        if (latitude == null || longitude == null) return ""
        if (!GpsFormatter.isValidCoordinate(latitude, longitude)) return ""
        val place = geocoder?.lookup(latitude, longitude) ?: return ""
        return LocationFormatter.formatPlace(place, GpsFormat.CITY_STATE_COUNTRY)
    }
}

object ReviewCopy {
    fun issuesFound(count: Int): String = "Issues Found ($count)"
}
