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
    val compassRef: String? = null,
    val orientation: Int = 1,
    val mimeType: String? = null,
) {
    val hasDate: Boolean get() = dateTimeOriginal != null
    val hasGps: Boolean get() = latitude != null && longitude != null
    val hasCompass: Boolean get() = compassDegrees != null
}

sealed class OverrideField<T> {
    class Unset<T> : OverrideField<T>() {
        override fun equals(other: Any?): Boolean = other is Unset<*>
        override fun hashCode(): Int = 0
        override fun toString(): String = "Unset"
    }

    class Cleared<T> : OverrideField<T>() {
        override fun equals(other: Any?): Boolean = other is Cleared<*>
        override fun hashCode(): Int = 1
        override fun toString(): String = "Cleared"
    }

    data class Value<T>(val value: T) : OverrideField<T>()

    fun resolve(original: T?): T? = when (this) {
        is Unset -> original
        is Cleared -> null
        is Value -> value
    }

    val isCleared: Boolean get() = this is Cleared
    val assigned: T? get() = (this as? Value)?.value

    companion object {
        fun <T> unset(): OverrideField<T> = Unset()
        fun <T> cleared(): OverrideField<T> = Cleared()
    }
}

fun <T> T?.asOverride(): OverrideField<T> {
    return if (this == null) OverrideField.cleared() else OverrideField.Value(this)
}

data class MetadataOverride(
    val dateTime: OverrideField<LocalDateTime> = OverrideField.Unset(),
    val latitude: OverrideField<Double> = OverrideField.Unset(),
    val longitude: OverrideField<Double> = OverrideField.Unset(),
    val compassDegrees: OverrideField<Double> = OverrideField.Unset(),
    val title: String? = null,
    val locationLabel: String? = null,
    val skip: Boolean = false,
    val omitMissing: Boolean = false,
) {
    val hasAnyValue: Boolean
        get() = dateTime is OverrideField.Value || latitude is OverrideField.Value ||
            longitude is OverrideField.Value || compassDegrees is OverrideField.Value ||
            !title.isNullOrBlank() || !locationLabel.isNullOrBlank()
}

data class ResolvedMetadata(
    val dateTimeOriginal: LocalDateTime?,
    val offset: ZoneOffset?,
    val latitude: Double?,
    val longitude: Double?,
    val compassDegrees: Double?,
    val locationLabel: String? = null,
    val compassRef: String? = null,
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
        val HEIC = ImageFormat("image/heic", "heic")
        val HEIF = ImageFormat("image/heif", "heif")

        fun fromMimeOrName(mimeType: String?, displayName: String?): ImageFormat {
            val mime = mimeType?.lowercase().orEmpty()
            val name = displayName?.lowercase().orEmpty()
            return when {
                mime.contains("png") || name.endsWith(".png") -> PNG
                mime.contains("webp") || name.endsWith(".webp") -> WEBP
                mime.contains("heic") || name.endsWith(".heic") -> HEIC
                mime.contains("heif") || name.endsWith(".heif") -> HEIF
                else -> JPEG
            }
        }
    }

    fun isHeifFamily(): Boolean {
        return mimeType.contains("heic") || mimeType.contains("heif") ||
            extension == "heic" || extension == "heif"
    }

    fun outputFormat(): ImageFormat {
        return if (isHeifFamily()) JPEG else this
    }
}
