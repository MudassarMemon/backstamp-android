package com.retroactive.timestamper.export

import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Minimal offline PDF writer used when [android.graphics.pdf.PdfDocument] cannot
 * open a native document (for example under Robolectric). Device builds still
 * prefer PdfDocument.
 */
object FallbackPdfWriter {
    fun export(photos: List<PdfPhoto>, outputFile: File, title: String): File {
        val pages = photos.chunked(2)
        val objects = mutableListOf<ByteArray>()
        fun add(obj: ByteArray): Int {
            objects += obj
            return objects.size
        }

        val catalogId = 1
        val pagesId = 2
        val infoId = 3
        objects += ByteArray(0) // placeholder catalog
        objects += ByteArray(0) // placeholder pages
        objects += ByteArray(0) // placeholder info

        val pageIds = mutableListOf<Int>()
        pages.forEachIndexed { pageIndex, pagePhotos ->
            val imageIds = pagePhotos.map { photo ->
                val jpeg = jpegBytes(photo.file)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
                val header = (
                    "<< /Type /XObject /Subtype /Image /Width ${bounds.outWidth} /Height ${bounds.outHeight} " +
                        "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.size} >>\nstream\n"
                    ).toByteArray(Charsets.US_ASCII)
                val footer = "\nendstream".toByteArray(Charsets.US_ASCII)
                add(header + jpeg + footer)
            }
            val content = pageContent(title, pageIndex, pages.size, pagePhotos, imageIds)
            val contentId = add(
                "<< /Length ${content.size} >>\nstream\n".toByteArray(Charsets.US_ASCII) +
                    content +
                    "\nendstream".toByteArray(Charsets.US_ASCII),
            )
            val xobjects = imageIds.mapIndexed { index, id -> "/Im$index $id 0 R" }.joinToString(" ")
            val pageId = add(
                (
                    "<< /Type /Page /Parent $pagesId 0 R /MediaBox [0 0 595 842] " +
                        "/Contents $contentId 0 R /Resources << /XObject << $xobjects >> " +
                        "/Font << /F1 ${0} 0 R >> >> >>"
                    ).toByteArray(Charsets.US_ASCII),
            )
            pageIds += pageId
        }

        val fontId = add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>".toByteArray(Charsets.US_ASCII))
        // Patch page font references now that the font object id is known.
        pageIds.forEach { pageId ->
            val raw = objects[pageId - 1].toString(Charsets.US_ASCII).replace("/F1 0 0 R", "/F1 $fontId 0 R")
            objects[pageId - 1] = raw.toByteArray(Charsets.US_ASCII)
        }

        val kids = pageIds.joinToString(" ") { "$it 0 R" }
        objects[catalogId - 1] = "<< /Type /Catalog /Pages $pagesId 0 R >>".toByteArray(Charsets.US_ASCII)
        objects[pagesId - 1] =
            "<< /Type /Pages /Kids [$kids] /Count ${pageIds.size} >>".toByteArray(Charsets.US_ASCII)
        objects[infoId - 1] = (
            "<< /Title (${escape(title)}) /Creator (${escape(MediaStoreExporter.APP_BRAND)}) " +
                "/Producer (${escape(MediaStoreExporter.APP_BRAND)}) >>"
            ).toByteArray(Charsets.US_ASCII)

        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
        val offsets = mutableListOf(0)
        objects.forEachIndexed { index, body ->
            offsets += out.size()
            out.write("${index + 1} 0 obj\n".toByteArray(Charsets.US_ASCII))
            out.write(body)
            out.write("\nendobj\n".toByteArray(Charsets.US_ASCII))
        }
        val xref = out.size()
        out.write("xref\n0 ${objects.size + 1}\n".toByteArray(Charsets.US_ASCII))
        out.write("0000000000 65535 f \n".toByteArray(Charsets.US_ASCII))
        for (i in 1..objects.size) {
            out.write(String.format(Locale.US, "%010d 00000 n \n", offsets[i]).toByteArray(Charsets.US_ASCII))
        }
        out.write(
            "trailer\n<< /Size ${objects.size + 1} /Root $catalogId 0 R /Info $infoId 0 R >>\nstartxref\n$xref\n%%EOF\n"
                .toByteArray(Charsets.US_ASCII),
        )
        outputFile.parentFile?.mkdirs()
        FileOutputStream(outputFile).use { it.write(out.toByteArray()) }
        return outputFile
    }

    private fun pageContent(
        title: String,
        pageIndex: Int,
        pageCount: Int,
        photos: List<PdfPhoto>,
        imageIds: List<Int>,
    ): ByteArray {
        val sb = StringBuilder()
        sb.append("BT /F1 16 Tf 36 800 Td (${escape(title)}) Tj ET\n")
        sb.append("BT /F1 11 Tf 36 782 Td (Page ${pageIndex + 1} of $pageCount) Tj ET\n")
        photos.forEachIndexed { slot, photo ->
            val top = if (slot == 0) 430f else 70f
            sb.append("q 500 0 0 300 48 $top cm /Im$slot Do Q\n")
            sb.append("BT /F1 11 Tf 36 ${top - 18} Td (${escape(photo.caption)}) Tj ET\n")
        }
        return sb.toString().toByteArray(Charsets.US_ASCII)
    }

    private fun jpegBytes(file: File): ByteArray {
        val raw = file.readBytes()
        if (raw.size > 3 && raw[0] == 0xFF.toByte() && raw[1] == 0xD8.toByte()) return raw
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: error("Unable to decode ${file.name}")
        val stream = ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, stream)
        bitmap.recycle()
        return stream.toByteArray()
    }

    private fun escape(text: String): String {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
            .map { if (it.code in 32..126) it else '?' }
            .joinToString("")
    }
}
