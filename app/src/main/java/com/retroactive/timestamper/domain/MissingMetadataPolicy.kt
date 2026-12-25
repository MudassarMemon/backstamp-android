package com.retroactive.timestamper.domain

enum class StampDecision {
    STAMP,
    NEEDS_REVIEW,
    SKIP,
}

data class PhotoStampPlan(
    val photoId: String,
    val decision: StampDecision,
    val resolved: ResolvedMetadata,
    val missing: List<MissingField>,
    val omitMissing: Boolean,
)

object MissingMetadataPolicy {
    fun plan(
        photoId: String,
        metadata: PhotoMetadata,
        settings: StampSettings,
        override: MetadataOverride?,
        checked: Boolean = true,
    ): PhotoStampPlan {
        val resolved = StampContent.resolve(metadata, override)
        val missing = StampContent.missingFields(settings, resolved)
        if (!checked || override?.skip == true) {
            return PhotoStampPlan(photoId, StampDecision.SKIP, resolved, missing, omitMissing = true)
        }
        // Stamping never blocks: missing date/location are omitted automatically.
        return PhotoStampPlan(
            photoId = photoId,
            decision = StampDecision.STAMP,
            resolved = resolved,
            missing = missing,
            omitMissing = true,
        )
    }

    fun unresolvedCount(
        photos: List<Pair<String, PhotoMetadata>>,
        settings: StampSettings,
        overrides: Map<String, MetadataOverride>,
    ): Int {
        return photos.count { (id, metadata) ->
            plan(id, metadata, settings, overrides[id]).missing.isNotEmpty()
        }
    }
}
