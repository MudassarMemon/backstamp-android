package com.retroactive.timestamper.ui.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import com.retroactive.timestamper.imaging.OrientationNormalizer
import java.io.File
import kotlin.math.max

object ThumbnailCache {
    private const val MAX_SIDE_PX = 384

    private val cache = object : LruCache<String, ImageBitmap>(cacheSizeKb()) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    fun get(uri: String): ImageBitmap? = cache.get(uri)

    fun load(uri: String, file: File): ImageBitmap? {
        get(uri)?.let { return it }
        val decoded = decodeThumbnail(file) ?: return null
        cache.put(uri, decoded)
        return decoded
    }

    fun remove(uri: String) {
        cache.remove(uri)
    }

    fun clear() {
        cache.evictAll()
    }

    private fun decodeThumbnail(file: File): ImageBitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val longest = max(bounds.outWidth, bounds.outHeight)
        while (longest / sample > MAX_SIDE_PX) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return OrientationNormalizer.normalize(decoded, orientation).asImageBitmap()
    }

    private fun cacheSizeKb(): Int {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        return (maxKb / 8).coerceIn(4 * 1024, 24 * 1024)
    }
}
