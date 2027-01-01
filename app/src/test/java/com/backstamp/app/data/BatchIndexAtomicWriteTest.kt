package com.backstamp.app.data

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

    @Test
    fun loadSkipsCorruptLegacyRowsWithoutDroppingValidBatches() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = File(context.filesDir, "export_batches.json")
        file.writeText(
            """
            [
              {"id":"good","createdAtEpochMs":1,"photos":[{"uri":"content://media/1","displayName":"a.jpg","mimeType":"image/jpeg","caption":""}]},
              {"id":"bad-missing-fields"},
              {"createdAtEpochMs":2,"photos":[]}
            ]
            """.trimIndent(),
        )
        val loaded = BatchIndexRepository(context).load()
        assertEquals(listOf("good"), loaded.map { it.id })
    }
}
