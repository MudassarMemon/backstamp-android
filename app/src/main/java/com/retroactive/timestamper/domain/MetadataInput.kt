package com.retroactive.timestamper.domain

object MetadataInput {
    fun latitudeError(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val value = trimmed.toDoubleOrNull() ?: return "Enter a latitude between -90 and 90."
        if (value.isNaN() || value.isInfinite() || value !in -90.0..90.0) {
            return "Latitude must be between -90 and 90."
        }
        return null
    }

    fun longitudeError(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val value = trimmed.toDoubleOrNull() ?: return "Enter a longitude between -180 and 180."
        if (value.isNaN() || value.isInfinite() || value !in -180.0..180.0) {
            return "Longitude must be between -180 and 180."
        }
        return null
    }

    fun headingError(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val value = trimmed.toDoubleOrNull() ?: return "Enter a heading from 0 to 360."
        if (value.isNaN() || value.isInfinite() || value < 0.0 || value > 360.0) {
            return "Compass heading must be between 0 and 360."
        }
        return null
    }

    fun parsedLatitude(text: String): Double? {
        if (latitudeError(text) != null) return null
        return text.trim().toDoubleOrNull()
    }

    fun parsedLongitude(text: String): Double? {
        if (longitudeError(text) != null) return null
        return text.trim().toDoubleOrNull()
    }

    fun parsedHeading(text: String): Double? {
        if (headingError(text) != null) return null
        val value = text.trim().toDoubleOrNull() ?: return null
        return if (value == 360.0) 0.0 else value
    }
}
