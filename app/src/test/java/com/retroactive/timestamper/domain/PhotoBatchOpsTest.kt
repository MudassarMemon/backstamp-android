package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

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

    @Test
    fun applyToBatchCopiesActivePhotoDetailsToEveryPhoto() {
        val activeDate = LocalDateTime.of(2026, 12, 25, 12, 28)
        val photos = listOf(
            BatchPhotoDetails(
                id = "a",
                metadata = PhotoMetadata(
                    dateTimeOriginal = LocalDateTime.of(2026, 1, 1, 8, 0),
                    latitude = 40.0,
                    longitude = -73.0,
                    compassDegrees = 10.0,
                ),
                override = MetadataOverride(
                    title = "Front Porch",
                    dateTime = OverrideField.Value(activeDate),
                    latitude = OverrideField.Value(40.8257),
                    longitude = OverrideField.Value(-73.6982),
                    compassDegrees = OverrideField.Value(42.0),
                    locationLabel = "Port Washington, NY, USA",
                ),
            ),
            BatchPhotoDetails(
                id = "b",
                metadata = PhotoMetadata(
                    dateTimeOriginal = LocalDateTime.of(2025, 6, 1, 9, 0),
                    latitude = 37.77,
                    longitude = -122.42,
                    compassDegrees = 90.0,
                ),
                override = MetadataOverride(title = "Other", skip = true),
            ),
            BatchPhotoDetails(
                id = "c",
                metadata = PhotoMetadata(),
            ),
        )

        val applied = ApplyToBatch.apply(photos, "a")

        assertEquals(3, applied.size)
        applied.forEach { photo ->
            assertEquals("Front Porch", photo.override.title)
            assertEquals(OverrideField.Value(activeDate), photo.override.dateTime)
            assertEquals(OverrideField.Value(40.8257), photo.override.latitude)
            assertEquals(OverrideField.Value(-73.6982), photo.override.longitude)
            assertEquals(OverrideField.Value(42.0), photo.override.compassDegrees)
            assertEquals("Port Washington, NY, USA", photo.override.locationLabel)
        }
        assertTrue(applied.first { it.id == "b" }.override.skip)
        assertEquals("Applied to all 3 photos", ApplyToBatch.confirmation(applied.size))
        assertEquals(photos, ApplyToBatch.apply(photos, "missing"))
    }
}
