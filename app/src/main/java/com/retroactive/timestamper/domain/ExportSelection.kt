package com.retroactive.timestamper.domain

data class ExportSelection(
    val active: Boolean = false,
    val selectedIds: Set<String> = emptySet(),
) {
    val count: Int get() = selectedIds.size

    fun enter(batchId: String): ExportSelection {
        return ExportSelection(active = true, selectedIds = setOf(batchId))
    }

    fun toggle(batchId: String): ExportSelection {
        if (!active) return this
        val next = if (batchId in selectedIds) selectedIds - batchId else selectedIds + batchId
        return copy(selectedIds = next)
    }

    fun selectAll(batchIds: Collection<String>): ExportSelection {
        return ExportSelection(active = true, selectedIds = batchIds.toSet())
    }

    fun deselectAll(): ExportSelection {
        return copy(selectedIds = emptySet())
    }

    fun cancel(): ExportSelection = ExportSelection()

    fun allSelected(batchIds: Collection<String>): Boolean {
        return batchIds.isNotEmpty() && selectedIds.containsAll(batchIds)
    }

    fun canDelete(): Boolean = active && selectedIds.isNotEmpty()

    fun retainExisting(batchIds: Collection<String>): ExportSelection {
        if (!active) return this
        return copy(selectedIds = selectedIds.intersect(batchIds.toSet()))
    }

    companion object {
        fun bulkDeletePrompt(count: Int): String {
            val noun = if (count == 1) "batch" else "batches"
            return "Delete $count $noun and their stamped copies? Your original photos won't be affected."
        }
    }
}
