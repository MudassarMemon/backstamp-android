package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoBatchOpsTest {
    private val start = listOf(
        BatchItem("a", checked = true),
        BatchItem("b", checked = true),
        BatchItem("c", checked = true),
    )

    @Test
    fun checkboxToggleKeepsPhotoInList() {
        val unchecked = PhotoBatchOps.toggleChecked(start, "b")
        assertEquals(listOf("a", "b", "c"), unchecked.map { it.id })
        assertFalse(unchecked.first { it.id == "b" }.checked)
        assertEquals(2, PhotoBatchOps.checkedCount(unchecked))
        val rechecked = PhotoBatchOps.toggleChecked(unchecked, "b")
        assertTrue(rechecked.first { it.id == "b" }.checked)
        assertEquals(3, PhotoBatchOps.checkedCount(rechecked))
        assertEquals(3, rechecked.size)
    }

    @Test
    fun reorderPreservesExactOrder() {
        val moved = PhotoBatchOps.move(start, 0, 2)
        assertEquals(listOf("b", "c", "a"), moved.map { it.id })
        val movedBack = PhotoBatchOps.move(moved, 2, 0)
        assertEquals(listOf("a", "b", "c"), movedBack.map { it.id })
        val ids = PhotoBatchOps.move(listOf("one", "two", "three", "four"), 3, 1)
        assertEquals(listOf("one", "four", "two", "three"), ids)
    }

    @Test
    fun invalidMoveLeavesOrderUnchanged() {
        assertEquals(start, PhotoBatchOps.move(start, -1, 1))
        assertEquals(start, PhotoBatchOps.move(start, 1, 1))
        assertEquals(start, PhotoBatchOps.move(start, 0, 9))
    }
}
