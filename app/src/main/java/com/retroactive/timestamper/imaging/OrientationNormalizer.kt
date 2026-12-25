package com.retroactive.timestamper.imaging

import android.graphics.Bitmap
import android.graphics.Matrix
import com.retroactive.timestamper.domain.OrientationTransform

object OrientationNormalizer {
    fun normalize(source: Bitmap, orientation: Int): Bitmap {
        val spec = OrientationTransform.matrixSpec(orientation)
        if (spec.rotateDegrees == 0f && spec.scaleX == 1f && spec.scaleY == 1f) {
            return source
        }
        val matrix = Matrix().apply {
            postRotate(spec.rotateDegrees)
            postScale(spec.scaleX, spec.scaleY)
        }
        val upright = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (upright != source && !source.isRecycled) {
            source.recycle()
        }
        return upright
    }
}
