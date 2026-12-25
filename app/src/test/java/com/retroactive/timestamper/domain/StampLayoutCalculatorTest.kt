package com.retroactive.timestamper.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class StampLayoutCalculatorTest {
    @Test
    fun textSizeScalesWithResolution() {
        val smallPhone = StampLayoutCalculator.textSizePx(4000, 3000, 0.5f)
        val ultra = StampLayoutCalculator.textSizePx(16384, 12288, 0.5f)
        assertTrue(ultra > smallPhone * 3)
    }

    @Test
    fun bottomRightPlacementSitsInCorner() {
        val layout = StampLayoutCalculator.layout(1000, 800, StampSettings(corner = StampCorner.BOTTOM_RIGHT))
        val box = StampLayoutCalculator.place(1000, 800, 200f, 80f, layout)
        assertTrue(box.right <= 1000f)
        assertTrue(box.bottom <= 800f)
        assertTrue(box.left > 700f)
        assertTrue(box.top > 600f)
    }
}
