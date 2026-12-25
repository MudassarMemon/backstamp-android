package com.retroactive.timestamper.domain

object StampContent {
    fun resolve(
        metadata: PhotoMetadata,
        override: MetadataOverride?,
    ): ResolvedMetadata {
        return ResolvedMetadata(
            dateTimeOriginal = override?.dateTime ?: metadata.dateTimeOriginal,
            offset = if (override?.dateTime != null) null else metadata.offset,
            latitude = override?.latitude ?: metadata.latitude,
            longitude = override?.longitude ?: metadata.longitude,
            compassDegrees = CompassFormatter.normalize(
                override?.compassDegrees ?: metadata.compassDegrees,
            ),
        )
    }

    fun missingFields(
        settings: StampSettings,
        resolved: ResolvedMetadata,
    ): List<MissingField> {
        val missing = mutableListOf<MissingField>()
        if (settings.showDateTime && resolved.dateTimeOriginal == null) missing += MissingField.DATE
        if (settings.showGps && (resolved.latitude == null || resolved.longitude == null)) {
            missing += MissingField.GPS
        }
        if (settings.showCompass && resolved.compassDegrees == null) missing += MissingField.COMPASS
        return missing
    }

    fun lines(
        settings: StampSettings,
        resolved: ResolvedMetadata,
        omitMissing: Boolean,
    ): List<String> {
        val lines = mutableListOf<String>()
        val label = settings.customLabel.trim()
        if (label.isNotEmpty()) lines += label

        if (settings.showDateTime) {
            val date = resolved.dateTimeOriginal
            if (date != null) {
                lines += TimestampFormatter.format(
                    date,
                    settings.dateFormat,
                    resolved.offset,
                    settings.showTimezone,
                )
            } else if (!omitMissing) {
                lines += "Date missing"
            }
        }

        if (settings.showGps) {
            val lat = resolved.latitude
            val lon = resolved.longitude
            if (lat != null && lon != null && GpsFormatter.isValidCoordinate(lat, lon)) {
                lines += GpsFormatter.format(lat, lon, settings.gpsFormat)
            } else if (!omitMissing) {
                lines += "GPS missing"
            }
        }

        if (settings.showCompass) {
            val heading = resolved.compassDegrees
            if (heading != null) {
                lines += CompassFormatter.format(heading)
            } else if (!omitMissing) {
                lines += "Heading missing"
            }
        }

        return lines
    }
}
