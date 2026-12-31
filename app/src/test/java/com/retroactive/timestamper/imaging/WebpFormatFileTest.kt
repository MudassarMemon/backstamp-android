package com.retroactive.timestamper.imaging

import com.retroactive.timestamper.domain.ImageFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WebpFormatFileTest {
    @Test
    fun fileScanReadsOnlyRiffChunkHeaders() {
        val lossless = writeTemp(webpChunk("VP8L", byteArrayOf(0x2F, 0, 0, 0, 0, 1, 2, 3)))
        val lossy = writeTemp(webpChunk("VP8 ", byteArrayOf(0, 0, 0, 0, 9, 9, 9)))
        val extendedLossless = writeTemp(
            webpFile(
                "VP8X" to byteArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
                "VP8L" to byteArrayOf(0x2F, 1, 0, 0, 0),
            ),
        )
        assertTrue(WebpFormat.isLossless(lossless))
        assertFalse(WebpFormat.isLossless(lossy))
        assertTrue(WebpFormat.isLossless(extendedLossless))
        assertTrue(WebpFormat.isLossless(lossless.readBytes()))
        val plan = WebpFormat.encodePlan(ImageFormat.WEBP, lossless, sdkInt = 34)
        assertTrue(plan.lossless)
        assertEquals(100, plan.quality)
        val jpegPlan = WebpFormat.encodePlan(ImageFormat.JPEG, lossless, sdkInt = 34)
        assertFalse(jpegPlan.lossless)
        assertEquals(92, jpegPlan.quality)
    }

    private fun writeTemp(bytes: ByteArray): File {
        return File.createTempFile("webp-scan", ".webp").apply {
            writeBytes(bytes)
            deleteOnExit()
        }
    }

    private fun webpChunk(fourCc: String, payload: ByteArray): ByteArray {
        return webpFile(fourCc to payload)
    }

    private fun webpFile(vararg chunks: Pair<String, ByteArray>): ByteArray {
        val body = chunks.fold(ByteArray(0)) { acc, (fourCc, payload) ->
            val pad = if (payload.size % 2 == 1) byteArrayOf(0) else byteArrayOf()
            acc + fourCc.toByteArray(Charsets.US_ASCII) + le32(payload.size) + payload + pad
        }
        val riffSize = 4 + body.size
        return "RIFF".toByteArray() + le32(riffSize) + "WEBP".toByteArray() + body
    }

    private fun le32(value: Int): ByteArray {
        return byteArrayOf(
            (value and 0xFF).toByte(),
            ((value shr 8) and 0xFF).toByte(),
            ((value shr 16) and 0xFF).toByte(),
            ((value shr 24) and 0xFF).toByte(),
        )
    }
}
