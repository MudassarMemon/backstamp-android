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
}

object GridReorderMath {
    fun targetIndex(
        pointerX: Float,
        pointerY: Float,
        cells: List<GridCell>,
        currentIndex: Int,
    ): Int {
        val hit = cells.firstOrNull { it.contains(pointerX, pointerY) } ?: return currentIndex
        return hit.index
    }

    fun moveIndex(fromIndex: Int, toIndex: Int, size: Int): Pair<Int, Int>? {
        if (size <= 0) return null
        if (fromIndex !in 0 until size || toIndex !in 0 until size || fromIndex == toIndex) return null
        return fromIndex to toIndex
    }
}
