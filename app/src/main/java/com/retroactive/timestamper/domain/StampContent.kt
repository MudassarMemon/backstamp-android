package com.retroactive.timestamper.domain

object StampContent {
    fun resolve(
        metadata: PhotoMetadata,
        override: MetadataOverride?,
    ): ResolvedMetadata {
        val dateField = override?.dateTime ?: OverrideField.unset()
        return ResolvedMetadata(
            dateTimeOriginal = dateField.resolve(metadata.dateTimeOriginal),
            offset = if (dateField is OverrideField.Unset) metadata.offset else null,
            latitude = (override?.latitude ?: OverrideField.unset()).resolve(metadata.latitude),
            longitude = (override?.longitude ?: OverrideField.unset()).resolve(metadata.longitude),
            compassDegrees = CompassFormatter.normalize(
                (override?.compassDegrees ?: OverrideField.unset()).resolve(metadata.compassDegrees),
            ),
            locationLabel = override?.locationLabel?.trim()?.ifBlank { null },
            compassRef = CompassExif.normalizeRef(metadata.compassRef),
        )
    }

    fun missingFields(
        settings: StampSettings,
        resolved: ResolvedMetadata,
    ): List<MissingField> {
        val missing = mutableListOf<MissingField>()
        if (settings.showDateTime && resolved.dateTimeOriginal == null) missing += MissingField.DATE
        val hasCustomLocation = !resolved.locationLabel.isNullOrBlank()
        if (settings.showGps && !hasCustomLocation && (resolved.latitude == null || resolved.longitude == null)) {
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
        settingsPreview: Boolean = false,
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
            val customLocation = resolved.locationLabel?.trim().orEmpty()
            val lat = resolved.latitude
            val lon = resolved.longitude
            when {
                customLocation.isNotEmpty() -> lines += customLocation
                lat != null && lon != null && GpsFormatter.isValidCoordinate(lat, lon) -> {
                    lines += if (settingsPreview) {
                        LocationFormatter.formatSettingsPreview(lat, lon, settings.gpsFormat)
                    } else {
                        LocationFormatter.format(lat, lon, settings.gpsFormat)
                    }
                }
                !omitMissing -> lines += "Location missing"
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
