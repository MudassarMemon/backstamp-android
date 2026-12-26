package com.retroactive.timestamper.domain

import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.InputStream

class ExifMetadataParser {
    fun parse(file: File, mimeType: String? = null): PhotoMetadata {
        val mime = mimeType ?: guessMime(file.name)
        val fromExif = try {
            parse(ExifInterface(file), mime)
        } catch (_: Exception) {
            PhotoMetadata(mimeType = mime)
        }
        return mergeRaw(fromExif, RawExifReader.read(file), mime)
    }

    fun parse(stream: InputStream, mimeType: String? = null): PhotoMetadata {
        val bytes = stream.readBytes()
        val fromExif = try {
            parse(ExifInterface(bytes.inputStream()), mimeType)
        } catch (_: Exception) {
            PhotoMetadata(mimeType = mimeType)
        }
        return mergeRaw(fromExif, RawExifReader.read(bytes), mimeType)
    }

    private fun mergeRaw(primary: PhotoMetadata, raw: RawExifReader.RawExif, mimeType: String?): PhotoMetadata {
        return primary.copy(
            dateTimeOriginal = primary.dateTimeOriginal ?: TimestampFormatter.parseExifDateTime(raw.dateTimeOriginal),
            offset = primary.offset ?: TimestampFormatter.parseExifOffset(raw.offsetTimeOriginal),
            latitude = primary.latitude ?: raw.latitude,
            longitude = primary.longitude ?: raw.longitude,
            compassDegrees = primary.compassDegrees ?: CompassFormatter.normalize(raw.compassDegrees),
            compassRef = primary.compassRef ?: raw.compassRef,
            orientation = if (primary.orientation != 1) {
                primary.orientation
            } else {
                OrientationTransform.sanitize(raw.orientation ?: primary.orientation)
            },
            mimeType = mimeType ?: primary.mimeType,
        )
    }

    fun parse(exif: ExifInterface, mimeType: String? = null): PhotoMetadata {
        val dateRaw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        val offsetRaw = exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_DIGITIZED)
            ?: exif.getAttribute(ExifInterface.TAG_OFFSET_TIME)

        val latLong = FloatArray(2)
        @Suppress("DEPRECATION")
        val hasLatLong = exif.getLatLong(latLong)
        val latitude = if (hasLatLong) latLong[0].toDouble() else parseCoord(
            exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE),
            exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF),
            latitude = true,
        )
        val longitude = if (hasLatLong) latLong[1].toDouble() else parseCoord(
            exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE),
            exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF),
            latitude = false,
        )

        val compass = parseCompass(
            exif.getAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION)
                ?: exif.getAttribute(ExifInterface.TAG_GPS_DEST_BEARING),
        )
        val compassRef = exif.getAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION_REF)

        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )

        val validLat = latitude?.takeIf { GpsFormatter.isValidCoordinate(it, longitude ?: 0.0) || it in -90.0..90.0 }
        val validLon = longitude?.takeIf { it in -180.0..180.0 }

        return PhotoMetadata(
            dateTimeOriginal = TimestampFormatter.parseExifDateTime(dateRaw),
            offset = TimestampFormatter.parseExifOffset(offsetRaw),
            latitude = validLat,
            longitude = validLon,
            compassDegrees = compass,
            compassRef = compassRef,
            orientation = OrientationTransform.sanitize(orientation),
            mimeType = mimeType,
        )
    }

    companion object {
        fun parseRationalTriplet(raw: String?): Triple<Double, Double, Double>? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.isEmpty() || parts.size > 3) return null
            val values = parts.map { parseRational(it) ?: return null }
            return Triple(
                values[0],
                values.getOrElse(1) { 0.0 },
                values.getOrElse(2) { 0.0 },
            )
        }

        fun parseRational(raw: String): Double? {
            val token = raw.trim()
            if (token.isEmpty()) return null
            return try {
                if (token.contains("/")) {
                    val (num, den) = token.split("/", limit = 2)
                    val denominator = den.trim().toDouble()
                    if (denominator == 0.0) null else num.trim().toDouble() / denominator
                } else {
                    token.toDouble()
                }
            } catch (_: Exception) {
                null
            }
        }

        fun parseCoord(raw: String?, ref: String?, latitude: Boolean): Double? {
            val dms = parseRationalTriplet(raw) ?: return null
            var value = dms.first + dms.second / 60.0 + dms.third / 3600.0
            val hemisphere = ref?.trim()?.uppercase()
            if (hemisphere == "S" || hemisphere == "W") value = -value
            if (latitude && value !in -90.0..90.0) return null
            if (!latitude && value !in -180.0..180.0) return null
            return value
        }

        fun parseCompass(raw: String?): Double? {
            if (raw.isNullOrBlank()) return null
            val parsed = parseRational(raw) ?: raw.trim().toDoubleOrNull() ?: return null
            return CompassFormatter.normalize(parsed)
        }

        fun guessMime(name: String): String {
            val lower = name.lowercase()
            return when {
                lower.endsWith(".png") -> "image/png"
                lower.endsWith(".webp") -> "image/webp"
                lower.endsWith(".heic") -> "image/heic"
                lower.endsWith(".heif") -> "image/heif"
                else -> "image/jpeg"
            }
        }
    }
}
