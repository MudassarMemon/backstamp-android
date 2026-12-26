package com.retroactive.timestamper.domain

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal TIFF/EXIF reader used when [androidx.exifinterface.media.ExifInterface]
 * skips a GPS or Exif IFD because of a non-zero next-IFD pointer.
 */
object RawExifReader {
    data class RawExif(
        val dateTimeOriginal: String? = null,
        val offsetTimeOriginal: String? = null,
        val latitude: Double? = null,
        val longitude: Double? = null,
        val compassDegrees: Double? = null,
        val compassRef: String? = null,
        val orientation: Int? = null,
    )

    fun read(file: File): RawExif {
        return try {
            read(file.readBytes())
        } catch (_: Exception) {
            RawExif()
        }
    }

    fun read(bytes: ByteArray): RawExif {
        val tiff = extractTiff(bytes) ?: return RawExif()
        if (tiff.size < 8) return RawExif()
        val order = when {
            tiff[0] == 'I'.code.toByte() && tiff[1] == 'I'.code.toByte() -> ByteOrder.LITTLE_ENDIAN
            tiff[0] == 'M'.code.toByte() && tiff[1] == 'M'.code.toByte() -> ByteOrder.BIG_ENDIAN
            else -> return RawExif()
        }
        val buf = ByteBuffer.wrap(tiff).order(order)
        val ifd0 = buf.getInt(4)
        val ifd0Tags = readIfd(buf, ifd0)
        val orientation = ifd0Tags[0x0112]?.let { readShort(buf, it) }
        val dateTime = ifd0Tags[0x0132]?.let { readAscii(buf, it) }
        val exifIfd = ifd0Tags[0x8769]?.let { readLong(buf, it) }
        val gpsIfd = ifd0Tags[0x8825]?.let { readLong(buf, it) }

        val exifTags = exifIfd?.let { readIfd(buf, it) }.orEmpty()
        val gpsTags = gpsIfd?.let { readIfd(buf, it) }.orEmpty()

        val dateOriginal = exifTags[0x9003]?.let { readAscii(buf, it) } ?: dateTime
        val offset = exifTags[0x9011]?.let { readAscii(buf, it) }
            ?: exifTags[0x9010]?.let { readAscii(buf, it) }
            ?: ifd0Tags[0x9010]?.let { readAscii(buf, it) }

        val latRef = gpsTags[0x0001]?.let { readAscii(buf, it) }
        val lat = gpsTags[0x0002]?.let { readRationals(buf, it) }
        val lonRef = gpsTags[0x0003]?.let { readAscii(buf, it) }
        val lon = gpsTags[0x0004]?.let { readRationals(buf, it) }
        val direction = gpsTags[0x0011]?.let { readRationals(buf, it)?.firstOrNull() }
        val directionRef = gpsTags[0x0010]?.let { readAscii(buf, it) }

        return RawExif(
            dateTimeOriginal = dateOriginal,
            offsetTimeOriginal = offset,
            latitude = dmsToDecimal(lat, latRef, latitude = true),
            longitude = dmsToDecimal(lon, lonRef, latitude = false),
            compassDegrees = direction,
            compassRef = directionRef,
            orientation = orientation,
        )
    }

