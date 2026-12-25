package com.retroactive.timestamper.domain

/**
 * EXIF orientation values 1–8. Photos are normalized upright before a stamp is burned in.
 *
 * 1 NORMAL, 2 FLIP_HORIZONTAL, 3 ROTATE_180, 4 FLIP_VERTICAL,
 * 5 TRANSPOSE, 6 ROTATE_90, 7 TRANSVERSE, 8 ROTATE_270.
 */
object OrientationTransform {
    const val NORMAL = 1
    const val FLIP_HORIZONTAL = 2
    const val ROTATE_180 = 3
    const val FLIP_VERTICAL = 4
    const val TRANSPOSE = 5
    const val ROTATE_90 = 6
    const val TRANSVERSE = 7
    const val ROTATE_270 = 8

    fun sanitize(orientation: Int): Int = if (orientation in 1..8) orientation else NORMAL

    fun swapsDimensions(orientation: Int): Boolean = sanitize(orientation) in 5..8

    fun outputSize(width: Int, height: Int, orientation: Int): Pair<Int, Int> {
        return if (swapsDimensions(orientation)) height to width else width to height
    }

    /**
     * Maps a pixel in the stored (possibly rotated) image to its upright destination.
     */
    fun mapToUpright(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        orientation: Int,
    ): Pair<Int, Int> {
        return when (sanitize(orientation)) {
            FLIP_HORIZONTAL -> (width - 1 - x) to y
            ROTATE_180 -> (width - 1 - x) to (height - 1 - y)
            FLIP_VERTICAL -> x to (height - 1 - y)
            TRANSPOSE -> y to x
            ROTATE_90 -> (height - 1 - y) to x
            TRANSVERSE -> (height - 1 - y) to (width - 1 - x)
            ROTATE_270 -> y to (width - 1 - x)
            else -> x to y
        }
    }

    /**
     * Android [android.graphics.Matrix] values for [android.graphics.Bitmap.createBitmap].
     * Returns scaleX, scaleY, rotateDegrees applied in that post-order after identity.
     */
    data class MatrixSpec(
        val rotateDegrees: Float,
        val scaleX: Float,
        val scaleY: Float,
    )

    fun matrixSpec(orientation: Int): MatrixSpec {
        return when (sanitize(orientation)) {
            FLIP_HORIZONTAL -> MatrixSpec(0f, -1f, 1f)
            ROTATE_180 -> MatrixSpec(180f, 1f, 1f)
            FLIP_VERTICAL -> MatrixSpec(180f, -1f, 1f)
            TRANSPOSE -> MatrixSpec(90f, -1f, 1f)
            ROTATE_90 -> MatrixSpec(90f, 1f, 1f)
            TRANSVERSE -> MatrixSpec(-90f, -1f, 1f)
            ROTATE_270 -> MatrixSpec(270f, 1f, 1f)
            else -> MatrixSpec(0f, 1f, 1f)
        }
    }
}
