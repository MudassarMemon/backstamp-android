package com.retroactive.timestamper.imaging

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import com.retroactive.timestamper.domain.ImageFormat
import java.io.File
import java.io.RandomAccessFile

object WebpFormat {
    data class EncodePlan(
        val compressFormat: Bitmap.CompressFormat,
        val quality: Int,
        val lossless: Boolean,
    )

    fun isLossless(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        if (!bytes.copyOfRange(0, 4).contentEquals(RIFF)) return false
        if (!bytes.copyOfRange(8, 12).contentEquals(WEBP)) return false
        var index = 12
        while (index + 8 <= bytes.size) {
            val fourCc = bytes.copyOfRange(index, index + 4).toString(Charsets.US_ASCII)
            val size = chunkSize(bytes, index + 4)
            if (fourCc == "VP8L") return true
            if (fourCc == "VP8 ") return false
            if (size < 0) return false
            index += 8 + size + (size and 1)
        }
        return false
    }

    fun isLossless(file: File): Boolean {
        if (!file.exists() || file.length() < 16L) return false
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(12)
                if (raf.read(header) != 12) return false
                if (!header.copyOfRange(0, 4).contentEquals(RIFF)) return false
                if (!header.copyOfRange(8, 12).contentEquals(WEBP)) return false
                val chunkHeader = ByteArray(8)
                while (raf.filePointer + 8 <= raf.length()) {
                    raf.readFully(chunkHeader)
                    val fourCc = chunkHeader.copyOfRange(0, 4).toString(Charsets.US_ASCII)
                    val size = chunkSize(chunkHeader, 4)
                    if (fourCc == "VP8L") return true
                    if (fourCc == "VP8 ") return false
                    if (size < 0) return false
                    val skip = size.toLong() + (size and 1)
                    val next = raf.filePointer + skip
                    if (next > raf.length()) return false
                    raf.seek(next)
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun encodePlan(
        format: ImageFormat,
        sourceBytes: ByteArray,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): EncodePlan {
        return encodePlan(format, format == ImageFormat.WEBP && isLossless(sourceBytes), sdkInt)
    }

    fun encodePlan(
        format: ImageFormat,
        sourceFile: File,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): EncodePlan {
        val lossless = format == ImageFormat.WEBP && isLossless(sourceFile)
        return encodePlan(format, lossless, sdkInt)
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

    private fun encodePlan(format: ImageFormat, lossless: Boolean, sdkInt: Int): EncodePlan {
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

    private fun chunkSize(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private val RIFF = "RIFF".toByteArray()
    private val WEBP = "WEBP".toByteArray()
}
