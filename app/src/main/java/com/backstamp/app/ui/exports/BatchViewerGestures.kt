package com.backstamp.app.ui.exports

object BatchViewerGestures {
    const val ZOOMED_THRESHOLD = 1.01f

    fun isZoomed(scale: Float): Boolean = scale > ZOOMED_THRESHOLD

    fun pagingEnabled(scale: Float): Boolean = !isZoomed(scale)

    /** At 1x, a one-finger horizontal drag must page instead of being eaten as a pan. */
    fun consumeHorizontalDrag(scale: Float, pointerCount: Int): Boolean {
        return isZoomed(scale) || pointerCount >= 2
    }

    fun resetZoomOnPageChange(): Pair<Float, Boolean> = 1f to true
}
