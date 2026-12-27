package com.retroactive.timestamper.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.retroactive.timestamper.data.BatchIndexRepository
import com.retroactive.timestamper.data.ExportBatchRecord
import com.retroactive.timestamper.data.ExportPhotoRecord
import com.retroactive.timestamper.export.BatchDeleter
import com.retroactive.timestamper.export.ExportDeleteOutcome
import com.retroactive.timestamper.export.OwnedExportDeleter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExportSelectionTest {
    private val allIds = listOf("batch-a", "batch-b", "batch-c")

    @Test
    fun longPressEntersSelectionWithThatBatchSelected() {
        val selection = ExportSelection().enter("batch-b")
        assertTrue(selection.active)
        assertEquals(setOf("batch-b"), selection.selectedIds)
        assertEquals(1, selection.count)
        assertTrue(selection.canDelete())
    }

    @Test
    fun tappingTogglesSelectionByBatchId() {
        val started = ExportSelection().enter("batch-a")
        val added = started.toggle("batch-c")
        assertEquals(setOf("batch-a", "batch-c"), added.selectedIds)
        val removed = added.toggle("batch-a")
        assertEquals(setOf("batch-c"), removed.selectedIds)
        assertTrue(removed.active)
        assertFalse(removed.toggle("batch-c").canDelete())
    }

    @Test
    fun selectAllThenDeselectAllKeepsSelectionMode() {
        val selected = ExportSelection().enter("batch-a").selectAll(allIds)
        assertTrue(selected.allSelected(allIds))
        assertEquals(allIds.toSet(), selected.selectedIds)
        val cleared = selected.deselectAll()
        assertTrue(cleared.active)
        assertTrue(cleared.selectedIds.isEmpty())
        assertFalse(cleared.canDelete())
        assertFalse(cleared.allSelected(allIds))
    }

    @Test
    fun cancelClearsSelectionAndLeavesSelectionMode() {
        val cancelled = ExportSelection().enter("batch-a").toggle("batch-b").cancel()
        assertFalse(cancelled.active)
        assertTrue(cancelled.selectedIds.isEmpty())
        assertEquals(0, cancelled.count)
        assertFalse(cancelled.canDelete())
    }

    @Test
    fun bulkDeleteRemovesEachSelectedBatchThroughOwnedDeletePath() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val index = BatchIndexRepository(context)
        val ownedPhoto = "content://media/external/images/media/sel-11"
        val ownedPdf = "content://media/external/file/sel-22"
        val ownedPhotoB = "content://media/external/images/media/sel-12"
        val original = "content://media/external/images/media/sel-99"
        val store = RecordingOwnedStore(
            owned = mutableSetOf(ownedPhoto, ownedPdf, ownedPhotoB),
            foreign = mutableSetOf(original),
        )
        index.upsert(batch("sel-batch-a", ownedPhoto, ownedPdf))
        index.upsert(batch("sel-batch-b", ownedPhotoB, null))
        index.upsert(batch("sel-batch-c", original, null))

        val selection = ExportSelection().enter("sel-batch-a").toggle("sel-batch-b")
        assertEquals(
            "Delete 2 batches and their stamped copies? Your original photos won't be affected.",
            ExportSelection.bulkDeletePrompt(selection.count),
        )

        val deleter = BatchDeleter(index, store)
        selection.selectedIds.forEach { id -> deleter.delete(id) }

        val remaining = index.load().map { it.id }
        assertFalse(remaining.contains("sel-batch-a"))
        assertFalse(remaining.contains("sel-batch-b"))
        assertTrue(remaining.contains("sel-batch-c"))
        assertTrue(store.deleted.contains(ownedPhoto))
        assertTrue(store.deleted.contains(ownedPdf))
        assertTrue(store.deleted.contains(ownedPhotoB))
        assertFalse(store.deleted.contains(original))
        assertTrue(store.foreign.contains(original))
        assertFalse(selection.cancel().active)
    }

    private fun batch(id: String, photoUri: String, pdfUri: String?): ExportBatchRecord {
        return ExportBatchRecord(
            id = id,
            createdAtEpochMs = 1L,
            photos = listOf(ExportPhotoRecord(photoUri, "$id.jpg", "image/jpeg", "")),
            pdfUri = pdfUri,
            pdfName = pdfUri?.let { "$id.pdf" },
        )
    }
}

private class RecordingOwnedStore(
    val owned: MutableSet<String>,
    val foreign: MutableSet<String>,
    val deleted: MutableSet<String> = mutableSetOf(),
) : OwnedExportDeleter {
    override fun deleteOwnedExport(uriString: String): ExportDeleteOutcome {
        if (uriString in foreign) return ExportDeleteOutcome.SKIPPED_NOT_OWNED
        return if (owned.remove(uriString)) {
            deleted += uriString
            ExportDeleteOutcome.DELETED
        } else {
            ExportDeleteOutcome.ALREADY_GONE
        }
    }
}
