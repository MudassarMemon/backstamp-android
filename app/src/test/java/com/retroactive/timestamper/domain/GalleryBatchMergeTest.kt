package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryBatchMergeTest {
    private val gallery = listOf(
        GalleryPickItem(1, "media:1"),
        GalleryPickItem(2, "media:2"),
        GalleryPickItem(3, "media:3"),
        GalleryPickItem(4, "media:4"),
    )

    @Test
    fun preselectsExistingBatchUris() {
        val batch = listOf(
            BatchGalleryItem("media:2"),
            BatchGalleryItem("camera:shot"),
            BatchGalleryItem("media:4"),
        )
        assertEquals(listOf(2L, 4L), GalleryBatchMerge.preselectedIds(batch, gallery))
        assertEquals("media:42", GalleryBatchMerge.mediaKey("content://media/external/images/media/42?requireOriginal=1"))
    }

    @Test
    fun uncheckingRemovesCleanlyAndNewPhotosAppendWithoutDuplicates() {
        val batch = listOf(
            BatchGalleryItem("media:1"),
            BatchGalleryItem("camera:shot"),
            BatchGalleryItem("media:3"),
        )
        val afterUncheck = GalleryBatchMerge.toggle(listOf(1L, 3L), 1L)
        assertEquals(listOf(3L), afterUncheck)
        val selected = GalleryBatchMerge.toggle(afterUncheck, 4L)
        assertEquals(listOf(3L, 4L), selected)

        val plan = GalleryBatchMerge.merge(batch, gallery, selected)
        assertEquals(listOf("camera:shot", "media:3"), plan.keptKeys)
        assertEquals(listOf("media:1"), plan.removedKeys)
        assertEquals(listOf(4L), plan.appendedIds)
        assertTrue(plan.appendedIds.none { it == 3L })
    }

    @Test
    fun preservingExistingOrderWhenAddingNewPhotos() {
        val batch = listOf(
            BatchGalleryItem("media:3"),
            BatchGalleryItem("media:1"),
        )
        val plan = GalleryBatchMerge.merge(batch, gallery, listOf(3L, 1L, 2L))
        assertEquals(listOf("media:3", "media:1"), plan.keptKeys)
        assertEquals(listOf(2L), plan.appendedIds)
        assertTrue(plan.removedKeys.isEmpty())
    }
}
