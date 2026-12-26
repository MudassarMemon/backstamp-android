package com.retroactive.timestamper.domain

data class GridCell(
    val index: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    fun contains(x: Float, y: Float): Boolean {
        return x >= left && x < right && y >= top && y < bottom
    }

    fun containsInner(x: Float, y: Float, innerFraction: Float = 0.6f): Boolean {
        val insetX = (right - left) * (1f - innerFraction) / 2f
        val insetY = (bottom - top) * (1f - innerFraction) / 2f
        return x >= left + insetX && x < right - insetX && y >= top + insetY && y < bottom - insetY
    }
}

object GridReorderMath {
    fun targetIndex(
        pointerX: Float,
        pointerY: Float,
        cells: List<GridCell>,
        currentIndex: Int,
    ): Int {
        val hit = cells.firstOrNull { it.containsInner(pointerX, pointerY) } ?: return currentIndex
        return hit.index
    }

    fun moveIndex(fromIndex: Int, toIndex: Int, size: Int): Pair<Int, Int>? {
        if (size <= 0) return null
        if (fromIndex !in 0 until size || toIndex !in 0 until size || fromIndex == toIndex) return null
        return fromIndex to toIndex
    }

    fun layoutDelta(from: GridCell, to: GridCell): Pair<Float, Float> {
        val fromX = (from.left + from.right) / 2f
        val fromY = (from.top + from.bottom) / 2f
        val toX = (to.left + to.right) / 2f
        val toY = (to.top + to.bottom) / 2f
        return (toX - fromX) to (toY - fromY)
    }
}
