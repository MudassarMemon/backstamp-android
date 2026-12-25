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
    ): PhotoStampPlan {
        val resolved = StampContent.resolve(metadata, override)
        val missing = StampContent.missingFields(settings, resolved)
        if (override?.skip == true) {
            return PhotoStampPlan(photoId, StampDecision.SKIP, resolved, missing, omitMissing = true)
        }
        if (missing.isEmpty()) {
            return PhotoStampPlan(photoId, StampDecision.STAMP, resolved, missing, omitMissing = false)
        }
        val omit = override?.omitMissing == true ||
            settings.missingRule == MissingMetadataRule.OMIT_MISSING
        return when {
            omit -> PhotoStampPlan(photoId, StampDecision.STAMP, resolved, missing, omitMissing = true)
            settings.missingRule == MissingMetadataRule.SKIP_PHOTO ->
                PhotoStampPlan(photoId, StampDecision.SKIP, resolved, missing, omitMissing = true)
            else ->
                PhotoStampPlan(photoId, StampDecision.NEEDS_REVIEW, resolved, missing, omitMissing = false)
        }
    }

    fun unresolvedCount(
        photos: List<Pair<String, PhotoMetadata>>,
        settings: StampSettings,
        overrides: Map<String, MetadataOverride>,
    ): Int {
        return photos.count { (id, metadata) ->
            plan(id, metadata, settings, overrides[id]).decision == StampDecision.NEEDS_REVIEW
        }
    }
}
