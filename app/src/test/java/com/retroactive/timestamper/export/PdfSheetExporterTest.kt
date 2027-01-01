package com.retroactive.timestamper.export

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PdfSheetExporterTest {
    @Test
    fun producesNonEmptyPdf() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val photo = File(context.cacheDir, "pdf_src.jpg")
        val bitmap = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(40, 110, 180))
        FileOutputStream(photo).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()

        val output = File(context.cacheDir, "sheet.pdf")
        PdfSheetExporter().export(
            photos = listOf(
                PdfPhoto(photo, "2026-12-25 14:55 · NE 42°"),
                PdfPhoto(photo, "Second photo"),
                PdfPhoto(photo, "Third photo"),
            ),
            outputFile = output,
            title = "Backstamp",
        )
        assertTrue(output.exists())
        assertTrue(output.length() > 100)
        val bytes = output.readBytes()
        val header = bytes.take(5).toByteArray().toString(Charsets.US_ASCII)
        assertTrue(header.startsWith("%PDF"))
        val pdfText = bytes.toString(Charsets.ISO_8859_1)
        assertTrue(pdfText.contains("Backstamp"))
    }
}
