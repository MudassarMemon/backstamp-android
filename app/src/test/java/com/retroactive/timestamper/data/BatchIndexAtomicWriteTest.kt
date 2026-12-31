package com.retroactive.timestamper.data

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BatchIndexAtomicWriteTest {
    @Test
    fun saveWritesThroughTempFileAndLeavesNoTmpBehind() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val index = BatchIndexRepository(context)
        val batch = ExportBatchRecord(
            id = "atomic-batch",
            createdAtEpochMs = 42L,
            photos = listOf(ExportPhotoRecord("content://media/1", "a.jpg", "image/jpeg", "cap")),
        )
        index.upsert(batch)

        val file = File(context.filesDir, "export_batches.json")
        val tmp = File(context.filesDir, "export_batches.json.tmp")
        assertTrue(file.exists())
        assertFalse(tmp.exists())
        assertTrue(index.load().any { it.id == "atomic-batch" })

        index.delete("atomic-batch")
        assertFalse(tmp.exists())
        assertTrue(index.load().none { it.id == "atomic-batch" })
        assertEquals(true, file.exists())
    }
}
