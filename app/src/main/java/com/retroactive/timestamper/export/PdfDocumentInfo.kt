package com.retroactive.timestamper.export

import java.io.File
import java.util.Locale

/**
 * Writes Title / Creator / Producer into a PDF Info dictionary.
 * Used after [android.graphics.pdf.PdfDocument] because that API does not
 * expose document metadata.
 */
object PdfDocumentInfo {
    fun write(file: File, title: String, creator: String) {
        val original = file.readBytes()
        if (original.isEmpty()) return
        val text = original.toString(Charsets.ISO_8859_1)
        val startxref = lastStartXref(text) ?: return
        val trailer = trailerDict(text, startxref) ?: return
        val root = ROOT.find(trailer)?.groupValues?.get(1) ?: return
        val size = SIZE.find(trailer)?.groupValues?.get(1)?.toIntOrNull() ?: return
        val infoId = size
        val infoBody = "<< /Title (${escape(title)}) /Creator (${escape(creator)}) /Producer (${escape(creator)}) >>"
        val infoObject = "$infoId 0 obj\n$infoBody\nendobj\n"
        val appended = StringBuilder()
        appended.append(text)
        if (!text.endsWith("\n")) appended.append('\n')
        val infoOffset = appended.length
        appended.append(infoObject)
        val xrefOffset = appended.length
        appended.append("xref\n")
        appended.append("0 1\n")
        appended.append("0000000000 65535 f \n")
        appended.append("$infoId 1\n")
        appended.append(String.format(Locale.US, "%010d 00000 n \n", infoOffset))
        appended.append("trailer\n")
        appended.append("<< /Size ${infoId + 1} /Root $root /Prev $startxref /Info $infoId 0 R >>\n")
        appended.append("startxref\n$xrefOffset\n%%EOF\n")
        file.writeBytes(appended.toString().toByteArray(Charsets.ISO_8859_1))
    }

    private fun lastStartXref(text: String): Int? {
        val marker = "startxref"
        val index = text.lastIndexOf(marker)
        if (index < 0) return null
        val after = text.substring(index + marker.length).trimStart()
        val digits = after.takeWhile { it.isDigit() }
        return digits.toIntOrNull()
    }

    private fun trailerDict(text: String, startxref: Int): String? {
        val trailerIndex = text.lastIndexOf("trailer", startxref)
        if (trailerIndex < 0) return null
        val open = text.indexOf("<<", trailerIndex)
        val close = text.indexOf(">>", open)
        if (open < 0 || close < 0) return null
        return text.substring(open, close + 2)
    }

    private fun escape(text: String): String {
        return text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
            .map { if (it.code in 32..126) it else '?' }
            .joinToString("")
    }

    private val ROOT = Regex("/Root\\s+(\\d+\\s+\\d+\\s+R)")
    private val SIZE = Regex("/Size\\s+(\\d+)")
}
