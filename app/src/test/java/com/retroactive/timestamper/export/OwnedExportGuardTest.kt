package com.retroactive.timestamper.export

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnedExportGuardTest {
    @Test
    fun acceptsNewBackstampFolders() {
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Backstamp", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Backstamp/", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Backstamp/batch/stamp.jpg", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Documents/Backstamp", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Documents/Backstamp/backstamp_abcd1234.pdf", null))
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Pictures/Backstamp/stamp.jpg",
            ),
        )
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Documents/Backstamp/backstamp_abcd1234.pdf",
            ),
        )
    }

    @Test
    fun acceptsLegacyRetroactivePhotoTimestamperFolders() {
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Retroactive Photo Timestamper", null))
        assertTrue(OwnedExportGuard.isOwnedPath("Pictures/Retroactive Photo Timestamper/", null))
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                "Pictures/Retroactive Photo Timestamper/stamp.jpg",
                null,
            ),
        )
        assertTrue(OwnedExportGuard.isOwnedPath("Documents/Retroactive Photo Timestamper", null))
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Pictures/Retroactive Photo Timestamper/stamp.jpg",
            ),
        )
        assertTrue(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Documents/Retroactive Photo Timestamper/a.pdf",
            ),
        )
    }

    @Test
    fun rejectsFoldersOutsideTheFourAppExportRoots() {
        assertFalse(OwnedExportGuard.isOwnedPath(null, null))
        assertFalse(OwnedExportGuard.isOwnedPath("", " "))
        assertFalse(OwnedExportGuard.isOwnedPath("DCIM/Camera", "/storage/emulated/0/DCIM/Camera/IMG_1.jpg"))
        assertFalse(OwnedExportGuard.isOwnedPath("Pictures/OtherApp", null))
        assertFalse(OwnedExportGuard.isOwnedPath("Pictures/BackstampExtra", null))
        assertFalse(OwnedExportGuard.isOwnedPath("Documents/BackstampBackup", null))
        assertFalse(OwnedExportGuard.isOwnedPath("Pictures/Retroactive Photo Timestamper Extra", null))
        assertFalse(OwnedExportGuard.isOwnedPath("Download/Backstamp", null))
        assertFalse(OwnedExportGuard.isOwnedPath("Movies/Backstamp", null))
        assertFalse(OwnedExportGuard.isOwnedPath("UNKNOWN", null))
        assertFalse(OwnedExportGuard.isOwnedPath(null, "UNKNOWN"))
        assertFalse(
            OwnedExportGuard.isOwnedPath(
                null,
                "/storage/emulated/0/Pictures/Vacation/photo.jpg",
            ),
        )
        assertFalse(
            OwnedExportGuard.isOwnedPath(
                "DCIM/Camera",
                "/storage/emulated/0/DCIM/Camera/orig.jpg",
            ),
        )
    }
}
