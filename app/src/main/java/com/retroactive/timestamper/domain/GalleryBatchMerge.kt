package com.retroactive.timestamper.domain

data class BatchGalleryItem(
    val key: String,
    val galleryId: Long? = null,
)

data class GalleryPickItem(
    val id: Long,
    val key: String,
)

data class GalleryMergePlan(
    val keptKeys: List<String>,
    val removedKeys: List<String>,
    val appendedIds: List<Long>,
)

object GalleryBatchMerge {
    fun mediaKey(uriString: String): String {
        val trimmed = uriString.substringBefore('?')
        val marker = "/images/media/"
        val index = trimmed.indexOf(marker)
        if (index >= 0) {
            val id = trimmed.substring(index + marker.length).substringBefore('/')
            if (id.isNotBlank()) return "media:$id"
        }
        return trimmed
    }

    fun preselectedIds(
        batch: List<BatchGalleryItem>,
        gallery: List<GalleryPickItem>,
    ): List<Long> {
        val batchKeys = batch.map { it.key }.toSet()
        return gallery.filter { it.key in batchKeys }.map { it.id }
    }

    fun toggle(selectedIds: List<Long>, id: Long): List<Long> {
        return if (id in selectedIds) selectedIds.filterNot { it == id } else selectedIds + id
    }

    fun merge(
        batch: List<BatchGalleryItem>,
        gallery: List<GalleryPickItem>,
        selectedIds: List<Long>,
    ): GalleryMergePlan {
        val selectedKeys = gallery.filter { it.id in selectedIds }.map { it.key }.toSet()
        val galleryKeys = gallery.map { it.key }.toSet()
        val kept = mutableListOf<String>()
        val removed = mutableListOf<String>()
        batch.forEach { item ->
            val inGallery = item.key in galleryKeys
            if (!inGallery || item.key in selectedKeys) {
                kept += item.key
            } else {
                removed += item.key
            }
        }
        val keptKeys = kept.toSet()
        val appended = selectedIds.mapNotNull { id ->
            val item = gallery.firstOrNull { it.id == id } ?: return@mapNotNull null
            if (item.key in keptKeys) null else id
        }
        return GalleryMergePlan(keptKeys = kept, removedKeys = removed, appendedIds = appended)
    }
}
