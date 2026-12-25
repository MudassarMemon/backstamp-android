package com.retroactive.timestamper.domain

import java.time.LocalDateTime
import java.time.ZoneOffset

enum class DateFormatPreset(val label: String, val patternHint: String) {
    ISO("YYYY-MM-DD HH:mm", "2026-01-01 17:05"),
    US("MM/DD/YYYY h:mm a", "01/01/2026 5:05 PM"),
    MEDIUM("MMM d, yyyy • h:mm a", "Jan 1, 2026 • 5:05 PM"),
    FULL_ORDINAL("MMMM d, yyyy h:mm a", "January 1st, 2026 5:05 PM"),
}

enum class GpsFormat(val label: String) {
    DECIMAL("Decimal Degrees"),
    DMS("Degrees Minutes Seconds"),
}

enum class MissingMetadataRule(val title: String, val subtitle: String) {
    ASK_MANUAL(
        "Ask / Flag for Manual Review",
        "Flag photos missing enabled fields so you can fill them in before stamping.",
    ),
    OMIT_MISSING(
        "Omit Missing Fields",
        "Stamp whatever metadata is available and leave missing lines off the photo.",
    ),
    SKIP_PHOTO(
        "Skip Photos Missing Enabled Fields",
        "Leave photos unstamped when any enabled field is missing.",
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
    val showTimezone: Boolean = false,
    val showGps: Boolean = true,
    val gpsFormat: GpsFormat = GpsFormat.DECIMAL,
    val showCompass: Boolean = true,
    val customLabel: String = "",
    val missingRule: MissingMetadataRule = MissingMetadataRule.ASK_MANUAL,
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
    val skip: Boolean = false,
    val omitMissing: Boolean = false,
) {
    val hasAnyValue: Boolean
        get() = dateTime != null || latitude != null || longitude != null || compassDegrees != null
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