    private fun extractTiff(bytes: ByteArray): ByteArray? {
        extractPngExif(bytes)?.let { return it }
        extractWebpExif(bytes)?.let { return it }
        if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) {
            // Not a JPEG; ExifInterface/file callers still try TIFF from the start.
            if (bytes.size > 8 && (bytes[0] == 'I'.code.toByte() || bytes[0] == 'M'.code.toByte())) {
                return bytes
            }
            return findExifInContainer(bytes)
        }
        var i = 2
        while (i + 4 <= bytes.size) {
            if (bytes[i] != 0xFF.toByte()) break
            val marker = bytes[i + 1].toInt() and 0xFF
            if (marker == 0xDA || marker == 0xD9) break
            val len = ((bytes[i + 2].toInt() and 0xFF) shl 8) or (bytes[i + 3].toInt() and 0xFF)
            if (len < 2 || i + 2 + len > bytes.size) break
            if (marker == 0xE1 && len >= 8) {
                val start = i + 4
                if (bytes[start] == 'E'.code.toByte() &&
                    bytes[start + 1] == 'x'.code.toByte() &&
                    bytes[start + 2] == 'i'.code.toByte() &&
                    bytes[start + 3] == 'f'.code.toByte()
                ) {
                    return bytes.copyOfRange(start + 6, i + 2 + len)
                }
            }
            i += 2 + len
        }
        return findExifInContainer(bytes)
    }

    private fun extractPngExif(bytes: ByteArray): ByteArray? {
        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        if (bytes.size < 16 || !bytes.copyOfRange(0, 8).contentEquals(signature)) return null
        var index = 8
        while (index + 12 <= bytes.size) {
            val length = readBe32(bytes, index)
            if (length < 0 || index + 12 + length > bytes.size) return null
            val type = bytes.copyOfRange(index + 4, index + 8).toString(Charsets.US_ASCII)
            if (type == "eXIf") {
                return bytes.copyOfRange(index + 8, index + 8 + length)
            }
            index += 12 + length
        }
        return null
    }

    private fun extractWebpExif(bytes: ByteArray): ByteArray? {
        if (bytes.size < 16) return null
        if (!bytes.copyOfRange(0, 4).contentEquals("RIFF".toByteArray())) return null
        if (!bytes.copyOfRange(8, 12).contentEquals("WEBP".toByteArray())) return null
        var index = 12
        while (index + 8 <= bytes.size) {
            val fourCc = bytes.copyOfRange(index, index + 4).toString(Charsets.US_ASCII)
            val size = readLe32(bytes, index + 4)
            if (size < 0 || index + 8 + size > bytes.size) return null
            if (fourCc == "EXIF") {
                val payload = bytes.copyOfRange(index + 8, index + 8 + size)
                return stripExifPrefix(payload)
            }
            index += 8 + size + (size and 1)
        }
        return null
    }

    private fun stripExifPrefix(payload: ByteArray): ByteArray {
        if (payload.size >= 6 &&
            payload[0] == 'E'.code.toByte() &&
            payload[1] == 'x'.code.toByte() &&
            payload[2] == 'i'.code.toByte() &&
            payload[3] == 'f'.code.toByte()
        ) {
            return payload.copyOfRange(6, payload.size)
        }
        return payload
    }

    private fun readBe32(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
    }

    private fun readLe32(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun findExifInContainer(bytes: ByteArray): ByteArray? {
        val needle = byteArrayOf('E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte(), 0, 0)
        outer@ for (i in 0 until bytes.size - needle.size - 8) {
            for (j in needle.indices) {
                if (bytes[i + j] != needle[j]) continue@outer
            }
            return bytes.copyOfRange(i + 6, bytes.size)
        }
        return null
    }

    private data class IfdEntry(val type: Int, val count: Int, val valueOffset: Int, val inline: ByteArray)

    private fun readIfd(buf: ByteBuffer, offset: Int): Map<Int, IfdEntry> {
        if (offset < 0 || offset + 2 > buf.capacity()) return emptyMap()
        val count = buf.getShort(offset).toInt() and 0xFFFF
        if (count > 256) return emptyMap()
        val tags = mutableMapOf<Int, IfdEntry>()
        var p = offset + 2
        repeat(count) {
            if (p + 12 > buf.capacity()) return tags
            val tag = buf.getShort(p).toInt() and 0xFFFF
            val type = buf.getShort(p + 2).toInt() and 0xFFFF
            val n = buf.getInt(p + 4)
            val inline = ByteArray(4)
            buf.position(p + 8)
            buf.get(inline)
            val valueOffset = ByteBuffer.wrap(inline).order(buf.order()).int
            tags[tag] = IfdEntry(type, n, valueOffset, inline)
            p += 12
        }
        return tags
    }

    private fun typeSize(type: Int): Int = when (type) {
        1, 2, 7 -> 1
        3 -> 2
        4, 9 -> 4
        5, 10 -> 8
        else -> 1
    }

    private fun payload(buf: ByteBuffer, entry: IfdEntry): ByteArray? {
        val size = typeSize(entry.type) * entry.count
        if (size <= 0 || size > 1_000_000) return null
        return if (size <= 4) {
            entry.inline.copyOf(size)
        } else {
            val off = entry.valueOffset
            if (off < 0 || off + size > buf.capacity()) null
            else ByteArray(size).also {
                buf.position(off)
                buf.get(it)
            }
        }
    }

    private fun readAscii(buf: ByteBuffer, entry: IfdEntry): String? {
        val data = payload(buf, entry) ?: return null
        return data.toString(Charsets.US_ASCII).trim { it <= ' ' || it == '\u0000' }.ifBlank { null }
    }

    private fun readShort(buf: ByteBuffer, entry: IfdEntry): Int? {
        val data = payload(buf, entry) ?: return null
        if (data.size < 2) return null
        return ByteBuffer.wrap(data).order(buf.order()).short.toInt() and 0xFFFF
    }

    private fun readLong(buf: ByteBuffer, entry: IfdEntry): Int? {
        val data = payload(buf, entry) ?: return null
        if (data.size < 4) return null
        return ByteBuffer.wrap(data).order(buf.order()).int
    }

    private fun readRationals(buf: ByteBuffer, entry: IfdEntry): List<Double>? {
        val data = payload(buf, entry) ?: return null
        val bb = ByteBuffer.wrap(data).order(buf.order())
        val values = mutableListOf<Double>()
        repeat(entry.count) {
            if (bb.remaining() < 8) return@repeat
            val num = bb.int.toLong() and 0xFFFFFFFFL
            val den = bb.int.toLong() and 0xFFFFFFFFL
            values += if (den == 0L) 0.0 else num.toDouble() / den.toDouble()
        }
        return values.ifEmpty { null }
    }

    private fun dmsToDecimal(dms: List<Double>?, ref: String?, latitude: Boolean): Double? {
        if (dms.isNullOrEmpty()) return null
        var value = dms[0] + dms.getOrElse(1) { 0.0 } / 60.0 + dms.getOrElse(2) { 0.0 } / 3600.0
        val hemisphere = ref?.trim()?.uppercase()
        if (hemisphere == "S" || hemisphere == "W") value = -value
        if (latitude && value !in -90.0..90.0) return null
        if (!latitude && value !in -180.0..180.0) return null
        return value
    }
}
