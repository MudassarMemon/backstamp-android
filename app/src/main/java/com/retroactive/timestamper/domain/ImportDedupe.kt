package com.retroactive.timestamper.domain

object ImportDedupe {
    fun unseen(existingUriStrings: Collection<String>, incomingUriStrings: List<String>): List<String> {
        val seen = existingUriStrings.map { GalleryBatchMerge.mediaKey(it) }.toMutableSet()
        return incomingUriStrings.filter { uri ->
            seen.add(GalleryBatchMerge.mediaKey(uri))
        }
    }
}
