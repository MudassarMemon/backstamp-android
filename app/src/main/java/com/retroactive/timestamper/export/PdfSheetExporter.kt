package com.retroactive.timestamper.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

data class PdfPhoto(
    val file: File,
    val caption: String,
)

class PdfSheetExporter {
    fun export(photos: List<PdfPhoto>, outputFile: File, title: String): File {
        require(photos.isNotEmpty()) { "PDF export needs at least one stamped photo" }
        return try {
            exportWithPdfDocument(photos, outputFile, title)
        } catch (_: Exception) {
            FallbackPdfWriter.export(photos, outputFile, title)
        }
    }

    private fun exportWithPdfDocument(photos: List<PdfPhoto>, outputFile: File, title: String): File {
        val document = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 36f
            val headerHeight = 42f
            val captionHeight = 28f
            val gap = 16f
            val slotHeight = (pageHeight - margin * 2 - headerHeight - gap) / 2f

            photos.chunked(2).forEachIndexed { pageIndex, pagePhotos ->
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    textSize = 16f
                    isFakeBoldText = true
                }
                val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#475569")
                    textSize = 11f
                }
                canvas.drawText(title, margin, margin + 16f, titlePaint)
                canvas.drawText(
                    "Page ${pageIndex + 1} of ${((photos.size + 1) / 2)}",
                    margin,
                    margin + 34f,
                    metaPaint,
                )

                pagePhotos.forEachIndexed { slot, photo ->
                    val top = margin + headerHeight + slot * (slotHeight + gap)
                    drawPhotoSlot(
                        canvas = canvas,
                        photo = photo,
                        left = margin,
                        top = top,
                        width = pageWidth - margin * 2,
                        height = slotHeight,
                        captionHeight = captionHeight,
                    )
                }
                document.finishPage(page)
            }

            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { document.writeTo(it) }
            runCatching { PdfDocumentInfo.write(outputFile, title, MediaStoreExporter.APP_BRAND) }
        } finally {
            document.close()
        }
        return outputFile
    }

    private fun drawPhotoSlot(
        canvas: Canvas,
        photo: PdfPhoto,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        captionHeight: Float,
    ) {
        val imageHeight = height - captionHeight
        val bitmap = decodeForPdf(photo.file)
        try {
            val scale = min(width / bitmap.width, imageHeight / bitmap.height)
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val dx = left + (width - drawW) / 2f
            val dy = top + (imageHeight - drawH) / 2f
            val dest = RectF(dx, dy, dx + drawW, dy + drawH)
            canvas.drawBitmap(bitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
        }
        canvas.drawText(photo.caption, left, top + imageHeight + 18f, captionPaint)
    }

    private fun decodeForPdf(file: File): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        val maxSide = 1400
        while ((bounds.outWidth / sample) > maxSide || (bounds.outHeight / sample) > maxSide) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, options)
            ?: error("Unable to decode ${file.name} for PDF")
    }
}
