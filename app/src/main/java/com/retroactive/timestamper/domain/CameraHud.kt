package com.retroactive.timestamper.domain

import java.time.LocalDateTime

data class CameraHudLines(
    val dateTime: String,
    val place: String,
    val coordinates: String,
    val compass: String,
) {
    fun asList(): List<String> = listOf(dateTime, place, coordinates, compass)
}

object CameraHud {
    fun lines(
        now: LocalDateTime,
        dateFormat: DateFormatPreset,
        latitude: Double?,
        longitude: Double?,
        compassDegrees: Double?,
        geocoder: OfflineCityGeocoder? = OfflineCityGeocoder.sharedOrNull(),
    ): CameraHudLines {
        val dateTime = TimestampFormatter.format(now, dateFormat)
        val place = when {
            latitude == null || longitude == null -> "Waiting for GPS…"
            else -> PhotoLocationDisplay.cityStateCountry(latitude, longitude, geocoder = geocoder)
                .ifBlank { "City unavailable" }
        }
        val coordinates = if (latitude != null && longitude != null) {
            GpsFormatter.formatDecimal(latitude, longitude)
        } else {
            "Waiting for GPS…"
        }
        val compass = compassDegrees?.let { CompassFormatter.format(it) } ?: "Waiting for compass…"
        return CameraHudLines(dateTime, place, coordinates, compass)
    }
}
