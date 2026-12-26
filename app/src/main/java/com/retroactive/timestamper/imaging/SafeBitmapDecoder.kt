package com.retroactive.timestamper.imaging

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import java.io.File
import kotlin.math.max

data class DecodedBitmap(
    val bitmap: Bitmap,
    val sampleSize: Int,
    val originalWidth: Int,
    val originalHeight: Int,
)

object SafeBitmapDecoder {
    fun decode(file: File): DecodedBitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight
        val sample = if (width > 0 && height > 0) chooseSampleSize(width, height) else 1
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: decodeWithImageDecoder(file)
            ?: error("Unable to decode ${file.name}")
        return DecodedBitmap(
            bitmap = bitmap,
            sampleSize = sample,
            originalWidth = if (width > 0) width else bitmap.width,
            originalHeight = if (height > 0) height else bitmap.height,
        )
    }

    private fun decodeWithImageDecoder(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT < 28) return null
        return try {
            val decoded = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
            if (decoded.config == Bitmap.Config.ARGB_8888 && decoded.isMutable) {
                decoded
            } else {
                decoded.copy(Bitmap.Config.ARGB_8888, true).also {
                    if (it != decoded) decoded.recycle()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun chooseSampleSize(width: Int, height: Int): Int {
        val runtime = Runtime.getRuntime()
        val used = runtime.totalMemory() - runtime.freeMemory()
        val available = (runtime.maxMemory() - used).coerceAtLeast(8L * 1024L * 1024L)
        // Source + oriented copy + stamped output, plus overhead.
        val budget = (available * 0.42).toLong()
        var sample = 1
        while (sample < 32) {
            val w = max(1, width / sample)
            val h = max(1, height / sample)
            val bytes = w.toLong() * h.toLong() * 4L * 3L
            if (bytes <= budget) break
            sample *= 2
        }
        return sample
    }
}
