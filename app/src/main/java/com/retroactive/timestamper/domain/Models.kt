package com.retroactive.timestamper.domain

import java.time.LocalDateTime
import java.time.ZoneOffset

enum class DateFormatPreset {
    ISO,
    US,
    MEDIUM,
    FULL_ORDINAL,
    ;

    fun displayExample(sample: LocalDateTime = SAMPLE_STAMP): String {
        return TimestampFormatter.format(sample, this)
    }

    companion object {
        val SAMPLE_STAMP: LocalDateTime = LocalDateTime.of(2026, 12, 25, 16, 38)
    }
}

enum class GpsFormat {
    DECIMAL,
    DMS,
    CITY,
    CITY_STATE,
    CITY_STATE_COUNTRY,
    ;

    val title: String
        get() = when (this) {
            DECIMAL -> "Coordinates (Decimal)"
            DMS -> "Coordinates (DMS)"
            CITY -> "City"
            CITY_STATE -> "City, State"
            CITY_STATE_COUNTRY -> "City, State, Country"
        }

    fun displayExample(): String = LocationFormatter.displayExample(this)
}

enum class MissingMetadataRule(val title: String, val subtitle: String) {
    ASK_MANUAL(
        "Flag Missing Photo Info",
        "Show which photos are missing a date or location so you can fill them in.",
    ),
    OMIT_MISSING(
        "Omit Missing Fields",
        "Stamp whatever photo info is available and leave missing lines off every photo.",
    ),
    SKIP_PHOTO(
        "Skip Photos Missing Date or Location",
        "Leave photos unstamped when a required date or location is missing.",
    ),
}

enum class StampHorizontalAlign { LEFT, CENTER, RIGHT }

enum class StampVerticalAlign { TOP, MIDDLE, BOTTOM }

enum class StampCorner(
    val horizontal: StampHorizontalAlign,
    val vertical: StampVerticalAlign,
) {
    TOP_LEFT(StampHorizontalAlign.LEFT, StampVerticalAlign.TOP),
    TOP_CENTER(StampHorizontalAlign.CENTER, StampVerticalAlign.TOP),
    TOP_RIGHT(StampHorizontalAlign.RIGHT, StampVerticalAlign.TOP),
    MIDDLE_LEFT(StampHorizontalAlign.LEFT, StampVerticalAlign.MIDDLE),
    CENTER(StampHorizontalAlign.CENTER, StampVerticalAlign.MIDDLE),
    MIDDLE_RIGHT(StampHorizontalAlign.RIGHT, StampVerticalAlign.MIDDLE),
    BOTTOM_LEFT(StampHorizontalAlign.LEFT, StampVerticalAlign.BOTTOM),
    BOTTOM_CENTER(StampHorizontalAlign.CENTER, StampVerticalAlign.BOTTOM),
    BOTTOM_RIGHT(StampHorizontalAlign.RIGHT, StampVerticalAlign.BOTTOM),
}

enum class StampStyle(val label: String) {
    DARK_PILL("Dark translucent pill"),
    WHITE_SHADOW("White text with dark shadow"),
    CLASSIC_AMBER("Classic amber timestamp"),
}

enum class TextSizeStep(val label: String, val slider: Float) {
    SMALL("Small", 0f),
    MEDIUM("Medium", 0.5f),
    LARGE("Large", 1f),
}

data class StampSettings(
    val showDateTime: Boolean = true,
    val dateFormat: DateFormatPreset = DateFormatPreset.ISO,
    val showGps: Boolean = true,
    val gpsFormat: GpsFormat = GpsFormat.DECIMAL,
    val showCompass: Boolean = true,
    val customLabel: String = "",
    val missingRule: MissingMetadataRule = MissingMetadataRule.OMIT_MISSING,
    val textSize: Float = 0.5f,
    val corner: StampCorner = StampCorner.BOTTOM_RIGHT,
    val style: StampStyle = StampStyle.DARK_PILL,
)

data class PhotoMetadata(
    val dateTimeOriginal: LocalDateTime? = null,
    val offset: ZoneOffset? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val compassDegrees: Double? = null,
    val orientation: Int = 1,
    val mimeType: String? = null,
) {
    val hasDate: Boolean get() = dateTimeOriginal != null
    val hasGps: Boolean get() = latitude != null && longitude != null
    val hasCompass: Boolean get() = compassDegrees != null
}

data class MetadataOverride(
    val dateTime: LocalDateTime? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val compassDegrees: Double? = null,
    val title: String? = null,
    val skip: Boolean = false,
    val omitMissing: Boolean = false,
) {
    val hasAnyValue: Boolean
        get() = dateTime != null || latitude != null || longitude != null || compassDegrees != null || !title.isNullOrBlank()
}

data class ResolvedMetadata(
    val dateTimeOriginal: LocalDateTime?,
    val offset: ZoneOffset?,
    val latitude: Double?,
    val longitude: Double?,
    val compassDegrees: Double?,
)

enum class MissingField {
    DATE,
    GPS,
    COMPASS,
}

data class ImageFormat(
    val mimeType: String,
    val extension: String,
) {
    companion object {
        val JPEG = ImageFormat("image/jpeg", "jpg")
        val PNG = ImageFormat("image/png", "png")
        val WEBP = ImageFormat("image/webp", "webp")

        fun fromMimeOrName(mimeType: String?, displayName: String?): ImageFormat {
            val mime = mimeType?.lowercase().orEmpty()
            val name = displayName?.lowercase().orEmpty()
            return when {
                mime.contains("png") || name.endsWith(".png") -> PNG
                mime.contains("webp") || name.endsWith(".webp") -> WEBP
                else -> JPEG
            }
        }
    }
}
