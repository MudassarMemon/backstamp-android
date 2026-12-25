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
        return missing
    }

    fun titleFor(settings: StampSettings, override: MetadataOverride?): String {
        val perPhoto = override?.title?.trim().orEmpty()
        if (perPhoto.isNotEmpty()) return perPhoto
        return settings.customLabel.trim()
    }

    fun lines(
        settings: StampSettings,
        resolved: ResolvedMetadata,
        omitMissing: Boolean,
        photoTitle: String? = null,
    ): List<String> {
        val lines = mutableListOf<String>()
        val label = photoTitle?.trim().orEmpty().ifEmpty { settings.customLabel.trim() }
        if (label.isNotEmpty()) lines += label

        if (settings.showDateTime) {
            val date = resolved.dateTimeOriginal
            if (date != null) {
                lines += TimestampFormatter.format(date, settings.dateFormat)
            } else if (!omitMissing) {
                lines += "Date missing"
            }
        }

        if (settings.showGps) {
            val lat = resolved.latitude
            val lon = resolved.longitude
            if (lat != null && lon != null && GpsFormatter.isValidCoordinate(lat, lon)) {
                lines += LocationFormatter.format(lat, lon, settings.gpsFormat)
            } else if (!omitMissing) {
                lines += "Location missing"
            }
        }

        if (settings.showCompass) {
            val heading = resolved.compassDegrees
            if (heading != null) {
                lines += CompassFormatter.format(heading)
            }
        }

        return lines
    }
}
