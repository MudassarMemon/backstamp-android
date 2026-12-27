package com.retroactive.timestamper.export

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SavedPdfViewerTest {
    private val savedUri = "content://media/external/file/42"

    @Test
    fun viewIntentUsesActionViewContentUriPdfMimeAndReadGrant() {
        val intent = SavedPdfViewer.viewIntent(savedUri)
        assertNotNull(intent)
        assertEquals(Intent.ACTION_VIEW, intent!!.action)
        assertEquals(savedUri, intent.data.toString())
        assertEquals("application/pdf", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals("content", intent.data?.scheme)
    }

    @Test
    fun doesNotOpenOnCancelFailureOrFileUri() {
        assertFalse(SavedPdfViewer.shouldOpen(SavedPdfViewer.Outcome.Cancelled))
        assertFalse(SavedPdfViewer.shouldOpen(SavedPdfViewer.Outcome.Failed("disk full")))
        assertNull(SavedPdfViewer.intentFor(SavedPdfViewer.Outcome.Cancelled))
        assertNull(SavedPdfViewer.intentFor(SavedPdfViewer.Outcome.Failed("write failed")))
        assertNull(SavedPdfViewer.viewIntent("file:///sdcard/Documents/batch.pdf"))
        assertFalse(
            SavedPdfViewer.shouldOpen(
                SavedPdfViewer.Outcome.Saved("file:///sdcard/Documents/batch.pdf", "batch.pdf"),
            ),
        )
    }

    @Test
    fun opensOncePerSuccessfulExport() {
        val opener = PdfOpenOnce()
        val saved = SavedPdfViewer.Outcome.Saved(savedUri, "timestamper_abcd1234.pdf")
        val first = opener.take("export-1", saved)
        val again = opener.take("export-1", saved)
        val nextExport = opener.take("export-2", saved)
        assertNotNull(first)
        assertNull(again)
        assertNotNull(nextExport)
        assertNull(opener.take("export-3", SavedPdfViewer.Outcome.Cancelled))
        assertNull(opener.take("export-4", SavedPdfViewer.Outcome.Failed("nope")))
        assertEquals(
            "PDF saved to Documents/Retroactive Photo Timestamper/timestamper_abcd1234.pdf.",
            SavedPdfViewer.savedWhereMessage("timestamper_abcd1234.pdf"),
        )
    }
}
