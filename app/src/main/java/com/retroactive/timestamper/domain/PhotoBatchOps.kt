package com.retroactive.timestamper.domain

data class BatchItem(
    val id: String,
    val checked: Boolean = true,
)

data class BatchPhotoDetails(
    val id: String,
    val metadata: PhotoMetadata,
    val override: MetadataOverride = MetadataOverride(),
)

object ApplyToBatch {
    fun detailsFrom(metadata: PhotoMetadata, override: MetadataOverride): MetadataOverride {
        val resolved = StampContent.resolve(metadata, override)
        return MetadataOverride(
            dateTime = resolved.dateTimeOriginal.asOverride(),
            latitude = resolved.latitude.asOverride(),
            longitude = resolved.longitude.asOverride(),
            compassDegrees = resolved.compassDegrees.asOverride(),
            title = override.title?.trim()?.ifBlank { null },
            locationLabel = override.locationLabel?.trim()?.ifBlank { null },
        )
    }

    fun apply(photos: List<BatchPhotoDetails>, activeId: String): List<BatchPhotoDetails> {
        val active = photos.firstOrNull { it.id == activeId } ?: return photos
        val details = detailsFrom(active.metadata, active.override)
        return photos.map { photo ->
            photo.copy(override = details.copy(skip = photo.override.skip, omitMissing = photo.override.omitMissing))
        }
    }

    fun confirmation(count: Int): String = "Applied to all $count photos"
}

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
