package com.retroactive.timestamper.imaging

import android.graphics.Bitmap
import androidx.exifinterface.media.ExifInterface
import com.retroactive.timestamper.domain.CompassExif
import com.retroactive.timestamper.domain.ExifMetadataParser
import com.retroactive.timestamper.domain.ImageFormat
import com.retroactive.timestamper.domain.PhotoMetadata
import com.retroactive.timestamper.domain.ResolvedMetadata
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampSettings
import java.io.File
import java.io.FileOutputStream

data class StampResult(
    val outputFile: File,
    val format: ImageFormat,
    val width: Int,
    val height: Int,
    val sampleSize: Int,
    val lines: List<String>,
)

class PhotoStampingEngine(
    private val parser: ExifMetadataParser = ExifMetadataParser(),
) {
    fun stamp(
        inputFile: File,
        outputFile: File,
        settings: StampSettings,
        resolved: ResolvedMetadata,
        omitMissing: Boolean,
        format: ImageFormat,
        sourceMetadata: PhotoMetadata? = null,
        photoTitle: String? = null,
    ): StampResult {
        val metadata = sourceMetadata ?: parser.parse(inputFile, format.mimeType)
        val decoded = SafeBitmapDecoder.decode(inputFile)
        var working = decoded.bitmap
        try {
            working = OrientationNormalizer.normalize(working, metadata.orientation)
            if (!working.isMutable) {
                val mutable = working.copy(Bitmap.Config.ARGB_8888, true)
                if (mutable != working) {
                    working.recycle()
                    working = mutable
                }
            }
            val lines = StampContent.lines(settings, resolved, omitMissing, photoTitle)
            StampCanvasRenderer.draw(working, lines, settings)
            val encodeFormat = format.outputFormat()
            writeBitmap(working, outputFile, encodeFormat, inputFile)
            writeOutputExif(outputFile, encodeFormat, resolved, metadata)
            return StampResult(
                outputFile = outputFile,
                format = encodeFormat,
                width = working.width,
                height = working.height,
                sampleSize = decoded.sampleSize,
                lines = lines,
            )
        } finally {
            if (!working.isRecycled) working.recycle()
        }
    }

    private fun writeBitmap(bitmap: Bitmap, outputFile: File, format: ImageFormat, sourceFile: File) {
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { out ->
            val plan = WebpFormat.encodePlan(format, sourceFile.readBytes())
            if (!bitmap.compress(plan.compressFormat, plan.quality, out)) {
                error("Failed to encode ${format.mimeType}")
            }
        }
    }

    private fun writeOutputExif(
        outputFile: File,
        format: ImageFormat,
        resolved: ResolvedMetadata,
        source: PhotoMetadata,
    ) {
        if (format != ImageFormat.JPEG && format != ImageFormat.WEBP && format != ImageFormat.PNG) return
        try {
            val exif = ExifInterface(outputFile)
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString(),
            )
            resolved.dateTimeOriginal?.let { date ->
                val stamp = "%04d:%02d:%02d %02d:%02d:%02d".format(
                    date.year,
                    date.monthValue,
                    date.dayOfMonth,
                    date.hour,
                    date.minute,
                    date.second,
                )
                exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, stamp)
                exif.setAttribute(ExifInterface.TAG_DATETIME, stamp)
            }
            (resolved.offset ?: source.offset)?.let { offset ->
                val raw = if (offset.id == "Z") "+00:00" else offset.id
                exif.setAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL, raw)
            }
            if (resolved.latitude != null && resolved.longitude != null) {
                exif.setLatLong(resolved.latitude, resolved.longitude)
            }
            resolved.compassDegrees?.let { heading ->
                exif.setAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION, CompassExif.directionRational(heading))
                exif.setAttribute(
                    ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
                    CompassExif.normalizeRef(resolved.compassRef ?: source.compassRef),
                )
            }
            exif.saveAttributes()
        } catch (_: Exception) {
            // Visual stamp is the source of truth; EXIF rewrite is best-effort.
        }
    }
}
