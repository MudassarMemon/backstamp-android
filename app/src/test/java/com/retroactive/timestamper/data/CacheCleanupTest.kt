package com.retroactive.timestamper.data

import androidx.test.core.app.ApplicationProvider
import com.retroactive.timestamper.ui.photos.ThumbnailCache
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
class CacheCleanupTest {
    @Test
    fun deletesOrphanedCaptureFilesAndImportCacheEntries() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val orphan = File(context.cacheDir, "capture_123.jpg").apply { writeText("orphan") }
        val keep = File(context.cacheDir, "other.jpg").apply { writeText("keep") }
        assertEquals(1, CacheCleanup.deleteOrphanedCaptures(context.cacheDir))
        assertFalse(orphan.exists())
        assertTrue(keep.exists())

        val importer = PhotoImportRepository(context)
        val cached = File(File(context.cacheDir, "imports").apply { mkdirs() }, "gone.jpg").apply { writeText("cached") }
        importer.clearImportCache()
        assertFalse(cached.exists())
        ThumbnailCache.clear()
        ThumbnailCache.remove("content://missing")
    }
}
