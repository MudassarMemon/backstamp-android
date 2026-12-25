package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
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
    fun allNineAnchorsPlaceAndAlign() {
        val imageWidth = 1000
        val imageHeight = 800
        val boxWidth = 200f
        val boxHeight = 80f
        StampCorner.entries.forEach { corner ->
            val layout = StampLayoutCalculator.layout(imageWidth, imageHeight, StampSettings(corner = corner))
            val box = StampLayoutCalculator.place(imageWidth, imageHeight, boxWidth, boxHeight, layout)
            assertEquals(corner.horizontal, layout.horizontalAlign)
            assertEquals(corner.vertical, layout.verticalAlign)
            assertTrue("$corner left in bounds", box.left >= 0f)
            assertTrue("$corner top in bounds", box.top >= 0f)
            assertTrue("$corner right in bounds", box.right <= imageWidth.toFloat())
            assertTrue("$corner bottom in bounds", box.bottom <= imageHeight.toFloat())

            when (corner.horizontal) {
                StampHorizontalAlign.LEFT -> assertTrue("$corner hugs left", box.left < 40f)
                StampHorizontalAlign.CENTER -> {
                    val mid = (box.left + box.right) / 2f
                    assertEquals("$corner centered", imageWidth / 2f, mid, 1.5f)
                }
                StampHorizontalAlign.RIGHT -> assertTrue("$corner hugs right", box.right > imageWidth - 40f)
            }
            when (corner.vertical) {
                StampVerticalAlign.TOP -> assertTrue("$corner hugs top", box.top < 40f)
                StampVerticalAlign.MIDDLE -> {
                    val mid = (box.top + box.bottom) / 2f
                    assertEquals("$corner middle", imageHeight / 2f, mid, 1.5f)
                }
                StampVerticalAlign.BOTTOM -> assertTrue("$corner hugs bottom", box.bottom > imageHeight - 40f)
            }

            val lineWidth = 120f
            val textX = StampLayoutCalculator.textOriginX(box, lineWidth, layout.paddingPx, layout.horizontalAlign)
            when (corner.horizontal) {
                StampHorizontalAlign.LEFT -> assertEquals(box.left + layout.paddingPx, textX, 0.01f)
                StampHorizontalAlign.CENTER -> assertEquals(box.left + (box.width - lineWidth) / 2f, textX, 0.01f)
                StampHorizontalAlign.RIGHT -> assertEquals(box.right - layout.paddingPx - lineWidth, textX, 0.01f)
            }
        }
    }
}
