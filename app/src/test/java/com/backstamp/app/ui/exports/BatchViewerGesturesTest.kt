package com.backstamp.app.ui.exports

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchViewerGesturesTest {
    @Test
    fun oneFingerSwipePagesAtOneXAndPanTakesOverWhenZoomed() {
        assertTrue(BatchViewerGestures.pagingEnabled(1f))
        assertFalse(BatchViewerGestures.consumeHorizontalDrag(scale = 1f, pointerCount = 1))
        assertTrue(BatchViewerGestures.consumeHorizontalDrag(scale = 1f, pointerCount = 2))
        assertFalse(BatchViewerGestures.pagingEnabled(2.5f))
        assertTrue(BatchViewerGestures.consumeHorizontalDrag(scale = 2.5f, pointerCount = 1))
        assertTrue(BatchViewerGestures.isZoomed(2.5f))
        assertFalse(BatchViewerGestures.isZoomed(1f))
    }
}
