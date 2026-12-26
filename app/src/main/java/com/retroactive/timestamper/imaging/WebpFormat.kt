package com.retroactive.timestamper.imaging

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import com.retroactive.timestamper.domain.ImageFormat

object WebpFormat {
    data class EncodePlan(
        val compressFormat: Bitmap.CompressFormat,
        val quality: Int,
        val lossless: Boolean,
    )

    fun isLossless(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        if (!bytes.copyOfRange(0, 4).contentEquals("RIFF".toByteArray())) return false
        if (!bytes.copyOfRange(8, 12).contentEquals("WEBP".toByteArray())) return false
        var index = 12
        while (index + 8 <= bytes.size) {
            val fourCc = bytes.copyOfRange(index, index + 4).toString(Charsets.US_ASCII)
            val size = (bytes[index + 4].toInt() and 0xFF) or
                ((bytes[index + 5].toInt() and 0xFF) shl 8) or
                ((bytes[index + 6].toInt() and 0xFF) shl 16) or
                ((bytes[index + 7].toInt() and 0xFF) shl 24)
            if (fourCc == "VP8L") return true
            if (fourCc == "VP8 ") return false
            if (size < 0) return false
            index += 8 + size + (size and 1)
        }
        return false
    }

    fun encodePlan(
        format: ImageFormat,
        sourceBytes: ByteArray,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): EncodePlan {
        val lossless = format == ImageFormat.WEBP && isLossless(sourceBytes)
        val compressFormat = when (format) {
            ImageFormat.PNG -> Bitmap.CompressFormat.PNG
            ImageFormat.WEBP -> webpCompressFormat(lossless, sdkInt)
            else -> Bitmap.CompressFormat.JPEG
        }
        val quality = when {
            format == ImageFormat.PNG || lossless -> 100
            else -> 92
        }
        return EncodePlan(compressFormat, quality, lossless)
    }

    @SuppressLint("NewApi")
    fun webpCompressFormat(lossless: Boolean, sdkInt: Int = Build.VERSION.SDK_INT): Bitmap.CompressFormat {
        return if (sdkInt >= 30) {
            if (lossless) Bitmap.CompressFormat.WEBP_LOSSLESS else Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }
}
