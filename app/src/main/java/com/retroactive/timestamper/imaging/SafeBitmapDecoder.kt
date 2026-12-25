package com.retroactive.timestamper.imaging

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
        require(width > 0 && height > 0) { "Unable to read image bounds for ${file.name}" }

        val sample = chooseSampleSize(width, height)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: error("Unable to decode ${file.name}")
        return DecodedBitmap(
            bitmap = bitmap,
            sampleSize = sample,
            originalWidth = width,
            originalHeight = height,
        )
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
