package com.retroactive.timestamper.capture

import androidx.exifinterface.media.ExifInterface
import com.retroactive.timestamper.domain.PhotoMetadata
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

object CapturedPhotoWriter {
    fun attachTelemetry(file: File, fix: CaptureFix, capturedAt: LocalDateTime = LocalDateTime.now()): PhotoMetadata {
        val offset = ZoneId.systemDefault().rules.getOffset(capturedAt)
        try {
            val exif = ExifInterface(file)
            val stamp = "%04d:%02d:%02d %02d:%02d:%02d".format(
                capturedAt.year,
                capturedAt.monthValue,
                capturedAt.dayOfMonth,
                capturedAt.hour,
                capturedAt.minute,
                capturedAt.second,
            )
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, stamp)
            exif.setAttribute(ExifInterface.TAG_DATETIME, stamp)
            val offsetText = if (offset.id == "Z") "+00:00" else offset.id
            exif.setAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL, offsetText)
            if (fix.latitude != null && fix.longitude != null) {
                exif.setLatLong(fix.latitude, fix.longitude)
            }
            fix.compassDegrees?.let { heading ->
                exif.setAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION, heading.toString())
                exif.setAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION_REF, "M")
            }
            exif.saveAttributes()
        } catch (_: Exception) {
        }
        return PhotoMetadata(
            dateTimeOriginal = capturedAt,
            offset = offset,
            latitude = fix.latitude,
            longitude = fix.longitude,
            compassDegrees = fix.compassDegrees,
            orientation = 1,
            mimeType = "image/jpeg",
        )
    }
}
