package com.retroactive.timestamper.domain

data class BatchItem(
    val id: String,
    val checked: Boolean = true,
)

object PhotoBatchOps {
    fun toggleChecked(items: List<BatchItem>, id: String): List<BatchItem> {
        return items.map { item ->
            if (item.id == id) item.copy(checked = !item.checked) else item
        }
    }

    fun checkedCount(items: List<BatchItem>): Int = items.count { it.checked }

    fun <T> move(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
            return items
        }
        val mutable = items.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }
}
