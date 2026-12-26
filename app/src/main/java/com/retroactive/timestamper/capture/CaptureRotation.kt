package com.retroactive.timestamper.capture

import android.view.Surface

object CaptureRotation {
    fun target(displayRotation: Int?): Int {
        return when (displayRotation) {
            Surface.ROTATION_0,
            Surface.ROTATION_90,
            Surface.ROTATION_180,
            Surface.ROTATION_270,
            -> displayRotation
            else -> Surface.ROTATION_0
        }
    }
}
