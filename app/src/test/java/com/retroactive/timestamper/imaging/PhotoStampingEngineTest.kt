package com.retroactive.timestamper.imaging

import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.retroactive.timestamper.domain.ImageFormat
import com.retroactive.timestamper.domain.PhotoMetadata
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampCorner
import com.retroactive.timestamper.domain.StampSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhotoStampingEngineTest {
    private val engine = PhotoStampingEngine()

    @Test
    fun stampsCopyWithoutTouchingOriginal() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val input = copyFixture("full_exif.jpg", File(context.cacheDir, "original.jpg"))
        val originalHash = sha256(input)
        val originalBytes = input.readBytes()
        val output = File(context.cacheDir, "stamped.jpg")
        val metadata = PhotoMetadata(
            dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 14, 55),
            latitude = 40.8257,
            longitude = -73.6982,
            compassDegrees = 42.0,
            orientation = 1,
        )
        val settings = StampSettings(corner = StampCorner.BOTTOM_RIGHT)
        val resolved = StampContent.resolve(metadata, null)
        val result = engine.stamp(
            inputFile = input,
            outputFile = output,
            settings = settings,
            resolved = resolved,
            omitMissing = false,
            format = ImageFormat.JPEG,
            sourceMetadata = metadata,
        )

        assertTrue(output.exists() && output.length() > 0)
        assertEquals(originalHash, sha256(input))
        assertTrue(originalBytes.contentEquals(input.readBytes()))
        assertEquals("jpg", result.format.extension)

        val stamped = BitmapFactory.decodeFile(output.absolutePath)
        assertEquals(result.width, stamped.width)
        assertEquals(result.height, stamped.height)
        assertTrue(cornerHasStampInk(stamped, StampCorner.BOTTOM_RIGHT))
        stamped.recycle()
    }

    @Test
    fun rotate90IsNormalizedUprightBeforeStamp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val input = copyFixture("rotate90.jpg", File(context.cacheDir, "rotate90.jpg"))
        val output = File(context.cacheDir, "rotate90_stamped.jpg")
        val metadata = PhotoMetadata(
            dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 9, 0),
            orientation = 6,
        )
        val result = engine.stamp(
            inputFile = input,
            outputFile = output,
            settings = StampSettings(showGps = false, showCompass = false, corner = StampCorner.TOP_LEFT),
            resolved = StampContent.resolve(metadata, null),
            omitMissing = true,
            format = ImageFormat.JPEG,
            sourceMetadata = metadata,
        )
        // Source fixture is 320x240 with orientation 6, so upright output is 240x320.
        assertEquals(240, result.width)
        assertEquals(320, result.height)
        val stamped = BitmapFactory.decodeFile(output.absolutePath)
        assertEquals(240, stamped.width)
        assertEquals(320, stamped.height)
        stamped.recycle()
    }

    @Test
    fun preservesPngFormat() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val png = File(context.cacheDir, "source.png")
        val bitmap = android.graphics.Bitmap.createBitmap(200, 160, android.graphics.Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.rgb(30, 90, 160))
        FileOutputStream(png).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val output = File(context.cacheDir, "stamped.png")
        engine.stamp(
            inputFile = png,
            outputFile = output,
            settings = StampSettings(showGps = false, showCompass = false),
            resolved = StampContent.resolve(
                PhotoMetadata(dateTimeOriginal = LocalDateTime.of(2026, 12, 25, 10, 0)),
                null,
            ),
            omitMissing = true,
            format = ImageFormat.PNG,
            sourceMetadata = PhotoMetadata(orientation = 1),
        )
        val header = output.readBytes().take(8).toByteArray()
        val pngMagic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertTrue(header.contentEquals(pngMagic))
    }

    private fun cornerHasStampInk(bitmap: android.graphics.Bitmap, corner: StampCorner): Boolean {
        val x = if (corner == StampCorner.BOTTOM_RIGHT || corner == StampCorner.TOP_RIGHT) {
            bitmap.width - 12
        } else {
            12
        }
        val y = if (corner == StampCorner.BOTTOM_RIGHT || corner == StampCorner.BOTTOM_LEFT) {
            bitmap.height - 12
        } else {
            12
        }
        val pixel = bitmap.getPixel(x, y)
        val r = android.graphics.Color.red(pixel)
        val g = android.graphics.Color.green(pixel)
        val b = android.graphics.Color.blue(pixel)
        // Dark pill or high-contrast stamp should darken the corner relative to a bright photo.
        return (r + g + b) < 720
    }

    private fun copyFixture(name: String, dest: File): File {
        javaClass.classLoader!!.getResourceAsStream("fixtures/$name").use { input ->
            requireNotNull(input)
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        return dest
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(file.readBytes())
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
