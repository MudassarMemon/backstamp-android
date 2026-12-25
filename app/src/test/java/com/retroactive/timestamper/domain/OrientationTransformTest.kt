package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrientationTransformTest {
    private val w = 4
    private val h = 3

    @Test
    fun allEightOrientationsMapCornersUpright() {
        // Source corners: TL, TR, BL, BR
        val corners = listOf(0 to 0, w - 1 to 0, 0 to h - 1, w - 1 to h - 1)
        val expected = mapOf(
            1 to listOf(0 to 0, 3 to 0, 0 to 2, 3 to 2),
            2 to listOf(3 to 0, 0 to 0, 3 to 2, 0 to 2),
            3 to listOf(3 to 2, 0 to 2, 3 to 0, 0 to 0),
            4 to listOf(0 to 2, 3 to 2, 0 to 0, 3 to 0),
            5 to listOf(0 to 0, 0 to 3, 2 to 0, 2 to 3),
            6 to listOf(2 to 0, 2 to 3, 0 to 0, 0 to 3),
            7 to listOf(2 to 3, 2 to 0, 0 to 3, 0 to 0),
            8 to listOf(0 to 3, 0 to 0, 2 to 3, 2 to 0),
        )
        for (orientation in 1..8) {
            val mapped = corners.map { (x, y) ->
                OrientationTransform.mapToUpright(x, y, w, h, orientation)
            }
            assertEquals("orientation $orientation", expected.getValue(orientation), mapped)
        }
    }

    @Test
    fun dimensionSwapForOrientations5to8() {
        for (orientation in 1..4) {
            assertFalse(OrientationTransform.swapsDimensions(orientation))
            assertEquals(4 to 3, OrientationTransform.outputSize(4, 3, orientation))
        }
        for (orientation in 5..8) {
            assertTrue(OrientationTransform.swapsDimensions(orientation))
            assertEquals(3 to 4, OrientationTransform.outputSize(4, 3, orientation))
        }
    }

    @Test
    fun invalidOrientationFallsBackToNormal() {
        assertEquals(1, OrientationTransform.sanitize(0))
        assertEquals(1, OrientationTransform.sanitize(99))
        assertEquals(0 to 0, OrientationTransform.mapToUpright(0, 0, 4, 3, 0))
    }
}
