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
    fun allNinePlacementsDrawStampInk() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        StampCorner.entries.forEach { corner ->
            val input = File(context.cacheDir, "place_${corner.name}.jpg")
            val bitmap = android.graphics.Bitmap.createBitmap(400, 300, android.graphics.Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(android.graphics.Color.rgb(230, 230, 230))
            FileOutputStream(input).use { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
            bitmap.recycle()
            val output = File(context.cacheDir, "place_${corner.name}_stamped.jpg")
            engine.stamp(
                inputFile = input,
                outputFile = output,
                settings = StampSettings(
                    showGps = false,
                    showCompass = false,
                    corner = corner,
                    style = com.retroactive.timestamper.domain.StampStyle.DARK_PILL,
                ),
                resolved = StampContent.resolve(
                    PhotoMetadata(dateTimeOriginal = LocalDateTime.of(2026, 1, 1, 17, 5)),
                    null,
                ),
                omitMissing = true,
                format = ImageFormat.JPEG,
                sourceMetadata = PhotoMetadata(orientation = 1),
            )
            val stamped = BitmapFactory.decodeFile(output.absolutePath)
            assertTrue("$corner should draw stamp ink", regionHasStampInk(stamped, corner))
            stamped.recycle()
        }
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
        return regionHasStampInk(bitmap, corner)
    }

    private fun regionHasStampInk(bitmap: android.graphics.Bitmap, corner: StampCorner): Boolean {
        val x = when (corner.horizontal) {
            com.retroactive.timestamper.domain.StampHorizontalAlign.LEFT -> 18
            com.retroactive.timestamper.domain.StampHorizontalAlign.CENTER -> bitmap.width / 2
            com.retroactive.timestamper.domain.StampHorizontalAlign.RIGHT -> bitmap.width - 18
        }
        val y = when (corner.vertical) {
            com.retroactive.timestamper.domain.StampVerticalAlign.TOP -> 18
            com.retroactive.timestamper.domain.StampVerticalAlign.MIDDLE -> bitmap.height / 2
            com.retroactive.timestamper.domain.StampVerticalAlign.BOTTOM -> bitmap.height - 18
        }
        val pixel = bitmap.getPixel(x.coerceIn(0, bitmap.width - 1), y.coerceIn(0, bitmap.height - 1))
        val r = android.graphics.Color.red(pixel)
        val g = android.graphics.Color.green(pixel)
        val b = android.graphics.Color.blue(pixel)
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
