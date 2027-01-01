package com.backstamp.app.export

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.backstamp.app.data.BatchIndexRepository
import com.backstamp.app.data.ExportBatchRecord
import com.backstamp.app.data.ExportPhotoRecord
import com.backstamp.app.domain.ImageFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BatchDeleterTest {
    @Test
    fun deletesOwnedCopiesAndRemovesBatchFromStore() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val store = FakeOwnedExportStore(
            owned = mutableSetOf(
                "content://media/external/images/media/11",
                "content://media/external/file/22",
            ),
        )
        val batch = ExportBatchRecord(
            id = "batch-owned",
            createdAtEpochMs = 1L,
            photos = listOf(
                ExportPhotoRecord(
                    uri = "content://media/external/images/media/11",
                    displayName = "owned_stamped.jpg",
                    mimeType = "image/jpeg",
                    caption = "caption",
                ),
            ),
            pdfUri = "content://media/external/file/22",
            pdfName = "owned.pdf",
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).delete(batch.id)

        assertTrue(result.removedFromStore)
        assertEquals(2, result.deletedFiles)
        assertEquals(0, result.alreadyGone)
        assertTrue(index.load().none { it.id == batch.id })
        assertTrue(store.owned.isEmpty())
        assertEquals(ExportDeleteOutcome.ALREADY_GONE, store.deleteOwnedExport(batch.photos.first().uri))
        assertEquals(ExportDeleteOutcome.ALREADY_GONE, store.deleteOwnedExport(batch.pdfUri!!))
    }

    @Test
    fun missingFilesStillRemoveBatchCleanly() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val store = FakeOwnedExportStore()
        val batch = ExportBatchRecord(
            id = "batch-missing",
            createdAtEpochMs = 2L,
            photos = listOf(
                ExportPhotoRecord(
                    uri = "content://media/external/images/media/999999",
                    displayName = "gone.jpg",
                    mimeType = "image/jpeg",
                    caption = "",
                ),
            ),
            pdfUri = "content://media/external/file/888888",
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).delete(batch.id)

        assertTrue(result.removedFromStore)
        assertEquals(0, result.deletedFiles)
        assertEquals(2, result.alreadyGone)
        assertTrue(index.load().none { it.id == batch.id })
    }

    @Test
    fun mixedGoneAndOwnedFilesStillClearTheBatch() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val store = FakeOwnedExportStore(
            owned = mutableSetOf("content://media/external/images/media/11"),
        )
        val batch = ExportBatchRecord(
            id = "batch-mixed",
            createdAtEpochMs = 4L,
            photos = listOf(
                ExportPhotoRecord("content://media/external/images/media/11", "kept.jpg", "image/jpeg", ""),
                ExportPhotoRecord("content://media/external/images/media/12", "gone.jpg", "image/jpeg", ""),
            ),
            pdfUri = "content://media/external/file/22",
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).delete(batch.id)

        assertTrue(result.removedFromStore)
        assertEquals(1, result.deletedFiles)
        assertEquals(2, result.alreadyGone)
        assertTrue(index.load().isEmpty())
    }

    @Test
    fun fakeStoreSkipsForeignUrisAndStillClearsIndex() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val original = "content://media/original/1"
        val store = FakeOwnedExportStore(foreign = mutableSetOf(original))
        val batch = ExportBatchRecord(
            id = "batch-foreign",
            createdAtEpochMs = 3L,
            photos = listOf(
                ExportPhotoRecord(original, "original.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).delete(batch.id)

        assertTrue(result.removedFromStore)
        assertEquals(0, result.deletedFiles)
        assertEquals(1, result.skippedForeign)
        assertTrue(store.foreign.contains(original))
        assertTrue(index.load().none { it.id == batch.id })
    }

    @Test
    fun deleterExceptionsStillRemoveBatchCleanly() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val batch = ExportBatchRecord(
            id = "batch-throw",
            createdAtEpochMs = 5L,
            photos = listOf(
                ExportPhotoRecord("content://media/external/images/media/1", "a.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)
        val files = OwnedExportDeleter { error("scoped storage refused delete") }

        val result = BatchDeleter(index, files).delete(batch.id)

        assertTrue(result.removedFromStore)
        assertEquals(1, result.alreadyGone)
        assertTrue(index.load().none { it.id == batch.id })
    }

    @Test
    fun mediaStoreDeleteNeverTouchesOriginalCacheFileAndSurvivesMissingUris() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val exporter = MediaStoreExporter(context)
        val index = BatchIndexRepository(context)
        val original = writeJpeg(context.cacheDir, "original.jpg")
        val originalBytes = original.readBytes()
        val saved = exporter.saveImage(original, "owned_stamped.jpg", ImageFormat.JPEG)
        val batch = ExportBatchRecord(
            id = "batch-mediastore",
            createdAtEpochMs = 6L,
            photos = listOf(
                ExportPhotoRecord(saved.uri.toString(), saved.displayName, saved.mimeType, ""),
                ExportPhotoRecord(
                    uri = "content://media/external/images/media/999999",
                    displayName = "gone.jpg",
                    mimeType = "image/jpeg",
                    caption = "",
                ),
            ),
            pdfUri = "content://media/external/file/888888",
        )
        index.upsert(batch)

        val result = BatchDeleter(index, exporter::deleteOwnedExport).delete(batch.id)

        assertTrue(result.removedFromStore)
        assertTrue(index.load().none { it.id == batch.id })
        assertTrue(original.exists())
        assertTrue(originalBytes.contentEquals(original.readBytes()))
        assertEquals(ExportDeleteOutcome.ALREADY_GONE, exporter.deleteOwnedExport(""))
        assertEquals(ExportDeleteOutcome.ALREADY_GONE, exporter.deleteOwnedExport("not-a-uri"))
    }

    @Test
    fun deletesSinglePhotoAndKeepsTheRestOfTheBatch() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val first = "content://media/external/images/media/11"
        val second = "content://media/external/images/media/12"
        val store = FakeOwnedExportStore(owned = mutableSetOf(first, second))
        val batch = ExportBatchRecord(
            id = "batch-one-photo",
            createdAtEpochMs = 7L,
            photos = listOf(
                ExportPhotoRecord(first, "one.jpg", "image/jpeg", ""),
                ExportPhotoRecord(second, "two.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).deletePhoto(batch.id, first)

        assertTrue(result.removedFromStore)
        assertFalse(result.batchRemoved)
        assertEquals(1, result.remainingPhotos)
        assertEquals(0, result.nextIndex)
        assertEquals(1, result.deletedFiles)
        val remaining = index.load().single { it.id == batch.id }
        assertEquals(listOf(second), remaining.photos.map { it.uri })
        assertTrue(store.owned.contains(second))
        assertFalse(store.owned.contains(first))
    }

    @Test
    fun deletingLastPhotoRemovesEmptyBatch() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val photo = "content://media/external/images/media/11"
        val pdf = "content://media/external/file/22"
        val store = FakeOwnedExportStore(owned = mutableSetOf(photo, pdf))
        val batch = ExportBatchRecord(
            id = "batch-last-photo",
            createdAtEpochMs = 8L,
            photos = listOf(ExportPhotoRecord(photo, "only.jpg", "image/jpeg", "")),
            pdfUri = pdf,
            pdfName = "only.pdf",
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).deletePhoto(batch.id, photo)

        assertTrue(result.removedFromStore)
        assertTrue(result.batchRemoved)
        assertEquals(0, result.remainingPhotos)
        assertTrue(index.load().none { it.id == batch.id })
        assertTrue(store.owned.isEmpty())
    }

    @Test
    fun missingSinglePhotoStillLeavesBatchClean() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val gone = "content://media/external/images/media/999999"
        val kept = "content://media/external/images/media/12"
        val store = FakeOwnedExportStore(owned = mutableSetOf(kept))
        val batch = ExportBatchRecord(
            id = "batch-missing-photo",
            createdAtEpochMs = 9L,
            photos = listOf(
                ExportPhotoRecord(gone, "gone.jpg", "image/jpeg", ""),
                ExportPhotoRecord(kept, "kept.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).deletePhoto(batch.id, gone)

        assertTrue(result.removedFromStore)
        assertFalse(result.batchRemoved)
        assertEquals(1, result.alreadyGone)
        assertEquals(listOf(kept), index.load().single().photos.map { it.uri })
        assertTrue(store.owned.contains(kept))
    }

    @Test
    fun unwritableLegacyRowsStayListedAndDoNotCrash() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val legacy = "content://media/external/images/media/77"
        val store = FakeOwnedExportStore(unwritable = mutableSetOf(legacy))
        val batch = ExportBatchRecord(
            id = "batch-legacy-unwritable",
            createdAtEpochMs = 11L,
            photos = listOf(
                ExportPhotoRecord(legacy, "legacy.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).delete(batch.id)

        assertFalse(result.removedFromStore)
        assertEquals(1, result.skippedUnwritable)
        assertEquals(legacy, index.load().single().photos.single().uri)
        assertEquals(ExportDeleteCopy.UNWRITABLE_BATCH.isNotBlank(), true)
    }

    @Test
    fun unwritablePhotoDeleteKeepsThePhotoAndDoesNotCrash() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val legacy = "content://media/external/images/media/88"
        val store = FakeOwnedExportStore(unwritable = mutableSetOf(legacy))
        val batch = ExportBatchRecord(
            id = "batch-legacy-photo",
            createdAtEpochMs = 12L,
            photos = listOf(
                ExportPhotoRecord(legacy, "legacy.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)

        val result = BatchDeleter(index, store).deletePhoto(batch.id, legacy)

        assertFalse(result.removedFromStore)
        assertFalse(result.batchRemoved)
        assertEquals(1, result.skippedUnwritable)
        assertEquals(1, index.load().single().photoCount)
    }

    @Test
    fun securityExceptionFromDeleterIsTreatedAsUnwritable() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val batch = ExportBatchRecord(
            id = "batch-security",
            createdAtEpochMs = 13L,
            photos = listOf(
                ExportPhotoRecord("content://media/external/images/media/99", "legacy.jpg", "image/jpeg", ""),
            ),
        )
        index.upsert(batch)
        val files = OwnedExportDeleter { throw SecurityException("old app owns this row") }

        val result = BatchDeleter(index, files).delete(batch.id)

        assertFalse(result.removedFromStore)
        assertEquals(1, result.skippedUnwritable)
        assertEquals(1, index.load().single().photoCount)
    }

    @Test
    fun ownedPathGuardRecognizesAppFoldersOnly() {
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Backstamp/", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Retroactive Photo Timestamper/", null))
        assertTrue(OwnedExportGuard.isOwnedPath(null, "/storage/emulated/0/Documents/Backstamp/a.pdf"))
        assertTrue(OwnedExportGuard.isOwnedPath(null, "/storage/emulated/0/Documents/Retroactive Photo Timestamper/a.pdf"))
        assertFalse(OwnedExportGuard.isOwnedPath("DCIM/Camera/", "/storage/emulated/0/DCIM/Camera/orig.jpg"))
    }

    private fun writeJpeg(dir: File, name: String): File {
        val file = File(dir, name)
        val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.rgb(20, 80, 140))
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        return file
    }
}

private class FakeOwnedExportStore(
    val owned: MutableSet<String> = mutableSetOf(),
    val foreign: MutableSet<String> = mutableSetOf(),
    val unwritable: MutableSet<String> = mutableSetOf(),
) : OwnedExportDeleter {
    override fun deleteOwnedExport(uriString: String): ExportDeleteOutcome {
        if (uriString in unwritable) return ExportDeleteOutcome.SKIPPED_UNWRITABLE
        if (uriString in foreign) return ExportDeleteOutcome.SKIPPED_NOT_OWNED
        return if (owned.remove(uriString)) {
            ExportDeleteOutcome.DELETED
        } else {
            ExportDeleteOutcome.ALREADY_GONE
        }
    }
}
