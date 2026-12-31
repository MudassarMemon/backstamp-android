package com.retroactive.timestamper.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CompassMathTest {
    @Test
    fun remapFollowsCameraWhenUprightAndScreenWhenFlat() {
        val portraitCamera = CompassMath.remapAxes(displayRotation = 0, frontCamera = false, flat = false)
        assertEquals(CompassMath.AXIS_X, portraitCamera.axisX)
        assertEquals(CompassMath.AXIS_Z, portraitCamera.axisY)

        val landscapeCamera = CompassMath.remapAxes(displayRotation = 1, frontCamera = false, flat = false)
        assertEquals(CompassMath.AXIS_Z, landscapeCamera.axisX)
        assertEquals(CompassMath.AXIS_MINUS_X, landscapeCamera.axisY)

        val front = CompassMath.remapAxes(displayRotation = 0, frontCamera = true, flat = false)
        assertEquals(CompassMath.AXIS_MINUS_X, front.axisX)
        assertEquals(CompassMath.AXIS_Z, front.axisY)

        val flat = CompassMath.remapAxes(displayRotation = 1, frontCamera = false, flat = true)
        assertEquals(CompassMath.AXIS_Y, flat.axisX)
        assertEquals(CompassMath.AXIS_MINUS_X, flat.axisY)
    }

    @Test
    fun flatDetectionUsesPitchWindow() {
        assertTrue(CompassMath.isFlat(0f))
        assertFalse(CompassMath.isFlat(Math.toRadians(-80.0).toFloat()))
    }

    @Test
    fun circularSmoothingCrossesZeroWithoutJumpingTheLongWay() {
        val smoothed = CompassMath.smooth(previousDegrees = 350.0, nextDegrees = 10.0, alpha = 0.5)
        assertTrue(smoothed < 20.0 || smoothed > 340.0)
        assertTrue(abs(shortestDelta(350.0, smoothed)) < 20.0)
        assertEquals(90.0, CompassMath.smooth(null, 90.0), 0.001)
    }

    private fun shortestDelta(from: Double, to: Double): Double {
        var delta = (to - from) % 360.0
        if (delta > 180) delta -= 360
        if (delta < -180) delta += 360
        return delta
    }
}
