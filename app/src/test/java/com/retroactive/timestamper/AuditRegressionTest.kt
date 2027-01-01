package com.retroactive.timestamper

import android.graphics.Bitmap
import android.graphics.Color
import android.view.Surface
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.retroactive.timestamper.capture.CaptureFix
import com.retroactive.timestamper.capture.CaptureRotation
import com.retroactive.timestamper.capture.CapturedPhotoWriter
import com.retroactive.timestamper.domain.ApplyToBatch
import com.retroactive.timestamper.domain.BatchPhotoDetails
import com.retroactive.timestamper.domain.CompassExif
import com.retroactive.timestamper.domain.ExifMetadataParser
import com.retroactive.timestamper.domain.GpsFormat
import com.retroactive.timestamper.domain.ImageFormat
import com.retroactive.timestamper.domain.ImportDedupe
import com.retroactive.timestamper.domain.LocationFormatter
import com.retroactive.timestamper.domain.MetadataOverride
import com.retroactive.timestamper.domain.MissingField
import com.retroactive.timestamper.domain.OverrideField
import com.retroactive.timestamper.domain.PhotoMetadata
import com.retroactive.timestamper.domain.RawExifReader
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.TimestampFormatter
import com.retroactive.timestamper.export.OwnedExportGuard
import com.retroactive.timestamper.imaging.PhotoStampingEngine
import com.retroactive.timestamper.imaging.WebpFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.LocalDateTime
import java.util.zip.CRC32

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditRegressionTest {
    private val engine = PhotoStampingEngine()
    private val parser = ExifMetadataParser()

    @Test
    fun clearedOverridesStayOmittedAndApplyToBatchCopiesClearedState() {
        val metadata = PhotoMetadata(
            dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 14, 55),
            latitude = 40.8257,
            longitude = -73.6982,
            compassDegrees = 42.0,
        )
        val cleared = MetadataOverride(
            dateTime = OverrideField.cleared(),
            latitude = OverrideField.cleared(),
            longitude = OverrideField.cleared(),
            compassDegrees = OverrideField.cleared(),
        )
        val resolved = StampContent.resolve(metadata, cleared)
        assertNull(resolved.dateTimeOriginal)
        assertNull(resolved.latitude)
        assertNull(resolved.longitude)
        assertNull(resolved.compassDegrees)
        val settings = StampSettings()
        assertTrue(StampContent.lines(settings, resolved, omitMissing = true).isEmpty())
        assertEquals(
            listOf(MissingField.DATE, MissingField.GPS),
            StampContent.missingFields(settings, resolved),
        )

        val applied = ApplyToBatch.apply(
            listOf(
                BatchPhotoDetails("a", metadata, cleared),
                BatchPhotoDetails("b", metadata),
            ),
            "a",
        )
        applied.forEach { photo ->
            val copied = StampContent.resolve(photo.metadata, photo.override)
            assertNull(copied.dateTimeOriginal)
            assertNull(copied.latitude)
            assertNull(copied.compassDegrees)
        }
        val unset = StampContent.resolve(metadata, MetadataOverride())
        assertEquals(metadata.dateTimeOriginal, unset.dateTimeOriginal)
        assertEquals(42.0, unset.compassDegrees)
    }

    @Test
    fun compassWritesRationalAndPreservesDirectionRef() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = jpegFile(context.cacheDir, "capture.jpg")
        val original = ExifInterface(file)
        original.setAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION_REF, "T")
        original.saveAttributes()

        val attached = CapturedPhotoWriter.attachTelemetry(
            file,
            CaptureFix(latitude = 40.7, longitude = -74.0, compassDegrees = 42.0),
            LocalDateTime.of(2026, 12, 25, 14, 55),
        )

        val reread = ExifInterface(file)
        val rawDirection = reread.getAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION)
        assertNotNull(rawDirection)
        assertTrue(rawDirection!!.contains("/"))
        assertEquals(42.0, ExifMetadataParser.parseCompass(rawDirection)!!, 0.02)
        assertEquals("T", reread.getAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION_REF))
        assertEquals("T", attached.compassRef)
        assertEquals(42.0, parser.parse(file).compassDegrees!!, 0.2)
        assertEquals(42.0, RawExifReader.read(file).compassDegrees!!, 0.2)
        assertEquals("T", RawExifReader.read(file).compassRef)
        assertEquals("4200/100", CompassExif.directionRational(42.0))
        assertEquals("M", CompassExif.normalizeRef(null))

        val magnetic = jpegFile(context.cacheDir, "capture_default_ref.jpg")
        CapturedPhotoWriter.attachTelemetry(
            magnetic,
            CaptureFix(compassDegrees = 10.0),
            LocalDateTime.of(2026, 12, 25, 14, 55),
        )
        assertEquals("M", ExifInterface(magnetic).getAttribute(ExifInterface.TAG_GPS_IMG_DIRECTION_REF))
    }

    @Test
    fun heicAndHeifAreDetectedAndStampOutAsJpeg() {
        assertEquals(ImageFormat.HEIC, ImageFormat.fromMimeOrName("image/heic", "shot.heic"))
        assertEquals(ImageFormat.HEIF, ImageFormat.fromMimeOrName("image/heif", "shot.heif"))
        assertEquals(ImageFormat.HEIC, ImageFormat.fromMimeOrName(null, "IMG_0001.HEIC"))
        assertEquals(ImageFormat.JPEG, ImageFormat.HEIC.outputFormat())
        assertEquals("image/heic", ExifMetadataParser.guessMime("photo.heic"))

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val input = copyFixture("full_exif.jpg", File(context.cacheDir, "source.heic"))
        val output = File(context.cacheDir, "stamped_from_heic.jpg")
        val result = engine.stamp(
            inputFile = input,
            outputFile = output,
            settings = StampSettings(showGps = false, showCompass = false),
            resolved = StampContent.resolve(
                PhotoMetadata(dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 10, 0)),
                null,
            ),
            omitMissing = true,
            format = ImageFormat.HEIC,
            sourceMetadata = PhotoMetadata(orientation = 1),
        )
        assertEquals(ImageFormat.JPEG, result.format)
        val header = output.readBytes().take(2).toByteArray()
        assertEquals(0xFF.toByte(), header[0])
        assertEquals(0xD8.toByte(), header[1])
    }

    @Test
    fun stampedPngKeepsReadableExif() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val png = File(context.cacheDir, "source.png")
        val bitmap = Bitmap.createBitmap(180, 140, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(20, 80, 140))
        FileOutputStream(png).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val output = File(context.cacheDir, "stamped.png")
        val metadata = PhotoMetadata(
            dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 14, 55),
            latitude = 40.8257,
            longitude = -73.6982,
            compassDegrees = 42.0,
            compassRef = "T",
        )
        engine.stamp(
            inputFile = png,
            outputFile = output,
            settings = StampSettings(),
            resolved = StampContent.resolve(metadata, null),
            omitMissing = true,
            format = ImageFormat.PNG,
            sourceMetadata = metadata,
        )
        val parsed = parser.parse(output, "image/png")
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 55), parsed.dateTimeOriginal)
        assertEquals(40.8257, parsed.latitude!!, 0.01)
        assertEquals(42.0, parsed.compassDegrees!!, 0.2)
        assertEquals("T", parsed.compassRef)
        val raw = RawExifReader.read(output)
        assertEquals("2026:12:25 14:55:00", raw.dateTimeOriginal)
        assertEquals(42.0, raw.compassDegrees!!, 0.2)
    }

    @Test
    fun subsecondExifDateTimesParse() {
        val expected = LocalDateTime.of(2026, 12, 25, 14, 55, 0)
        assertEquals(expected, TimestampFormatter.parseExifDateTime("2026:12:25 14:55:00.123"))
        assertEquals(expected, TimestampFormatter.parseExifDateTime("2026-12-25T14:55:00.9"))
    }

    @Test
    fun oneAndTwoComponentGpsRationalsParse() {
        assertEquals(40.0, ExifMetadataParser.parseCoord("40/1", "N", latitude = true)!!, 0.0001)
        assertEquals(40.5, ExifMetadataParser.parseCoord("40/1,30/1", "N", latitude = true)!!, 0.0001)
        assertEquals(-73.0, ExifMetadataParser.parseCoord("73/1", "W", latitude = false)!!, 0.0001)

        val jpeg = jpegWithGpsRationals(degreesOnly = true)
        val raw = RawExifReader.read(jpeg)
        assertEquals(40.0, raw.latitude!!, 0.0001)
        assertEquals(-73.0, raw.longitude!!, 0.0001)
    }

    @Test
    fun documentPickerUrisAreDedupedByMediaKey() {
        val existing = listOf("content://media/external/images/media/42")
        val incoming = listOf(
            "content://media/external/images/media/42?requireOriginal=1",
            "content://com.android.providers.media.documents/document/image%3A7",
            "content://com.android.providers.media.documents/document/image%3A7",
        )
        assertEquals(
            listOf("content://com.android.providers.media.documents/document/image%3A7"),
            ImportDedupe.unseen(existing, incoming),
        )
    }

    @Test
    fun rawExifReaderFindsPngAndWebpExifChunks() {
        val tiff = jpegTiff(copyFixture("full_exif.jpg", tempFile("full_exif.jpg")))
        val png = pngWithExif(tiff)
        val webp = webpWithExif(tiff)
        val pngRaw = RawExifReader.read(png)
        val webpRaw = RawExifReader.read(webp)
        assertEquals("2026:12:25 14:55:00", pngRaw.dateTimeOriginal)
        assertEquals(42.0, pngRaw.compassDegrees!!, 0.2)
        assertEquals("2026:12:25 14:55:00", webpRaw.dateTimeOriginal)
        assertEquals(42.0, webpRaw.compassDegrees!!, 0.2)
    }

    @Test
    fun losslessWebpIsDetectedAndPreserved() {
        val losslessHeader = webpChunk("VP8L", byteArrayOf(0x2F, 0, 0, 0, 0))
        val lossyHeader = webpChunk("VP8 ", byteArrayOf(0, 0, 0, 0))
        assertTrue(WebpFormat.isLossless(losslessHeader))
        assertFalse(WebpFormat.isLossless(lossyHeader))

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val source = copyFixture("lossless.webp", File(context.cacheDir, "lossless.webp"))
        val lossySource = copyFixture("lossy.webp", File(context.cacheDir, "lossy.webp"))
        assertTrue(WebpFormat.isLossless(source.readBytes()))
        assertFalse(WebpFormat.isLossless(lossySource.readBytes()))
        val losslessPlan = WebpFormat.encodePlan(ImageFormat.WEBP, source.readBytes(), sdkInt = 34)
        assertEquals(android.graphics.Bitmap.CompressFormat.WEBP_LOSSLESS, losslessPlan.compressFormat)
        assertEquals(100, losslessPlan.quality)
        assertTrue(losslessPlan.lossless)
        val olderPlan = WebpFormat.encodePlan(ImageFormat.WEBP, source.readBytes(), sdkInt = 29)
        assertEquals(android.graphics.Bitmap.CompressFormat.WEBP, olderPlan.compressFormat)
        assertEquals(100, olderPlan.quality)
        val lossyPlan = WebpFormat.encodePlan(ImageFormat.WEBP, lossySource.readBytes(), sdkInt = 34)
        assertEquals(android.graphics.Bitmap.CompressFormat.WEBP_LOSSY, lossyPlan.compressFormat)
        assertEquals(92, lossyPlan.quality)
        assertFalse(lossyPlan.lossless)

        val output = File(context.cacheDir, "lossless_stamped.webp")
        engine.stamp(
            inputFile = source,
            outputFile = output,
            settings = StampSettings(showGps = false, showCompass = false),
            resolved = StampContent.resolve(
                PhotoMetadata(dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 11, 0)),
                null,
            ),
            omitMissing = true,
            format = ImageFormat.WEBP,
            sourceMetadata = PhotoMetadata(orientation = 1),
        )
        assertTrue(output.exists() && output.length() > 0)
        val decoded = android.graphics.BitmapFactory.decodeFile(output.absolutePath)
        assertNotNull(decoded)
        decoded.recycle()
    }

    @Test
    fun sampleCoordinateShortcutStaysOnSettingsPreview() {
        val lat = LocationFormatter.SAMPLE_LATITUDE
        val lon = LocationFormatter.SAMPLE_LONGITUDE
        assertEquals("New York", LocationFormatter.formatSettingsPreview(lat, lon, GpsFormat.CITY))
        val live = LocationFormatter.format(lat, lon, GpsFormat.CITY)
        assertTrue(live.isNotBlank())
        assertEquals(
            StampContent.lines(
                StampSettings(showDateTime = false, showCompass = false, gpsFormat = GpsFormat.CITY),
                StampContent.resolve(PhotoMetadata(latitude = lat, longitude = lon), null),
                omitMissing = true,
                settingsPreview = true,
            ).single(),
            "New York",
        )
    }

    @Test
    fun deleteOwnershipFailsClosedWithoutVerifiedExportPath() {
        assertFalse(OwnedExportGuard.isOwnedPath(null, null))
        assertFalse(OwnedExportGuard.isOwnedPath("", " "))
        assertFalse(OwnedExportGuard.isOwnedPath("DCIM/Camera", "/storage/emulated/0/DCIM/Camera/IMG_1.jpg"))
        assertFalse(OwnedExportGuard.isOwnedPath("Pictures/OtherApp", null))
        assertFalse(OwnedExportGuard.isOwnedPath("UNKNOWN", null))
        assertFalse(OwnedExportGuard.isOwnedPath(null, "UNKNOWN"))
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Backstamp/", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Retroactive Photo Timestamper/", null))
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Pictures/Backstamp/stamp.jpg",
            ),
        )
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Pictures/Retroactive Photo Timestamper/stamp.jpg",
            ),
        )
        assertTrue(OwnedExportGuard.isOwnedPath("Documents/Backstamp", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Documents/Retroactive Photo Timestamper", null))
        assertEquals(Surface.ROTATION_0, CaptureRotation.target(null))
        assertEquals(Surface.ROTATION_90, CaptureRotation.target(Surface.ROTATION_90))
    }

    private fun jpegFile(dir: File, name: String): File {
        val file = File(dir, name)
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(80, 80, 80))
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bitmap.recycle()
        return file
    }

    private fun copyFixture(name: String, dest: File): File {
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name").use { input ->
            requireNotNull(input)
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        return dest
    }

    private fun tempFile(name: String): File {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return File(context.cacheDir, name)
    }

    private fun jpegTiff(file: File): ByteArray {
        val bytes = file.readBytes()
        var i = 2
        while (i + 4 <= bytes.size) {
            if (bytes[i] != 0xFF.toByte()) break
            val marker = bytes[i + 1].toInt() and 0xFF
            if (marker == 0xDA || marker == 0xD9) break
            val len = ((bytes[i + 2].toInt() and 0xFF) shl 8) or (bytes[i + 3].toInt() and 0xFF)
            if (marker == 0xE1) {
                return bytes.copyOfRange(i + 10, i + 2 + len)
            }
            i += 2 + len
        }
        error("JPEG fixture has no EXIF TIFF")
    }

    private fun pngWithExif(tiff: ByteArray): ByteArray {
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        return signature + pngChunk("eXIf", tiff) + pngChunk("IEND", byteArrayOf())
    }

    private fun pngChunk(type: String, data: ByteArray): ByteArray {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        val crc = CRC32().apply {
            update(typeBytes)
            update(data)
        }.value.toInt()
        return ByteBuffer.allocate(12 + data.size).order(ByteOrder.BIG_ENDIAN)
            .putInt(data.size)
            .put(typeBytes)
            .put(data)
            .putInt(crc)
            .array()
    }

    private fun webpWithExif(tiff: ByteArray): ByteArray = webpChunk("EXIF", tiff)

    private fun webpChunk(fourCc: String, payload: ByteArray): ByteArray {
        val padded = payload.size + (payload.size and 1)
        val riffSize = 4 + 8 + padded
        val out = ByteBuffer.allocate(12 + 8 + padded).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray())
        out.putInt(riffSize)
        out.put("WEBP".toByteArray())
        out.put(fourCc.toByteArray())
        out.putInt(payload.size)
        out.put(payload)
        if (payload.size and 1 == 1) out.put(0)
        return out.array()
    }

    private fun jpegWithGpsRationals(degreesOnly: Boolean): ByteArray {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = jpegFile(context.cacheDir, "gps_short.jpg")
        val exif = ExifInterface(file)
        if (degreesOnly) {
            exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, "40/1")
            exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "73/1")
            exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "W")
        }
        exif.saveAttributes()
        return file.readBytes()
    }
}
