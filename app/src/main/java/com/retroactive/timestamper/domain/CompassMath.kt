package com.retroactive.timestamper.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CompassAxes(
    val axisX: Int,
    val axisY: Int,
)

object CompassMath {
    const val AXIS_X = 1
    const val AXIS_Y = 2
    const val AXIS_Z = 3
    const val AXIS_MINUS_X = 129
    const val AXIS_MINUS_Y = 130
    const val AXIS_MINUS_Z = 131
    const val FLAT_PITCH_DEGREES = 25.0
    const val DEFAULT_ALPHA = 0.18

    fun isFlat(pitchRadians: Float): Boolean {
        val pitch = abs(Math.toDegrees(pitchRadians.toDouble()))
        return pitch < FLAT_PITCH_DEGREES || pitch > 180.0 - FLAT_PITCH_DEGREES
    }

    fun remapAxes(displayRotation: Int, frontCamera: Boolean, flat: Boolean): CompassAxes {
        val screen = screenAxes(displayRotation)
        if (flat) return screen
        val camera = cameraAxes(displayRotation)
        return if (frontCamera) invertFacing(camera) else camera
    }

    fun screenAxes(displayRotation: Int): CompassAxes {
        return when (displayRotation) {
            1 -> CompassAxes(AXIS_Y, AXIS_MINUS_X)
            2 -> CompassAxes(AXIS_MINUS_X, AXIS_MINUS_Y)
            3 -> CompassAxes(AXIS_MINUS_Y, AXIS_X)
            else -> CompassAxes(AXIS_X, AXIS_Y)
        }
    }

    fun cameraAxes(displayRotation: Int): CompassAxes {
        return when (displayRotation) {
            1 -> CompassAxes(AXIS_Z, AXIS_MINUS_X)
            2 -> CompassAxes(AXIS_MINUS_X, AXIS_MINUS_Z)
            3 -> CompassAxes(AXIS_MINUS_Z, AXIS_X)
            else -> CompassAxes(AXIS_X, AXIS_Z)
        }
    }

    fun invertFacing(axes: CompassAxes): CompassAxes {
        return CompassAxes(negate(axes.axisX), axes.axisY)
    }

    fun smooth(previousDegrees: Double?, nextDegrees: Double, alpha: Double = DEFAULT_ALPHA): Double {
        val next = CompassFormatter.normalize(nextDegrees) ?: return previousDegrees ?: 0.0
        val previous = previousDegrees?.let { CompassFormatter.normalize(it) } ?: return next
        val weight = alpha.coerceIn(0.0, 1.0)
        val prevRad = Math.toRadians(previous)
        val nextRad = Math.toRadians(next)
        val mixedSin = (1.0 - weight) * sin(prevRad) + weight * sin(nextRad)
        val mixedCos = (1.0 - weight) * cos(prevRad) + weight * cos(nextRad)
        val smoothed = Math.toDegrees(atan2(mixedSin, mixedCos))
        return CompassFormatter.normalize(smoothed) ?: next
    }

    private fun negate(axis: Int): Int {
        return when (axis) {
            AXIS_X -> AXIS_MINUS_X
            AXIS_Y -> AXIS_MINUS_Y
            AXIS_Z -> AXIS_MINUS_Z
            AXIS_MINUS_X -> AXIS_X
            AXIS_MINUS_Y -> AXIS_Y
            AXIS_MINUS_Z -> AXIS_Z
            else -> axis
        }
    }
}
