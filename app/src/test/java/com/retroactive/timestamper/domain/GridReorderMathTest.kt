package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GridReorderMathTest {
    private val cells = listOf(
        cell(0, 0f, 0f),
        cell(1, 100f, 0f),
        cell(2, 200f, 0f),
        cell(3, 0f, 100f),
        cell(4, 100f, 100f),
        cell(5, 200f, 100f),
    )

    @Test
    fun hitTestMovesForwardBackwardAndAcrossRows() {
        assertEquals(2, GridReorderMath.targetIndex(250f, 20f, cells, currentIndex = 0))
        assertEquals(0, GridReorderMath.targetIndex(10f, 20f, cells, currentIndex = 2))
        assertEquals(4, GridReorderMath.targetIndex(150f, 140f, cells, currentIndex = 1))
        assertEquals(1, GridReorderMath.targetIndex(150f, 20f, cells, currentIndex = 4))
    }

    @Test
    fun missKeepsCurrentIndex() {
        assertEquals(3, GridReorderMath.targetIndex(400f, 400f, cells, currentIndex = 3))
    }

    @Test
    fun moveIndexRejectsBoundariesAndNoOps() {
        assertEquals(0 to 5, GridReorderMath.moveIndex(0, 5, 6))
        assertEquals(5 to 0, GridReorderMath.moveIndex(5, 0, 6))
        assertNull(GridReorderMath.moveIndex(2, 2, 6))
        assertNull(GridReorderMath.moveIndex(-1, 1, 6))
        assertNull(GridReorderMath.moveIndex(0, 6, 6))
        assertEquals(listOf("b", "c", "a"), PhotoBatchOps.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("c", "a", "b"), PhotoBatchOps.move(listOf("a", "b", "c"), 2, 0))
        assertEquals(listOf("a", "d", "b", "c"), PhotoBatchOps.move(listOf("a", "b", "c", "d"), 3, 1))
    }

    private fun cell(index: Int, left: Float, top: Float): GridCell {
        return GridCell(index, left, top, left + 90f, top + 90f)
    }
}
