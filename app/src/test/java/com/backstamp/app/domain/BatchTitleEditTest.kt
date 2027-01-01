package com.backstamp.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchTitleEditTest {
    @Test
    fun clearWipesBatchTitle() {
        assertEquals("", BatchTitleEdit.clear())
        assertEquals("Front Porch", BatchTitleEdit.save("  Front Porch  "))
        assertEquals(48, BatchTitleEdit.sanitize("x".repeat(60)).length)
    }
}
